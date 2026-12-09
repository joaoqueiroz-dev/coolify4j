Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$validator = Join-Path $PSScriptRoot 'validate-release.ps1'
$fixture = Join-Path ([System.IO.Path]::GetTempPath()) ('coolify4j-release-guard-' + [guid]::NewGuid().ToString('N'))
$emptyHooks = Join-Path $fixture '.empty-hooks'
$checks = 0

function Invoke-FixtureGit([string[]] $GitArguments) {
    $result = & git -C $fixture -c commit.gpgSign=false -c tag.gpgSign=false -c core.autocrlf=false `
            -c "core.hooksPath=$emptyHooks" @GitArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not prepare the isolated release validation fixture.'
    }
    return $result
}

function Assert-Rejected([scriptblock] $Action, [string] $ExpectedMessage) {
    try {
        & $Action | Out-Null
    } catch {
        if ($_.Exception.Message -notlike "*$ExpectedMessage*") {
            throw
        }
        $script:checks++
        return
    }
    throw "Release validation accepted an invalid candidate: $ExpectedMessage"
}

function Set-FixturePomValue([string] $Path, [string] $XPath, [string] $Value) {
    $fullPath = Join-Path $fixture $Path
    [xml] $pom = Get-Content -LiteralPath $fullPath -Raw
    $namespaces = [System.Xml.XmlNamespaceManager]::new($pom.NameTable)
    $namespaces.AddNamespace('m', 'http://maven.apache.org/POM/4.0.0')
    $node = $pom.SelectSingleNode($XPath, $namespaces)
    if ($null -eq $node) {
        throw "Required fixture metadata is missing: $Path $XPath"
    }
    $node.InnerText = $Value
    $pom.Save($fullPath)
}

function Invoke-Validation(
    [string] $CandidateVersion = $version,
    [string] $CandidateRef = 'refs/heads/main',
    [string] $CandidateCommit = $candidateCommit
) {
    $parameters = @{
        RepositoryPath = $fixture
        Version = $CandidateVersion
        Ref = $CandidateRef
        Commit = $CandidateCommit
    }
    & $validator @parameters
}

try {
    New-Item -ItemType Directory -Path $fixture, $emptyHooks -Force | Out-Null
    foreach ($relative in @('pom.xml', 'coolify4j-sdk/pom.xml', 'build-tools/consumer-smoke/pom.xml')) {
        $destination = Join-Path $fixture $relative
        New-Item -ItemType Directory -Path (Split-Path $destination) -Force | Out-Null
        Copy-Item -LiteralPath (Join-Path $repositoryRoot $relative) -Destination $destination
    }
    # Model a release independently of the current development POM version and SCM tag.
    $version = '9.8.7-test.1'
    Set-FixturePomValue 'pom.xml' '/m:project/m:version' $version
    Set-FixturePomValue 'pom.xml' '/m:project/m:scm/m:tag' "v$version"
    Set-FixturePomValue 'coolify4j-sdk/pom.xml' '/m:project/m:parent/m:version' $version
    Set-FixturePomValue 'build-tools/consumer-smoke/pom.xml' '/m:project/m:properties/m:coolify4j.version' $version
    $null = Invoke-FixtureGit @('init', '--initial-branch=main')
    $null = Invoke-FixtureGit @('config', 'user.name', 'Release Guard Check')
    $null = Invoke-FixtureGit @('config', 'user.email', 'build-check@example.invalid')
    $null = Invoke-FixtureGit @('add', 'pom.xml', 'coolify4j-sdk/pom.xml', 'build-tools/consumer-smoke/pom.xml')
    $null = Invoke-FixtureGit @('commit', '-m', 'Create isolated release fixture')
    $candidateCommit = (Invoke-FixtureGit @('rev-parse', 'HEAD')).Trim()
    $null = Invoke-FixtureGit @('tag', "v$version")

    Invoke-Validation | Out-Null
    $checks++
    Assert-Rejected { Invoke-Validation -CandidateRef 'refs/heads/development' } 'dispatched from main'
    Assert-Rejected { Invoke-Validation -CandidateVersion '0.1.0-SNAPSHOT' } 'non-SNAPSHOT'
    Assert-Rejected { Invoke-Validation -CandidateVersion '99.0.0' } 'metadata does not match'
    Assert-Rejected { Invoke-Validation -CandidateCommit 'abc123' } 'full commit SHA'

    $consumerPath = Join-Path $fixture 'build-tools/consumer-smoke/pom.xml'
    $originalConsumer = Get-Content $consumerPath -Raw
    try {
        [System.IO.File]::WriteAllText($consumerPath, $originalConsumer.Replace($version, '99.0.0'))
        Assert-Rejected { Invoke-Validation } 'metadata does not match'
    } finally {
        [System.IO.File]::WriteAllText($consumerPath, $originalConsumer)
    }

    $rootPomPath = Join-Path $fixture 'pom.xml'
    $originalPom = Get-Content $rootPomPath -Raw
    try {
        Set-FixturePomValue 'pom.xml' '/m:project/m:scm/m:tag' 'HEAD'
        Assert-Rejected { Invoke-Validation } 'metadata does not match'
        [System.IO.File]::WriteAllText($rootPomPath, $originalPom)
        Set-FixturePomValue 'pom.xml' '/m:project/m:version' '9.8.7-SNAPSHOT'
        Assert-Rejected { Invoke-Validation } 'metadata does not match'
        [System.IO.File]::WriteAllText($rootPomPath, $originalPom)
        $changed = $originalPom.Replace('<autoPublish>false</autoPublish>', '<autoPublish>true</autoPublish>')
        [System.IO.File]::WriteAllText($rootPomPath, $changed)
        Assert-Rejected { Invoke-Validation } 'publication policy'
        $changed = $originalPom.Replace('<skipUpload>${central.skipUpload}</skipUpload>', '<skipUpload>false</skipUpload>')
        [System.IO.File]::WriteAllText($rootPomPath, $changed)
        Assert-Rejected { Invoke-Validation } 'publication policy'
    } finally {
        [System.IO.File]::WriteAllText($rootPomPath, $originalPom)
    }

    $null = Invoke-FixtureGit @('tag', '--delete', "v$version")
    Assert-Rejected { Invoke-Validation } 'existing release tag'
    $null = Invoke-FixtureGit @('tag', "v$version")
    $null = Invoke-FixtureGit @('commit', '--allow-empty', '-m', 'Move isolated fixture main')
    $laterCommit = (Invoke-FixtureGit @('rev-parse', 'HEAD')).Trim()
    Assert-Rejected { Invoke-Validation -CandidateCommit $laterCommit } 'existing release tag'
    Assert-Rejected { Invoke-Validation } 'checked-out commit'

    Write-Output "All $checks isolated release validation checks passed. No real project tags were created."
} finally {
    if (Test-Path -LiteralPath $fixture) {
        $resolved = (Resolve-Path -LiteralPath $fixture).Path
        $separator = [System.IO.Path]::DirectorySeparatorChar
        $tempRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath()).TrimEnd($separator) + $separator
        if (!$resolved.StartsWith($tempRoot, [System.StringComparison]::OrdinalIgnoreCase) -or
                (Split-Path $resolved -Leaf) -notmatch '^coolify4j-release-guard-[a-f0-9]{32}$') {
            throw 'Refusing to remove an unexpected release fixture path.'
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
