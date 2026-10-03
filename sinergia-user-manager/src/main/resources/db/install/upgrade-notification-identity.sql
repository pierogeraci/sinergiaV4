-- Explicit upgrade for the NEW installation only; never infer tenant/profile mappings.
BEGIN;
ALTER TABLE sinergia_user_manager.ana_ntf_tab ADD COLUMN IF NOT EXISTS tenant_id varchar(100);
ALTER TABLE sinergia_user_manager.ana_ntf_tab ADD COLUMN IF NOT EXISTS recipient_profile_id varchar(24);
ALTER TABLE sinergia_user_manager.ana_ntf_tab ADD COLUMN IF NOT EXISTS sender_engine_user_id varchar(100);
DO $$
DECLARE fk record;
BEGIN
 IF EXISTS (SELECT 1 FROM sinergia_user_manager.ana_ntf_tab
            WHERE tenant_id IS NULL OR recipient_profile_id IS NULL OR sender_engine_user_id IS NULL) THEN
   RAISE EXCEPTION 'Existing notifications require an explicit verified identity mapping before upgrade';
 END IF;
 IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='sinergia_user_manager'
            AND table_name='ana_ntf_tab' AND column_name='ide_pfl_utn') THEN
   ALTER TABLE sinergia_user_manager.ana_ntf_tab ALTER COLUMN ide_pfl_utn DROP NOT NULL;
 END IF;
 FOR fk IN SELECT conname FROM pg_constraint
           WHERE conrelid='sinergia_user_manager.ana_ntf_tab'::regclass AND contype='f'
           AND confrelid='sinergia_user_manager.ana_utn_tab'::regclass LOOP
   EXECUTE format('ALTER TABLE sinergia_user_manager.ana_ntf_tab DROP CONSTRAINT %I', fk.conname);
 END LOOP;
 ALTER TABLE sinergia_user_manager.ana_ntf_tab
 ADD CONSTRAINT ana_ntf_sender_fk FOREIGN KEY (ide_utn_cre_ntf)
 REFERENCES sinergia_user_manager.ana_utn_tab(ide_utn) ON DELETE SET NULL;
END $$;
ALTER TABLE sinergia_user_manager.ana_ntf_tab ALTER COLUMN ide_utn_cre_ntf DROP NOT NULL;
ALTER TABLE sinergia_user_manager.ana_ntf_tab ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE sinergia_user_manager.ana_ntf_tab ALTER COLUMN recipient_profile_id SET NOT NULL;
ALTER TABLE sinergia_user_manager.ana_ntf_tab ALTER COLUMN sender_engine_user_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS ana_ntf_recipient_idx ON sinergia_user_manager.ana_ntf_tab
 (tenant_id, recipient_profile_id, flg_ltt, tms_cre);
COMMIT;