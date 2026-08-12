# Sistema de Gestao de Equipe

SaaS multi-tenant (schema-per-tenant Postgres) para gestao de tarefas com hierarquia
Administrador / Gerente / Lider / Membro.

**Status:** Fases 0-5 concluidas e verificadas (multi-tenant, auth/RBAC, estrutura
organizacional, tarefas core com estado-maquina, scheduler + recorrencia). Veja
[docs/ROADMAP.md](docs/ROADMAP.md) para o plano completo.

## Stack

| Camada | Tecnologia |
|--------|------------|
| Backend | Spring Boot 3.4, Java 17+, Hibernate (multi-tenant SCHEMA), Flyway, JJWT, Bucket4j |
| Frontend | Vite + React 18 + TypeScript + TanStack Query + React Router + axios |
| Banco | Postgres 16 (via Docker, volume persistente) |
| Email | Brevo SMTP |

## Pre-requisitos

- **Docker Desktop** rodando
- **JDK 17+** instalado (script descobre automaticamente; tambem aceita `JAVA_HOME`)
- **Node 18+** com npm

## Rodar tudo no Docker (stack completa)

Sobe Postgres + backend (Spring Boot) + frontend (build Vite servido por Nginx,
que faz proxy de `/api` preservando o `Host` para o multi-tenant funcionar):

```powershell
docker compose up -d --build
```

- Sistema: `http://acme.localhost:5173` (login `admin@acme.com` / `senha12345`)
- API direta / Swagger: `http://localhost:8080/swagger-ui.html`
- Parar: `docker compose down` (dados do Postgres persistem no volume)

As portas e segredos saem do `.env` (veja `.env.example`): `FRONTEND_PORT` (5173),
`BACKEND_PORT` (8080), `ADMIN_BOOTSTRAP_TOKEN`, `JWT_SECRET`. Dentro da rede do
compose o backend fala com `postgres:5432`; o Nginx do frontend com `backend:8080`.

## Setup local (sem Docker para backend/frontend)

```powershell
# 1. Copia variaveis de ambiente
Copy-Item .env.example .env
Copy-Item sistema\backend\.env.example sistema\backend\.env

# 2. Sobe tudo (Postgres + backend + frontend em 3 janelas)
.\iniciar-sistema.ps1
```

Acesso:

- Frontend: `http://acme.localhost:5173` (substitua `acme` pelo slug do tenant)
- Backend: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html`
- Postgres: `localhost:55432` (db `gestao_equipe`, user/senha `gestao/gestao` por padrao)

> A porta 55432 (em vez da padrao 5432) evita conflito com um Postgres nativo
> ou outros containers que ja ocupem 5432 na maquina. Ajustavel via `POSTGRES_PORT`
> (compose) e `DB_URL` (backend).

> Em Chrome/Edge/Firefox `*.localhost` resolve automaticamente para 127.0.0.1
> — nao precisa editar o arquivo `hosts`.

## Scripts uteis

| Script | O que faz |
|--------|-----------|
| `.\iniciar-sistema.ps1` | Sobe Postgres + backend + frontend (cada um em sua janela) |
| `.\iniciar-backend.ps1` | Sobe so o backend (Postgres sob demanda) |
| `.\scripts\backup-db.ps1` | Gera dump do Postgres em `docker\postgres\backups\backup_<timestamp>.sql` |
| `.\scripts\restore-db.ps1 <arquivo>` | Restaura backup gerado pelo script acima |

## Persistencia e backup do banco

O Postgres usa o volume Docker `gestao_equipe_pgdata`. **Os dados sobrevivem a
`docker compose down/up`** — so somem com `docker volume rm gestao_equipe_pgdata`.

Para backups portaveis (que voce pode versionar ou levar para outra maquina):

```powershell
.\scripts\backup-db.ps1
# gera docker\postgres\backups\backup_20260514_120000.sql

.\scripts\restore-db.ps1 backup_20260514_120000.sql
```

O arquivo `.sql` contem `DROP/CREATE` do banco — restore reconstroi tudo.

## Estrutura

```
gestao_equipe/
├── sistema/
│   ├── backend/                  Spring Boot
│   └── frontend/                 Vite + React
├── docker/
│   └── postgres/
│       ├── init/                 Scripts SQL rodados no 1o start (extensoes)
│       └── backups/              Dumps gerados pelos scripts
├── docs/
│   └── ROADMAP.md
├── scripts/
│   ├── backup-db.ps1
│   └── restore-db.ps1
├── docker-compose.yml
├── iniciar-backend.ps1
├── iniciar-sistema.ps1
└── README.md
```

## Onboarding de organizacao (Fase 1)

Cria a org + o schema `tenant_<slug>` + o Administrador inicial. Protegido pelo
token `ADMIN_BOOTSTRAP_TOKEN` (header `X-Admin-Token`) ate o auth completo (Fase 2):

```powershell
curl.exe -X POST http://localhost:8080/api/admin/organizacoes `
  -H "Content-Type: application/json" `
  -H "X-Admin-Token: dev-bootstrap-token" `
  -d '{"nome":"ACME","slug":"acme","adminNome":"Admin","adminEmail":"admin@acme.com","adminSenha":"senha12345"}'
```

Depois, no navegador (Chrome/Edge resolvem `*.localhost` sozinhos):
`http://acme.localhost:8080/api/ping` -> `{"tenant":"tenant_acme",...}`.

> Clientes nao-navegador (curl/.NET) nao resolvem `*.localhost` no Windows; use
> `curl.exe -H "Host: acme.localhost" http://127.0.0.1:8080/api/ping` para testar.

## Login e usuarios (Fase 2)

- Frontend (Chrome/Edge resolvem `*.localhost`): `http://acme.localhost:5173`
  → tela de login. Use `admin@acme.com` / `senha12345` (org de teste `acme`).
- Backend: `POST /api/auth/login` seta cookie HttpOnly; `GET /api/auth/me`,
  `POST /api/auth/logout`, `POST /api/auth/esqueci-senha`,
  `POST /api/auth/redefinir-senha`; CRUD em `/api/usuarios`.
- RBAC por nivel: admin cria gerente; gerente cria lider; lider cria membro.
- Sem SMTP configurado, o link de reset de senha e logado no console do backend.

## Scheduler e recorrencia (Fase 5)

Geracao automatica de tarefas a partir das tarefas padrao (cron mensal/anual,
idempotente), monitor de atraso (persiste a flag `atrasada`) e de prazo proximo,
iterando tenant a tenant.

## Proximos passos

Dashboards (Fase 6) — ver [docs/ROADMAP.md](docs/ROADMAP.md).
