-- =============================================================================
-- 00_create_db_user.sql — Crea utente zoon e database heliumdb
-- Eseguire come superuser PostgreSQL (es. postgres)
-- Uso: psql -h helium -U postgres -f 00_create_db_user.sql
-- =============================================================================

-- Crea utente se non esiste
DO $$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'zoon') THEN
    CREATE ROLE zoon WITH LOGIN PASSWORD 'zoon' NOSUPERUSER NOCREATEDB NOCREATEROLE;
    RAISE NOTICE 'Utente zoon creato';
  ELSE
    RAISE NOTICE 'Utente zoon già esistente';
  END IF;
END
$$;

-- Crea database se non esiste
SELECT 'CREATE DATABASE heliumdb OWNER zoon ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'heliumdb')\gexec

-- Assegna privilegi
GRANT ALL PRIVILEGES ON DATABASE heliumdb TO zoon;
