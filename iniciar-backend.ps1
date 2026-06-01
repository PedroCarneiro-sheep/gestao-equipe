# ============================================================
#  iniciar-backend.ps1
#  Sobe o backend Spring Boot.
#  - Auto-discovery de JDK 17+ (caso 'java' do PATH seja <17)
#  - Garante que Postgres docker esta de pe (sobe se necessario)
#  - Roda mvnw spring-boot:run
# ============================================================

$ErrorActionPreference = "Stop"

$projectRoot = $PSScriptRoot
$backendDir  = Join-Path $projectRoot "sistema\backend"

# ---------- 1) Localizar JDK 17+ ----------
function Get-JavaMajorVersion {
    param([string]$JavaExe)
    try {
        $out = & $JavaExe -version 2>&1 | Out-String
        if ($out -match 'version\s+"(\d+)(?:\.(\d+))?') {
            $major = [int]$matches[1]
            # Java 1.x style (Java 8 e anteriores)
            if ($major -eq 1 -and $matches[2]) { return [int]$matches[2] }
            return $major
        }
    } catch { return 0 }
    return 0
}

$javaHome = $null

# Tenta JAVA_HOME primeiro
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
    $v = Get-JavaMajorVersion (Join-Path $env:JAVA_HOME "bin\java.exe")
    if ($v -ge 17) { $javaHome = $env:JAVA_HOME }
}

# Depois tenta 'java' no PATH
if (-not $javaHome) {
    $javaOnPath = Get-Command java -ErrorAction SilentlyContinue
    if ($javaOnPath) {
        $v = Get-JavaMajorVersion $javaOnPath.Source
        if ($v -ge 17) {
            $javaHome = Split-Path -Parent (Split-Path -Parent $javaOnPath.Source)
        }
    }
}

# Por fim, varre locais comuns
if (-not $javaHome) {
    $candidates = @()
    $searchRoots = @(
        "$env:USERPROFILE\.jdks",
        "C:\Program Files\Java",
        "C:\Program Files\Eclipse Adoptium",
        "C:\Program Files\Amazon Corretto",
        "C:\Program Files\Microsoft"
    ) | Where-Object { Test-Path $_ }

    foreach ($root in $searchRoots) {
        Get-ChildItem $root -Directory -ErrorAction SilentlyContinue | ForEach-Object {
            $javaExe = Join-Path $_.FullName "bin\java.exe"
            if (Test-Path $javaExe) {
                $v = Get-JavaMajorVersion $javaExe
                if ($v -ge 17) { $candidates += [pscustomobject]@{ Version = $v; Home = $_.FullName } }
            }
        }
    }

    if ($candidates) {
        $javaHome = ($candidates | Sort-Object Version -Descending | Select-Object -First 1).Home
    }
}

if (-not $javaHome) {
    Write-Host ""
    Write-Host "ERRO: JDK 17+ nao encontrado." -ForegroundColor Red
    Write-Host "Instale via: https://adoptium.net/  (Temurin 21 LTS recomendado)"
    Write-Host "Ou defina JAVA_HOME apontando para um JDK 17+."
    exit 1
}

$env:JAVA_HOME = $javaHome
$env:PATH = (Join-Path $javaHome "bin") + ";" + $env:PATH

Write-Host "JAVA_HOME = $javaHome" -ForegroundColor Cyan

# ---------- 2) Garantir Postgres rodando ----------
$pg = docker ps --filter "name=^gestao-equipe-postgres$" --format "{{.Names}}"
if (-not $pg) {
    Write-Host "Postgres nao esta rodando. Subindo via docker compose..." -ForegroundColor Yellow
    Push-Location $projectRoot
    try {
        docker compose up -d postgres
        if ($LASTEXITCODE -ne 0) { throw "Falha ao subir Postgres." }

        # Aguarda healthcheck
        Write-Host "Aguardando Postgres ficar saudavel..." -NoNewline
        $maxWait = 30
        for ($i = 0; $i -lt $maxWait; $i++) {
            $health = docker inspect --format "{{.State.Health.Status}}" gestao-equipe-postgres 2>$null
            if ($health -eq "healthy") { Write-Host " OK" -ForegroundColor Green; break }
            Start-Sleep -Seconds 1
            Write-Host "." -NoNewline
        }
    } finally { Pop-Location }
} else {
    Write-Host "Postgres ja esta rodando." -ForegroundColor Green
}

# ---------- 3) Rodar Spring Boot ----------
Push-Location $backendDir
try {
    Write-Host ""
    Write-Host "Iniciando Spring Boot em http://localhost:8080 ..." -ForegroundColor Cyan
    Write-Host "Acesso multi-tenant: http://<slug>.localhost:8080" -ForegroundColor DarkGray
    Write-Host ""
    & .\mvnw.cmd spring-boot:run
} finally {
    Pop-Location
}
