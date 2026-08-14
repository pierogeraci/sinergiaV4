-- crea lo schema se manca
CREATE SCHEMA IF NOT EXISTS zoon_user_manager;

-- opzionale, imposta il search_path così non devi prefissare le tabelle
SET
search_path TO zoon_user_manager;

-- tabella
CREATE TABLE IF NOT EXISTS user_login
(
    id
    UUID
    PRIMARY
    KEY,
    user_id
    VARCHAR
(
    255
) NOT NULL,
    username VARCHAR
(
    255
) NOT NULL,
    login_at TIMESTAMPTZ NOT NULL
    );
