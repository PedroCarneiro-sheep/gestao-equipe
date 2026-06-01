# ============================================================
#  restore-db.ps1
#  Restaura um backup gerado por backup-db.ps1
#  Uso: ./scripts/restore-db.ps1 backup_20260514_120000.sql
# ============================================================

param(
    [Parameter(Mandatory=$true, Position=0)]
    [string]$BackupFile
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile     = Join-Path $projectRoot ".env"
$container   = "gestao-equipe-postgres"

$dbUser = "gestao"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match "^\s*POSTGRES_USER\s*=\s*(.+)\s*$") { $dbUser = $matches[1].Trim() }
    }
}

# Aceita caminho absoluto ou apenas nome do arquivo (dentro de backups/)
$backupDir = Join-Path $projectRoot "docker\postgres\backups"
$hostPath  = if (Test-Path $BackupFile) { (Resolve-Path $BackupFile).Path } else { Join-Path $backupDir $BackupFile }

if (-not (Test-Path $hostPath)) {
    Write-Host "Arquivo nao encontrado: $hostPath" -ForegroundColor Red
    Write-Host "Backups disponiveis em $backupDir :" -ForegroundColor Yellow
    Get-ChildItem $backupDir -Filter "*.sql" -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "  - $($_.Name)" }
    exit 1
}

# Confere se container esta rodando
$running = docker ps --filter "name=^${container}$" --format "{{.Names}}"
if (-not $running) {
    Write-Host "Container '$container' nao esta rodando. Suba com: docker compose up -d" -ForegroundColor Red
    exit 1
}

$fileName = Split-Path -Leaf $hostPath

Write-Host ""
Write-Host "ATENCAO: O restore vai sobrescrever o banco atual." -ForegroundColor Yellow
Write-Host "Arquivo: $fileName"
$resp = Read-Host "Confirma? (s/N)"
if ($resp -notmatch "^[sS]$") {
    Write-Host "Cancelado." -ForegroundColor Yellow
    exit 0
}

Write-Host "Restaurando $fileName ..." -ForegroundColor Cyan
# psql precisa conectar em um DB existente (postgres) para poder dropar/criar o gestao_equipe
docker exec -i $container psql -U $dbUser -d postgres -f "/backups/$fileName"

if ($LASTEXITCODE -ne 0) {
    Write-Host "Falha no restore." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Restore concluido." -ForegroundColor Green
