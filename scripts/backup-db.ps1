# ============================================================
#  backup-db.ps1
#  Faz dump completo do Postgres rodando no docker-compose
#  Salva em ./docker/postgres/backups/backup_<timestamp>.sql
# ============================================================

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile     = Join-Path $projectRoot ".env"
$container   = "gestao-equipe-postgres"

# Le credenciais do .env (com defaults)
$dbName = "gestao_equipe"
$dbUser = "gestao"

if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match "^\s*POSTGRES_DB\s*=\s*(.+)\s*$")   { $dbName = $matches[1].Trim() }
        if ($_ -match "^\s*POSTGRES_USER\s*=\s*(.+)\s*$") { $dbUser = $matches[1].Trim() }
    }
}

# Confere se container esta de pe
$running = docker ps --filter "name=^${container}$" --format "{{.Names}}"
if (-not $running) {
    Write-Host "Container '$container' nao esta rodando. Suba com: docker compose up -d" -ForegroundColor Red
    exit 1
}

# Timestamp do arquivo
$timestamp  = Get-Date -Format "yyyyMMdd_HHmmss"
$backupFile = "backup_${timestamp}.sql"
$hostPath   = Join-Path $projectRoot "docker\postgres\backups\$backupFile"

# Garante pasta
$backupDir = Split-Path -Parent $hostPath
if (-not (Test-Path $backupDir)) {
    New-Item -ItemType Directory -Path $backupDir -Force | Out-Null
}

Write-Host "Gerando backup: $backupFile ..." -ForegroundColor Cyan

# Roda pg_dump dentro do container, redireciona para volume montado /backups
docker exec $container pg_dump -U $dbUser -d $dbName --clean --if-exists --create -f "/backups/$backupFile"

if ($LASTEXITCODE -ne 0) {
    Write-Host "Falha no pg_dump." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Backup concluido: $hostPath" -ForegroundColor Green
Write-Host "Tamanho: $([math]::Round((Get-Item $hostPath).Length / 1KB, 2)) KB"
