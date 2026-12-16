param(
    [string] $Maven = 'mvn',
    [string] $JavaHome = $env:JAVA_HOME,
    [string] $LocalRepository
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$trustStorePath = Join-Path $PSScriptRoot '.state/java-truststore.p12'
$clientPath = Join-Path $PSScriptRoot '.state/client.env'
if (-not (Test-Path -LiteralPath $trustStorePath) -or -not (Test-Path -LiteralPath $clientPath)) {
    throw 'Start the local lab and run lab.ps1 -Action Trust before opting into the SDK check.'
}
$repositoryRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$consumerPom = Join-Path $repositoryRoot 'build-tools/consumer-smoke/pom.xml'
$mavenArguments = @('-B', '-ntp', '-f', $consumerPom, 'compile',
    'org.codehaus.mojo:exec-maven-plugin:3.8.0:java', '-Dexec.mainClass=consumer.LocalCoolifySmoke')
if (-not [string]::IsNullOrWhiteSpace($LocalRepository)) {
    $mavenArguments += '-Dmaven.repo.local=' + [IO.Path]::GetFullPath($LocalRepository)
}

$previousJavaHome = $env:JAVA_HOME
$previousPath = $env:PATH
$previousMavenOptions = $env:MAVEN_OPTS
$previousConfiguration = $env:COOLIFY4J_LOCAL_ENV
try {
    if (-not [string]::IsNullOrWhiteSpace($JavaHome)) {
        $env:JAVA_HOME = $JavaHome
        $env:PATH = (Join-Path $JavaHome 'bin') + [IO.Path]::PathSeparator + $env:PATH
    }
    $env:MAVEN_OPTS = $previousMavenOptions + ' "-Djavax.net.ssl.trustStore=' + $trustStorePath +
            '" -Djavax.net.ssl.trustStorePassword=changeit'
    $env:COOLIFY4J_LOCAL_ENV = $clientPath
    & $Maven @mavenArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'The explicit local SDK read check failed; no production request was issued by this helper.'
    }
} finally {
    $env:JAVA_HOME = $previousJavaHome
    $env:PATH = $previousPath
    $env:MAVEN_OPTS = $previousMavenOptions
    $env:COOLIFY4J_LOCAL_ENV = $previousConfiguration
}
