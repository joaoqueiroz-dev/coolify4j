param(
    [Parameter(Mandatory = $true)]
    [string] $Version,
    [Parameter(Mandatory = $true)]
    [string] $OutputPath,
    [string] $ManifestPath = (Join-Path $PSScriptRoot 'versions.json')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Assert-PublishedVersion([string] $Candidate) {
    $pattern = '^[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9]+(?:[.-][A-Za-z0-9]+)*)?$'
    if ($Candidate -cnotmatch $pattern -or $Candidate -match 'SNAPSHOT') {
        throw 'Only explicit published release versions are supported.'
    }
}

Assert-PublishedVersion $Version
$manifest = Get-Content -LiteralPath $ManifestPath -Raw | ConvertFrom-Json
if ($manifest.versions -isnot [array]) {
    throw 'The version manifest must contain an array of releases.'
}
$versions = @($manifest.versions)
if ($versions.Count -eq 0) {
    throw 'The version manifest must contain at least one release.'
}
foreach ($publishedVersion in $versions) {
    if ($publishedVersion -isnot [string]) {
        throw 'Version manifest entries must be strings.'
    }
    Assert-PublishedVersion $publishedVersion
}
if (@($versions | Select-Object -Unique).Count -ne $versions.Count) {
    throw 'The version manifest must not contain duplicate releases.'
}
if ($Version -cnotin $versions) {
    throw 'The selected version must be recorded in versions.json before publication.'
}

$siteRoot = [System.IO.Path]::GetFullPath($OutputPath)
if (Test-Path -LiteralPath $siteRoot) {
    throw 'The output directory must not already exist. Choose a fresh preview directory.'
}
$temporaryRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$archiveRoot = Join-Path $temporaryRoot ('coolify4j-javadoc-' + [guid]::NewGuid().ToString('N'))

try {
    New-Item -ItemType Directory -Path $siteRoot, $archiveRoot | Out-Null
    foreach ($publishedVersion in $versions) {
        $artifactName = "coolify4j-sdk-$publishedVersion-javadoc.jar"
        $artifactUrl = 'https://repo.maven.apache.org/maven2/dev/joaoqueiroz/coolify4j/' +
                "coolify4j-sdk/$publishedVersion/$artifactName"
        $archivePath = Join-Path $archiveRoot $artifactName
        Invoke-WebRequest -Uri $artifactUrl -OutFile $archivePath -MaximumRedirection 0 -TimeoutSec 60
        $checksum = (Invoke-WebRequest -Uri "$artifactUrl.sha256" -MaximumRedirection 0 -TimeoutSec 60).Content.Trim()
        if ($checksum -cnotmatch '^[a-fA-F0-9]{64}$' -or
                $checksum -ine (Get-FileHash -LiteralPath $archivePath -Algorithm SHA256).Hash) {
            throw "Published Javadoc checksum mismatch for $publishedVersion."
        }

        $archive = [System.IO.Compression.ZipFile]::OpenRead($archivePath)
        try {
            $expandedBytes = 0L
            foreach ($entry in $archive.Entries) {
                $expandedBytes += $entry.Length
                if ($expandedBytes -gt 250MB) {
                    throw 'The Javadoc archive exceeds the extraction size limit.'
                }
                if ((($entry.ExternalAttributes -shr 16) -band 0xF000) -eq 0xA000) {
                    throw 'Symbolic links are not supported in Javadoc archives.'
                }
            }
        } finally {
            $archive.Dispose()
        }

        $versionDirectory = Join-Path $siteRoot $publishedVersion
        # .NET extraction rejects entries escaping the destination directory.
        [System.IO.Compression.ZipFile]::ExtractToDirectory($archivePath, $versionDirectory)
        $indexPath = Join-Path $versionDirectory 'index.html'
        $clientPath = Join-Path $versionDirectory 'dev/joaoqueiroz/coolify4j/CoolifyClient.html'
        if (-not (Test-Path -LiteralPath $indexPath -PathType Leaf) -or
                -not (Test-Path -LiteralPath $clientPath -PathType Leaf)) {
            throw "Published archive is missing the SDK Javadoc entry points for $publishedVersion."
        }
        Write-Host "Verified published Javadoc: $publishedVersion"
    }

    $versionLinks = ($versions | ForEach-Object {
        '      <li><a href="./{0}/index.html">{0}</a></li>' -f $_
    }) -join "`n"
    $template = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'index.html') -Raw
    $index = $template.Replace('{{FEATURED_VERSION}}', $Version).Replace('{{VERSION_LINKS}}', $versionLinks)
    Set-Content -LiteralPath (Join-Path $siteRoot 'index.html') -Value $index -Encoding utf8
    Write-Host "Javadoc site prepared at $siteRoot"
} finally {
    $resolvedArchiveRoot = [System.IO.Path]::GetFullPath($archiveRoot)
    if ((Split-Path $resolvedArchiveRoot -Parent) -eq $temporaryRoot.TrimEnd('/','\') -and
            (Split-Path $resolvedArchiveRoot -Leaf) -like 'coolify4j-javadoc-*' -and
            (Test-Path -LiteralPath $resolvedArchiveRoot)) {
        Remove-Item -LiteralPath $resolvedArchiveRoot -Recurse -Force
    }
}
