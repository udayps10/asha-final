$ErrorActionPreference = 'Stop'
# Child Windows PowerShell processes can inherit PowerShell 7's module path.
# Load built-in modules from the shell that is actually executing this script.
$env:PSModulePath = (Join-Path $PSHOME 'Modules') + [IO.Path]::PathSeparator + $env:PSModulePath
Import-Module (Join-Path $PSHOME 'Modules\Microsoft.PowerShell.Security\Microsoft.PowerShell.Security.psd1')
$script:RepoRoot = Split-Path -Parent $PSScriptRoot
$script:LocalDirectory = Join-Path $script:RepoRoot '.local'
New-Item -ItemType Directory -Force $script:LocalDirectory | Out-Null

function Import-AashaEnvironment {
    $configPath = Join-Path $script:LocalDirectory 'config.json'
    if (Test-Path -LiteralPath $configPath) {
        $config = Get-Content -LiteralPath $configPath -Raw | ConvertFrom-Json
        foreach ($property in $config.PSObject.Properties) {
            [Environment]::SetEnvironmentVariable($property.Name, [string]$property.Value, 'Process')
        }
    }
    foreach ($name in @('DB_USERNAME', 'DB_PASSWORD', 'JWT_SECRET', 'MINIO_ACCESS_KEY', 'MINIO_SECRET_KEY')) {
        $secretPath = Join-Path $script:LocalDirectory "$name.secret"
        if (Test-Path -LiteralPath $secretPath) {
            $encrypted = (Get-Content -LiteralPath $secretPath -Raw).Trim()
            $secure = ConvertTo-SecureString -String $encrypted
            $credential = New-Object System.Management.Automation.PSCredential('local', $secure)
            [Environment]::SetEnvironmentVariable($name, $credential.GetNetworkCredential().Password, 'Process')
        } elseif (-not [Environment]::GetEnvironmentVariable($name)) {
            [Environment]::SetEnvironmentVariable($name, [Environment]::GetEnvironmentVariable($name, 'User'), 'Process')
        }
    }
    $defaults = @{
        MINIO_ENDPOINT='http://127.0.0.1:9000'; MINIO_BUCKET='aasha-photos'
        MATCHING_AI_URL='http://127.0.0.1:8000/api/v1/match'
        MEDIA_BASE_URL='http://localhost:8080'; FIREBASE_NOTIFICATIONS_ENABLED='false'
    }
    foreach ($name in $defaults.Keys) {
        if (-not [Environment]::GetEnvironmentVariable($name)) {
            [Environment]::SetEnvironmentVariable($name, $defaults[$name], 'Process')
        }
    }
    if (-not $env:JAVA_HOME) {
        $jdk = Get-ChildItem (Join-Path $env:USERPROFILE '.jdks\temurin-25*') -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if ($jdk) { $env:JAVA_HOME = $jdk.FullName }
    }
    # Java 25's local sockets fail with this machine's default temporary path.
    # JAVA_TOOL_OPTIONS also reaches Gradle's daemon and test worker processes.
    if ($env:JAVA_TOOL_OPTIONS -notmatch 'jdk.net.unixdomain.tmpdir') {
        $socketDirectory = Join-Path $env:SystemRoot 'Temp'
        $env:JAVA_TOOL_OPTIONS = ($env:JAVA_TOOL_OPTIONS + ' -Djdk.net.unixdomain.tmpdir=' + $socketDirectory).Trim()
    }
    $env:GRADLE_USER_HOME = Join-Path $script:RepoRoot 'spring-boot-backend\.gradle-user-home'
}

function Save-AashaSecret([string]$Name, [Security.SecureString]$Value) {
    $Value | ConvertFrom-SecureString | Set-Content -LiteralPath (Join-Path $script:LocalDirectory "$Name.secret")
}

function Test-AashaPort([int]$Port) {
    $client = New-Object Net.Sockets.TcpClient
    try { return $client.ConnectAsync('127.0.0.1', $Port).Wait(1500) -and $client.Connected }
    catch { return $false }
    finally { $client.Dispose() }
}

function Require-AashaValue([string]$Name) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($Name))) {
        throw "Missing $Name. Run .\setup-local-secrets.ps1 first."
    }
}
