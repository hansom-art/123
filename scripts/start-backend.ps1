param(
    # Append LAN CORS origins for this process only (never persisted to .env.local)
    [switch]$Lan
)

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root 'backend'
$envFile = Join-Path $backend '.env.local'
$exampleFile = Join-Path $backend '.env.local.example'

if (-not (Test-Path $envFile)) {
    Copy-Item $exampleFile $envFile
    Write-Host "Created backend/.env.local from template." -ForegroundColor Yellow
}

$map = @{}
Get-Content $envFile | ForEach-Object {
    if ($_ -match '^\s*#' -or $_ -notmatch '=') { return }
    $parts = $_ -split '=', 2
    $map[$parts[0].Trim()] = $parts[1].Trim()
}

if (-not $map.ContainsKey('DB_USERNAME') -or [string]::IsNullOrWhiteSpace($map['DB_USERNAME'])) {
    $map['DB_USERNAME'] = 'root'
}
if (-not $map.ContainsKey('DB_PASSWORD') -or
    [string]::IsNullOrWhiteSpace($map['DB_PASSWORD']) -or
    $map['DB_PASSWORD'] -eq 'change-me') {
    $map['DB_PASSWORD'] = Read-Host "MySQL password for $($map['DB_USERNAME'])"
}
if ([string]::IsNullOrWhiteSpace($map['DB_PASSWORD'])) {
    throw "DB_PASSWORD is empty."
}

if (-not $map.ContainsKey('JWT_SECRET') -or
    [string]::IsNullOrWhiteSpace($map['JWT_SECRET']) -or
    $map['JWT_SECRET'] -like 'replace-with*') {
    $bytes = 1..32 | ForEach-Object { Get-Random -Maximum 256 }
    $map['JWT_SECRET'] = [Convert]::ToBase64String($bytes)
    Write-Host "Generated a fixed JWT_SECRET and saved it to backend/.env.local." -ForegroundColor Green
}

if (-not $map.ContainsKey('CORS_ALLOWED_ORIGINS') -or [string]::IsNullOrWhiteSpace($map['CORS_ALLOWED_ORIGINS'])) {
    $map['CORS_ALLOWED_ORIGINS'] = 'http://localhost:5173,http://127.0.0.1:5173'
}
if (-not $map.ContainsKey('UPLOAD_DIR') -or [string]::IsNullOrWhiteSpace($map['UPLOAD_DIR'])) {
    $map['UPLOAD_DIR'] = 'uploads'
}
if (-not $map.ContainsKey('JWT_EXPIRE_MINUTES') -or [string]::IsNullOrWhiteSpace($map['JWT_EXPIRE_MINUTES'])) {
    $map['JWT_EXPIRE_MINUTES'] = '120'
}

# When start-dev.ps1 -Lan is used, append current LAN origins for this process only;
# do not persist them into .env.local.
$runtimeCorsOrigins = $map['CORS_ALLOWED_ORIGINS']
if ($Lan) {
    try {
        $lanIps = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
            Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
            Select-Object -ExpandProperty IPAddress -Unique
    } catch {
        $lanIps = @()
    }
    $corsOrigins = @($map['CORS_ALLOWED_ORIGINS'] -split ',' |
        ForEach-Object { $_.Trim() } | Where-Object { $_ })
    foreach ($ip in $lanIps) {
        $origin = "http://${ip}:5173"
        if ($corsOrigins -notcontains $origin) {
            $corsOrigins += $origin
        }
    }
    $runtimeCorsOrigins = ($corsOrigins | Select-Object -Unique) -join ','
}

# Persist prompted/generated values for next start (without transient -Lan origins)
$map.GetEnumerator() | Sort-Object Key | ForEach-Object { "$($_.Key)=$($_.Value)" } |
    Set-Content -Path $envFile -Encoding utf8

# Only expose to this process and its child JVM
foreach ($key in $map.Keys) {
    [Environment]::SetEnvironmentVariable($key, $map[$key], 'Process')
}
if ($Lan) {
    [Environment]::SetEnvironmentVariable('CORS_ALLOWED_ORIGINS', $runtimeCorsOrigins, 'Process')
    Write-Host "LAN mode: CORS origins for this run = $runtimeCorsOrigins" -ForegroundColor Yellow
}


Write-Host "Starting backend on http://localhost:8080 ..." -ForegroundColor Cyan
Push-Location $backend
try {
    & .\mvnw.cmd spring-boot:run
} finally {
    Pop-Location
}
