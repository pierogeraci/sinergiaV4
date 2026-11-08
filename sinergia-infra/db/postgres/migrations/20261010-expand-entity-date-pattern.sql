-- Existing installations: allow complete date/time format patterns.
-- Safe to run on fresh databases too; widening VARCHAR does not change stored values.
ALTER TABLE sinergia_entity.wid_cpt_ent_tab
    ALTER COLUMN dat_ptn TYPE varchar(50);
