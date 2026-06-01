# ============================================================
#  iniciar-sistema.ps1
#  Sobe sistema completo: Postgres (docker) + backend + frontend
#  Cada componente em sua propria janela do PowerShell.
# ============================================================

$ErrorActionPreference = "Stop"

$projectRoot = $PSScriptRoot
$backendDir  = Join-Path $projectRoot "sistema\backend"
$frontendDir = Join-Path $projectRoot "sistema\frontend"

# ---------- 1) Sobe Postgres ----------
Write-Host "[1/3] Subindo Postgres (docker compose)..." -ForegroundColor Cyan
Push-Location $projectRoot
try {
    docker compose up -d postgres
    if ($LASTEXITCODE -ne 0) { throw "Falha ao subir Postgres." }

    Write-Host "      Aguardando Postgres ficar saudavel..." -NoNewline
    for ($i = 0; $i -lt 30; $i++) {
        $health = docker inspect --format "{{.State.Health.Status}}" gestao-equipe-postgres 2>$null
        if ($health -eq "healthy") { Write-Host " OK" -ForegroundColor Green; break }
        Start-Sleep -Seconds 1
        Write-Host "." -NoNewline
    }
} finally { Pop-Location }

# ---------- 2) Backend em nova janela ----------
Write-Host "[2/3] Abrindo backend em nova janela..." -ForegroundColor Cyan
$backendCmd = "Set-Location '$projectRoot'; .\iniciar-backend.ps1"
Start-Process powershell -ArgumentList "-NoExit", "-Command", $backendCmd | Out-Null

# ---------- 3) Frontend ----------
Write-Host "[3/3] Preparando frontend..." -ForegroundColor Cyan

if (-not (Test-Path (Join-Path $frontendDir "node_modules"))) {
    Write-Host "      node_modules ausente. Rodando npm install..." -ForegroundColor Yellow
    Push-Location $frontendDir
    try {
        npm install
        if ($LASTEXITCODE -ne 0) { throw "Falha no npm install." }
    } finally { Pop-Location }
}

Write-Host "      Abrindo frontend em nova janela (Vite em http://acme.localhost:5173)..." -ForegroundColor Cyan
$frontendCmd = "Set-Location '$frontendDir'; npm run dev"
Start-Process powershell -ArgumentList "-NoExit", "-Command", $frontendCmd | Out-Null

Write-Host ""
Write-Host "Tudo subiu." -ForegroundColor Green
Write-Host "  Backend:  http://localhost:8080  (Swagger: http://localhost:8080/swagger-ui.html)"
Write-Host "  Frontend: http://acme.localhost:5173  (substitua 'acme' pelo slug do tenant)"
Write-Host ""
Write-Host "Backup do DB:  .\scripts\backup-db.ps1"
Write-Host "Restore do DB: .\scripts\restore-db.ps1 <arquivo.sql>"
