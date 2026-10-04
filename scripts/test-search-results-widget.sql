\set ON_ERROR_STOP on
-- Read-only checks after applying seed-workplace-widgets.sql.
BEGIN READ ONLY;
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM sinergia_user_manager.ana_ppo_tab) THEN
        RAISE EXCEPTION 'No organizations: widget seed cannot be verified';
    END IF;
    IF EXISTS (
        SELECT o.ide_ppo
          FROM sinergia_user_manager.ana_ppo_tab o
          LEFT JOIN sinergia_entity.ana_ent_tab a
            ON a.ide_ppo = o.ide_ppo AND a.jcr_nom_ent = 'searchResults'
         GROUP BY o.ide_ppo
        HAVING count(a.ide_ent) <> 1
    ) THEN
        RAISE EXCEPTION 'Each organization must have exactly one searchResults widget';
    END IF;
    IF EXISTS (
        SELECT FROM sinergia_entity.ana_ent_tab
         WHERE jcr_nom_ent = 'searchResults'
           AND (pth_ent IS DISTINCT FROM 'search-results'
                OR tpl_ent IS DISTINCT FROM '1')
    ) THEN
        RAISE EXCEPTION 'Search results must use the registered route and widget type';
    END IF;
    IF EXISTS (
        SELECT a.ide_ent
          FROM sinergia_entity.ana_ent_tab a
          LEFT JOIN sinergia_entity.cpt_ent_tab c
            ON c.ide_ent = a.ide_ent
           AND c.jcr_nom_cpt_ent IN ('title', 'modificationDate')
         WHERE a.jcr_nom_ent = 'searchResults'
         GROUP BY a.ide_ent
        HAVING count(c.ide_cpt_ent) <> 2
            OR count(DISTINCT c.jcr_nom_cpt_ent) <> 2
    ) THEN
        RAISE EXCEPTION 'Search result title/date columns missing or duplicated';
    END IF;
END $$;
ROLLBACK;