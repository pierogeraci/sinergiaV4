CREATE TABLE IF NOT EXISTS sinergia_user_manager.client_app_preference (
 tenant_id varchar(100) NOT NULL,
 profile_id varchar(24) NOT NULL,
 app_id integer NOT NULL REFERENCES sinergia_user_manager.app_tab(ide_app) ON DELETE CASCADE,
 custom_entities text,
 default_app boolean NOT NULL DEFAULT false,
 last_opened timestamp,
 PRIMARY KEY (tenant_id, profile_id, app_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS client_app_one_default
 ON sinergia_user_manager.client_app_preference(tenant_id,profile_id) WHERE default_app;