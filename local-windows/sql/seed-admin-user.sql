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
--   Python3: python3 -c "import bcrypt; print(bcrypt.hashpw(b'TuaPassword', bcrypt.gensalt()).decode())"
--   Java:    org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
--
-- IMPORTANTE: cambia la password al primo accesso in produzione.
-- =============================================================================

DO $$
DECLARE
  v_ppo_id integer;
BEGIN

  -- 1. Profilo/Organizzazione placeholder (richiesto da FK su ana_utn_tab)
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

  -- 2. Utente admin (jcr_uuid usato come keycloakId in AUTH_MODE=local)
  INSERT INTO zoon_user_manager.ana_utn_tab
    (jcr_uuid, jcr_login, jcr_nom, jcr_cog, idz_eml, flg_ena,
     pwd_hash, ide_ppo, jcr_flg_ena)
  SELECT
    'local-admin-uuid-001',
    'admin',
    'Admin',
    'Locale',
    'admin@localhost',
    '1',
    -- BCrypt hash di "Test1234!" (cost 10)
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    v_ppo_id,
    '1'
  WHERE NOT EXISTS (
    SELECT 1 FROM zoon_user_manager.ana_utn_tab WHERE jcr_login = 'admin'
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
SELECT jcr_uuid, jcr_login, jcr_nom || ' ' || jcr_cog AS nominativo,
       idz_eml, jcr_flg_ena AS attivo
FROM   zoon_user_manager.ana_utn_tab
WHERE  jcr_login = 'admin';
