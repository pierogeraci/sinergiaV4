-- V3: aggiunta campi first_name / last_name per visualizzare nome e cognome reali
-- nella tab Storia al posto dell'username di sistema.
-- Entrambi i campi sono opzionali: se assenti si usa l'username come fallback.

ALTER TABLE zoon_user_manager.ana_utn_tab
    ADD COLUMN IF NOT EXISTS first_name varchar(250) NULL,
    ADD COLUMN IF NOT EXISTS last_name  varchar(250) NULL;

COMMENT ON COLUMN zoon_user_manager.ana_utn_tab.first_name
    IS 'Nome dell''utente (usato come display name nella tab Storia)';
COMMENT ON COLUMN zoon_user_manager.ana_utn_tab.last_name
    IS 'Cognome dell''utente (usato come display name nella tab Storia)';
