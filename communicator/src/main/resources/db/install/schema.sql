-- Canonical first-install DDL. Not an upgrade or a restore.

CREATE SCHEMA "communicator" 
    AUTHORIZATION "sinergia";


-- DROP TABLE communicator.ana_eml_tab;
-- DROP TABLE communicator.all_eml_tab;
-- DROP TABLE communicator.cda_inv_eml_tab;



CREATE TABLE communicator.ana_eml_tab (
	ide_eml serial NOT NULL,
	dsi_eml varchar(2000) NOT NULL,
	ogg_eml varchar(1000) NOT NULL,
	crp_eml text NOT NULL,
	tpl_inv varchar(10) NOT NULL,
	tms_inv timestamp NULL,
	CONSTRAINT ana_eml_pk PRIMARY KEY (ide_eml)
);


CREATE INDEX ana_eml_idx
ON communicator.ana_eml_tab(tms_inv);



CREATE TABLE communicator.all_eml_tab (
	ide_all_eml serial NOT NULL,
	nom_all varchar(250) NOT NULL,
	fil_all bytea NOT NULL,
	ide_eml int NOT NULL,
	CONSTRAINT all_eml_pk PRIMARY KEY (ide_all_eml),
	FOREIGN KEY(ide_eml) REFERENCES communicator.ana_eml_tab (ide_eml)
);


CREATE INDEX all_eml_idx
ON communicator.all_eml_tab(ide_eml);



CREATE TABLE communicator.cda_inv_eml_tab (
	ide_cda_inv_eml serial NOT NULL,
	sis varchar(100) NOT NULL,
	ide_eml int NOT NULL,
	nom_tmt varchar(100) NULL,
	tms_cre timestamp NOT NULL DEFAULT now(),
	tms_inv timestamp NOT NULL DEFAULT now(),
	flg_tls char(1) NOT NULL DEFAULT '0',
	idz_eml_mit varchar(250) NOT NULL,
	tpl_srv_usc varchar(10) NOT NULL DEFAULT 'SMTP',
	idz_nom_srv_usc varchar(100) NOT NULL,
	prt_srv_usc varchar(10) NULL,
	usd_utn varchar(250) NULL,
	pwd_utn varchar(250) NULL,
	CONSTRAINT cda_inv_eml_pk PRIMARY KEY (ide_cda_inv_eml),
	FOREIGN KEY(ide_eml) REFERENCES communicator.ana_eml_tab (ide_eml)
);



CREATE INDEX cda_inv_eml_idx
ON communicator.cda_inv_eml_tab(tms_inv);

CREATE INDEX cda_inv_eml_idx1
ON communicator.cda_inv_eml_tab(ide_eml);
