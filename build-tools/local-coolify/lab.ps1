param(
    [ValidateSet('Start', 'Stop', 'Status', 'Trust')]
    [string] $Action = 'Start',
    [string] $JavaHome = $env:JAVA_HOME
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$statePath = Join-Path $PSScriptRoot '.state'
$environmentPath = Join-Path $statePath '.env'
$composePath = Join-Path $PSScriptRoot 'compose.yaml'
$composeArguments = @('--context', 'desktop-linux', 'compose', '--project-name', 'coolify4j-validation',
    '--project-directory', $PSScriptRoot, '--env-file', $environmentPath, '-f', $composePath)

function Invoke-LabCompose([string[]] $CommandArguments) {
    & docker @composeArguments @CommandArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Local lab Docker Compose operation failed. No production operation was requested.'
    }
}

function New-LocalSecret {
    return [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
}

if ($Action -eq 'Start') {
    New-Item -ItemType Directory -Path $statePath -Force | Out-Null
    if (-not (Test-Path -LiteralPath $environmentPath)) {
        $appKey = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
        $environment = @(
            'APP_ENV=production', 'APP_DEBUG=false', 'AUTOUPDATE=false', 'APP_NAME="Coolify4j Local Lab"',
            ('APP_ID=' + [guid]::NewGuid().ToString('N')), ('APP_KEY=base64:' + $appKey),
            'APP_URL=http://127.0.0.1:18080', 'DB_HOST=postgres', 'DB_PORT=5432',
            'DB_DATABASE=coolify', 'DB_USERNAME=coolify', ('DB_PASSWORD=' + (New-LocalSecret)),
            'REDIS_HOST=redis', ('REDIS_PASSWORD=' + (New-LocalSecret)),
            ('PUSHER_APP_ID=' + [guid]::NewGuid().ToString('N')),
            ('PUSHER_APP_KEY=' + (New-LocalSecret)), ('PUSHER_APP_SECRET=' + (New-LocalSecret)),
            'ROOT_USERNAME="Local Lab Owner"', 'ROOT_USER_EMAIL=lab-owner@example.test',
            ('ROOT_USER_PASSWORD=Lab9!' + (New-LocalSecret)), 'LAB_DOCKER_HOST_IP=127.0.0.1'
        )
        [IO.File]::WriteAllText($environmentPath, ($environment -join "`n") + "`n", [Text.UTF8Encoding]::new($false))
    }
    $environment = [IO.File]::ReadAllText($environmentPath)
    if ($environment -notmatch '(?m)^AUTOUPDATE=') {
        [IO.File]::AppendAllText($environmentPath, "AUTOUPDATE=false`n", [Text.UTF8Encoding]::new($false))
    }
    Invoke-LabCompose -CommandArguments @('up', '-d', '--build', '--wait', '--wait-timeout', '240', 'target', 'postgres', 'redis')
    $targetId = & docker @composeArguments ps -q target
    if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($targetId)) {
        throw 'Could not identify the dedicated local Docker target.'
    }
    $targetIp = & docker --context desktop-linux inspect --format '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' $targetId
    if ($LASTEXITCODE -ne 0 -or $targetIp -notmatch '^\d+\.\d+\.\d+\.\d+$') {
        throw 'Could not determine the dedicated local Docker target address.'
    }
    $environment = [IO.File]::ReadAllText($environmentPath)
    $environment = [regex]::Replace($environment, '(?m)^LAB_DOCKER_HOST_IP=.*$', 'LAB_DOCKER_HOST_IP=' + $targetIp.Trim())
    [IO.File]::WriteAllText($environmentPath, $environment, [Text.UTF8Encoding]::new($false))
    Invoke-LabCompose -CommandArguments @('up', '-d', '--wait', '--wait-timeout', '420', 'coolify', 'https')
    Invoke-LabCompose -CommandArguments @('exec', '-T', 'coolify', 'php', '/lab/bootstrap.php')
    if (-not (Test-Path -LiteralPath (Join-Path $statePath 'client.env'))) {
        throw 'Local client configuration was not created; bootstrap is incomplete.'
    }
    Write-Output 'Local UI: http://127.0.0.1:18080'
    Write-Output 'SDK API: https://localhost:18443/api/v1'
    Write-Output ('Local owner credentials: ' + $environmentPath + ' (not printed)')
} elseif ($Action -eq 'Stop') {
    Invoke-LabCompose -CommandArguments @('stop')
} elseif ($Action -eq 'Status') {
    Invoke-LabCompose -CommandArguments @('ps')
} elseif ($Action -eq 'Trust') {
    if ([string]::IsNullOrWhiteSpace($JavaHome)) {
        throw 'Supply -JavaHome with a JDK directory to prepare process-scoped trust.'
    }
    $keytoolPath = Join-Path $JavaHome 'bin/keytool.exe'
    if (-not (Test-Path -LiteralPath $keytoolPath)) {
        $keytoolPath = Join-Path $JavaHome 'bin/keytool'
    }
    $certificatePath = Join-Path $statePath 'local-ca.crt'
    $trustStorePath = Join-Path $statePath 'java-truststore.p12'
    Invoke-LabCompose -CommandArguments @('cp', 'https:/data/caddy/pki/authorities/local/root.crt', $certificatePath)
    Copy-Item -LiteralPath (Join-Path $JavaHome 'lib/security/cacerts') -Destination $trustStorePath -Force
    $keytoolArguments = @('-importcert', '-noprompt', '-alias', 'coolify4j-local-lab', '-file', $certificatePath,
        '-keystore', $trustStorePath, '-storepass', 'changeit')
    & $keytoolPath @keytoolArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not create the process-scoped local CA trust store.'
    }
    Write-Output ('Local Java trust store: ' + $trustStorePath)
    Write-Output 'This public-certificate store uses password changeit. No system/JDK trust store was modified.'
}
