param(
    # Explicit LAN/mobile debugging switch: allows all-interface listening and LAN CORS for this run only
    [switch]$Lan
)

$ErrorActionPreference = 'Stop'

$backendScript = Join-Path $PSScriptRoot 'start-backend.ps1'
$frontendScript = Join-Path $PSScriptRoot 'start-frontend.ps1'

$extraArgs = @()
if ($Lan) {
    $extraArgs += '-Lan'
}

Write-Host "Opening backend and frontend in separate PowerShell windows..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList (@(
    '-NoProfile',
    '-NoExit',
    '-ExecutionPolicy', 'Bypass',
    '-File', $backendScript
) + $extraArgs)
Start-Sleep -Seconds 2
Start-Process powershell -ArgumentList (@(
    '-NoProfile',
    '-NoExit',
    '-ExecutionPolicy', 'Bypass',
    '-File', $frontendScript
) + $extraArgs)
Write-Host "Backend:  http://localhost:8080" -ForegroundColor Green
Write-Host "Frontend: http://localhost:5173" -ForegroundColor Green
if ($Lan) {
    Write-Host "LAN mode enabled for this run only: open http://<PC-LAN-IP>:5173 from a phone on the same Wi-Fi." -ForegroundColor Yellow
    Write-Host "Default run (without -Lan) only listens on localhost and only allows localhost CORS." -ForegroundColor DarkGray
}

