-- V2: aggiunta campo pwd_hash per autenticazione locale (auth.mode=local)
-- Il campo contiene l'hash BCrypt della password utente.
-- NULL per utenti creati prima dell'abilitazione del local auth o utenti solo-Keycloak.

ALTER TABLE zoon_user_manager.ana_utn_tab
    ADD COLUMN IF NOT EXISTS pwd_hash varchar(72) NULL;

COMMENT ON COLUMN zoon_user_manager.ana_utn_tab.pwd_hash
    IS 'BCrypt hash della password utente (usato solo in auth.mode=local)';
