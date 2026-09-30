-- Stessa collocazione del mapping JPA e del changelog Liquibase del client.
CREATE SCHEMA IF NOT EXISTS zoon_user_manager;

CREATE TABLE IF NOT EXISTS zoon_user_manager.user_login (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    username VARCHAR(255) NOT NULL,
    login_at TIMESTAMPTZ NOT NULL
);
