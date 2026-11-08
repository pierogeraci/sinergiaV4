-- Canonical first-install DDL. Not an upgrade or a restore.
create SCHEMA "sinergia_user_manager"
    AUTHORIZATION "sinergia";



create TABLE sinergia_user_manager.ana_ppo_tab
(
    ide_ppo     serial       NOT NULL,
    nom_ppo     varchar(250) NOT NULL,
    idz_ppo     varchar(250) NULL,
    num_tel     varchar(20) NULL,
    idz_eml     varchar(250) NOT NULL,
    idz_pec     varchar(250) NULL,
    sit_web     varchar(250) NULL,
    ref_nom     varchar(250) NOT NULL,
    ref_num_tel varchar(20) NULL,
    ref_num_cel varchar(20) NULL,
    ref_idz_eml varchar(250) NULL,
    flg_att     char(1)      NOT NULL DEFAULT '0',
    ref_nom_int varchar(250) NOT NULL,
    blb_fil_img text NULL,
    CONSTRAINT ana_ppo_pk PRIMARY KEY (ide_ppo)
);


create
INDEX ana_ppo_idx
ON sinergia_user_manager.ana_ppo_tab(nom_ppo);

create
INDEX ana_ppo_idx2
ON sinergia_user_manager.ana_ppo_tab(flg_att);


create TABLE sinergia_user_manager.cfz_mnu_adm_tab
(
    ide_mnu_adm     serial      NOT NULL,
    ide_mnu_adm_pad int NULL,
    ico             varchar(59) NULL,
    flg_esr_pth     char(1)     NOT NULL DEFAULT '0',
    flg_fss         char(1)     NOT NULL DEFAULT '0',
    pth             varchar(1000) NULL,
    ord_vsb         int         NOT NULL,
    key             varchar(50) NOT NULL,
    cls             varchar(100) NULL,
    lbl_mul_lng     text        NOT NULL,
    CONSTRAINT cfz_mnu_adm_pk PRIMARY KEY (ide_mnu_adm),
    FOREIGN KEY (ide_mnu_adm_pad) REFERENCES sinergia_user_manager.cfz_mnu_adm_tab (ide_mnu_adm)
);

create
INDEX cfz_mnu_adm_idx1
ON sinergia_user_manager.cfz_mnu_adm_tab(ide_mnu_adm);

create
INDEX cfz_mnu_adm_idx2
ON sinergia_user_manager.cfz_mnu_adm_tab(ide_mnu_adm_pad);


create TABLE sinergia_user_manager.ana_utn_tab
(
    pwd_hash varchar(72) NULL,
    first_name varchar(250) NULL,
    last_name varchar(250) NULL,
    ide_utn     serial       NOT NULL,
    ide_ppo     int          NOT NULL,
    jcr_uuid    varchar(50)  NOT NULL,
    usd_utn     varchar(500) NOT NULL,
    idz_eml     varchar(500) NOT NULL,
    blb_fil_img text NULL,
    nom_fil_img varchar(500) NULL,
    ets_fil_img varchar(10) NULL,
    ses_crm     varchar(50) NULL,
    CONSTRAINT ana_utn_pk PRIMARY KEY (ide_utn),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_utn_idx
ON sinergia_user_manager.ana_utn_tab(ide_utn);

create
INDEX ana_utn_idx1
ON sinergia_user_manager.ana_utn_tab(ide_ppo);

create
INDEX ana_utn_idx2
ON sinergia_user_manager.ana_utn_tab(jcr_uuid);

create
INDEX ana_utn_idx3
ON sinergia_user_manager.ana_utn_tab(usd_utn);

create
INDEX ana_utn_idx4
ON sinergia_user_manager.ana_utn_tab(idz_eml);

create
INDEX ana_utn_idx5
ON sinergia_user_manager.ana_utn_tab(ses_crm);



create TABLE sinergia_user_manager.ana_grp_tab
(
    ide_grp  serial      NOT NULL,
    ide_ppo  int         NOT NULL,
    jcr_uuid varchar(50) NOT NULL,
    ses_crm  varchar(50) NULL,
    CONSTRAINT ana_grp_pk PRIMARY KEY (ide_grp),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_grp_idx
ON sinergia_user_manager.ana_grp_tab(ide_grp);

create
INDEX ana_grp_idx2
ON sinergia_user_manager.ana_grp_tab(ide_ppo);

create
INDEX ana_grp_idx3
ON sinergia_user_manager.ana_grp_tab(jcr_uuid);

create
INDEX ana_grp_idx4
ON sinergia_user_manager.ana_grp_tab(ses_crm);



create TABLE sinergia_user_manager.ana_rol_def_tab
(
    ide_rol_def serial      NOT NULL,
    ide_ppo     int         NOT NULL,
    jcr_uuid    varchar(50) NOT NULL,
    ses_crm     varchar(50) NULL,
    CONSTRAINT ana_rol_def_pk PRIMARY KEY (ide_rol_def),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_rol_def_idx
ON sinergia_user_manager.ana_rol_def_tab(ide_rol_def);

create
INDEX ana_rol_def_idx1
ON sinergia_user_manager.ana_rol_def_tab(jcr_uuid);

create
INDEX ana_rol_def_idx2
ON sinergia_user_manager.ana_rol_def_tab(ide_ppo);

create
INDEX ana_rol_def_idx3
ON sinergia_user_manager.ana_rol_def_tab(ses_crm);


create TABLE sinergia_user_manager.ana_rol_def_adm_tab
(
    ide_rol_def_adm serial      NOT NULL,
    ide_ppo         int         NOT NULL,
    jcr_uuid        varchar(50) NOT NULL,
    ses_crm         varchar(50) NULL,
    CONSTRAINT ana_rol_def_adm_pk PRIMARY KEY (ide_rol_def_adm),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_rol_def_adm_idx
ON sinergia_user_manager.ana_rol_def_adm_tab(ide_rol_def_adm);

create
INDEX ana_rol_def_adm_idx1
ON sinergia_user_manager.ana_rol_def_adm_tab(jcr_uuid);

create
INDEX ana_rol_def_adm_idx2
ON sinergia_user_manager.ana_rol_def_adm_tab(ide_ppo);

create
INDEX ana_rol_def_adm_idx3
ON sinergia_user_manager.ana_rol_def_adm_tab(ses_crm);

create TABLE sinergia_user_manager.rol_def_adm_mnu_tab
(
    ide_rol_def_adm_mnu serial NOT NULL,
    ide_mnu_adm         int    NOT NULL,
    ide_rol_def_adm     int    NOT NULL,
    CONSTRAINT rol_def_adm_mnu_pk PRIMARY KEY (ide_rol_def_adm_mnu),
    FOREIGN KEY (ide_mnu_adm) REFERENCES sinergia_user_manager.cfz_mnu_adm_tab (ide_mnu_adm),
    FOREIGN KEY (ide_rol_def_adm) REFERENCES sinergia_user_manager.ana_rol_def_adm_tab (ide_rol_def_adm)
);


create
INDEX rol_def_adm_mnu_idx
ON sinergia_user_manager.rol_def_adm_mnu_tab(ide_rol_def_adm_mnu);

create TABLE sinergia_user_manager.ana_rol_tab
(
    ide_rol  serial      NOT NULL,
    ide_ppo  int         NOT NULL,
    jcr_uuid varchar(50) NOT NULL,
    ses_crm  varchar(50) NULL,
    CONSTRAINT ana_rol_pk PRIMARY KEY (ide_rol),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_rol_idx
ON sinergia_user_manager.ana_rol_tab(ide_rol);

create
INDEX ana_rol_idx1
ON sinergia_user_manager.ana_rol_tab(jcr_uuid);

create
INDEX ana_rol_idx2
ON sinergia_user_manager.ana_rol_tab(ide_ppo);

create
INDEX ana_rol_idx3
ON sinergia_user_manager.ana_rol_tab(ses_crm);



create TABLE sinergia_user_manager.ana_pfl_utn_tab
(
    ide_pfl_utn serial      NOT NULL,
    ide_ppo     int         NOT NULL,
    jcr_uuid    varchar(50) NOT NULL,
    ses_crm     varchar(50) NULL,
    CONSTRAINT ana_pfl_utn_pk PRIMARY KEY (ide_pfl_utn),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo)
);


create
INDEX ana_pfl_utn_idx
ON sinergia_user_manager.ana_pfl_utn_tab(ide_pfl_utn);

create
INDEX ana_pfl_utn_idx1
ON sinergia_user_manager.ana_pfl_utn_tab(ide_ppo);

create
INDEX ana_pfl_utn_idx2
ON sinergia_user_manager.ana_pfl_utn_tab(jcr_uuid);

create
INDEX ana_pfl_utn_idx3
ON sinergia_user_manager.ana_pfl_utn_tab(ses_crm);


create TABLE sinergia_user_manager.ana_utn_onl_tab
(
    ide_utn_onl serial      NOT NULL,
    ide_utn     int         NOT NULL,
    unc_key     varchar(15) NOT NULL,
    sis         varchar(40) NOT NULL,
    tms_ace     timestamp   NOT NULL DEFAULT now(),
    jcr_tkn     text        NOT NULL,
    tkn         text        NOT NULL,
    CONSTRAINT ana_utn_onl_pk PRIMARY KEY (ide_utn_onl),
    CONSTRAINT unique_ana_utn_onl_tab UNIQUE (ide_utn, sis),
    FOREIGN KEY (ide_utn) REFERENCES sinergia_user_manager.ana_utn_tab (ide_utn)
);

create
INDEX ana_utn_onl_idx1
ON sinergia_user_manager.ana_utn_onl_tab(ide_utn_onl);

create
INDEX ana_utn_onl_idx2
ON sinergia_user_manager.ana_utn_onl_tab(ide_utn);



create TABLE sinergia_user_manager.ana_ntf_tab
(
    ide_ntf             serial        NOT NULL,
    ide_utn_cre_ntf     int,
    tenant_id          varchar(100) NOT NULL,
    recipient_profile_id varchar(24) NOT NULL,
    sender_engine_user_id varchar(100) NOT NULL,
    msg_ntf             varchar(1000) NOT NULL,
    tms_cre             timestamp     NOT NULL DEFAULT now(),
    flg_ltt             char(1)       NOT NULL DEFAULT '0',
    jcr_uuid_ite        varchar(50),
    tit_ite             varchar(1000),
    jcr_nom_ent         varchar(1000),
    ent_cle             varchar(10),
    jcr_nom_ent_mul_lng text,
    CONSTRAINT ana_ntf_pk PRIMARY KEY (ide_ntf),
    FOREIGN KEY (ide_utn_cre_ntf) REFERENCES sinergia_user_manager.ana_utn_tab (ide_utn) ON DELETE SET NULL
);


create
INDEX ana_ntf_idx
ON sinergia_user_manager.ana_ntf_tab(ide_utn_cre_ntf);

create
INDEX ana_ntf_idx2
ON sinergia_user_manager.ana_ntf_tab(tenant_id, recipient_profile_id, flg_ltt, tms_cre);

create
INDEX ana_ntf_idx3
ON sinergia_user_manager.ana_ntf_tab(flg_ltt);

create
INDEX ana_ntf_idx4
ON sinergia_user_manager.ana_ntf_tab(tms_cre);



create TABLE sinergia_user_manager.prt_vsb_ent_tab
(
    ide_prt_vsb_ent     serial       NOT NULL,
    ide_pfl_utn         int NULL,
    jcr_nom_ent         varchar(1000),
    jcr_nom_prt_ent     varchar(100) NOT NULL,
    jcr_nom_prt_ent_pad varchar(100) NULL,
    ses_crm             varchar(50) NULL,
    CONSTRAINT prt_vsb_ent_pk PRIMARY KEY (ide_prt_vsb_ent),
    FOREIGN KEY (ide_pfl_utn) REFERENCES sinergia_user_manager.ana_pfl_utn_tab (ide_pfl_utn)
);


create
INDEX prt_vsb_ent_idx
ON sinergia_user_manager.prt_vsb_ent_tab(ses_crm);

create
INDEX prt_vsb_ent_idx2
ON sinergia_user_manager.prt_vsb_ent_tab(ide_pfl_utn);

create
INDEX prt_vsb_ent_idx3
ON sinergia_user_manager.prt_vsb_ent_tab(jcr_nom_ent);


create TABLE sinergia_user_manager.app_tab
(
    ide_app             serial       NOT NULL,
    ide_ppo             int          NOT NULL,
    nom_app_mul_lng     varchar(100) NOT NULL,
    des_app_mul_lng     text         NOT NULL,
    cle                 varchar(10),
    img                 text,
    cod                 varchar(50)  NOT NULL,
    tms_cre             timestamp    NOT NULL DEFAULT now(),
    tms_ult_mod_app     timestamp    NOT NULL DEFAULT now(),
    ide_utn_cre_app     int NULL,
    ide_utn_ult_mod_app int NULL,
    CONSTRAINT app_pk PRIMARY KEY (ide_app),
    FOREIGN KEY (ide_ppo) REFERENCES sinergia_user_manager.ana_ppo_tab (ide_ppo),
    FOREIGN KEY (ide_utn_cre_app) REFERENCES sinergia_user_manager.ana_utn_tab (ide_utn),
    FOREIGN KEY (ide_utn_ult_mod_app) REFERENCES sinergia_user_manager.ana_utn_tab (ide_utn)
);

create
INDEX app_idx
ON sinergia_user_manager.app_tab(ide_app);

create
INDEX app_idx2
ON sinergia_user_manager.app_tab(ide_ppo);

create
INDEX app_idx3
ON sinergia_user_manager.app_tab(ide_utn_cre_app);

create
INDEX app_idx4
ON sinergia_user_manager.app_tab(ide_utn_ult_mod_app);

create
INDEX app_idx5
ON sinergia_user_manager.app_tab(cod);



create TABLE sinergia_user_manager.app_ent_tab
(
    ide_app_ent serial NOT NULL,
    jcr_nom_ent varchar(1000),
    ord         int    NOT NULL,
    ide_app     int    NOT NULL,
    ide_pfl_utn int NULL,
    CONSTRAINT app_ent_pk PRIMARY KEY (ide_app_ent),
    FOREIGN KEY (ide_app) REFERENCES sinergia_user_manager.app_tab (ide_app),
    FOREIGN KEY (ide_pfl_utn) REFERENCES sinergia_user_manager.ana_pfl_utn_tab (ide_pfl_utn)
);

create
INDEX ana_ent_app_idx
ON sinergia_user_manager.app_ent_tab(ide_app_ent);

create
INDEX ana_ent_app_idx2
ON sinergia_user_manager.app_ent_tab(ide_app);

create
INDEX ana_ent_app_idx3
ON sinergia_user_manager.app_ent_tab(ide_pfl_utn);



create TABLE sinergia_user_manager.app_rol_tab
(
    ide_app_rol serial NOT NULL,
    ide_app     int    NOT NULL,
    ide_rol     int    NOT NULL,
    CONSTRAINT app_rol_pk PRIMARY KEY (ide_app_rol),
    FOREIGN KEY (ide_app) REFERENCES sinergia_user_manager.app_tab (ide_app),
    FOREIGN KEY (ide_rol) REFERENCES sinergia_user_manager.ana_rol_tab (ide_rol)
);


create
INDEX app_rol_idx
ON sinergia_user_manager.app_rol_tab(ide_app_rol);

create
INDEX app_rol_idx2
ON sinergia_user_manager.app_rol_tab(ide_app);

create
INDEX app_rol_idx3
ON sinergia_user_manager.app_rol_tab(ide_rol);

-- Tabella di configurazione Apps per Profilo
create TABLE sinergia_user_manager.app_pfl_tab
(
    ide_app_pfl       serial NOT NULL,
    ide_pfl           int    NOT NULL,
    ide_app_default   int NULL,
    ide_app_last_open int NULL,
    CONSTRAINT app_pfl_pk PRIMARY KEY (ide_app_pfl),
    FOREIGN KEY (ide_pfl) REFERENCES sinergia_user_manager.ana_pfl_utn_tab (ide_pfl_utn),
    FOREIGN KEY (ide_app_default) REFERENCES sinergia_user_manager.app_tab (ide_app),
    FOREIGN KEY (ide_app_last_open) REFERENCES sinergia_user_manager.app_tab (ide_app)

);

create
INDEX app_pfl_idx
    ON sinergia_user_manager.app_pfl_tab(ide_app_pfl);

create
INDEX app_pfl_idx2
    ON sinergia_user_manager.app_pfl_tab(ide_pfl);


-- Tabella dei preferiti del menu di amministratore per Utente
\ir client-app-preferences.sql

-- Tabella dei preferiti del menu di amministratore per Utente
create TABLE sinergia_user_manager.mnu_adm_usr_fav
(
    ide_mnu_adm_usr_fav serial NOT NULL,
    ide_usr             int    NOT NULL,
    ide_cfz_mnu_adm     int    NOT NULL,
    CONSTRAINT mnu_adm_usr_fav_pk PRIMARY KEY (ide_mnu_adm_usr_fav),
    FOREIGN KEY (ide_usr) REFERENCES sinergia_user_manager.ana_utn_tab (ide_utn),
    FOREIGN KEY (ide_cfz_mnu_adm) REFERENCES sinergia_user_manager.cfz_mnu_adm_tab (ide_mnu_adm)

);

create
INDEX mnu_adm_usr_fav_idx
    ON sinergia_user_manager.mnu_adm_usr_fav(ide_mnu_adm_usr_fav);

create
INDEX mnu_adm_usr_fav_idx2
    ON sinergia_user_manager.mnu_adm_usr_fav(ide_usr);

create
INDEX mnu_adm_usr_fav_idx3
    ON sinergia_user_manager.mnu_adm_usr_fav(ide_usr);


-- Inserimento dati di DEFAULT

-- CLIENTE (ONWER) - DEFAULT
insert into sinergia_user_manager.ana_ppo_tab(nom_ppo, idz_eml, ref_nom, flg_att, ref_nom_int)
values ('Organizzazione da configurare', '', '', '1', '');

-- MENU ADMIN
insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (1,
        null,
        '0',
        '1',
        '/home',
        'home',
        'pie_chart_outline',
        '{"it": "Sintesi di progetto", "en": "Project summary"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (2,
        null,
        '0',
        '0',
        '/entity/entity-list',
        'entity',
        'view_agenda',
        '{"it": "Entità", "en": "Entity"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (3,
        null,
        '0',
        '0',
        '/rules',
        'rules',
        'rule',
        '{"it": "Regole", "en": "Rules"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (4,
        null,
        '0',
        '0',
        null,
        'organization-chart',
        'schema',
        '{"it": "Organigramma", "en": "Organization chart"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (5,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/role-definition-list',
    'roleDefinitionList',
    null,
    '{"it": "Definizione ruoli", "en": "Role definition"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (6,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/administrator-role-definition-list',
    'adminRoleDefinition',
    null,
    '{"it": "Definizione ruoli amministratore", "en": "Admin role definition"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (7,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/user-management-list',
    'userManagement',
    null,
    '{"it": "Gestione utenti", "en": "User management"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (8,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/profile-management',
    'profileManagement',
    null,
    '{"it": "Gestione profilo", "en": "Profile management"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (9,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/group-management',
    'groupManagement',
    null,
    '{"it": "Gestione gruppi", "en": "Group management"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (10,
        (SELECT ide_mnu_adm FROM sinergia_user_manager.cfz_mnu_adm_tab WHERE key = 'organization-chart'),
    '0',
    '0',
    '/organization-chart/dashboard-organization-chart',
    'organizationChartManagement',
    null,
    '{"it": "Gestione organigramma", "en": "Group chart management"}' );

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (11,
        null,
        '0',
        '0',
        '/apps',
        'apps',
        'domain_verification',
        '{"it": "Applicazioni", "en": "Applications"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (12,
        null,
        '0',
        '0',
        '/related-item',
        'item-related',
        'category',
        '{"it": "Item Relazionati", "en": "Related Item"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (13,
        null,
        '0',
        '0',
        '/settings',
        'settings',
        'settings',
        '{"it": "Impostazioni", "en": "Settings"}');

insert into sinergia_user_manager.cfz_mnu_adm_tab(ord_vsb,
                                              ide_mnu_adm_pad,
                                              flg_esr_pth,
                                              flg_fss,
                                              pth,
                                              key,
                                              ico,
                                              lbl_mul_lng)
values (14,
        null,
        '0',
        '0',
        '/documentation',
        'documentation',
        'grading',
        '{"it": "Documentazione", "en": "Documentation"}');



-- The Client consumes this table; only the user-manager schema defines it.
CREATE TABLE sinergia_user_manager.user_login (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL UNIQUE,
    login_at TIMESTAMPTZ NOT NULL
);
