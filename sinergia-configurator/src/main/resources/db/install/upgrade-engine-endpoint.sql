-- Execute explicitly on the NEW installation only. No startup migration.
BEGIN;
UPDATE sinergia_configurator.cfz_sis_fwk_tab
SET prt_srv='8085', url_web='/ws-impl'
WHERE idz_nom_srv IN ('localhost', 'http://localhost')
  AND prt_srv='8081' AND url_web='/ZoonServices/services/rest';
COMMIT;