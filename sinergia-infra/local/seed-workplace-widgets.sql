-- ---------------------------------------------------------------------------
-- Seed delle entità "widget" della workplace (sinergia_entity.ana_ent_tab, tpl_ent='1')
--
-- Perché serve:
--   In produzione queste righe vengono create da sinergia-entity tramite
--   SyncServiceImpl.syncWidgets(), invocato da PUT /sync/entities/config/.
--   Quella rotta apre però prima una sessione sul Documentale (JCR/WildFly),
--   che nell'ambiente locale Replit non è installato: la sync fallisce e la
--   workplace resta senza configurazione, quindi i box dinamici (myItems,
--   myFavoritesItems, ecc.) non hanno titolo, icona né sottotitolo e il
--   pannello resta vuoto.
--
--   Questo seed replica esattamente i valori prodotti da
--   SyncServiceImpl.initializeEntityWidget() + saveWidget*() così che la
--   workplace sia utilizzabile in locale senza il Documentale.
--
-- Idempotente: le righe già presenti (match su ide_ppo + jcr_nom_ent) vengono
-- aggiornate, non duplicate.
-- ---------------------------------------------------------------------------

\set ON_ERROR_STOP on
BEGIN;



CREATE TEMP TABLE tmp_widget_seed (
    jcr_nom_ent     varchar(100),
    pth_ent         varchar(100),
    ent_ico         varchar(50),
    lbl_ent_mul_lng text,
    tit_ent_mul_lng text,
    sti_ent_mul_lng text,
    flg_flt_utz     char(1),
    flg_flt_nst     char(1),
    flg_flt_ape     char(1),
    flg_fav         char(1),
    flg_ent         char(1),
    flg_azn         char(1),
    flg_rcc         char(1)
) ON COMMIT DROP;

-- I valori seguono uno-a-uno i saveWidget*() di SyncServiceImpl.
INSERT INTO tmp_widget_seed VALUES
  ('myProfile', '-my-profile', 'person_outline',
   '{"it":"Mio Profilo","en":"My Profile view"}',
   '{"it":"Mio Profilo","en":"My Profile view"}',
   '{"it":"Miei dati","en":"Information data"}',
   '0', '0', '0', '0', '0', '0', '0'),

  ('myToDoList', '-my-to-do-list', 'rule',
   '{"it":"Le Mie Attività","en":"My To-Do List"}',
   '{"it":"Le Mie Attività","en":"My To-Do List"}',
   '{"it":"Qui sono presenti tutti gli Items a mio carico","en":"Here are summarized all your required action"}',
   '0', '0', '0', '0', '0', '0', '0'),

  ('otherActivities', '-other-activities', 'group',
   '{"it":"Attività Altri Colleghi","en":"Others People Activities"}',
   '{"it":"Attività Altri Colleghi","en":"Others People Activities"}',
   '{"it":"Items che altri hanno in carico","en":"What people have in charge"}',
   '0', '0', '0', '0', '0', '0', '0'),

  ('info', '-info', 'info',
   '{"it":"Info","en":"Info"}',
   '{"it":"Info","en":"Info"}',
   '{"it":"Info","en":"Info"}',
   '0', '0', '0', '0', '0', '0', '0'),

  ('userHistory', '-user-history', 'restore',
   '{"it":"Storia","en":"My History"}',
   '{"it":"Storia","en":"My History"}',
   '{"it":"Storia","en":"My History"}',
   '0', '0', '0', '0', '0', '0', '0'),

  -- hiddenFilter + showColumnFavorite + showColumnentityName
  ('myFavoritesItems', '-my-favorites-items', 'star',
   '{"it":"Favoriti","en":"My Favorites"}',
   '{"it":"Favoriti","en":"My Favorites"}',
   '{"it":"Miei items preferiti","en":"Starred item"}',
   '0', '1', '0', '1', '1', '0', '0'),

  -- useFilter + hiddenFilter + showColumnentityName + showColumnAction
  ('myItems', '-my-items', 'rule',
   '{"it":"Items in Evidenza","en":"Featured Items"}',
   '{"it":"Items in Evidenza","en":"Featured Items"}',
   '{"it":"Qui sono presenti tutti gli items che richiedono la mia attenzione","en":"Here are summarized all your required action"}',
   '1', '1', '0', '0', '1', '1', '0'),

  -- La ricerca globale naviga qui: senza questo widget il Client non
  -- trova widgets.searchResults.path e non invia la richiesta di ricerca.
  ('searchResults', 'search-results', 'search',
   '{"it":"Risultati della ricerca","en":"Search results"}',
   '{"it":"Risultati della ricerca","en":"Search results"}',
   '{"it":"Items individuati","en":"Items identified"}',
   '1', '0', '1', '1', '1', '1', '1');

-- Prima installazione: le organizzazioni esistono nello user manager,
-- mentre ana_ent_tab è ancora vuota. Nessun ID organizzazione hardcoded.
WITH orgs AS (
    SELECT ide_ppo FROM sinergia_user_manager.ana_ppo_tab
),
rows_to_seed AS (
    SELECT o.ide_ppo, w.* FROM orgs o CROSS JOIN tmp_widget_seed w
),
updated AS (
    UPDATE sinergia_entity.ana_ent_tab a
       SET pth_ent         = r.pth_ent,
           ent_ico         = r.ent_ico,
           lbl_ent_mul_lng = r.lbl_ent_mul_lng,
           tit_ent_mul_lng = r.tit_ent_mul_lng,
           sti_ent_mul_lng = r.sti_ent_mul_lng,
           ent_cle         = '#757575',
           tpl_ent         = '1',
           flg_ver         = '0',
           flg_cre         = '0',
           flg_mul_sel     = '0',
           flg_flt_utz     = r.flg_flt_utz,
           flg_flt_nst     = r.flg_flt_nst,
           flg_flt_ape     = r.flg_flt_ape,
           flg_fav         = r.flg_fav,
           flg_ent         = r.flg_ent,
           flg_azn         = r.flg_azn,
           flg_rcc         = r.flg_rcc
      FROM rows_to_seed r
     WHERE a.ide_ppo = r.ide_ppo
       AND a.jcr_nom_ent = r.jcr_nom_ent
    RETURNING a.ide_ppo, a.jcr_nom_ent
)
INSERT INTO sinergia_entity.ana_ent_tab (
    ide_ppo, flg_ver, jcr_nom_ent, lbl_ent_mul_lng, pth_ent, ent_cle, ent_ico,
    tit_ent_mul_lng, sti_ent_mul_lng, tpl_ent, flg_cre, flg_flt_utz,
    flg_flt_nst, flg_flt_ape, flg_fav, flg_mul_sel, flg_ent, flg_azn, flg_rcc
)
SELECT r.ide_ppo, '0', r.jcr_nom_ent, r.lbl_ent_mul_lng, r.pth_ent, '#757575', r.ent_ico,
       r.tit_ent_mul_lng, r.sti_ent_mul_lng, '1', '0', r.flg_flt_utz,
       r.flg_flt_nst, r.flg_flt_ape, r.flg_fav, '0', r.flg_ent, r.flg_azn, r.flg_rcc
  FROM rows_to_seed r
 WHERE NOT EXISTS (
       SELECT 1 FROM updated u
        WHERE u.ide_ppo = r.ide_ppo AND u.jcr_nom_ent = r.jcr_nom_ent
 );

-- ---------------------------------------------------------------------------
-- Colonne della tabella dei widget generici (myItems, myFavoritesItems)
--
-- Perché serve:
--   Le righe di ana_ent_tab da sole non bastano. I due widget usano la tabella
--   generica, che costruisce le colonne da entityComponentList: senza
--   componenti il client riceve una lista vuota, disegna le righe senza celle e
--   il box resta visivamente vuoto anche quando gli item sono stati caricati.
--
--   In produzione le colonne arrivano da SyncServiceImpl.saveSinergiaEntityPropertyInWidget(),
--   che copia i componenti dell'entità di sistema "sinergiaEntity". In locale quella
--   entità non esiste (viene creata dalla stessa sync che non può girare senza
--   Documentale), quindi non c'è nulla da copiare: le colonne vanno create qui.
--
--   Sono le stesse due colonne del fallback client già presente per
--   searchResults (titolo cliccabile + data ultima modifica). Le colonne
--   preferito, nome entità e azioni non vanno create: le aggiunge il client in
--   base ai flag flg_fav / flg_ent / flg_azn dell'entità.
--
-- Idempotente: il match è su (ide_ent, jcr_nom_cpt_ent); le righe già presenti
-- vengono aggiornate insieme alle rispettive configurazioni collegate.
-- ---------------------------------------------------------------------------
DO $$
DECLARE
    widget  RECORD;
    col     RECORD;
    id_cpt  bigint;
    id_lis  bigint;
    id_wid  bigint;
BEGIN
    FOR widget IN
        SELECT ide_ent
          FROM sinergia_entity.ana_ent_tab
         WHERE tpl_ent = '1'
           AND jcr_nom_ent IN ('myItems', 'myFavoritesItems', 'searchResults')
    LOOP
        FOR col IN
            -- nome | tipo componente | tipo colonna | stile | posizione | ordine | etichetta
            SELECT * FROM (VALUES
                ('title', 'string', 'link', 'sinergia-col-lg', 'start', 100,
                 '{"it":"Titolo","en":"Title"}'),
                ('modificationDate', 'datetime', 'datetime', 'sinergia-col-md', NULL, 101,
                 '{"it":"Ultima modifica","en":"Last modified"}')
            ) AS t(nome, tpl_cpt, tpl_col, stile, pos, ordine, etichetta)
        LOOP
            id_cpt := NULL; id_lis := NULL;

            SELECT ide_cpt_ent, ide_cfz_lis_dto
              INTO id_cpt, id_lis
              FROM sinergia_entity.cpt_ent_tab
             WHERE ide_ent = widget.ide_ent
               AND jcr_nom_cpt_ent = col.nome;

            -- Nessuna riga in wid_cpt_ent_tab: servirebbe solo per il
            -- datePattern, che è limitato a 10 caratteri e non può quindi
            -- contenere data + ora. Senza pattern il client applica la
            -- formattazione datetime di default, che le mostra entrambe.

            -- Configurazione colonna in tabella.
            IF id_lis IS NULL THEN
                INSERT INTO sinergia_entity.cfz_lis_dto_tab
                            (ord_vsb, tpl, flg_ord, flg_vsb, flg_nst,
                             flg_ent_tab, flg_ref_tab, lbl_mul_lng, stl, pos_fss)
                     VALUES (col.ordine, col.tpl_col, '0', '1', '0',
                             '1', '0', col.etichetta, col.stile, col.pos)
                  RETURNING ide_cfz_lis_dto INTO id_lis;
            ELSE
                UPDATE sinergia_entity.cfz_lis_dto_tab
                   SET ord_vsb     = col.ordine,
                       tpl         = col.tpl_col,
                       flg_ord     = '0',
                       flg_vsb     = '1',
                       flg_nst     = '0',
                       flg_ent_tab = '1',
                       flg_ref_tab = '0',
                       lbl_mul_lng = col.etichetta,
                       stl         = col.stile,
                       pos_fss     = col.pos
                 WHERE ide_cfz_lis_dto = id_lis;
            END IF;

            IF id_cpt IS NULL THEN
                INSERT INTO sinergia_entity.cpt_ent_tab
                            (ide_ent, ord_vsb, jcr_nom_cpt_ent, lbl_mul_lng, tpl_cpt,
                             flt, tpl, max_mul, flg_dto_rif, flg_rcc,
                             ide_cfz_lis_dto, ide_wid_cpt_ent)
                     VALUES (widget.ide_ent, col.ordine, col.nome, col.etichetta, 'property',
                             '[]', col.tpl_cpt, 1, '0', '0',
                             id_lis, id_wid);
            ELSE
                UPDATE sinergia_entity.cpt_ent_tab
                   SET ord_vsb         = col.ordine,
                       lbl_mul_lng     = col.etichetta,
                       tpl_cpt         = 'property',
                       tpl             = col.tpl_cpt,
                       ide_cfz_lis_dto = id_lis,
                       ide_wid_cpt_ent = id_wid
                 WHERE ide_cpt_ent = id_cpt;
            END IF;
        END LOOP;
    END LOOP;
END $$;



SELECT a.ide_ent, a.ide_ppo, a.jcr_nom_ent, a.tpl_ent, a.ent_ico,
       count(c.ide_cpt_ent) AS colonne
  FROM sinergia_entity.ana_ent_tab a
  LEFT JOIN sinergia_entity.cpt_ent_tab c ON c.ide_ent = a.ide_ent
 WHERE a.tpl_ent = '1'
 GROUP BY a.ide_ent, a.ide_ppo, a.jcr_nom_ent, a.tpl_ent, a.ent_ico
 ORDER BY a.ide_ppo, a.ide_ent;
COMMIT;
