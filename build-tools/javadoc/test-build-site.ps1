Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$builder = Join-Path $PSScriptRoot 'build-site.ps1'
$temporaryRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$fixture = Join-Path $temporaryRoot ('coolify4j-javadoc-test-' + [guid]::NewGuid().ToString('N'))
$manifestPath = Join-Path $fixture 'versions.json'
$fixtureState = [pscustomobject]@{
    Checks = 0
    ArchiveMode = 'valid'
    CorruptChecksum = $false
    LastArchive = $null
}

function Assert-Rejected([scriptblock] $Action, [string] $ExpectedMessage) {
    try {
        & $Action | Out-Null
    } catch {
        if ($_.Exception.Message -notlike "*$ExpectedMessage*") {
            throw
        }
        $fixtureState.Checks++
        return
    }
    throw "Javadoc builder accepted invalid input: $ExpectedMessage"
}

function Invoke-WebRequest([string] $Uri, [string] $OutFile, [int] $MaximumRedirection, [int] $TimeoutSec) {
    if ($Uri -notmatch '^https://repo\.maven\.apache\.org/maven2/dev/joaoqueiroz/coolify4j/' -or
            $MaximumRedirection -ne 0 -or $TimeoutSec -le 0) {
        throw 'The builder must use the fixed Central origin and bounded requests without redirects.'
    }
    if ($Uri.EndsWith('.sha256')) {
        $hash = (Get-FileHash -LiteralPath $fixtureState.LastArchive -Algorithm SHA256).Hash
        if ($fixtureState.CorruptChecksum) {
            $hash = '0' * 64
        }
        return @{ Content = $hash }
    }
    if ($fixtureState.ArchiveMode -eq 'missing') {
        throw 'Published artifact was not found.'
    }
    $archive = [System.IO.Compression.ZipFile]::Open($OutFile, 'Create')
    try {
        $entries = @('index.html', 'dev/joaoqueiroz/coolify4j/CoolifyClient.html')
        if ($fixtureState.ArchiveMode -eq 'incomplete') {
            $entries = @('README.txt')
        } elseif ($fixtureState.ArchiveMode -eq 'traversal') {
            $entries = @('../escaped.txt')
        }
        foreach ($name in $entries) {
            $entry = $archive.CreateEntry($name)
            if ($fixtureState.ArchiveMode -eq 'symlink') {
                $entry.ExternalAttributes = -1577123840
            }
            $writer = [System.IO.StreamWriter]::new($entry.Open())
            try {
                $writer.Write('<!doctype html><title>Fixture Javadoc</title>')
            } finally {
                $writer.Dispose()
            }
        }
    } finally {
        $archive.Dispose()
    }
    $fixtureState.LastArchive = $OutFile
}

try {
    New-Item -ItemType Directory -Path $fixture | Out-Null
    '{"versions":["0.1.0-alpha.1","0.1.0-alpha.2"]}' | Set-Content -LiteralPath $manifestPath
    $site = Join-Path $fixture 'site'
    & $builder -Version '0.1.0-alpha.2' -OutputPath $site -ManifestPath $manifestPath
    $index = Get-Content -LiteralPath (Join-Path $site 'index.html') -Raw
    foreach ($version in @('0.1.0-alpha.1', '0.1.0-alpha.2')) {
        if (-not (Test-Path -LiteralPath (Join-Path $site "$version/index.html")) -or
                -not $index.Contains("./$version/index.html")) {
            throw 'The site did not retain every documented version and its relative index link.'
        }
        $fixtureState.Checks++
    }
    if (-not $index.Contains('Open version 0.1.0-alpha.2') -or $index.Contains('{{')) {
        throw 'The selected version or index template was not rendered.'
    }
    $fixtureState.Checks++

    foreach ($invalid in @('../escape', '0.1.0-SNAPSHOT', '<script>', '0.1.0/escape')) {
        Assert-Rejected {
            & $builder -Version $invalid -OutputPath (Join-Path $fixture 'invalid') -ManifestPath $manifestPath
        } 'Only explicit published release versions'
    }
    Assert-Rejected {
        & $builder -Version '9.9.9' -OutputPath (Join-Path $fixture 'unknown') -ManifestPath $manifestPath
    } 'must be recorded'
    Assert-Rejected {
        & $builder -Version '0.1.0-alpha.2' -OutputPath $site -ManifestPath $manifestPath
    } 'must not already exist'

    $fixtureState.CorruptChecksum = $true
    Assert-Rejected {
        & $builder -Version '0.1.0-alpha.2' -OutputPath (Join-Path $fixture 'checksum') -ManifestPath $manifestPath
    } 'checksum mismatch'
    $fixtureState.CorruptChecksum = $false

    foreach ($mode in @('missing', 'incomplete', 'symlink', 'traversal')) {
        $fixtureState.ArchiveMode = $mode
        $expected = switch ($mode) {
            'missing' { 'not found' }
            'incomplete' { 'missing the SDK Javadoc entry points' }
            'symlink' { 'Symbolic links' }
            'traversal' { 'outside*destination directory' }
        }
        Assert-Rejected {
            & $builder -Version '0.1.0-alpha.2' -OutputPath (Join-Path $fixture $mode) -ManifestPath $manifestPath
        } $expected
    }
    if (Test-Path -LiteralPath (Join-Path $fixture 'escaped.txt')) {
        throw 'Archive extraction escaped the version directory.'
    }
    $fixtureState.Checks++

    '{"versions":["0.1.0-alpha.2","0.1.0-alpha.2"]}' | Set-Content -LiteralPath $manifestPath
    Assert-Rejected {
        & $builder -Version '0.1.0-alpha.2' -OutputPath (Join-Path $fixture 'duplicate') -ManifestPath $manifestPath
    } 'duplicate releases'
    foreach ($invalidManifest in @(
        '{"versions":[]}',
        '{"versions":"0.1.0-alpha.2"}',
        '{"versions":[123]}',
        '{"versions":["0.1.0-SNAPSHOT"]}'
    )) {
        $invalidManifest | Set-Content -LiteralPath $manifestPath
        $expected = switch ($invalidManifest) {
            '{"versions":[]}' { 'at least one release' }
            '{"versions":"0.1.0-alpha.2"}' { 'an array of releases' }
            '{"versions":[123]}' { 'entries must be strings' }
            default { 'Only explicit published release versions' }
        }
        Assert-Rejected {
            & $builder -Version '0.1.0-alpha.2' -OutputPath (Join-Path $fixture 'manifest') -ManifestPath $manifestPath
        } $expected
    }
    Write-Host "Javadoc builder checks passed: $($fixtureState.Checks)"
} finally {
    $resolvedFixture = [System.IO.Path]::GetFullPath($fixture)
    if ((Split-Path $resolvedFixture -Parent) -eq $temporaryRoot.TrimEnd('/','\') -and
            (Split-Path $resolvedFixture -Leaf) -like 'coolify4j-javadoc-test-*' -and
            (Test-Path -LiteralPath $resolvedFixture)) {
        Remove-Item -LiteralPath $resolvedFixture -Recurse -Force
    }
}
