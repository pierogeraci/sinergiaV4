-- Run explicitly after backing up and reconciling any existing duplicates.
-- This deliberately fails, without deleting data, if duplicates remain.
CREATE UNIQUE INDEX IF NOT EXISTS ana_ent_owner_name_unique
ON sinergia_entity.ana_ent_tab(ide_ppo, jcr_nom_ent);