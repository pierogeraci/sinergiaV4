CREATE TABLE log_manager.ana_log_utn_tab (
                                             ide_log_utn serial NOT NULL,
                                             sis varchar(100) NOT NULL,
                                             ide_ppo int NULL,
                                             ide_pfl_utn int NULL,
                                             usd varchar(500) NOT NULL,
                                             tms_cre timestamp NOT NULL DEFAULT now(),
                                             liv varchar(10) NOT NULL DEFAULT 'INFO',
                                             flg_eli char(1) NOT NULL DEFAULT '0',
                                             ati_mul_lng text NOT NULL,
                                             des_mul_lng text NOT NULL,
                                             ide_app_col varchar(500) NULL,
                                             dto_agi text NULL,
                                             dto_agi_mul_lng text NULL,
                                             utn_dto_agi text NULL,
                                             utn_dto_agi_mul_lng text NULL,
                                             CONSTRAINT ana_log_utn_pk PRIMARY KEY (ide_log_utn)
);


CREATE INDEX ana_log_utn_idx
    ON log_manager.ana_log_utn_tab(ide_ppo);

CREATE INDEX ana_log_utn_idx2
    ON log_manager.ana_log_utn_tab(ide_pfl_utn);

CREATE INDEX ana_log_utn_idx3
    ON log_manager.ana_log_utn_tab(usd);

CREATE INDEX ana_log_utn_idx4
    ON log_manager.ana_log_utn_tab(tms_cre);

CREATE INDEX ana_log_utn_idx5
    ON log_manager.ana_log_utn_tab(liv);

CREATE INDEX ana_log_utn_idx6
    ON log_manager.ana_log_utn_tab(flg_eli);

CREATE INDEX ana_log_utn_idx7
    ON log_manager.ana_log_utn_tab(ide_app_col);




CREATE TABLE log_manager.ana_log_sis_tab (
                                             ide_log_sis serial NOT NULL,
                                             sis varchar(100) NOT NULL,
                                             ide_ppo int NULL,
                                             ide_pfl_utn int NULL,
                                             usd varchar(500) NOT NULL,
                                             tms_cre timestamp NOT NULL DEFAULT now(),
                                             liv varchar(10) NOT NULL DEFAULT 'INFO',
                                             flg_eli char(1) NOT NULL DEFAULT '0',
                                             ati_mul_lng text NOT NULL,
                                             des_mul_lng text NOT NULL,
                                             ide_app_col varchar(500) NULL,
                                             dto_agi text NULL,
                                             CONSTRAINT ana_log_sis_pk PRIMARY KEY (ide_log_sis)
);


CREATE INDEX ana_log_sis_idx
    ON log_manager.ana_log_sis_tab(ide_ppo);

CREATE INDEX ana_log_sis_idx2
    ON log_manager.ana_log_sis_tab(ide_pfl_utn);

CREATE INDEX ana_log_sis_idx3
    ON log_manager.ana_log_sis_tab(usd);

CREATE INDEX ana_log_sis_idx4
    ON log_manager.ana_log_sis_tab(tms_cre);

CREATE INDEX ana_log_sis_idx5
    ON log_manager.ana_log_sis_tab(liv);

CREATE INDEX ana_log_sis_idx6
    ON log_manager.ana_log_sis_tab(flg_eli);

CREATE INDEX ana_log_sis_idx7
    ON log_manager.ana_log_sis_tab(ide_app_col);



CREATE TABLE log_manager.stc_log_utn_tab (
                                             ide_stc_log_utn serial NOT NULL,
                                             sis varchar(100) NOT NULL,
                                             ide_ppo int NULL,
                                             ide_pfl_utn int NULL,
                                             usd varchar(500) NOT NULL,
                                             tms_cre timestamp NOT NULL DEFAULT now(),
                                             liv varchar(10) NOT NULL DEFAULT 'INFO',
                                             flg_eli char(1) NOT NULL DEFAULT '0',
                                             ati_mul_lng text NOT NULL,
                                             des_mul_lng text NOT NULL,
                                             ide_app_col varchar(500) NULL,
                                             dto_agi text NULL,
                                             dto_agi_mul_lng text NULL,
                                             utn_dto_agi text NULL,
                                             utn_dto_agi_mul_lng text NULL,
                                             CONSTRAINT stc_log_utn_pk PRIMARY KEY (ide_stc_log_utn)
);


CREATE INDEX stc_log_utn_idx
    ON log_manager.stc_log_utn_tab(ide_ppo);

CREATE INDEX stc_log_utn_idx2
    ON log_manager.stc_log_utn_tab(ide_pfl_utn);

CREATE INDEX stc_log_utn_idx3
    ON log_manager.stc_log_utn_tab(usd);

CREATE INDEX stc_log_utn_idx4
    ON log_manager.stc_log_utn_tab(tms_cre);

CREATE INDEX stc_log_utn_idx5
    ON log_manager.stc_log_utn_tab(liv);

CREATE INDEX stc_log_utn_idx6
    ON log_manager.stc_log_utn_tab(flg_eli);

CREATE INDEX stc_log_utn_idx7
    ON log_manager.stc_log_utn_tab(ide_app_col);





CREATE TABLE log_manager.stc_log_sis_tab (
                                             ide_stc_log_sis serial NOT NULL,
                                             sis varchar(100) NOT NULL,
                                             ide_ppo int NULL,
                                             ide_pfl_utn int NULL,
                                             usd varchar(500) NOT NULL,
                                             tms_cre timestamp NOT NULL DEFAULT now(),
                                             liv varchar(10) NOT NULL DEFAULT 'INFO',
                                             flg_eli char(1) NOT NULL DEFAULT '0',
                                             ati_mul_lng text NOT NULL,
                                             des_mul_lng text NOT NULL,
                                             ide_app_col varchar(500) NULL,
                                             dto_agi text NULL,
                                             CONSTRAINT stc_log_sis_pk PRIMARY KEY (ide_stc_log_sis)
);


CREATE INDEX stc_log_sis_idx
    ON log_manager.stc_log_sis_tab(ide_ppo);

CREATE INDEX stc_log_sis_idx2
    ON log_manager.stc_log_sis_tab(ide_pfl_utn);

CREATE INDEX stc_log_sis_idx3
    ON log_manager.stc_log_sis_tab(usd);

CREATE INDEX stc_log_sis_idx4
    ON log_manager.stc_log_sis_tab(tms_cre);

CREATE INDEX stc_log_sis_idx5
    ON log_manager.stc_log_sis_tab(liv);

CREATE INDEX stc_log_sis_idx6
    ON log_manager.stc_log_sis_tab(flg_eli);

CREATE INDEX stc_log_sis_idx7
    ON log_manager.stc_log_sis_tab(ide_app_col);





CREATE TABLE log_manager.cfz_log_tab (
                                         ide_cfz_log serial NOT NULL,
                                         ide_ppo int NULL,
                                         sis varchar(100) NOT NULL,
                                         tpl varchar(10) NOT NULL DEFAULT 'SYSTEM',
                                         flg_att_ifm char(1) NOT NULL DEFAULT '1',
                                         flg_att_war char(1) NOT NULL DEFAULT '1',
                                         flg_att_ero char(1) NOT NULL DEFAULT '1',
                                         flg_att_cri char(1) NOT NULL DEFAULT '1',
                                         stc_qta int NOT NULL DEFAULT 1,
                                         CONSTRAINT cfz_log_pk PRIMARY KEY (ide_cfz_log)
);

CREATE INDEX cfz_log_idx
    ON log_manager.cfz_log_tab(ide_ppo);

CREATE INDEX cfz_log_idx2
    ON log_manager.cfz_log_tab(sis);

CREATE INDEX cfz_log_idx3
    ON log_manager.cfz_log_tab(tpl);


-- Inserimento dati di DEFAULT

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-client', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-admin-client', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-core', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('communicator', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-user-manager', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-configurator', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-entity', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-entity', 'USER', '1', '1', '1', '1', 30);

INSERT INTO log_manager.cfz_log_tab(
    sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES ('zoon-api', 'SYSTEM', '1', '1', '1', '1', 1);


-- Inserimento dati di DEFAULT POC_DEV - IDE_PPO=1

INSERT INTO log_manager.cfz_log_tab(
    ide_ppo, sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES (1, 'zoon-entity', 'SYSTEM', '1', '1', '1', '1', 1);

INSERT INTO log_manager.cfz_log_tab(
    ide_ppo, sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta)
VALUES (1, 'zoon-entity', 'USER', '1', '1', '1', '1', 30);
