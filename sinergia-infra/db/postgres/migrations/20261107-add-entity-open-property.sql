-- Existing installations: name of the field used by the Client "Apri" link (one per entity).
-- NULL = no field chosen. Safe to run more than once.
ALTER TABLE sinergia_entity.ana_ent_tab
    ADD COLUMN IF NOT EXISTS nom_cpt_ape varchar(100) NULL;
