[CmdletBinding()]
param([ValidateSet('all', 'backend', 'ai', 'minio', 'check')][string]$Component = 'all')
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'scripts\local-environment.ps1')
Import-AashaEnvironment
if ($Component -eq 'check') {
    foreach ($port in @(3306,9000,8000,8080)) { Write-Host "Port $port reachable=$(Test-AashaPort $port)" }
    foreach ($name in @('DB_PASSWORD','JWT_SECRET','MINIO_ACCESS_KEY','MINIO_SECRET_KEY')) {
        Write-Host "$name configured=$(-not [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name)))"
    }
    exit 0
}
if ($Component -eq 'minio') {
    foreach ($name in @('MINIO_EXE','MINIO_DATA_DIR','MINIO_ACCESS_KEY','MINIO_SECRET_KEY')) { Require-AashaValue $name }
    $env:MINIO_ROOT_USER = $env:MINIO_ACCESS_KEY
    $env:MINIO_ROOT_PASSWORD = $env:MINIO_SECRET_KEY
    & $env:MINIO_EXE server $env:MINIO_DATA_DIR --address 127.0.0.1:9000 --console-address 127.0.0.1:9001
    exit $LASTEXITCODE
}
if ($Component -eq 'ai') {
    $python = Join-Path $PSScriptRoot 'ai-service\.venv\Scripts\python.exe'
    if (-not (Test-Path -LiteralPath $python)) { throw 'Install AI dependencies into ai-service\.venv first.' }
    Push-Location (Join-Path $PSScriptRoot 'ai-service')
    try { & $python -m uvicorn app.main:app --host 127.0.0.1 --port 8000; $result = $LASTEXITCODE }
    finally { Pop-Location }
    exit $result
}
foreach ($name in @('DB_PASSWORD','JWT_SECRET','MINIO_ACCESS_KEY','MINIO_SECRET_KEY')) { Require-AashaValue $name }
if ($env:FIREBASE_NOTIFICATIONS_ENABLED -eq 'true' -and $env:GOOGLE_APPLICATION_CREDENTIALS) {
    if (-not (Test-Path -LiteralPath $env:GOOGLE_APPLICATION_CREDENTIALS -PathType Leaf)) { throw 'Configured Firebase credential file does not exist.' }
}
if (-not (Test-AashaPort 3306)) { throw 'MySQL is not reachable on localhost:3306. Start MySQL first.' }
if ($Component -eq 'all') {
    foreach ($service in @(@{Name='minio'; Port=9000; Health='http://127.0.0.1:9000/minio/health/live'}, @{Name='ai'; Port=8000; Health='http://127.0.0.1:8000/health'})) {
        if (-not (Test-AashaPort $service.Port)) {
            $process = Start-Process -FilePath (Get-Process -Id $PID).Path -WindowStyle Hidden -ArgumentList @(
                '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', ('"{0}"' -f $PSCommandPath), '-Component', $service.Name
            ) -RedirectStandardOutput (Join-Path $LocalDirectory ($service.Name + '.log')) -RedirectStandardError (Join-Path $LocalDirectory ($service.Name + '.error.log')) -PassThru
            $deadline = (Get-Date).AddSeconds(60)
            while (-not (Test-AashaPort $service.Port)) {
                if ($process.HasExited -or (Get-Date) -gt $deadline) { throw "$($service.Name) failed to start. See .local logs." }
                Start-Sleep -Seconds 1
            }
        }
        Invoke-WebRequest $service.Health -UseBasicParsing -TimeoutSec 5 | Out-Null
        Write-Host "$($service.Name) is ready."
    }
}
Invoke-WebRequest ($env:MINIO_ENDPOINT.TrimEnd('/') + '/minio/health/live') -UseBasicParsing -TimeoutSec 5 | Out-Null
Invoke-WebRequest ($env:MATCHING_AI_URL -replace '/api/v1/match$', '/health') -UseBasicParsing -TimeoutSec 5 | Out-Null
if (Test-AashaPort 8080) { Write-Host 'Backend is already listening on localhost:8080.'; exit 0 }
Write-Host 'Starting Aasha backend on http://localhost:8080. Leave this terminal open.'
Push-Location (Join-Path $PSScriptRoot 'spring-boot-backend')
try { & .\gradlew.bat --no-daemon bootRun; $result = $LASTEXITCODE }
finally { Pop-Location }
exit $result
