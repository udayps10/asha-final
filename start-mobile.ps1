[CmdletBinding()]
param([string]$DeviceId)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'scripts\local-environment.ps1')
Import-AashaEnvironment
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
if (-not (Test-Path -LiteralPath $adb)) { throw 'Android platform tools were not found.' }
if (-not $DeviceId) {
    $devices = @(& $adb devices | Where-Object { $_ -match '^\S+\s+device$' } | ForEach-Object { ($_ -split '\s+')[0] })
    if ($devices.Count -ne 1) { throw 'Connect one Android phone with debugging enabled, or pass -DeviceId.' }
    $DeviceId = $devices[0]
}
& $adb -s $DeviceId reverse tcp:8080 tcp:8080
if ($LASTEXITCODE -ne 0) { throw 'Could not connect the phone to the backend.' }
if (-not (Test-AashaPort 8080)) { Write-Warning 'Start .\start-asha.ps1 in another terminal for online features.' }
Push-Location (Join-Path $PSScriptRoot 'flutter-app')
try {
    & flutter run -d $DeviceId --dart-define=API_BASE_URL=http://127.0.0.1:8080
    $result = $LASTEXITCODE
} finally { Pop-Location }
exit $result
