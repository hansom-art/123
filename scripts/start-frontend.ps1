$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$frontend = Join-Path $root 'frontend'
$envFile = Join-Path $frontend '.env.development'
$exampleFile = Join-Path $frontend '.env.example'

if (-not (Test-Path $envFile)) {
    Copy-Item $exampleFile $envFile
    Write-Host "Created frontend/.env.development from template." -ForegroundColor Yellow
}

Push-Location $frontend
try {
    if (-not (Test-Path 'node_modules')) {
        Write-Host "node_modules not found, running npm install ..." -ForegroundColor Cyan
        npm install
    }
    Write-Host "Starting frontend on http://localhost:5173 ..." -ForegroundColor Cyan
    npm run dev
} finally {
    Pop-Location
}
