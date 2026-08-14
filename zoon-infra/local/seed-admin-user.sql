-- ---------------------------------------------------------------------------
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
-- ---------------------------------------------------------------------------

-- Colonna pwd_hash (normalmente aggiunta dalla migrazione V2 dello user-manager;
-- idempotente, serve quando il seed gira prima del primo avvio del servizio)
ALTER TABLE zoon_user_manager.ana_utn_tab
    ADD COLUMN IF NOT EXISTS pwd_hash varchar(72) NULL;

DO $$
DECLARE
  v_ppo_id integer;
  v_utn_id integer;
BEGIN

  -- 1. Organizzazione: riusa la prima esistente (lo schema di default ne crea
  --    già una), altrimenti ne crea una placeholder.
  SELECT ide_ppo INTO v_ppo_id
  FROM zoon_user_manager.ana_ppo_tab
  ORDER BY ide_ppo
  LIMIT 1;

  IF v_ppo_id IS NULL THEN
    INSERT INTO zoon_user_manager.ana_ppo_tab
      (nom_ppo, idz_eml, ref_nom, ref_nom_int, flg_att)
    VALUES ('Organizzazione Default', 'admin@localhost', 'Admin', 'Admin Interno', '1')
    RETURNING ide_ppo INTO v_ppo_id;
  END IF;

  -- 2. Utente admin (jcr_uuid usato come keycloakId in AUTH_MODE=local,
  --    usd_utn è lo username usato dal login locale)
  SELECT ide_utn INTO v_utn_id
  FROM zoon_user_manager.ana_utn_tab
  WHERE usd_utn = 'admin'
  LIMIT 1;

  IF v_utn_id IS NULL THEN
    INSERT INTO zoon_user_manager.ana_utn_tab
      (ide_ppo, jcr_uuid, usd_utn, idz_eml, pwd_hash)
    VALUES
      (v_ppo_id,
       'local-admin-uuid-001',
       'admin',
       'admin@localhost',
       -- BCrypt hash di "Test1234!" (cost 10)
       '$2b$10$N8Ik43.KrZA..3Z4MdYmpOy0.QOjZIx6aNMgd/5fw/Yau/BLh5APa');
    RAISE NOTICE 'Utente "admin" creato (password: Test1234!)';
  ELSE
    -- Idempotente: se l'utente esiste ma non ha password locale, la imposta.
    UPDATE zoon_user_manager.ana_utn_tab
    SET pwd_hash = '$2b$10$N8Ik43.KrZA..3Z4MdYmpOy0.QOjZIx6aNMgd/5fw/Yau/BLh5APa'
    WHERE ide_utn = v_utn_id AND (pwd_hash IS NULL OR pwd_hash = '');
    IF FOUND THEN
      RAISE NOTICE 'Utente "admin" già presente — impostata password di default';
    ELSE
      RAISE NOTICE 'Utente "admin" già presente — nessuna modifica';
    END IF;
  END IF;

END $$;

-- ---------------------------------------------------------------------------
-- Verifica
-- ---------------------------------------------------------------------------
SELECT jcr_uuid, usd_utn AS username, idz_eml,
       (pwd_hash IS NOT NULL) AS pwd_impostata
FROM   zoon_user_manager.ana_utn_tab
WHERE  usd_utn = 'admin';
