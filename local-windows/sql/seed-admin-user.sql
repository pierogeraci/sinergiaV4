-- =============================================================================
-- seed-admin-user.sql — Utente amministratore di default per AUTH_MODE=local
--
-- Crea l'utente "admin" nel database Postgres dello user-manager.
-- Questo utente è necessario per il primo accesso all'Admin UI.
--
-- Credenziali di default:  admin / Test1234!
--
-- Il campo pwd_hash contiene l'hash BCrypt di "Test1234!" (cost 10).
-- Per generare un hash diverso:
--   Node:    node -e "console.log(require('bcryptjs').hashSync('TuaPassword',10))"
--   Python3: python3 -c "import bcrypt; print(bcrypt.hashpw(b'TuaPassword', bcrypt.gensalt()).decode())"
--
-- IMPORTANTE: cambia la password al primo accesso in produzione.
-- =============================================================================

-- Colonna pwd_hash (normalmente aggiunta dalla migrazione V2 dello user-manager;
-- idempotente, serve quando il seed gira prima del primo avvio del servizio)
ALTER TABLE zoon_user_manager.ana_utn_tab
    ADD COLUMN IF NOT EXISTS pwd_hash varchar(72) NULL;

DO $$
DECLARE
  v_ppo_id integer;
BEGIN

  -- 1. Organizzazione di default (richiesta dalla FK ide_ppo su ana_utn_tab)
  INSERT INTO zoon_user_manager.ana_ppo_tab
    (nom_ppo, idz_eml, ref_nom, ref_nom_int, flg_att)
  SELECT 'Organizzazione Default', 'admin@localhost', 'Admin', 'Admin Interno', '1'
  WHERE NOT EXISTS (
    SELECT 1 FROM zoon_user_manager.ana_ppo_tab WHERE nom_ppo = 'Organizzazione Default'
  );

  SELECT ide_ppo INTO v_ppo_id
  FROM zoon_user_manager.ana_ppo_tab
  WHERE nom_ppo = 'Organizzazione Default'
  LIMIT 1;

  -- 2. Utente admin (jcr_uuid usato come identificativo utente in AUTH_MODE=local)
  INSERT INTO zoon_user_manager.ana_utn_tab
    (ide_ppo, jcr_uuid, usd_utn, idz_eml, pwd_hash)
  SELECT
    v_ppo_id,
    'local-admin-uuid-001',
    'admin',
    'admin@localhost',
    -- BCrypt hash di "Test1234!" (cost 10)
    '$2b$10$XlZpOI1W5SXKaq2/uVwTxehPTArbMwLY5CoX2gg0jHImg8M1qXMD.'
  WHERE NOT EXISTS (
    SELECT 1 FROM zoon_user_manager.ana_utn_tab WHERE usd_utn = 'admin'
  );

  IF FOUND THEN
    RAISE NOTICE 'Utente "admin" creato (password: Test1234!)';
  ELSE
    RAISE NOTICE 'Utente "admin" già presente — nessuna modifica';
  END IF;

END $$;

-- =============================================================================
-- Verifica
-- =============================================================================
SELECT jcr_uuid, usd_utn AS username, idz_eml,
       (pwd_hash IS NOT NULL) AS pwd_impostata
FROM   zoon_user_manager.ana_utn_tab
WHERE  usd_utn = 'admin';
