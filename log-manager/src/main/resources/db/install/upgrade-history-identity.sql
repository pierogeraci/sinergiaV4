-- Explicit additive upgrade on the NEW installation only. No legacy reassignment.
ALTER TABLE log_manager.ana_log_utn_tab ADD COLUMN IF NOT EXISTS tenant_id varchar(100);
ALTER TABLE log_manager.ana_log_utn_tab ADD COLUMN IF NOT EXISTS engine_profile_id varchar(24);
ALTER TABLE log_manager.stc_log_utn_tab ADD COLUMN IF NOT EXISTS tenant_id varchar(100);
ALTER TABLE log_manager.stc_log_utn_tab ADD COLUMN IF NOT EXISTS engine_profile_id varchar(24);
CREATE INDEX IF NOT EXISTS profile_history_idx
 ON log_manager.ana_log_utn_tab(tenant_id, engine_profile_id, flg_eli, tms_cre DESC);