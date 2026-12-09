param(
    [Parameter(Mandatory)]
    [string] $Version,
    [Parameter(Mandatory)]
    [string] $Ref,
    [Parameter(Mandatory)]
    [string] $Commit,
    [string] $RepositoryPath = (Join-Path $PSScriptRoot '../..')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

if ($Ref -cne 'refs/heads/main') {
    throw 'Release preparation must be dispatched from main.'
}
if ($Version -notmatch '^\d+\.\d+\.\d+(?:-[A-Za-z0-9.-]+)?$' -or $Version -match '(?i)SNAPSHOT') {
    throw 'A non-SNAPSHOT release version is required.'
}
if ($Commit -notmatch '^(?:[a-fA-F0-9]{40}|[a-fA-F0-9]{64})$') {
    throw 'A full commit SHA is required.'
}

function Read-PomValue([string] $Path, [string] $XPath) {
    [xml] $pom = Get-Content -LiteralPath (Join-Path $RepositoryPath $Path) -Raw
    $namespaces = [System.Xml.XmlNamespaceManager]::new($pom.NameTable)
    $namespaces.AddNamespace('m', 'http://maven.apache.org/POM/4.0.0')
    $node = $pom.SelectSingleNode($XPath, $namespaces)
    if ($null -eq $node) {
        throw "Required release metadata is missing: $Path $XPath"
    }
    return $node.InnerText
}

$publisherPath = '/m:project/m:profiles/m:profile[m:id="release"]/m:build/m:plugins/' +
        'm:plugin[m:artifactId="central-publishing-maven-plugin"]/m:configuration/'
$expectedValues = @(
    @('pom.xml', '/m:project/m:version', $Version),
    @('pom.xml', '/m:project/m:groupId', 'dev.joaoqueiroz.coolify4j'),
    @('pom.xml', '/m:project/m:artifactId', 'coolify4j'),
    @('pom.xml', '/m:project/m:scm/m:tag', "v$Version"),
    @('coolify4j-sdk/pom.xml', '/m:project/m:parent/m:version', $Version),
    @('coolify4j-sdk/pom.xml', '/m:project/m:parent/m:groupId', 'dev.joaoqueiroz.coolify4j'),
    @('coolify4j-sdk/pom.xml', '/m:project/m:parent/m:artifactId', 'coolify4j'),
    @('coolify4j-sdk/pom.xml', '/m:project/m:artifactId', 'coolify4j-sdk'),
    @('build-tools/consumer-smoke/pom.xml', '/m:project/m:properties/m:coolify4j.version', $Version),
    @('pom.xml', '/m:project/m:properties/m:central.skipUpload', 'true'),
    @('pom.xml', ($publisherPath + 'm:autoPublish'), 'false'),
    @('pom.xml', ($publisherPath + 'm:skipUpload'), '${central.skipUpload}')
)
foreach ($expected in $expectedValues) {
    $actual = Read-PomValue $expected[0] $expected[1]
    if ($actual -cne $expected[2]) {
        throw "Release metadata does not match the requested version or publication policy: $($expected[0])"
    }
}

try {
    $tagCommit = & git -C $RepositoryPath rev-parse --verify --end-of-options "refs/tags/v${Version}^{commit}" 2>$null
} catch {
    throw 'The existing release tag must point to the dispatched main commit.'
}
if ($LASTEXITCODE -ne 0 -or "$tagCommit".Trim() -cne $Commit.ToLowerInvariant()) {
    throw 'The existing release tag must point to the dispatched main commit.'
}
$checkedOutCommit = & git -C $RepositoryPath rev-parse HEAD
if ($LASTEXITCODE -ne 0 -or "$checkedOutCommit".Trim() -cne $Commit.ToLowerInvariant()) {
    throw 'The checked-out commit must match the dispatched main commit.'
}

Write-Output "Validated release $Version at commit $Commit."
