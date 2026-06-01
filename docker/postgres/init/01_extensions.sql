-- Roda apenas na primeira inicializacao do container (DB vazio).
-- Habilita extensoes necessarias no schema public do banco gestao_equipe.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";  -- gen_random_uuid()
