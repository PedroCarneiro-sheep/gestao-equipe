# Roadmap — Sistema de Gestão de Equipe

**Data:** 2026-05-04
**Status:** desenho aprovado, código não iniciado.
**Documento de requisitos base:** `../requisitos_sistema_gestao.docx` (v1.0, abril/2026).

---

## 0. Decisões fechadas (2026-05-04)

| # | Decisão | Valor |
|---|---------|-------|
| 1 | Stack | Spring Boot 3 + Java 17 + React (Vite + TanStack Query) + Postgres |
| 2 | Multi-tenant | **Schema-per-tenant** Postgres (`MultiTenancyStrategy.SCHEMA` do Hibernate) |
| 3 | Pacote Java | `com.gestao.equipe` |
| 4 | Membro × Equipe | **1:N** — cada membro pertence a uma única equipe (FK direto `usuarios.equipe_id`) |
| 5 | Identificação do tenant no login | Lookup automático por email global em `public.usuario_diretorio` |
| 6 | Subdomínio por tenant | Sim, desde o começo (`acme.app.com` → tenant `acme`) |
| 7 | Nome do produto | "Sistema de Gestão de Equipe" (provisório, brandable por env var depois) |
| 8 | Escopo | Full (todas as funcionalidades dos requisitos), ~5–6 semanas |

---

## 1. Estrutura de pastas

```
gestao_equipe/
├── sistema/
│   ├── backend/                    Spring Boot
│   │   ├── src/main/java/com/gestao/equipe/
│   │   │   ├── config/             SecurityConfig, OpenApiConfig, FlywayMultiTenantConfig, AsyncConfig
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── enums/              NivelHierarquico, StatusTarefa, Prioridade, Periodicidade, TipoNotificacao
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/           JwtService, JwtFilter, TenantContext, TenantInterceptor, MultiTenantConnectionProviderImpl
│   │   │   ├── service/
│   │   │   ├── scheduler/          GeradorTarefasRecorrentes, MonitorAtraso, MonitorPrazoProximo
│   │   │   └── EquipeApplication.java
│   │   ├── src/main/resources/
│   │   │   ├── application.yml
│   │   │   └── db/migration/
│   │   │       ├── master/         V1__criar_organizacoes.sql, V2__criar_diretorio_usuarios.sql, V3__criar_log_global.sql
│   │   │       └── tenant/         V1__schema_inicial.sql, V2__...
│   │   └── pom.xml
│   └── frontend/                   Vite + React + TypeScript + TanStack Query
│       ├── src/
│       ├── public/
│       └── package.json
├── docs/
│   ├── ROADMAP.md                  (este)
│   ├── ARQUITETURA.md              (depois — detalhamento técnico)
│   └── LGPD.md                     (depois — Fase 8)
├── iniciar-backend.ps1
├── iniciar-sistema.ps1
└── README.md
```

---

## 2. Modelo de dados

### Schema `public` (master, único)

```sql
organizacoes (
  id UUID PK,
  nome VARCHAR NOT NULL,
  slug VARCHAR UNIQUE NOT NULL,            -- usado no subdomínio: acme.app.com
  schema_name VARCHAR UNIQUE NOT NULL,     -- "tenant_<slug>"
  plano VARCHAR DEFAULT 'BASICO',
  ativo BOOLEAN DEFAULT TRUE,
  criado_em TIMESTAMP NOT NULL
)

usuario_diretorio (
  email VARCHAR PK,                        -- email único no sistema todo
  organizacao_id UUID FK organizacoes,
  ativo BOOLEAN DEFAULT TRUE
)

log_auditoria_global (
  id UUID PK,
  organizacao_id UUID FK NULL,             -- NULL pra eventos não-tenant
  evento VARCHAR,
  ip VARCHAR,
  detalhes JSONB,
  criado_em TIMESTAMP
)
```

### Schema `tenant_<slug>` (replicado por organização)

```sql
usuarios (
  id UUID PK,
  email VARCHAR UNIQUE NOT NULL,
  senha_hash VARCHAR NOT NULL,
  nome VARCHAR NOT NULL,
  nivel VARCHAR NOT NULL,                  -- ADMINISTRADOR | GERENTE | LIDER | MEMBRO
  equipe_id UUID FK equipes NULL,          -- só MEMBROs têm equipe; LIDER/GERENTE/ADMIN ficam NULL aqui
  ativo BOOLEAN DEFAULT TRUE,
  reset_token VARCHAR NULL,
  reset_token_expiry TIMESTAMP NULL,
  criado_em TIMESTAMP NOT NULL,
  atualizado_em TIMESTAMP NULL
)

departamentos (
  id UUID PK,
  nome VARCHAR NOT NULL,
  ativo BOOLEAN DEFAULT TRUE
)

equipes (
  id UUID PK,
  nome VARCHAR NOT NULL,
  lider_id UUID FK usuarios NOT NULL,      -- 1 equipe = 1 líder
  gerente_id UUID FK usuarios NOT NULL,    -- gerente que supervisiona
  departamento_id UUID FK departamentos NULL,
  ativo BOOLEAN DEFAULT TRUE,
  criado_em TIMESTAMP NOT NULL
)

segmentos_servico (
  id UUID PK,
  nome VARCHAR NOT NULL,                   -- DP, Contábil, Fiscal, Jurídico, custom
  descricao TEXT,
  ativo BOOLEAN DEFAULT TRUE
)

tarefas_padrao (
  id UUID PK,
  segmento_id UUID FK segmentos_servico NOT NULL,
  titulo VARCHAR NOT NULL,
  descricao TEXT,
  dia_referencia INTEGER,                  -- mensal: dia do mês; anual: dia do ano (1-365)
  periodicidade VARCHAR NOT NULL,          -- MENSAL | ANUAL | SOB_DEMANDA
  ativo BOOLEAN DEFAULT TRUE
)

tarefas (
  id UUID PK,
  titulo VARCHAR NOT NULL,
  descricao TEXT,
  segmento_id UUID FK segmentos_servico NOT NULL,
  tarefa_padrao_id UUID FK tarefas_padrao NULL,    -- se gerada de template
  equipe_id UUID FK equipes NOT NULL,
  criada_por UUID FK usuarios NOT NULL,
  prioridade VARCHAR NOT NULL,             -- ALTA | MEDIA | BAIXA
  status VARCHAR NOT NULL DEFAULT 'PENDENTE',  -- PENDENTE | EM_ANDAMENTO | AGUARDANDO_APROVACAO | REPROVADA | CONCLUIDA
  atrasada BOOLEAN DEFAULT FALSE,          -- flag derivada (overlay), não estado terminal
  prazo DATE NOT NULL,
  recorrencia VARCHAR DEFAULT 'UNICA',     -- UNICA | MENSAL | ANUAL
  observacoes TEXT,
  criado_em TIMESTAMP NOT NULL,
  atualizado_em TIMESTAMP NULL
)

tarefa_responsaveis (                      -- N:M tarefa↔membro (uma tarefa pode ter múltiplos responsáveis — RF-05)
  tarefa_id UUID FK tarefas,
  usuario_id UUID FK usuarios,
  PRIMARY KEY (tarefa_id, usuario_id)
)

historico_aprovacoes (
  id UUID PK,
  tarefa_id UUID FK tarefas NOT NULL,
  acao VARCHAR NOT NULL,                   -- ENVIADA_APROVACAO | APROVADA | REPROVADA
  ator_id UUID FK usuarios NOT NULL,
  comentario TEXT,                         -- obrigatório se acao = REPROVADA (RN-03.2)
  criado_em TIMESTAMP NOT NULL
)

notificacoes (
  id UUID PK,
  usuario_id UUID FK usuarios NOT NULL,
  tipo VARCHAR NOT NULL,                   -- NOVA_TAREFA | PRAZO_PROXIMO | ATRASADA | ENVIADA_APROVACAO | APROVADA | REPROVADA | NOVA_DEMANDA | RECORRENTE_GERADA
  tarefa_id UUID FK tarefas NULL,
  titulo VARCHAR NOT NULL,
  mensagem TEXT,
  lida BOOLEAN DEFAULT FALSE,
  enviada_email BOOLEAN DEFAULT FALSE,
  criado_em TIMESTAMP NOT NULL
)

preferencias_notificacao (
  usuario_id UUID PK FK usuarios,
  email_nova_tarefa BOOLEAN DEFAULT TRUE,
  email_prazo_proximo BOOLEAN DEFAULT TRUE,
  email_atrasada BOOLEAN DEFAULT TRUE,
  email_enviada_aprovacao BOOLEAN DEFAULT TRUE,
  email_aprovada BOOLEAN DEFAULT TRUE,
  email_reprovada BOOLEAN DEFAULT TRUE,
  email_nova_demanda BOOLEAN DEFAULT TRUE
  -- in-app sempre ligado (RN-06.4)
)

log_auditoria (
  id UUID PK,
  usuario_id UUID FK usuarios NULL,
  ip VARCHAR,
  acao VARCHAR NOT NULL,
  entidade VARCHAR,
  entidade_id UUID,
  detalhes JSONB,
  criado_em TIMESTAMP NOT NULL
)
```

### Notas do modelo

- **Membro em 1 equipe (decisão #4):** FK `usuarios.equipe_id` direto, sem tabela join. Trocar de equipe = update do FK.
- **Hierarquia de níveis cabe em `usuarios.nivel`** (não precisa tabela separada de perfis). Permissões enforced em código (Spring Security `@PreAuthorize`) e visibilidade enforced em queries no service layer.
- **Atrasada como flag derivada** (`tarefas.atrasada BOOLEAN`) — uma tarefa pode estar `EM_ANDAMENTO` E atrasada. Cron diário atualiza essa flag.
- **`historico_aprovacoes` separado de `tarefas`** preserva trilha completa (RN-03.5) — comentários de reprovação ficam imutáveis.
- **Constraint:** `usuarios.equipe_id` deve ser preenchido se `nivel='MEMBRO'`, senão NULL. Validar via service.

---

## 3. Multi-tenant + subdomínios

### Como funciona em runtime

1. **Request chega:** `https://acme.app.com/api/tarefas`
2. **`TenantInterceptor`** lê o header `Host` → extrai subdomínio `acme`
3. Lookup `public.organizacoes` por `slug='acme'` → pega `schema_name='tenant_acme'`
4. `TenantContext.set("tenant_acme")`
5. Hibernate `CurrentTenantIdentifierResolver` lê do `TenantContext`
6. `MultiTenantConnectionProvider` faz `SET search_path TO tenant_acme` antes de qualquer query
7. Após response, filtro chama `TenantContext.clear()` (evita vazamento entre threads)

### Login (rota pública)

`POST acme.app.com/api/auth/login` com `{email, senha}`:
1. Subdomínio resolve tenant `acme`
2. Lookup `public.usuario_diretorio` por email — verifica se aquele email pertence ao tenant `acme` (rejeita se for de outro tenant)
3. Switch para `tenant_acme`, busca `usuarios` por email, valida senha
4. Retorna JWT cookie HttpOnly com `{usuarioId, organizacaoId, slug, nivel}`

### Onboarding de novo cliente

Endpoint `POST /api/admin/organizacoes` (apenas SUPERADMIN cross-tenant — perfil global, fora dos níveis 4 da org):
1. Cria registro em `public.organizacoes` com `slug` validado (não pode ser palavra reservada: `api`, `www`, `admin`, `app`, `dashboard`)
2. `CREATE SCHEMA tenant_<slug>`
3. Roda Flyway programaticamente apontando `flyway.schemas=tenant_<slug>` com `db/migration/tenant/`
4. Cria primeiro Administrador no schema novo + entrada em `public.usuario_diretorio`
5. Envia email pro Administrador com link de set-up de senha

### Migrações novas (deploy de feature)

- Bootstrap roda Flyway no `master` (uma vez por deploy)
- Depois itera sobre `organizacoes ativas` e roda Flyway em cada schema

### DNS + TLS em produção

- DNS wildcard: `*.app.com → IP do servidor`
- TLS wildcard: Let's Encrypt suporta via DNS-01 challenge (Certbot + plugin do provedor de DNS)
- Nginx reverse proxy aceita qualquer subdomínio, encaminha pro backend Spring Boot

### DNS + TLS em dev local

- `*.localhost` resolve automaticamente em Chrome/Firefox/Edge sem editar `hosts`
- TLS local não é necessário em dev (cookies com `Secure=false` em dev)
- Acesso: `acme.localhost:5173` (frontend) → `acme.localhost:8080/api` (backend)

### Slugs reservados (não permitir como tenant)

`api`, `www`, `admin`, `app`, `dashboard`, `auth`, `static`, `assets`, `cdn`, `public`, `private`, `system`, `root`, `sistema`.

---

## 4. Auth + RBAC hierárquico

### JWT cookie HttpOnly (mesmo padrão HiveStock)

- `SameSite=Lax` + `Secure` condicional (`true` em produção)
- Sessão expira em 8h (RF-01)
- Refresh: usuário relogga (sem refresh token no MVP)

### Spring Security — perfis e permissões

| Nível | Pode |
|-------|------|
| ADMINISTRADOR | Tudo dentro da organização (cria gerentes, departamentos, segmentos, tarefas padrão) |
| GERENTE | Cria líderes; cria equipes (define líder + departamento); atribui demanda macro a equipes; vê dashboard agregado por equipe (sem ver membro individual — RN-01.3) |
| LIDER | Cria membros da própria equipe; cria/atribui tarefas a membros da sua equipe; aprova/reprova; vê só sua equipe (RN-01.2) |
| MEMBRO | Vê só suas próprias tarefas (RN-01.1); muda status `PENDENTE → EM_ANDAMENTO → AGUARDANDO_APROVACAO`; nunca marca como CONCLUIDA (RN-03.4) |

Nível `SUPERADMIN_GLOBAL` (separado, fora da hierarquia da org) gerencia organizações no painel master. Não tem `organizacao_id` nem mora em schema de tenant.

### Visibilidade enforced em 2 camadas (defense-in-depth)

1. **Controller:** `@PreAuthorize("hasAuthority('LIDER') or hasAuthority('ADMINISTRADOR')")`
2. **Service:** filtro de query (líder filtra `tarefas WHERE equipe.lider_id = currentUser.id`)

Bug em uma camada não vaza dados — a outra ainda barra.

### Anti-bruteforce (RNF-02)

Bloqueio após 5 tentativas falhas de login no mesmo email/IP. Reuso do `RateLimitingFilter` (Bucket4j) do HiveStock.

---

## 5. Estado-máquina da tarefa

```
            ┌──────────┐
            │ PENDENTE │  ← criada pelo líder/gerente
            └────┬─────┘
                 │ (membro inicia)
                 ▼
       ┌─────────────────┐
       │  EM_ANDAMENTO   │ ◀──────────────┐
       └────────┬────────┘                │
                │ (membro envia)          │ (líder reprova + comentário obrigatório)
                ▼                         │
   ┌──────────────────────────┐           │
   │  AGUARDANDO_APROVACAO    │───────────┘
   └────────┬─────────────────┘
            │ (líder aprova)
            ▼
       ┌──────────┐
       │ CONCLUIDA│
       └──────────┘

Flag derivada (overlay):
  atrasada = TRUE  se prazo < HOJE e status ≠ CONCLUIDA
  Cron diário atualiza essa flag.
```

### Regras críticas

- RN-03.1: só líder da equipe pode aprovar/reprovar
- RN-03.2: reprovação obrigatoriamente acompanhada de comentário
- RN-03.4: nunca o membro marca como CONCLUIDA
- RN-03.5: histórico de aprovações/reprovações preservado (`historico_aprovacoes`)
- RN-02.5: prazo na criação ≥ data atual (validação no DTO)

---

## 6. Recorrência (Spring `@Scheduled`)

```java
@Scheduled(cron = "0 0 2 1 * ?")           // 02:00 do 1º dia de cada mês
public void gerarTarefasMensais() {
    paraCadaTenantAtivo(slug -> {
        TenantContext.set(slug);
        gerador.gerarMensaisProximas();    // ajusta pro próximo dia útil
        TenantContext.clear();
    });
}

@Scheduled(cron = "0 0 3 * * ?")           // 03:00 todo dia
public void diariamente() {
    paraCadaTenantAtivo(slug -> {
        gerador.gerarAnuaisProximas30Dias();   // RF-07
        monitor.verificarPrazoProximo();       // 2 dias antes (RN-06.1)
        monitor.flagAtrasadas();               // marca atrasada e notifica diariamente (RN-06.2)
    });
}
```

### Detalhes

- Tarefa recorrente gerada referencia `tarefas_padrao.id` via `tarefa_padrao_id`
- Líder desativa geração automática marcando `tarefas_padrao.ativo = false` (RN-05.3)
- Scheduler roda fora de request → seta `TenantContext` manualmente, itera sobre `public.organizacoes WHERE ativo = TRUE`
- Idempotência: antes de gerar, checar se já existe tarefa daquele template no período (evita duplicação se cron rodar 2×)

---

## 7. Notificações

### Arquitetura

- `NotificacaoService.criar(usuario, tipo, tarefa, titulo, mensagem)`:
  1. Insere em `notificacoes` (in-app sempre — RN-06.4)
  2. Verifica `preferencias_notificacao.email_<tipo>` do usuário
  3. Se ligado, enfileira email via `@Async` + Brevo SMTP
  4. Marca `enviada_email = true` após sucesso
- Frontend Layout: query `/notificacoes/nao-lidas?count=true` com `refetchInterval: 30s` → badge no sino
- Página `/notificacoes`: histórico paginado (Top-N 100), marcar como lida individual ou bulk
- Página de perfil: toggles de preferência por tipo

### 7 eventos (RF-09)

| Evento | Notifica | Quando |
|--------|----------|--------|
| Nova tarefa atribuída | Membro responsável | Ao criar/atribuir |
| Prazo vencendo em 2 dias | Membro + Líder | Cron diário 03:00 |
| Tarefa atrasada | Membro + Líder | Cron diário (repete até concluir — RN-06.2) |
| Enviada para aprovação | Líder | Membro muda status |
| Aprovada | Membro | Líder aprova |
| Reprovada (com motivo) | Membro | Líder reprova |
| Nova demanda da gerência para equipe | Líder | Gerente cria demanda macro |
| Tarefa recorrente gerada | Líder | Cron de geração |

### Anti-spam

- Notificação "atrasada" enviada **uma vez por dia** por tarefa (não a cada cron tick).
- Email assíncrono com retry (3 tentativas, backoff exponencial).

---

## 8. Fases de implementação

### Fase 0 — Bootstrap (1–2 dias)
- `pom.xml` (Spring Boot 3.4, Java 17, Lombok, Hibernate, Flyway, JJWT, Bucket4j, Springdoc, Spring-dotenv)
- `application.yml` com `hibernate.multiTenancy=SCHEMA`
- Postgres local + DB `gestao_equipe` criado
- Flyway dual: 2 sets de migrações (`master/` e `tenant/`)
- Vite + React + TypeScript scaffold com TanStack Query, axios, React Router
- `iniciar-backend.ps1`, `iniciar-sistema.ps1` (auto-discovery JDK 17+)
- `git init` + commit inicial
- README com como rodar localmente

### Fase 1 — Multi-tenant infra + onboarding (2–3 dias)
- Migrações master: `organizacoes`, `usuario_diretorio`, `log_auditoria_global`
- `TenantContext` (ThreadLocal), `TenantInterceptor` (extrai subdomínio do `Host`), `MultiTenantConnectionProviderImpl`, `CurrentTenantIdentifierResolverImpl`
- `OrganizacaoService.criar()`: insere em master + `CREATE SCHEMA` + Flyway tenant + cria Administrador inicial + entrada em diretório + email de bem-vindo
- Endpoint `POST /api/admin/organizacoes` (SUPERADMIN_GLOBAL)
- Validação de slug reservado
- Migração tenant inicial (`V1__schema_inicial.sql`) com todas as tabelas do tenant
- DNS local: testar `acme.localhost:8080` chega na request com tenant resolvido

### Fase 2 — Auth + usuários (3 dias)
- `UsuarioService.login(email, senha, slugDoSubdomínio)` com lookup duplo (master + tenant)
- JWT cookie HttpOnly + `JwtFilter`
- `@PreAuthorize` configurado nos perfis: ADMINISTRADOR/GERENTE/LIDER/MEMBRO
- Esqueci senha + email reset (Brevo)
- CRUD `/usuarios` com escopo hierárquico (líder só cria membros da sua equipe; gerente cria líderes; admin cria gerentes)
- Anti-bruteforce (5 tentativas, Bucket4j)
- Frontend: tela de login, página de usuários, hook `usePermissao`

### Fase 3 — Estrutura organizacional (3–4 dias)
- CRUD: `/departamentos`, `/equipes`, `/segmentos-servico`, `/tarefas-padrao`
- Equipe vincula líder + gerente + departamento; dropdown de líderes ativos da organização
- Membro alocado/transferido entre equipes (admin/líder/gerente conforme escopo)
- Validação: cada equipe tem exatamente 1 líder; gerente é obrigatório
- Telas frontend: gestão de equipes, segmentos, tarefas padrão (admin/gerente)

### Fase 4 — Tarefas core (4–5 dias)
- CRUD `/tarefas` com estado-máquina enforced no service
- `tarefa_responsaveis` (N:M tarefa→membros)
- Aprovação/reprovação via `/tarefas/{id}/aprovar` e `/tarefas/{id}/reprovar` (comentário obrigatório)
- `historico_aprovacoes` registrando cada transição
- Visibilidade RBAC enforced em queries (membro só vê suas; líder só vê da sua equipe; gerente vê agregado das suas equipes)
- Validação de prazo não retroativo (RN-02.5)
- Telas frontend: criar/editar tarefa, lista "Minhas Tarefas" (membro), fila de aprovação (líder), demanda macro (gerente)

### Fase 5 — Scheduler + recorrência (2–3 dias)
- `@Scheduled` cron mensal/anual
- `MonitorAtraso` flagga `atrasada=true` diariamente e dispara notificação
- `MonitorPrazoProximo` notifica 2 dias antes
- `GeradorTarefasRecorrentes` com idempotência (não duplica)
- `@EnableAsync` e iteração tenant-by-tenant
- Líder pode toggle desativar recorrência específica

### Fase 6 — Dashboards (3–4 dias)
- Endpoints `/dashboard/admin`, `/dashboard/gerente`, `/dashboard/lider`, `/dashboard/membro`
- Indicadores de sobrecarga (RN-04): ALERTA com 5+ ativas; SOBRECARREGADO com 3+ prazo ≤ 2 dias
- Comparativo entre equipes (gerente)
- Frontend: 4 variantes de tela com gráficos (Recharts ou similar)

### Fase 7 — Notificações (3–4 dias)
- `NotificacaoService` central
- 7 tipos de evento ligados nos pontos certos do código
- Endpoints `/notificacoes`, `/notificacoes/nao-lidas`, `/notificacoes/{id}/marcar-lida`
- Email assíncrono Brevo com retry
- `preferencias_notificacao` CRUD na página de perfil
- Sino com badge no Layout (refetch 30s)

### Fase 8 — Polimento + produção (~1 semana)
- Responsividade mobile
- Testes unitários (alvo 70% — RNF-06)
- Headers de segurança HTTP (HSTS, CSP, X-Frame-Options, Referrer-Policy, Permissions-Policy)
- LGPD: criptografia em repouso de dados sensíveis (se houver), consentimento, política de privacidade, ROPA
- Política de senha forte (mínimo 10, complexidade, blocklist)
- Swagger off em produção (`SWAGGER_ENABLED=false`)
- Deploy VPS: Nginx wildcard subdomain, Let's Encrypt wildcard cert via DNS-01, systemd, backup cifrado diário
- DPO + termos + política (governança com cliente final, se white-label, ou com você se SaaS próprio)

**Total full: ~5–6 semanas.**

---

## 9. Pendências / decisões abertas

| # | Item | Quando decidir |
|---|------|----------------|
| 1 | Nome final do produto (brand) | Antes da Fase 8 (telas finais, emails, domínio) |
| 2 | Domínio em produção | Antes da Fase 8 |
| 3 | Hospedagem (Hostinger KVM × Oracle Free × outro) | Antes da Fase 8 |
| 4 | Provedor de email (Brevo continuar × Amazon SES BR × Mailgun BR) | Antes da Fase 8 (afeta DPA LGPD) |
| 5 | Política de retenção de tarefas concluídas (apagar após N anos? arquivar?) | Antes da Fase 8 |
| 6 | Plano comercial (BASICO/PRO/ENTERPRISE) — afeta limites por tenant | Antes do primeiro cliente |
| 7 | Indicação de DPO (responsável LGPD) | Antes da Fase 8 |
| 8 | Logo + paleta de cores | Antes da Fase 8 (visual final) |

---

## 10. Referências

- `../requisitos_sistema_gestao.docx` — documento de requisitos v1.0 (abril/2026)
- HiveStock SaaS (`C:\Users\Usuario\Desktop\CodingWork\sistema-estoque-hivestock\`) — referência de estrutura Spring Boot + React, multi-tenant single-DB com `tenant_id`, JWT cookie HttpOnly, Brevo email, Bucket4j rate limiting
- Hibernate `MultiTenancyStrategy.SCHEMA` — https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html#multitenacy
