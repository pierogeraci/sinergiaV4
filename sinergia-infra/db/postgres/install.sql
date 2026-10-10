-- Authoritative first-install entrypoint. psql only, on a NEW EMPTY database.
-- Required: -v CONFIRM_NEW_DATABASE=<exact database name>
\set ON_ERROR_STOP on
\if :{?CONFIRM_NEW_DATABASE}
\else
  \echo 'Pass -v CONFIRM_NEW_DATABASE=<exact database name>; existing databases are forbidden.'
  \quit 3
\endif
\if :{?WITH_LOCAL_ADMIN}
\else
  \set WITH_LOCAL_ADMIN false
\endif
BEGIN;
SELECT set_config('sinergia.confirm_new_database', :'CONFIRM_NEW_DATABASE', true);
DO $$
BEGIN
  IF current_database() <> current_setting('sinergia.confirm_new_database')
     OR current_database() IN ('postgres', 'template0', 'template1', 'heliumdb') THEN
    RAISE EXCEPTION 'Database not explicitly approved for a new installation';
  END IF;
  IF EXISTS (SELECT FROM pg_namespace
             WHERE nspname NOT IN ('public', 'information_schema')
               AND nspname NOT LIKE 'pg_%')
     OR EXISTS (SELECT FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                WHERE n.nspname='public' AND c.relkind IN ('r','p','v','m','S','f'))
     OR EXISTS (SELECT FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace
                WHERE n.nspname='public') THEN
    RAISE EXCEPTION 'First installation requires an empty database; no cleanup or migration is performed';
  END IF;
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='sinergia') THEN
    -- Password is provisioned separately; never hard-code credentials here.
    CREATE ROLE sinergia LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
  ELSIF EXISTS (SELECT FROM pg_roles WHERE rolname='sinergia'
               AND (rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication OR rolbypassrls)) THEN
    RAISE EXCEPTION 'sinergia must be an unprivileged role';
  END IF;
END $$;
REVOKE ALL ON DATABASE :"DBNAME" FROM PUBLIC;
GRANT CONNECT, TEMPORARY, CREATE ON DATABASE :"DBNAME" TO sinergia;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
SET LOCAL ROLE sinergia;
\ir ../../../log-manager/src/main/resources/db/install/schema.sql
\ir ../../../communicator/src/main/resources/db/install/schema.sql
\ir ../../../sinergia-user-manager/src/main/resources/db/install/schema.sql
\ir ../../../sinergia-configurator/src/main/resources/db/install/schema.sql
\ir ../../../sinergia-entity/src/main/resources/db/install/schema.sql
\ir migrations/20261010-expand-entity-date-pattern.sql

-- Owners retain all table/sequence rights. No access is granted to PUBLIC.
REVOKE ALL ON SCHEMA log_manager, communicator, sinergia_user_manager,
  sinergia_configurator, sinergia_entity FROM PUBLIC;
ALTER DEFAULT PRIVILEGES IN SCHEMA log_manager, communicator, sinergia_user_manager,
  sinergia_configurator, sinergia_entity REVOKE ALL ON TABLES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES IN SCHEMA log_manager, communicator, sinergia_user_manager,
  sinergia_configurator, sinergia_entity REVOKE ALL ON SEQUENCES FROM PUBLIC;

\if :WITH_LOCAL_ADMIN
  -- Development-only, opt-in seed with documented test credentials.
  \ir ../../local/seed-admin-user.sql
\endif
RESET ROLE;
REVOKE CREATE ON DATABASE :"DBNAME" FROM sinergia;
COMMIT;