
CREATE SCHEMA "zoon_entity"
    AUTHORIZATION "zoon";


-- DROP TABLE zoon_entity.ana_ent_tab;
-- DROP TABLE zoon_entity.cpt_ent_tab;
-- DROP TABLE zoon_entity.wid_cpt_ent_tab;
-- DROP TABLE zoon_entity.cfz_lis_dto_tab;
-- DROP TABLE zoon_entity.cfz_frm_dto_tab;
-- DROP TABLE zoon_entity.rag_cpt_ent_tab;
-- DROP TABLE zoon_entity.cpt_ent_rag_tab;



CREATE TABLE zoon_entity.ana_ent_tab (
                                         ide_ent serial NOT NULL,
                                         ide_ppo int NOT NULL,
                                         jcr_uuid_ent varchar(50) NULL,
                                         con_jcr_uuid varchar(50) NULL,
                                         flg_ver char(1) NOT NULL DEFAULT '0',
                                         jcr_nom_ent varchar(100) NULL,
                                         lbl_ent_mul_lng text NOT NULL,
                                         pth_ent varchar(100) NOT NULL,
                                         ent_cle varchar(10) NOT NULL,
                                         ent_ico varchar(50) NOT NULL,
                                         tit_ent_mul_lng text NOT NULL,
                                         sti_ent_mul_lng text NULL,
                                         pma_crm_cod text NULL,
                                         tpl_ent char(1) NOT NULL DEFAULT '0',
                                         flg_cre char(1) NOT NULL DEFAULT '0',
                                         flg_flt_utz char(1) NOT NULL DEFAULT '0',
                                         flg_flt_nst char(1) NOT NULL DEFAULT '0',
                                         flg_flt_ape CHAR(1) NOT NULL DEFAULT '0',
                                         flg_fav char(1) NOT NULL DEFAULT '0',
                                         flg_mul_sel char(1) NOT NULL DEFAULT '0',
                                         flg_ent char(1) NOT NULL DEFAULT '0',
                                         flg_azn char(1) NOT NULL DEFAULT '0',
                                         flg_rcc char(1) NOT NULL DEFAULT '0',
                                         CONSTRAINT ana_ent_pk PRIMARY KEY (ide_ent)
);


CREATE INDEX ana_ent_idx
ON zoon_entity.ana_ent_tab(ide_ppo);

CREATE INDEX ana_ent_idx2
ON zoon_entity.ana_ent_tab(jcr_nom_ent);

CREATE INDEX ana_ent_idx3
ON zoon_entity.ana_ent_tab(tpl_ent);





CREATE TABLE zoon_entity.cfz_lis_dto_tab (
                                             ide_cfz_lis_dto serial NOT NULL,
                                             ord_vsb int NOT NULL,
                                             tpl varchar(100) NOT NULL,
                                             flg_ord char(1) NOT NULL DEFAULT '0',
                                             flg_vsb char(1) NOT NULL DEFAULT '0',
                                             flg_nst char(1) NOT NULL DEFAULT '0',
                                             flg_ent_tab char(1) NOT NULL DEFAULT '0',
                                             flg_ref_tab char(1) NOT NULL DEFAULT '0',
                                             lbl_mul_lng text NULL,
                                             stl varchar(1000) NOT NULL DEFAULT 'min-width: 100px;',
                                             pos_fss varchar(50) NULL,
                                             CONSTRAINT cfz_lis_dto_pk PRIMARY KEY (ide_cfz_lis_dto)
);


CREATE INDEX cfz_lis_dto_idx
ON zoon_entity.cfz_lis_dto_tab(ord_vsb);




CREATE TABLE zoon_entity.cfz_frm_dto_tab (
                                             ide_cfz_frm_dto serial NOT NULL,
                                             ord_vsb int NOT NULL,
                                             tpl varchar(100) NOT NULL,
                                             cls varchar(1000) NULL,
                                             lbl_mul_lng text NULL,
                                             plh_mul_lng text NULL,
                                             cab_eve_cod text NULL,
                                             flg_val_lis char(1) NOT NULL DEFAULT '0',
                                             flg_agi_azn char(1) NOT NULL DEFAULT '0',
                                             vdz varchar(1000) NULL,
                                             dto_agi varchar(1000) NULL,
                                             CONSTRAINT cfz_frm_dto_pk PRIMARY KEY (ide_cfz_frm_dto)
);


CREATE INDEX cfz_frm_dto_idx
ON zoon_entity.cfz_frm_dto_tab(ord_vsb);




CREATE TABLE zoon_entity.wid_cpt_ent_tab (
                                             ide_wid_cpt_ent serial NOT NULL,
                                             tpl varchar(100) NOT NULL,
                                             dis_val_tpl varchar(100) NULL,
                                             dis_val_tso text NULL,
                                             max_lun int NULL,
                                             dcm_num int NULL,
                                             min_val int NULL,
                                             max_val int NULL,
                                             rig int NULL,
                                             col int NULL,
                                             htm_tso_ctl varchar (5000) NULL,
                                             min_que_lun_atm int NULL,
                                             dat_ptn varchar(10) NULL,
                                             map_alt int NULL,
                                             cst_mar_ico_url varchar (10) NULL,
                                             flg_att_pth_mar char(1) NULL,
                                             CONSTRAINT wid_cpt_ent_pk PRIMARY KEY (ide_wid_cpt_ent)
);




CREATE TABLE zoon_entity.cpt_ent_tab (
                                         ide_cpt_ent serial NOT NULL,
                                         ide_ent int NOT NULL,
                                         ord_vsb int NOT NULL,
                                         jcr_nom_cpt_ent varchar(100) NOT NULL,
                                         lbl_mul_lng text NOT NULL,
                                         tpl_cpt varchar(100) NULL,
                                         flt text NULL,
                                         tpl varchar(100) NULL,
                                         max_mul int NOT NULL,
                                         flg_dto_rif char(1) NOT NULL DEFAULT '0',
                                         flg_rcc char(1) NOT NULL DEFAULT '0',
                                         ide_cfz_lis_dto int NULL,
                                         ide_cfz_frm_dto int NULL,
                                         ide_wid_cpt_ent int NULL,
                                         ide_cpt_ent_pad int NULL,
                                         CONSTRAINT cpt_ent_pk PRIMARY KEY (ide_cpt_ent),
                                         FOREIGN KEY(ide_ent) REFERENCES zoon_entity.ana_ent_tab(ide_ent),
                                         FOREIGN KEY(ide_cpt_ent_pad) REFERENCES zoon_entity.cpt_ent_tab(ide_cpt_ent),
                                         FOREIGN KEY(ide_cfz_lis_dto) REFERENCES zoon_entity.cfz_lis_dto_tab(ide_cfz_lis_dto),
                                         FOREIGN KEY(ide_cfz_frm_dto) REFERENCES zoon_entity.cfz_frm_dto_tab(ide_cfz_frm_dto),
                                         FOREIGN KEY(ide_wid_cpt_ent) REFERENCES zoon_entity.wid_cpt_ent_tab(ide_wid_cpt_ent)
);

CREATE INDEX cpt_ent_idx
ON zoon_entity.cpt_ent_tab(ide_ent);

CREATE INDEX cpt_ent_idx1
ON zoon_entity.cpt_ent_tab(ide_cpt_ent_pad);

CREATE INDEX cpt_ent_idx2
ON zoon_entity.cpt_ent_tab(ide_cfz_lis_dto);

CREATE INDEX cpt_ent_idx3
ON zoon_entity.cpt_ent_tab(ide_cfz_frm_dto);

CREATE INDEX cpt_ent_idx4
ON zoon_entity.cpt_ent_tab(jcr_nom_cpt_ent);

CREATE INDEX cpt_ent_idx5
ON zoon_entity.cpt_ent_tab(ide_wid_cpt_ent);

CREATE INDEX cpt_ent_idx6
ON zoon_entity.cpt_ent_tab(flg_dto_rif);

CREATE INDEX cpt_ent_idx7
ON zoon_entity.cpt_ent_tab(ord_vsb);




CREATE TABLE zoon_entity.rag_cpt_ent_tab (
                                             ide_rag_cpt_ent serial NOT NULL,
                                             ide_ent int NOT NULL,
                                             ord_vsb int NOT NULL,
                                             jcr_nom_rag_ent varchar(50) NOT NULL,
                                             lbl_rag_mul_lng text NOT NULL,
                                             CONSTRAINT rag_cpt_ent_pk PRIMARY KEY (ide_rag_cpt_ent),
                                             FOREIGN KEY(ide_ent) REFERENCES zoon_entity.ana_ent_tab(ide_ent)
);


CREATE INDEX rag_cpt_ent_idx
ON zoon_entity.rag_cpt_ent_tab(ide_ent);

CREATE INDEX rag_cpt_ent_idx2
ON zoon_entity.rag_cpt_ent_tab(jcr_nom_rag_ent);

CREATE INDEX rag_cpt_ent_idx3
ON zoon_entity.rag_cpt_ent_tab(ord_vsb);




CREATE TABLE zoon_entity.cpt_ent_rag_tab (
                                             ide_rag_cpt_ent int NOT NULL,
                                             ide_cpt_ent int NOT NULL,
                                             CONSTRAINT cpt_ent_rag_pk PRIMARY KEY (ide_rag_cpt_ent, ide_cpt_ent),
                                             FOREIGN KEY(ide_rag_cpt_ent) REFERENCES zoon_entity.rag_cpt_ent_tab(ide_rag_cpt_ent),
                                             FOREIGN KEY(ide_cpt_ent) REFERENCES zoon_entity.cpt_ent_tab(ide_cpt_ent)
);
