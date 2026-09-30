--
-- PostgreSQL database dump
--

\restrict UiLsJmB6EU2M8714OpPr6ZT1YuQLilPrWRk9lPgR75DdOzwlmGw7eBDVJ0jknXi

-- Dumped from database version 16.10
-- Dumped by pg_dump version 16.10

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY zoon_user_manager.rol_def_adm_mnu_tab DROP CONSTRAINT IF EXISTS fk_rdam_mnu_mnu;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.rol_def_adm_mnu_tab DROP CONSTRAINT IF EXISTS fk_rdam_mnu_adm;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.prt_vsb_ent_tab DROP CONSTRAINT IF EXISTS fk_prt_vsb_ent_pfl;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.mnu_adm_usr_fav DROP CONSTRAINT IF EXISTS fk_mnu_adm_usr_fav_usr;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.mnu_adm_usr_fav DROP CONSTRAINT IF EXISTS fk_mnu_adm_usr_fav_mnu;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.cfz_mnu_adm_tab DROP CONSTRAINT IF EXISTS fk_cfz_mnu_adm_pad;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_tab DROP CONSTRAINT IF EXISTS fk_app_utn_mod;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_tab DROP CONSTRAINT IF EXISTS fk_app_utn_cre;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_rol_tab DROP CONSTRAINT IF EXISTS fk_app_rol_rol;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_rol_tab DROP CONSTRAINT IF EXISTS fk_app_rol_app;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_pfl_tab DROP CONSTRAINT IF EXISTS fk_app_pfl_pfl;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_pfl_tab DROP CONSTRAINT IF EXISTS fk_app_pfl_app_last;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_pfl_tab DROP CONSTRAINT IF EXISTS fk_app_pfl_app_def;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_tab DROP CONSTRAINT IF EXISTS fk_app_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_ent_tab DROP CONSTRAINT IF EXISTS fk_app_ent_pfl;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_ent_tab DROP CONSTRAINT IF EXISTS fk_app_ent_app;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_utn_onl_tab DROP CONSTRAINT IF EXISTS fk_ana_utn_onl_ide_utn;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_utn_tab DROP CONSTRAINT IF EXISTS fk_ana_utn_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_tab DROP CONSTRAINT IF EXISTS fk_ana_rol_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_def_tab DROP CONSTRAINT IF EXISTS fk_ana_rol_def_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_def_adm_tab DROP CONSTRAINT IF EXISTS fk_ana_rol_def_adm_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_pfl_utn_tab DROP CONSTRAINT IF EXISTS fk_ana_pfl_utn_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_ntf_tab DROP CONSTRAINT IF EXISTS fk_ana_ntf_utn;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_ntf_tab DROP CONSTRAINT IF EXISTS fk_ana_ntf_pfl;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_grp_tab DROP CONSTRAINT IF EXISTS fk_ana_grp_ide_ppo;
ALTER TABLE IF EXISTS ONLY zoon_entity.rag_cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_rag_ent_ide_ent;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_wid;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_rag_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_rag_rag;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_rag_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_rag_cpt;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_pad;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_lis_dto;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_ide_ent;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS fk_cpt_ent_frm_dto;
ALTER TABLE IF EXISTS ONLY zoon_configurator.dto_flt_tab DROP CONSTRAINT IF EXISTS fk_dto_flt_dto;
ALTER TABLE IF EXISTS ONLY zoon_configurator.dto_flt_tab DROP CONSTRAINT IF EXISTS fk_dto_flt_cfz;
ALTER TABLE IF EXISTS ONLY zoon_configurator.all_tmt_tab DROP CONSTRAINT IF EXISTS fk_all_tmt_ide_tmt;
ALTER TABLE IF EXISTS ONLY communicator.cda_inv_eml_tab DROP CONSTRAINT IF EXISTS fk_cda_inv_eml_ide_eml;
ALTER TABLE IF EXISTS ONLY communicator.all_eml_tab DROP CONSTRAINT IF EXISTS fk_all_eml_ide_eml;
DROP INDEX IF EXISTS zoon_user_manager.rol_def_adm_mnu_idx;
DROP INDEX IF EXISTS zoon_user_manager.prt_vsb_ent_idx3;
DROP INDEX IF EXISTS zoon_user_manager.prt_vsb_ent_idx2;
DROP INDEX IF EXISTS zoon_user_manager.prt_vsb_ent_idx;
DROP INDEX IF EXISTS zoon_user_manager.mnu_adm_usr_fav_idx3;
DROP INDEX IF EXISTS zoon_user_manager.mnu_adm_usr_fav_idx2;
DROP INDEX IF EXISTS zoon_user_manager.mnu_adm_usr_fav_idx;
DROP INDEX IF EXISTS zoon_user_manager.cfz_mnu_adm_idx2;
DROP INDEX IF EXISTS zoon_user_manager.cfz_mnu_adm_idx1;
DROP INDEX IF EXISTS zoon_user_manager.app_rol_idx3;
DROP INDEX IF EXISTS zoon_user_manager.app_rol_idx2;
DROP INDEX IF EXISTS zoon_user_manager.app_rol_idx;
DROP INDEX IF EXISTS zoon_user_manager.app_pfl_idx2;
DROP INDEX IF EXISTS zoon_user_manager.app_pfl_idx;
DROP INDEX IF EXISTS zoon_user_manager.app_idx5;
DROP INDEX IF EXISTS zoon_user_manager.app_idx4;
DROP INDEX IF EXISTS zoon_user_manager.app_idx3;
DROP INDEX IF EXISTS zoon_user_manager.app_idx2;
DROP INDEX IF EXISTS zoon_user_manager.app_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_onl_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_onl_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx5;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx4;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_utn_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_adm_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_adm_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_adm_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_rol_def_adm_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_ppo_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_ppo_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_pfl_utn_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_pfl_utn_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_pfl_utn_idx1;
DROP INDEX IF EXISTS zoon_user_manager.ana_pfl_utn_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_ntf_idx4;
DROP INDEX IF EXISTS zoon_user_manager.ana_ntf_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_ntf_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_ntf_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_grp_idx4;
DROP INDEX IF EXISTS zoon_user_manager.ana_grp_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_grp_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_grp_idx;
DROP INDEX IF EXISTS zoon_user_manager.ana_ent_app_idx3;
DROP INDEX IF EXISTS zoon_user_manager.ana_ent_app_idx2;
DROP INDEX IF EXISTS zoon_user_manager.ana_ent_app_idx;
DROP INDEX IF EXISTS zoon_entity.rag_cpt_ent_idx3;
DROP INDEX IF EXISTS zoon_entity.rag_cpt_ent_idx2;
DROP INDEX IF EXISTS zoon_entity.rag_cpt_ent_idx;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx7;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx6;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx5;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx4;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx3;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx2;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx1;
DROP INDEX IF EXISTS zoon_entity.cpt_ent_idx;
DROP INDEX IF EXISTS zoon_entity.cfz_lis_dto_idx;
DROP INDEX IF EXISTS zoon_entity.cfz_frm_dto_idx;
DROP INDEX IF EXISTS zoon_entity.ana_ent_idx3;
DROP INDEX IF EXISTS zoon_entity.ana_ent_idx2;
DROP INDEX IF EXISTS zoon_entity.ana_ent_idx;
DROP INDEX IF EXISTS zoon_configurator.dto_flt_idx2;
DROP INDEX IF EXISTS zoon_configurator.dto_flt_idx;
DROP INDEX IF EXISTS zoon_configurator.cfz_utn_idx;
DROP INDEX IF EXISTS zoon_configurator.cfz_sis_fwk_idx;
DROP INDEX IF EXISTS zoon_configurator.cfz_ser_eml_idx2;
DROP INDEX IF EXISTS zoon_configurator.cfz_ser_eml_idx1;
DROP INDEX IF EXISTS zoon_configurator.cfz_ser_eml_idx;
DROP INDEX IF EXISTS zoon_configurator.cfz_flt_idx3;
DROP INDEX IF EXISTS zoon_configurator.cfz_flt_idx2;
DROP INDEX IF EXISTS zoon_configurator.cfz_flt_idx;
DROP INDEX IF EXISTS zoon_configurator.ana_tmt_idx;
DROP INDEX IF EXISTS zoon_configurator.ana_dto_flt_idx1;
DROP INDEX IF EXISTS zoon_configurator.ana_dto_flt_idx;
DROP INDEX IF EXISTS zoon_configurator.all_tmt_idx;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx7;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx6;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx5;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx4;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx3;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx2;
DROP INDEX IF EXISTS log_manager.stc_log_utn_idx;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx7;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx6;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx5;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx4;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx3;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx2;
DROP INDEX IF EXISTS log_manager.stc_log_sis_idx;
DROP INDEX IF EXISTS log_manager.cfz_log_idx3;
DROP INDEX IF EXISTS log_manager.cfz_log_idx2;
DROP INDEX IF EXISTS log_manager.cfz_log_idx;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx7;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx6;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx5;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx4;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx3;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx2;
DROP INDEX IF EXISTS log_manager.ana_log_utn_idx;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx7;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx6;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx5;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx4;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx3;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx2;
DROP INDEX IF EXISTS log_manager.ana_log_sis_idx;
DROP INDEX IF EXISTS communicator.cda_inv_eml_idx1;
DROP INDEX IF EXISTS communicator.cda_inv_eml_idx;
DROP INDEX IF EXISTS communicator.ana_eml_idx;
DROP INDEX IF EXISTS communicator.all_eml_idx;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.user_login DROP CONSTRAINT IF EXISTS user_login_pkey;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_utn_onl_tab DROP CONSTRAINT IF EXISTS unique_ana_utn_onl_tab;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.rol_def_adm_mnu_tab DROP CONSTRAINT IF EXISTS rol_def_adm_mnu_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.prt_vsb_ent_tab DROP CONSTRAINT IF EXISTS prt_vsb_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.mnu_adm_usr_fav DROP CONSTRAINT IF EXISTS mnu_adm_usr_fav_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.cfz_mnu_adm_tab DROP CONSTRAINT IF EXISTS cfz_mnu_adm_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_rol_tab DROP CONSTRAINT IF EXISTS app_rol_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_tab DROP CONSTRAINT IF EXISTS app_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_pfl_tab DROP CONSTRAINT IF EXISTS app_pfl_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.app_ent_tab DROP CONSTRAINT IF EXISTS app_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_utn_tab DROP CONSTRAINT IF EXISTS ana_utn_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_utn_onl_tab DROP CONSTRAINT IF EXISTS ana_utn_onl_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_tab DROP CONSTRAINT IF EXISTS ana_rol_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_def_tab DROP CONSTRAINT IF EXISTS ana_rol_def_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_rol_def_adm_tab DROP CONSTRAINT IF EXISTS ana_rol_def_adm_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_ppo_tab DROP CONSTRAINT IF EXISTS ana_ppo_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_pfl_utn_tab DROP CONSTRAINT IF EXISTS ana_pfl_utn_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_ntf_tab DROP CONSTRAINT IF EXISTS ana_ntf_pk;
ALTER TABLE IF EXISTS ONLY zoon_user_manager.ana_grp_tab DROP CONSTRAINT IF EXISTS ana_grp_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.wid_cpt_ent_tab DROP CONSTRAINT IF EXISTS wid_cpt_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.rag_cpt_ent_tab DROP CONSTRAINT IF EXISTS rag_cpt_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_rag_tab DROP CONSTRAINT IF EXISTS cpt_ent_rag_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.cpt_ent_tab DROP CONSTRAINT IF EXISTS cpt_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.cfz_lis_dto_tab DROP CONSTRAINT IF EXISTS cfz_lis_dto_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.cfz_frm_dto_tab DROP CONSTRAINT IF EXISTS cfz_frm_dto_pk;
ALTER TABLE IF EXISTS ONLY zoon_entity.ana_ent_tab DROP CONSTRAINT IF EXISTS ana_ent_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.dto_flt_tab DROP CONSTRAINT IF EXISTS dto_flt_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.cfz_utn_tab DROP CONSTRAINT IF EXISTS cfz_utn_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.cfz_sis_fwk_tab DROP CONSTRAINT IF EXISTS cfz_sis_fwk_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.cfz_ser_eml_tab DROP CONSTRAINT IF EXISTS cfz_ser_eml_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.cfz_flt_tab DROP CONSTRAINT IF EXISTS cfz_flt_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.ana_tmt_tab DROP CONSTRAINT IF EXISTS ana_tmt_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.ana_dto_flt_tab DROP CONSTRAINT IF EXISTS ana_dto_flt_pk;
ALTER TABLE IF EXISTS ONLY zoon_configurator.all_tmt_tab DROP CONSTRAINT IF EXISTS all_tmt_pk;
ALTER TABLE IF EXISTS ONLY zoon_client.user_login DROP CONSTRAINT IF EXISTS user_login_pkey;
ALTER TABLE IF EXISTS ONLY public.databasechangeloglock DROP CONSTRAINT IF EXISTS databasechangeloglock_pkey;
ALTER TABLE IF EXISTS ONLY log_manager.stc_log_utn_tab DROP CONSTRAINT IF EXISTS stc_log_utn_pk;
ALTER TABLE IF EXISTS ONLY log_manager.stc_log_sis_tab DROP CONSTRAINT IF EXISTS stc_log_sis_pk;
ALTER TABLE IF EXISTS ONLY log_manager.cfz_log_tab DROP CONSTRAINT IF EXISTS cfz_log_pk;
ALTER TABLE IF EXISTS ONLY log_manager.ana_log_utn_tab DROP CONSTRAINT IF EXISTS ana_log_utn_pk;
ALTER TABLE IF EXISTS ONLY log_manager.ana_log_sis_tab DROP CONSTRAINT IF EXISTS ana_log_sis_pk;
ALTER TABLE IF EXISTS ONLY communicator.cda_inv_eml_tab DROP CONSTRAINT IF EXISTS cda_inv_eml_pk;
ALTER TABLE IF EXISTS ONLY communicator.ana_eml_tab DROP CONSTRAINT IF EXISTS ana_eml_pk;
ALTER TABLE IF EXISTS ONLY communicator.all_eml_tab DROP CONSTRAINT IF EXISTS all_eml_pk;
DROP TABLE IF EXISTS zoon_user_manager.user_login;
DROP TABLE IF EXISTS zoon_user_manager.rol_def_adm_mnu_tab;
DROP TABLE IF EXISTS zoon_user_manager.prt_vsb_ent_tab;
DROP TABLE IF EXISTS zoon_user_manager.mnu_adm_usr_fav;
DROP TABLE IF EXISTS zoon_user_manager.cfz_mnu_adm_tab;
DROP TABLE IF EXISTS zoon_user_manager.app_tab;
DROP TABLE IF EXISTS zoon_user_manager.app_rol_tab;
DROP TABLE IF EXISTS zoon_user_manager.app_pfl_tab;
DROP TABLE IF EXISTS zoon_user_manager.app_ent_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_utn_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_utn_onl_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_rol_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_rol_def_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_rol_def_adm_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_ppo_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_pfl_utn_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_ntf_tab;
DROP TABLE IF EXISTS zoon_user_manager.ana_grp_tab;
DROP TABLE IF EXISTS zoon_entity.wid_cpt_ent_tab;
DROP TABLE IF EXISTS zoon_entity.rag_cpt_ent_tab;
DROP TABLE IF EXISTS zoon_entity.cpt_ent_tab;
DROP TABLE IF EXISTS zoon_entity.cpt_ent_rag_tab;
DROP TABLE IF EXISTS zoon_entity.cfz_lis_dto_tab;
DROP TABLE IF EXISTS zoon_entity.cfz_frm_dto_tab;
DROP TABLE IF EXISTS zoon_entity.ana_ent_tab;
DROP TABLE IF EXISTS zoon_configurator.dto_flt_tab;
DROP TABLE IF EXISTS zoon_configurator.cfz_utn_tab;
DROP TABLE IF EXISTS zoon_configurator.cfz_sis_fwk_tab;
DROP TABLE IF EXISTS zoon_configurator.cfz_ser_eml_tab;
DROP TABLE IF EXISTS zoon_configurator.cfz_flt_tab;
DROP TABLE IF EXISTS zoon_configurator.ana_tmt_tab;
DROP TABLE IF EXISTS zoon_configurator.ana_dto_flt_tab;
DROP TABLE IF EXISTS zoon_configurator.all_tmt_tab;
DROP TABLE IF EXISTS zoon_client.user_login;
DROP TABLE IF EXISTS public.databasechangeloglock;
DROP TABLE IF EXISTS public.databasechangelog;
DROP TABLE IF EXISTS log_manager.stc_log_utn_tab;
DROP TABLE IF EXISTS log_manager.stc_log_sis_tab;
DROP TABLE IF EXISTS log_manager.cfz_log_tab;
DROP TABLE IF EXISTS log_manager.ana_log_utn_tab;
DROP TABLE IF EXISTS log_manager.ana_log_sis_tab;
DROP TABLE IF EXISTS communicator.cda_inv_eml_tab;
DROP TABLE IF EXISTS communicator.ana_eml_tab;
DROP TABLE IF EXISTS communicator.all_eml_tab;
DROP SCHEMA IF EXISTS zoon_user_manager;
DROP SCHEMA IF EXISTS zoon_entity;
DROP SCHEMA IF EXISTS zoon_configurator;
DROP SCHEMA IF EXISTS zoon_client;
DROP SCHEMA IF EXISTS log_manager;
DROP SCHEMA IF EXISTS communicator;
--
-- Name: communicator; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA communicator;


ALTER SCHEMA communicator OWNER TO postgres;

--
-- Name: log_manager; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA log_manager;


ALTER SCHEMA log_manager OWNER TO postgres;

--
-- Name: zoon_client; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA zoon_client;


ALTER SCHEMA zoon_client OWNER TO postgres;

--
-- Name: zoon_configurator; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA zoon_configurator;


ALTER SCHEMA zoon_configurator OWNER TO postgres;

--
-- Name: zoon_entity; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA zoon_entity;


ALTER SCHEMA zoon_entity OWNER TO postgres;

--
-- Name: zoon_user_manager; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA zoon_user_manager;


ALTER SCHEMA zoon_user_manager OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: all_eml_tab; Type: TABLE; Schema: communicator; Owner: postgres
--

CREATE TABLE communicator.all_eml_tab (
    ide_all_eml integer NOT NULL,
    nom_all character varying(250) NOT NULL,
    fil_all bytea NOT NULL,
    ide_eml integer NOT NULL
);


ALTER TABLE communicator.all_eml_tab OWNER TO postgres;

--
-- Name: all_eml_tab_ide_all_eml_seq; Type: SEQUENCE; Schema: communicator; Owner: postgres
--

ALTER TABLE communicator.all_eml_tab ALTER COLUMN ide_all_eml ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME communicator.all_eml_tab_ide_all_eml_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_eml_tab; Type: TABLE; Schema: communicator; Owner: postgres
--

CREATE TABLE communicator.ana_eml_tab (
    ide_eml integer NOT NULL,
    dsi_eml character varying(2000) NOT NULL,
    ogg_eml character varying(1000) NOT NULL,
    crp_eml text NOT NULL,
    tpl_inv character varying(10) NOT NULL,
    tms_inv timestamp without time zone
);


ALTER TABLE communicator.ana_eml_tab OWNER TO postgres;

--
-- Name: ana_eml_tab_ide_eml_seq; Type: SEQUENCE; Schema: communicator; Owner: postgres
--

ALTER TABLE communicator.ana_eml_tab ALTER COLUMN ide_eml ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME communicator.ana_eml_tab_ide_eml_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cda_inv_eml_tab; Type: TABLE; Schema: communicator; Owner: postgres
--

CREATE TABLE communicator.cda_inv_eml_tab (
    ide_cda_inv_eml integer NOT NULL,
    sis character varying(100) NOT NULL,
    ide_eml integer NOT NULL,
    nom_tmt character varying(100),
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    tms_inv timestamp without time zone DEFAULT now() NOT NULL,
    flg_tls character(1) DEFAULT '0'::bpchar NOT NULL,
    idz_eml_mit character varying(250) NOT NULL,
    tpl_srv_usc character varying(10) DEFAULT 'SMTP'::character varying NOT NULL,
    idz_nom_srv_usc character varying(100) NOT NULL,
    prt_srv_usc character varying(10),
    usd_utn character varying(250),
    pwd_utn character varying(250)
);


ALTER TABLE communicator.cda_inv_eml_tab OWNER TO postgres;

--
-- Name: cda_inv_eml_tab_ide_cda_inv_eml_seq; Type: SEQUENCE; Schema: communicator; Owner: postgres
--

ALTER TABLE communicator.cda_inv_eml_tab ALTER COLUMN ide_cda_inv_eml ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME communicator.cda_inv_eml_tab_ide_cda_inv_eml_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_log_sis_tab; Type: TABLE; Schema: log_manager; Owner: postgres
--

CREATE TABLE log_manager.ana_log_sis_tab (
    ide_log_sis integer NOT NULL,
    sis character varying(100) NOT NULL,
    ide_ppo integer,
    ide_pfl_utn integer,
    usd character varying(500) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    liv character varying(10) DEFAULT 'INFO'::character varying NOT NULL,
    flg_eli character(1) DEFAULT '0'::bpchar NOT NULL,
    ati_mul_lng text NOT NULL,
    des_mul_lng text NOT NULL,
    ide_app_col character varying(500),
    dto_agi text
);


ALTER TABLE log_manager.ana_log_sis_tab OWNER TO postgres;

--
-- Name: ana_log_sis_tab_ide_log_sis_seq; Type: SEQUENCE; Schema: log_manager; Owner: postgres
--

ALTER TABLE log_manager.ana_log_sis_tab ALTER COLUMN ide_log_sis ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME log_manager.ana_log_sis_tab_ide_log_sis_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_log_utn_tab; Type: TABLE; Schema: log_manager; Owner: postgres
--

CREATE TABLE log_manager.ana_log_utn_tab (
    ide_log_utn integer NOT NULL,
    sis character varying(100) NOT NULL,
    ide_ppo integer,
    ide_pfl_utn integer,
    usd character varying(500) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    liv character varying(10) DEFAULT 'INFO'::character varying NOT NULL,
    flg_eli character(1) DEFAULT '0'::bpchar NOT NULL,
    ati_mul_lng text NOT NULL,
    des_mul_lng text NOT NULL,
    ide_app_col character varying(500),
    dto_agi text,
    dto_agi_mul_lng text,
    utn_dto_agi text,
    utn_dto_agi_mul_lng text
);


ALTER TABLE log_manager.ana_log_utn_tab OWNER TO postgres;

--
-- Name: ana_log_utn_tab_ide_log_utn_seq; Type: SEQUENCE; Schema: log_manager; Owner: postgres
--

ALTER TABLE log_manager.ana_log_utn_tab ALTER COLUMN ide_log_utn ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME log_manager.ana_log_utn_tab_ide_log_utn_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_log_tab; Type: TABLE; Schema: log_manager; Owner: postgres
--

CREATE TABLE log_manager.cfz_log_tab (
    ide_cfz_log integer NOT NULL,
    ide_ppo integer,
    sis character varying(100) NOT NULL,
    tpl character varying(10) DEFAULT 'SYSTEM'::character varying NOT NULL,
    flg_att_ifm character(1) DEFAULT '1'::bpchar NOT NULL,
    flg_att_war character(1) DEFAULT '1'::bpchar NOT NULL,
    flg_att_ero character(1) DEFAULT '1'::bpchar NOT NULL,
    flg_att_cri character(1) DEFAULT '1'::bpchar NOT NULL,
    stc_qta integer DEFAULT 1 NOT NULL
);


ALTER TABLE log_manager.cfz_log_tab OWNER TO postgres;

--
-- Name: cfz_log_tab_ide_cfz_log_seq; Type: SEQUENCE; Schema: log_manager; Owner: postgres
--

ALTER TABLE log_manager.cfz_log_tab ALTER COLUMN ide_cfz_log ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME log_manager.cfz_log_tab_ide_cfz_log_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: stc_log_sis_tab; Type: TABLE; Schema: log_manager; Owner: postgres
--

CREATE TABLE log_manager.stc_log_sis_tab (
    ide_stc_log_sis integer NOT NULL,
    sis character varying(100) NOT NULL,
    ide_ppo integer,
    ide_pfl_utn integer,
    usd character varying(500) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    liv character varying(10) DEFAULT 'INFO'::character varying NOT NULL,
    flg_eli character(1) DEFAULT '0'::bpchar NOT NULL,
    ati_mul_lng text NOT NULL,
    des_mul_lng text NOT NULL,
    ide_app_col character varying(500),
    dto_agi text
);


ALTER TABLE log_manager.stc_log_sis_tab OWNER TO postgres;

--
-- Name: stc_log_sis_tab_ide_stc_log_sis_seq; Type: SEQUENCE; Schema: log_manager; Owner: postgres
--

ALTER TABLE log_manager.stc_log_sis_tab ALTER COLUMN ide_stc_log_sis ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME log_manager.stc_log_sis_tab_ide_stc_log_sis_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: stc_log_utn_tab; Type: TABLE; Schema: log_manager; Owner: postgres
--

CREATE TABLE log_manager.stc_log_utn_tab (
    ide_stc_log_utn integer NOT NULL,
    sis character varying(100) NOT NULL,
    ide_ppo integer,
    ide_pfl_utn integer,
    usd character varying(500) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    liv character varying(10) DEFAULT 'INFO'::character varying NOT NULL,
    flg_eli character(1) DEFAULT '0'::bpchar NOT NULL,
    ati_mul_lng text NOT NULL,
    des_mul_lng text NOT NULL,
    ide_app_col character varying(500),
    dto_agi text,
    dto_agi_mul_lng text,
    utn_dto_agi text,
    utn_dto_agi_mul_lng text
);


ALTER TABLE log_manager.stc_log_utn_tab OWNER TO postgres;

--
-- Name: stc_log_utn_tab_ide_stc_log_utn_seq; Type: SEQUENCE; Schema: log_manager; Owner: postgres
--

ALTER TABLE log_manager.stc_log_utn_tab ALTER COLUMN ide_stc_log_utn ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME log_manager.stc_log_utn_tab_ide_stc_log_utn_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: databasechangelog; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.databasechangelog (
    id character varying(255) NOT NULL,
    author character varying(255) NOT NULL,
    filename character varying(255) NOT NULL,
    dateexecuted timestamp without time zone NOT NULL,
    orderexecuted integer NOT NULL,
    exectype character varying(10) NOT NULL,
    md5sum character varying(35),
    description character varying(255),
    comments character varying(255),
    tag character varying(255),
    liquibase character varying(20),
    contexts character varying(255),
    labels character varying(255),
    deployment_id character varying(10)
);


ALTER TABLE public.databasechangelog OWNER TO postgres;

--
-- Name: databasechangeloglock; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.databasechangeloglock (
    id integer NOT NULL,
    locked boolean NOT NULL,
    lockgranted timestamp without time zone,
    lockedby character varying(255)
);


ALTER TABLE public.databasechangeloglock OWNER TO postgres;

--
-- Name: user_login; Type: TABLE; Schema: zoon_client; Owner: postgres
--

CREATE TABLE zoon_client.user_login (
    id uuid NOT NULL,
    user_id character varying(255) NOT NULL,
    username character varying(255) NOT NULL,
    login_at timestamp with time zone NOT NULL
);


ALTER TABLE zoon_client.user_login OWNER TO postgres;

--
-- Name: all_tmt_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.all_tmt_tab (
    ide_all_tmt integer NOT NULL,
    nom_all character varying(250) NOT NULL,
    fil_all bytea NOT NULL,
    ide_tmt integer NOT NULL
);


ALTER TABLE zoon_configurator.all_tmt_tab OWNER TO postgres;

--
-- Name: all_tmt_tab_ide_all_tmt_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.all_tmt_tab ALTER COLUMN ide_all_tmt ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.all_tmt_tab_ide_all_tmt_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_dto_flt_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.ana_dto_flt_tab (
    ide_dto_flt integer NOT NULL,
    key character varying(10) NOT NULL,
    lbl_flt_mul_lng text NOT NULL,
    flg_att character(1) DEFAULT '1'::bpchar NOT NULL,
    flg_sel character(1) DEFAULT '0'::bpchar NOT NULL,
    rsql text
);


ALTER TABLE zoon_configurator.ana_dto_flt_tab OWNER TO postgres;

--
-- Name: ana_dto_flt_tab_ide_dto_flt_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.ana_dto_flt_tab ALTER COLUMN ide_dto_flt ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.ana_dto_flt_tab_ide_dto_flt_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_tmt_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.ana_tmt_tab (
    ide_tmt integer NOT NULL,
    ide_ppo integer,
    nom_tmt character varying(100) NOT NULL,
    flg_att character(1) DEFAULT '1'::bpchar NOT NULL,
    tmt text NOT NULL,
    lng_tmt character varying(2) NOT NULL,
    ogg_tmt character varying(1000) NOT NULL
);


ALTER TABLE zoon_configurator.ana_tmt_tab OWNER TO postgres;

--
-- Name: ana_tmt_tab_ide_tmt_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.ana_tmt_tab ALTER COLUMN ide_tmt ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.ana_tmt_tab_ide_tmt_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_flt_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.cfz_flt_tab (
    ide_cfz_flt integer NOT NULL,
    ide_ppo integer,
    nom_flt character varying(100) NOT NULL,
    lbl_mul_lng text NOT NULL,
    flg_rag character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_att character(1) DEFAULT '0'::bpchar NOT NULL,
    tpl character varying(20) NOT NULL,
    ord_vsb integer NOT NULL,
    rsql text
);


ALTER TABLE zoon_configurator.cfz_flt_tab OWNER TO postgres;

--
-- Name: cfz_flt_tab_ide_cfz_flt_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.cfz_flt_tab ALTER COLUMN ide_cfz_flt ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.cfz_flt_tab_ide_cfz_flt_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_ser_eml_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.cfz_ser_eml_tab (
    ide_cfz_ser_eml integer NOT NULL,
    ide_ppo integer,
    tpl_cfz character varying(100) DEFAULT 'ALL'::character varying NOT NULL,
    tpl_inv_cfz character varying(10) DEFAULT 'ALL'::character varying NOT NULL,
    flg_tls character(1) DEFAULT '0'::bpchar NOT NULL,
    idz_eml_mit character varying(250) NOT NULL,
    tpl_srv_usc character varying(10) DEFAULT 'SMTP'::character varying NOT NULL,
    idz_nom_srv_usc character varying(100) NOT NULL,
    prt_srv_usc character varying(10),
    usd_utn character varying(250),
    pwd_utn character varying(250),
    flg_att character(1) DEFAULT '1'::bpchar NOT NULL
);


ALTER TABLE zoon_configurator.cfz_ser_eml_tab OWNER TO postgres;

--
-- Name: cfz_ser_eml_tab_ide_cfz_ser_eml_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.cfz_ser_eml_tab ALTER COLUMN ide_cfz_ser_eml ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.cfz_ser_eml_tab_ide_cfz_ser_eml_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_sis_fwk_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.cfz_sis_fwk_tab (
    ide_cfz_sis_fwk integer NOT NULL,
    ide_ppo integer NOT NULL,
    idz_nom_srv character varying(100) NOT NULL,
    prt_srv character varying(10) NOT NULL,
    url_web character varying(100) NOT NULL,
    url_dom character varying(100) NOT NULL,
    usd_utn_adm character varying(250) NOT NULL,
    pwd_utn_adm character varying(250) NOT NULL
);


ALTER TABLE zoon_configurator.cfz_sis_fwk_tab OWNER TO postgres;

--
-- Name: cfz_sis_fwk_tab_ide_cfz_sis_fwk_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.cfz_sis_fwk_tab ALTER COLUMN ide_cfz_sis_fwk ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.cfz_sis_fwk_tab_ide_cfz_sis_fwk_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_utn_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.cfz_utn_tab (
    ide_cfz_utn integer NOT NULL,
    ide_utn integer NOT NULL,
    ntf_qta_max integer NOT NULL,
    ntf_qta_vld integer NOT NULL,
    lng_app character varying(2) NOT NULL
);


ALTER TABLE zoon_configurator.cfz_utn_tab OWNER TO postgres;

--
-- Name: cfz_utn_tab_ide_cfz_utn_seq; Type: SEQUENCE; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE zoon_configurator.cfz_utn_tab ALTER COLUMN ide_cfz_utn ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_configurator.cfz_utn_tab_ide_cfz_utn_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: dto_flt_tab; Type: TABLE; Schema: zoon_configurator; Owner: postgres
--

CREATE TABLE zoon_configurator.dto_flt_tab (
    ide_cfz_flt integer NOT NULL,
    ide_dto_flt integer NOT NULL
);


ALTER TABLE zoon_configurator.dto_flt_tab OWNER TO postgres;

--
-- Name: ana_ent_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.ana_ent_tab (
    ide_ent integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid_ent character varying(50),
    con_jcr_uuid character varying(50),
    flg_ver character(1) DEFAULT '0'::bpchar NOT NULL,
    jcr_nom_ent character varying(100),
    lbl_ent_mul_lng text NOT NULL,
    pth_ent character varying(100) NOT NULL,
    ent_cle character varying(10) NOT NULL,
    ent_ico character varying(50) NOT NULL,
    tit_ent_mul_lng text NOT NULL,
    sti_ent_mul_lng text,
    pma_crm_cod text,
    tpl_ent character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_cre character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_flt_utz character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_flt_nst character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_flt_ape character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_fav character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_mul_sel character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_ent character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_azn character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_rcc character(1) DEFAULT '0'::bpchar NOT NULL
);


ALTER TABLE zoon_entity.ana_ent_tab OWNER TO postgres;

--
-- Name: ana_ent_tab_ide_ent_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.ana_ent_tab ALTER COLUMN ide_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.ana_ent_tab_ide_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_frm_dto_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.cfz_frm_dto_tab (
    ide_cfz_frm_dto integer NOT NULL,
    ord_vsb integer NOT NULL,
    tpl character varying(100) NOT NULL,
    cls character varying(1000),
    lbl_mul_lng text,
    plh_mul_lng text,
    cab_eve_cod text,
    flg_val_lis character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_agi_azn character(1) DEFAULT '0'::bpchar NOT NULL,
    vdz character varying(1000),
    dto_agi character varying(1000)
);


ALTER TABLE zoon_entity.cfz_frm_dto_tab OWNER TO postgres;

--
-- Name: cfz_frm_dto_tab_ide_cfz_frm_dto_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.cfz_frm_dto_tab ALTER COLUMN ide_cfz_frm_dto ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.cfz_frm_dto_tab_ide_cfz_frm_dto_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_lis_dto_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.cfz_lis_dto_tab (
    ide_cfz_lis_dto integer NOT NULL,
    ord_vsb integer NOT NULL,
    tpl character varying(100) NOT NULL,
    flg_ord character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_vsb character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_nst character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_ent_tab character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_ref_tab character(1) DEFAULT '0'::bpchar NOT NULL,
    lbl_mul_lng text,
    stl character varying(1000) DEFAULT 'min-width: 100px;'::character varying NOT NULL,
    pos_fss character varying(50)
);


ALTER TABLE zoon_entity.cfz_lis_dto_tab OWNER TO postgres;

--
-- Name: cfz_lis_dto_tab_ide_cfz_lis_dto_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.cfz_lis_dto_tab ALTER COLUMN ide_cfz_lis_dto ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.cfz_lis_dto_tab_ide_cfz_lis_dto_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cpt_ent_rag_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.cpt_ent_rag_tab (
    ide_rag_cpt_ent integer NOT NULL,
    ide_cpt_ent integer NOT NULL
);


ALTER TABLE zoon_entity.cpt_ent_rag_tab OWNER TO postgres;

--
-- Name: cpt_ent_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.cpt_ent_tab (
    ide_cpt_ent integer NOT NULL,
    ide_ent integer NOT NULL,
    ord_vsb integer NOT NULL,
    jcr_nom_cpt_ent character varying(100) NOT NULL,
    lbl_mul_lng text NOT NULL,
    tpl_cpt character varying(100),
    flt text,
    tpl character varying(100),
    max_mul integer NOT NULL,
    flg_dto_rif character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_rcc character(1) DEFAULT '0'::bpchar NOT NULL,
    ide_cfz_lis_dto integer,
    ide_cfz_frm_dto integer,
    ide_wid_cpt_ent integer,
    ide_cpt_ent_pad integer
);


ALTER TABLE zoon_entity.cpt_ent_tab OWNER TO postgres;

--
-- Name: cpt_ent_tab_ide_cpt_ent_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.cpt_ent_tab ALTER COLUMN ide_cpt_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.cpt_ent_tab_ide_cpt_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: rag_cpt_ent_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.rag_cpt_ent_tab (
    ide_rag_cpt_ent integer NOT NULL,
    ide_ent integer NOT NULL,
    ord_vsb integer NOT NULL,
    jcr_nom_rag_ent character varying(50) NOT NULL,
    lbl_rag_mul_lng text NOT NULL
);


ALTER TABLE zoon_entity.rag_cpt_ent_tab OWNER TO postgres;

--
-- Name: rag_cpt_ent_tab_ide_rag_cpt_ent_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.rag_cpt_ent_tab ALTER COLUMN ide_rag_cpt_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.rag_cpt_ent_tab_ide_rag_cpt_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: wid_cpt_ent_tab; Type: TABLE; Schema: zoon_entity; Owner: postgres
--

CREATE TABLE zoon_entity.wid_cpt_ent_tab (
    ide_wid_cpt_ent integer NOT NULL,
    tpl character varying(100) NOT NULL,
    dis_val_tpl character varying(100),
    dis_val_tso text,
    max_lun integer,
    dcm_num integer,
    min_val integer,
    max_val integer,
    rig integer,
    col integer,
    htm_tso_ctl character varying(5000),
    min_que_lun_atm integer,
    dat_ptn character varying(10),
    map_alt integer,
    cst_mar_ico_url character varying(10),
    flg_att_pth_mar character(1)
);


ALTER TABLE zoon_entity.wid_cpt_ent_tab OWNER TO postgres;

--
-- Name: wid_cpt_ent_tab_ide_wid_cpt_ent_seq; Type: SEQUENCE; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE zoon_entity.wid_cpt_ent_tab ALTER COLUMN ide_wid_cpt_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_entity.wid_cpt_ent_tab_ide_wid_cpt_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_grp_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_grp_tab (
    ide_grp integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.ana_grp_tab OWNER TO postgres;

--
-- Name: ana_grp_tab_ide_grp_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_grp_tab ALTER COLUMN ide_grp ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_grp_tab_ide_grp_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_ntf_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_ntf_tab (
    ide_ntf integer NOT NULL,
    ide_utn_cre_ntf integer NOT NULL,
    ide_pfl_utn integer NOT NULL,
    msg_ntf character varying(1000) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    flg_ltt character(1) DEFAULT '0'::bpchar NOT NULL,
    jcr_uuid_ite character varying(50),
    tit_ite character varying(1000),
    jcr_nom_ent character varying(1000),
    ent_cle character varying(10),
    jcr_nom_ent_mul_lng text
);


ALTER TABLE zoon_user_manager.ana_ntf_tab OWNER TO postgres;

--
-- Name: ana_ntf_tab_ide_ntf_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_ntf_tab ALTER COLUMN ide_ntf ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_ntf_tab_ide_ntf_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_pfl_utn_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_pfl_utn_tab (
    ide_pfl_utn integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.ana_pfl_utn_tab OWNER TO postgres;

--
-- Name: ana_pfl_utn_tab_ide_pfl_utn_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_pfl_utn_tab ALTER COLUMN ide_pfl_utn ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_pfl_utn_tab_ide_pfl_utn_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_ppo_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_ppo_tab (
    ide_ppo integer NOT NULL,
    nom_ppo character varying(250) NOT NULL,
    idz_ppo character varying(250),
    num_tel character varying(20),
    idz_eml character varying(250) NOT NULL,
    idz_pec character varying(250),
    sit_web character varying(250),
    ref_nom character varying(250) NOT NULL,
    ref_num_tel character varying(20),
    ref_num_cel character varying(20),
    ref_idz_eml character varying(250),
    flg_att character(1) DEFAULT '0'::bpchar NOT NULL,
    ref_nom_int character varying(250) NOT NULL,
    blb_fil_img text
);


ALTER TABLE zoon_user_manager.ana_ppo_tab OWNER TO postgres;

--
-- Name: ana_ppo_tab_ide_ppo_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_ppo_tab ALTER COLUMN ide_ppo ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_ppo_tab_ide_ppo_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_rol_def_adm_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_rol_def_adm_tab (
    ide_rol_def_adm integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.ana_rol_def_adm_tab OWNER TO postgres;

--
-- Name: ana_rol_def_adm_tab_ide_rol_def_adm_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_rol_def_adm_tab ALTER COLUMN ide_rol_def_adm ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_rol_def_adm_tab_ide_rol_def_adm_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_rol_def_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_rol_def_tab (
    ide_rol_def integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.ana_rol_def_tab OWNER TO postgres;

--
-- Name: ana_rol_def_tab_ide_rol_def_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_rol_def_tab ALTER COLUMN ide_rol_def ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_rol_def_tab_ide_rol_def_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_rol_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_rol_tab (
    ide_rol integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.ana_rol_tab OWNER TO postgres;

--
-- Name: ana_rol_tab_ide_rol_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_rol_tab ALTER COLUMN ide_rol ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_rol_tab_ide_rol_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_utn_onl_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_utn_onl_tab (
    ide_utn_onl integer NOT NULL,
    ide_utn integer NOT NULL,
    unc_key character varying(15) NOT NULL,
    sis character varying(40) NOT NULL,
    tms_ace timestamp without time zone DEFAULT now() NOT NULL,
    jcr_tkn text NOT NULL,
    tkn text NOT NULL
);


ALTER TABLE zoon_user_manager.ana_utn_onl_tab OWNER TO postgres;

--
-- Name: ana_utn_onl_tab_ide_utn_onl_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_utn_onl_tab ALTER COLUMN ide_utn_onl ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_utn_onl_tab_ide_utn_onl_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: ana_utn_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.ana_utn_tab (
    ide_utn integer NOT NULL,
    ide_ppo integer NOT NULL,
    jcr_uuid character varying(50) NOT NULL,
    usd_utn character varying(500) NOT NULL,
    idz_eml character varying(500) NOT NULL,
    blb_fil_img text,
    nom_fil_img character varying(500),
    ets_fil_img character varying(10),
    ses_crm character varying(50),
    pwd_hash character varying(72)
);


ALTER TABLE zoon_user_manager.ana_utn_tab OWNER TO postgres;

--
-- Name: ana_utn_tab_ide_utn_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.ana_utn_tab ALTER COLUMN ide_utn ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.ana_utn_tab_ide_utn_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: app_ent_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.app_ent_tab (
    ide_app_ent integer NOT NULL,
    jcr_nom_ent character varying(1000),
    ord integer NOT NULL,
    ide_app integer NOT NULL,
    ide_pfl_utn integer
);


ALTER TABLE zoon_user_manager.app_ent_tab OWNER TO postgres;

--
-- Name: app_ent_tab_ide_app_ent_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.app_ent_tab ALTER COLUMN ide_app_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.app_ent_tab_ide_app_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: app_pfl_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.app_pfl_tab (
    ide_app_pfl integer NOT NULL,
    ide_pfl integer NOT NULL,
    ide_app_default integer,
    ide_app_last_open integer
);


ALTER TABLE zoon_user_manager.app_pfl_tab OWNER TO postgres;

--
-- Name: app_pfl_tab_ide_app_pfl_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.app_pfl_tab ALTER COLUMN ide_app_pfl ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.app_pfl_tab_ide_app_pfl_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: app_rol_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.app_rol_tab (
    ide_app_rol integer NOT NULL,
    ide_app integer NOT NULL,
    ide_rol integer NOT NULL
);


ALTER TABLE zoon_user_manager.app_rol_tab OWNER TO postgres;

--
-- Name: app_rol_tab_ide_app_rol_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.app_rol_tab ALTER COLUMN ide_app_rol ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.app_rol_tab_ide_app_rol_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: app_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.app_tab (
    ide_app integer NOT NULL,
    ide_ppo integer NOT NULL,
    nom_app_mul_lng character varying(100) NOT NULL,
    des_app_mul_lng text NOT NULL,
    cle character varying(10),
    img text,
    cod character varying(50) NOT NULL,
    tms_cre timestamp without time zone DEFAULT now() NOT NULL,
    tms_ult_mod_app timestamp without time zone DEFAULT now() NOT NULL,
    ide_utn_cre_app integer,
    ide_utn_ult_mod_app integer
);


ALTER TABLE zoon_user_manager.app_tab OWNER TO postgres;

--
-- Name: app_tab_ide_app_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.app_tab ALTER COLUMN ide_app ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.app_tab_ide_app_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cfz_mnu_adm_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.cfz_mnu_adm_tab (
    ide_mnu_adm integer NOT NULL,
    ide_mnu_adm_pad integer,
    ico character varying(59),
    flg_esr_pth character(1) DEFAULT '0'::bpchar NOT NULL,
    flg_fss character(1) DEFAULT '0'::bpchar NOT NULL,
    pth character varying(1000),
    ord_vsb integer NOT NULL,
    key character varying(50) NOT NULL,
    cls character varying(100),
    lbl_mul_lng text NOT NULL
);


ALTER TABLE zoon_user_manager.cfz_mnu_adm_tab OWNER TO postgres;

--
-- Name: cfz_mnu_adm_tab_ide_mnu_adm_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.cfz_mnu_adm_tab ALTER COLUMN ide_mnu_adm ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.cfz_mnu_adm_tab_ide_mnu_adm_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: mnu_adm_usr_fav; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.mnu_adm_usr_fav (
    ide_mnu_adm_usr_fav integer NOT NULL,
    ide_usr integer NOT NULL,
    ide_cfz_mnu_adm integer NOT NULL
);


ALTER TABLE zoon_user_manager.mnu_adm_usr_fav OWNER TO postgres;

--
-- Name: mnu_adm_usr_fav_ide_mnu_adm_usr_fav_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.mnu_adm_usr_fav ALTER COLUMN ide_mnu_adm_usr_fav ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.mnu_adm_usr_fav_ide_mnu_adm_usr_fav_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: prt_vsb_ent_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.prt_vsb_ent_tab (
    ide_prt_vsb_ent integer NOT NULL,
    ide_pfl_utn integer,
    jcr_nom_ent character varying(1000),
    jcr_nom_prt_ent character varying(100) NOT NULL,
    jcr_nom_prt_ent_pad character varying(100),
    ses_crm character varying(50)
);


ALTER TABLE zoon_user_manager.prt_vsb_ent_tab OWNER TO postgres;

--
-- Name: prt_vsb_ent_tab_ide_prt_vsb_ent_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.prt_vsb_ent_tab ALTER COLUMN ide_prt_vsb_ent ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.prt_vsb_ent_tab_ide_prt_vsb_ent_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: rol_def_adm_mnu_tab; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.rol_def_adm_mnu_tab (
    ide_rol_def_adm_mnu integer NOT NULL,
    ide_mnu_adm integer NOT NULL,
    ide_rol_def_adm integer NOT NULL
);


ALTER TABLE zoon_user_manager.rol_def_adm_mnu_tab OWNER TO postgres;

--
-- Name: rol_def_adm_mnu_tab_ide_rol_def_adm_mnu_seq; Type: SEQUENCE; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE zoon_user_manager.rol_def_adm_mnu_tab ALTER COLUMN ide_rol_def_adm_mnu ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME zoon_user_manager.rol_def_adm_mnu_tab_ide_rol_def_adm_mnu_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: user_login; Type: TABLE; Schema: zoon_user_manager; Owner: postgres
--

CREATE TABLE zoon_user_manager.user_login (
    id uuid NOT NULL,
    user_id character varying(255) NOT NULL,
    username character varying(255) NOT NULL,
    login_at timestamp with time zone NOT NULL
);


ALTER TABLE zoon_user_manager.user_login OWNER TO postgres;

--
-- Data for Name: all_eml_tab; Type: TABLE DATA; Schema: communicator; Owner: postgres
--

COPY communicator.all_eml_tab (ide_all_eml, nom_all, fil_all, ide_eml) FROM stdin;
\.


--
-- Data for Name: ana_eml_tab; Type: TABLE DATA; Schema: communicator; Owner: postgres
--

COPY communicator.ana_eml_tab (ide_eml, dsi_eml, ogg_eml, crp_eml, tpl_inv, tms_inv) FROM stdin;
\.


--
-- Data for Name: cda_inv_eml_tab; Type: TABLE DATA; Schema: communicator; Owner: postgres
--

COPY communicator.cda_inv_eml_tab (ide_cda_inv_eml, sis, ide_eml, nom_tmt, tms_cre, tms_inv, flg_tls, idz_eml_mit, tpl_srv_usc, idz_nom_srv_usc, prt_srv_usc, usd_utn, pwd_utn) FROM stdin;
\.


--
-- Data for Name: ana_log_sis_tab; Type: TABLE DATA; Schema: log_manager; Owner: postgres
--

COPY log_manager.ana_log_sis_tab (ide_log_sis, sis, ide_ppo, ide_pfl_utn, usd, tms_cre, liv, flg_eli, ati_mul_lng, des_mul_lng, ide_app_col, dto_agi) FROM stdin;
\.


--
-- Data for Name: ana_log_utn_tab; Type: TABLE DATA; Schema: log_manager; Owner: postgres
--

COPY log_manager.ana_log_utn_tab (ide_log_utn, sis, ide_ppo, ide_pfl_utn, usd, tms_cre, liv, flg_eli, ati_mul_lng, des_mul_lng, ide_app_col, dto_agi, dto_agi_mul_lng, utn_dto_agi, utn_dto_agi_mul_lng) FROM stdin;
\.


--
-- Data for Name: cfz_log_tab; Type: TABLE DATA; Schema: log_manager; Owner: postgres
--

COPY log_manager.cfz_log_tab (ide_cfz_log, ide_ppo, sis, tpl, flg_att_ifm, flg_att_war, flg_att_ero, flg_att_cri, stc_qta) FROM stdin;
1	\N	zoon-client	SYSTEM	1	1	1	1	1
2	\N	zoon-admin-client	SYSTEM	1	1	1	1	1
3	\N	zoon-core	SYSTEM	1	1	1	1	1
4	\N	communicator	SYSTEM	1	1	1	1	1
5	\N	zoon-user-manager	SYSTEM	1	1	1	1	1
6	\N	zoon-configurator	SYSTEM	1	1	1	1	1
7	\N	zoon-entity	SYSTEM	1	1	1	1	1
8	\N	zoon-entity	USER	1	1	1	1	30
9	\N	zoon-api	SYSTEM	1	1	1	1	1
10	1	zoon-entity	SYSTEM	1	1	1	1	1
11	1	zoon-entity	USER	1	1	1	1	30
\.


--
-- Data for Name: stc_log_sis_tab; Type: TABLE DATA; Schema: log_manager; Owner: postgres
--

COPY log_manager.stc_log_sis_tab (ide_stc_log_sis, sis, ide_ppo, ide_pfl_utn, usd, tms_cre, liv, flg_eli, ati_mul_lng, des_mul_lng, ide_app_col, dto_agi) FROM stdin;
\.


--
-- Data for Name: stc_log_utn_tab; Type: TABLE DATA; Schema: log_manager; Owner: postgres
--

COPY log_manager.stc_log_utn_tab (ide_stc_log_utn, sis, ide_ppo, ide_pfl_utn, usd, tms_cre, liv, flg_eli, ati_mul_lng, des_mul_lng, ide_app_col, dto_agi, dto_agi_mul_lng, utn_dto_agi, utn_dto_agi_mul_lng) FROM stdin;
\.


--
-- Data for Name: databasechangelog; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.databasechangelog (id, author, filename, dateexecuted, orderexecuted, exectype, md5sum, description, comments, tag, liquibase, contexts, labels, deployment_id) FROM stdin;
000-log_manager-schema	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.07203	1	EXECUTED	8:5032f424502dfc89a5859f3a0dcce670	sql		\N	4.20.0	\N	\N	6552905006
010-ana_log_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.106867	2	EXECUTED	8:12ad829a45c4ff4a7e4a2b6836bc8b49	createTable tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
011-idx-ana_log_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.12917	3	EXECUTED	8:16dda400164e1a72f828b5b042c1c1cb	createIndex indexName=ana_log_utn_idx, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
012-idx-ana_log_utn_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.153257	4	EXECUTED	8:c10812b9d85d31efe78bd44bbbf42bef	createIndex indexName=ana_log_utn_idx2, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
013-idx-ana_log_utn_tab-usd	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.173065	5	EXECUTED	8:9bd433726f40734096632eeb978d49ad	createIndex indexName=ana_log_utn_idx3, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
014-idx-ana_log_utn_tab-tms_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.191755	6	EXECUTED	8:b34f0f66e81f2d52194d961740aef532	createIndex indexName=ana_log_utn_idx4, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
015-idx-ana_log_utn_tab-liv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.209418	7	EXECUTED	8:5ddd94848abf4ff6c6ddde9c5b8349f5	createIndex indexName=ana_log_utn_idx5, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
016-idx-ana_log_utn_tab-flg_eli	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.232176	8	EXECUTED	8:81b0c30562e1cf9feef3a9f96c9c33dd	createIndex indexName=ana_log_utn_idx6, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
017-idx-ana_log_utn_tab-ide_app_col	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.250787	9	EXECUTED	8:f153c86acb55775ef8d82fe33c4c0a04	createIndex indexName=ana_log_utn_idx7, tableName=ana_log_utn_tab		\N	4.20.0	\N	\N	6552905006
020-ana_log_sis_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.272811	10	EXECUTED	8:948567f49c8eb238e9316be2ed7a6e28	createTable tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
021-idx-ana_log_sis_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.29082	11	EXECUTED	8:a65e7f3fd7dd0d40e02368bf12d43bbc	createIndex indexName=ana_log_sis_idx, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
022-idx-ana_log_sis_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.306099	12	EXECUTED	8:ff3f0645c5737e1a85458b41e2eb11b0	createIndex indexName=ana_log_sis_idx2, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
023-idx-ana_log_sis_tab-usd	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.324576	13	EXECUTED	8:6ec02a5b51f0a0fec08de897010a1c61	createIndex indexName=ana_log_sis_idx3, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
024-idx-ana_log_sis_tab-tms_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.340731	14	EXECUTED	8:1d4f988ea2d95278d6017f3e9deeedd2	createIndex indexName=ana_log_sis_idx4, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
025-idx-ana_log_sis_tab-liv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.359551	15	EXECUTED	8:7f45931aaf4611791d17f9ed0a388e40	createIndex indexName=ana_log_sis_idx5, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
026-idx-ana_log_sis_tab-flg_eli	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.380165	16	EXECUTED	8:85a271f659c1d6f430491f9e7004a58b	createIndex indexName=ana_log_sis_idx6, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
027-idx-ana_log_sis_tab-ide_app_col	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.398692	17	EXECUTED	8:30aa2e75695c6062549046c75875cfec	createIndex indexName=ana_log_sis_idx7, tableName=ana_log_sis_tab		\N	4.20.0	\N	\N	6552905006
030-stc_log_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.419386	18	EXECUTED	8:dde588ebb31af8963aac7a23687e75d9	createTable tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
031-idx-stc_log_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.434523	19	EXECUTED	8:809c4585fb3dadc3d0858f129fcabd04	createIndex indexName=stc_log_utn_idx, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
032-idx-stc_log_utn_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.450337	20	EXECUTED	8:7568d66678e9ae38b3da4657a085d24a	createIndex indexName=stc_log_utn_idx2, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
033-idx-stc_log_utn_tab-usd	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.470296	21	EXECUTED	8:555b6ff9efd10a7fbf06a7bb5acb6b4a	createIndex indexName=stc_log_utn_idx3, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
034-idx-stc_log_utn_tab-tms_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.490231	22	EXECUTED	8:811e4fc925017e8b4144290f94151bb6	createIndex indexName=stc_log_utn_idx4, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
035-idx-stc_log_utn_tab-liv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.507267	23	EXECUTED	8:7db05b32aa58ca5b98b46f23afde5cd1	createIndex indexName=stc_log_utn_idx5, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
036-idx-stc_log_utn_tab-flg_eli	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.522869	24	EXECUTED	8:6057f11a5b73edb0a12032bc9dc26d50	createIndex indexName=stc_log_utn_idx6, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
037-idx-stc_log_utn_tab-ide_app_col	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.542078	25	EXECUTED	8:9a34627a5974c9d7d284ed175753b8e8	createIndex indexName=stc_log_utn_idx7, tableName=stc_log_utn_tab		\N	4.20.0	\N	\N	6552905006
040-stc_log_sis_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.562025	26	EXECUTED	8:cd9eb411b6e5dbafd381e9286f0d4a63	createTable tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
041-idx-stc_log_sis_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.578951	27	EXECUTED	8:4f0132edeb74ced67c57939e43e79d18	createIndex indexName=stc_log_sis_idx, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
042-idx-stc_log_sis_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.594773	28	EXECUTED	8:d97b75312f55c196fb40a1bfeca45ac3	createIndex indexName=stc_log_sis_idx2, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
043-idx-stc_log_sis_tab-usd	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.614894	29	EXECUTED	8:b1c8c4f19aedbe2afb46f06af1344d68	createIndex indexName=stc_log_sis_idx3, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
044-idx-stc_log_sis_tab-tms_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.636906	30	EXECUTED	8:10d21ca367b990b57aec3e66d91f1320	createIndex indexName=stc_log_sis_idx4, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
045-idx-stc_log_sis_tab-liv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.658837	31	EXECUTED	8:733497f6cd3a084650bbdd19096df7b8	createIndex indexName=stc_log_sis_idx5, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
046-idx-stc_log_sis_tab-flg_eli	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.677653	32	EXECUTED	8:3c3c5bebcd392c55ea4f4e0dbff0656b	createIndex indexName=stc_log_sis_idx6, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
047-idx-stc_log_sis_tab-ide_app_col	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.697533	33	EXECUTED	8:24697f260305a2acd462f1a529acfc56	createIndex indexName=stc_log_sis_idx7, tableName=stc_log_sis_tab		\N	4.20.0	\N	\N	6552905006
050-cfz_log_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.717431	34	EXECUTED	8:d37a1b11828d3cb55a99a542189d18ec	createTable tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
051-idx-cfz_log_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.735563	35	EXECUTED	8:8f7fabaf3f35bb6352ed49b294f2aca7	createIndex indexName=cfz_log_idx, tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
052-idx-cfz_log_tab-sis	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.751881	36	EXECUTED	8:ad2cfaee33ee01c3a2365a2040d831a8	createIndex indexName=cfz_log_idx2, tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
053-idx-cfz_log_tab-tpl	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.769463	37	EXECUTED	8:8ad4173a232062ba691f30cb4d72be1c	createIndex indexName=cfz_log_idx3, tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
200-seed-cfz_log-zoon-client-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.778974	38	EXECUTED	8:4c125f8b06c348610aeb091defc33ddb	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
201-seed-cfz_log-zoon-admin-client-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.787308	39	EXECUTED	8:5652a6cebbad8d68bd2ac5d4f8afc996	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
202-seed-cfz_log-zoon-core-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.796425	40	EXECUTED	8:43a046f18ef157473a8b993272bef9e2	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
203-seed-cfz_log-communicator-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.805576	41	EXECUTED	8:528eecf9450fa91f78e2b64e2c916653	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
204-seed-cfz_log-zoon-user-manager-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.813438	42	EXECUTED	8:1ceba91d4ffedb243519f65dfc9debe4	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
205-seed-cfz_log-zoon-configurator-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.822244	43	EXECUTED	8:ae825eb4f4d58e18dd3e162ea62638bf	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
206-seed-cfz_log-zoon-entity-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.833671	44	EXECUTED	8:12a75a3b9dbe46044ac033aadf66efba	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
207-seed-cfz_log-zoon-entity-USER-nullppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.842128	45	EXECUTED	8:841f8f32fdcf81b3493de5c9b9fec231	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
208-seed-cfz_log-zoon-api-SYSTEM	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.855433	46	EXECUTED	8:8e339673b0c7ad74cd0ffb56ac808aec	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
220-seed-cfz_log-zoon-entity-SYSTEM-ppo1	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.86564	47	EXECUTED	8:a6a728032f507064cc2c1f9158444635	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
221-seed-cfz_log-zoon-entity-USER-ppo1	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:45.874418	48	EXECUTED	8:216413a93ce3bc0464c6fa077050e1b6	insert tableName=cfz_log_tab		\N	4.20.0	\N	\N	6552905006
000-communicator-schema	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:54.828468	49	EXECUTED	8:25d9f4e412f7a8ffc4ef3c9407798a30	sql		\N	4.20.0	\N	\N	6552914780
010-ana_eml_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:54.854267	50	EXECUTED	8:ce7c8789ce2be683af12b6559ad2cb2e	createTable tableName=ana_eml_tab		\N	4.20.0	\N	\N	6552914780
011-idx-ana_eml_tab-tms_inv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.006266	51	EXECUTED	8:392b3c3df3c0d1f9167d5e040cb1b912	createIndex indexName=ana_eml_idx, tableName=ana_eml_tab		\N	4.20.0	\N	\N	6552914780
020-all_eml_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.032388	52	EXECUTED	8:a41b2de1c0c7e10cd149aded897a6e6b	createTable tableName=all_eml_tab		\N	4.20.0	\N	\N	6552914780
021-fk-all_eml_tab-ide_eml	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.065224	53	EXECUTED	8:f0daeaad9e3e959169095efb25c9dedd	addForeignKeyConstraint baseTableName=all_eml_tab, constraintName=fk_all_eml_ide_eml, referencedTableName=ana_eml_tab		\N	4.20.0	\N	\N	6552914780
022-idx-all_eml_tab-ide_eml	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.083777	54	EXECUTED	8:58e1c8abd02b5ea17b85da120daacf98	createIndex indexName=all_eml_idx, tableName=all_eml_tab		\N	4.20.0	\N	\N	6552914780
030-cda_inv_eml_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.109299	55	EXECUTED	8:4b6105a486d7a86aa6de2801e118de60	createTable tableName=cda_inv_eml_tab		\N	4.20.0	\N	\N	6552914780
031-fk-cda_inv_eml_tab-ide_eml	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.134779	56	EXECUTED	8:a47cbc15320d41c0997d9ba8714e7151	addForeignKeyConstraint baseTableName=cda_inv_eml_tab, constraintName=fk_cda_inv_eml_ide_eml, referencedTableName=ana_eml_tab		\N	4.20.0	\N	\N	6552914780
032-idx-cda_inv_eml_tab-tms_inv	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.152838	57	EXECUTED	8:9fa0d9dd7f8667de2d4f40ff0af140e7	createIndex indexName=cda_inv_eml_idx, tableName=cda_inv_eml_tab		\N	4.20.0	\N	\N	6552914780
033-idx-cda_inv_eml_tab-ide_eml	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 16:41:55.175834	58	EXECUTED	8:d74288b147f2e4ceb7b2cec579474a18	createIndex indexName=cda_inv_eml_idx1, tableName=cda_inv_eml_tab		\N	4.20.0	\N	\N	6552914780
000-schema-zoon-configurator	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.133662	59	EXECUTED	8:efaf7077c04c39b4d2d92fae98ac5205	sql		\N	4.20.0	\N	\N	6555261945
010-cfz_ser_eml_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.266731	60	EXECUTED	8:93ded391de4d54a0343fa6e2e1ae75e7	createTable tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
011-idx-cfz_ser_eml-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.441362	61	EXECUTED	8:cf373b9db4ca1f3fa8c112f883fece44	createIndex indexName=cfz_ser_eml_idx, tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
012-idx-cfz_ser_eml-tpl_cfz	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.471368	62	EXECUTED	8:5082e9bf17b4271dc9448c0440e94d6a	createIndex indexName=cfz_ser_eml_idx1, tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
013-idx-cfz_ser_eml-tpl_inv_cfz	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.498767	63	EXECUTED	8:79b73b7a7796ced20e8bd0cf2eee0ce2	createIndex indexName=cfz_ser_eml_idx2, tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
020-ana_tmt_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.550913	64	EXECUTED	8:344eb309a4762c3e4caae34f7de75b56	createTable tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
020-idx-ana_tmt_idx	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.577002	65	EXECUTED	8:35e92707074a913474d15cf3c09c2d78	createIndex indexName=ana_tmt_idx, tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
021-all_tmt_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.616496	66	EXECUTED	8:ffb3112d7bc015fa331a86c288c330a1	createTable tableName=all_tmt_tab		\N	4.20.0	\N	\N	6555261945
022-fk-all_tmt-ide_tmt	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.653115	67	EXECUTED	8:5a6ba4754df2643d1e4c14c52ca3b342	addForeignKeyConstraint baseTableName=all_tmt_tab, constraintName=fk_all_tmt_ide_tmt, referencedTableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
023-idx-all_tmt-ide_tmt	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.689694	68	EXECUTED	8:f1fdc535c24e7b40096bf93d84a9b9a1	createIndex indexName=all_tmt_idx, tableName=all_tmt_tab		\N	4.20.0	\N	\N	6555261945
030-cfz_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.717564	69	EXECUTED	8:0bd2b1648f6e0b62ae75bc00577c7dbf	createTable tableName=cfz_utn_tab		\N	4.20.0	\N	\N	6555261945
031-idx-cfz_utn-ide_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.74292	70	EXECUTED	8:8a9ce8dcf5ff306ea7cca8d218fa980a	createIndex indexName=cfz_utn_idx, tableName=cfz_utn_tab		\N	4.20.0	\N	\N	6555261945
040-cfz_sis_fwk_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.781917	71	EXECUTED	8:5100dd36f87db78f9cc762c5d1c6bc0b	createTable tableName=cfz_sis_fwk_tab		\N	4.20.0	\N	\N	6555261945
041-idx-cfz_sis_fwk-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.807072	72	EXECUTED	8:2ffb3cde152fe6aa68222c1fe66d9ca0	createIndex indexName=cfz_sis_fwk_idx, tableName=cfz_sis_fwk_tab		\N	4.20.0	\N	\N	6555261945
050-ana_dto_flt_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.858092	73	EXECUTED	8:1c9d0521bf37c7b61227e24e9c9366fd	createTable tableName=ana_dto_flt_tab		\N	4.20.0	\N	\N	6555261945
051-idx-ana_dto_flt-flg_att	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.896913	74	EXECUTED	8:36665bdef98071014fe00f316add03d8	createIndex indexName=ana_dto_flt_idx, tableName=ana_dto_flt_tab		\N	4.20.0	\N	\N	6555261945
052-idx-ana_dto_flt-key	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.942449	75	EXECUTED	8:f9e510d30f8f17d85ed731cbb4afc838	createIndex indexName=ana_dto_flt_idx1, tableName=ana_dto_flt_tab		\N	4.20.0	\N	\N	6555261945
060-cfz_flt_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:02.981499	76	EXECUTED	8:89ebdb8f7e5e38738eb307d044a43489	createTable tableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
061-idx-cfz_flt-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.007014	77	EXECUTED	8:7a56cf51e59af0c92000504e653006af	createIndex indexName=cfz_flt_idx, tableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
062-idx-cfz_flt-flg_att	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.050306	78	EXECUTED	8:f803fa50b42902264928e14fd5768619	createIndex indexName=cfz_flt_idx2, tableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
063-idx-cfz_flt-ord_vsb	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.0831	79	EXECUTED	8:b803b0e48c96401d2b1ff85a2a698dad	createIndex indexName=cfz_flt_idx3, tableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
070-dto_flt_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.132026	80	EXECUTED	8:7dbc155cb0eb819c12d18e7afe81c168	createTable tableName=dto_flt_tab; addPrimaryKey constraintName=dto_flt_pk, tableName=dto_flt_tab		\N	4.20.0	\N	\N	6555261945
071-fk-dto_flt-cfz	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.171697	81	EXECUTED	8:7f2140552779f901610ad4827dfb8c30	addForeignKeyConstraint baseTableName=dto_flt_tab, constraintName=fk_dto_flt_cfz, referencedTableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
072-fk-dto_flt-dto	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.204108	82	EXECUTED	8:8289361ac8faebc2675441ee0db1bb40	addForeignKeyConstraint baseTableName=dto_flt_tab, constraintName=fk_dto_flt_dto, referencedTableName=ana_dto_flt_tab		\N	4.20.0	\N	\N	6555261945
073-idx-dto_flt-ide_cfz_flt	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.235681	83	EXECUTED	8:d67454751987328e1bd4a3d9308b5c19	createIndex indexName=dto_flt_idx, tableName=dto_flt_tab		\N	4.20.0	\N	\N	6555261945
074-idx-dto_flt-ide_dto_flt	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.257654	84	EXECUTED	8:94909773bb1d65f7a3408199c37721cb	createIndex indexName=dto_flt_idx2, tableName=dto_flt_tab		\N	4.20.0	\N	\N	6555261945
200-seed-cfz_sis_fwk-default	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.266939	85	EXECUTED	8:cd900930061e910af28f8b4ff61bf925	insert tableName=cfz_sis_fwk_tab		\N	4.20.0	\N	\N	6555261945
210-seed-cfz_flt-entity	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.279297	86	EXECUTED	8:3c113409a1f657c6b6ad22f18ecc8d4e	insert tableName=cfz_flt_tab		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-1-entity	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.292138	87	MARK_RAN	8:0029ab53459847dee2d2c3b8a4515456	sql; sql; sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-2-item	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.317138	88	EXECUTED	8:01f09ce5cb1783d45901f5942a7ee82b	sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-3-creationDate	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.346857	89	EXECUTED	8:1df8246d4a4a2ca9b19e33eb5fddda50	sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-4-lastModified	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.369055	90	EXECUTED	8:1bf1ac6c69cad13b0a2ae5dfe0edb9e4	sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-5-state	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.392519	91	EXECUTED	8:e69b69cc7108adb858328c1f754251ec	sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_flt-6-include	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.418586	92	EXECUTED	8:b42a46af7ed4f4d2a8bbe81475d5b837	sql		\N	4.20.0	\N	\N	6555261945
seed-cfz_ser_eml-default	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.440972	93	EXECUTED	8:4af421c5b17da994d933be87d141eacc	insert tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-NEW_USER-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.465817	94	EXECUTED	8:058a686b1f66ccdd67219e5677a67f16	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-NEW_USER-en	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.536261	95	EXECUTED	8:62690ea5fdd2d09d942aef6e40f6d8fa	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-RPRU-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.607432	96	EXECUTED	8:63b64a7896dbf116c35279e9bd5609d2	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-RPRU-en	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.672598	97	EXECUTED	8:a452b54a95854e973104c47d1577ef76	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-RPU-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.734852	98	EXECUTED	8:14f2831dfb7fb5c7cbf271b367a63ca5	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-RPU-en	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.795509	99	EXECUTED	8:a7a7f2c08107e1c7da430647253e971b	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-ACP-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.859797	100	EXECUTED	8:115fb88b8efe1959a8ca7cc12e7a5fff	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-ACP-en	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.927862	101	EXECUTED	8:ced5df4187ab9aff17c882667746a150	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-CIP-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.95504	102	EXECUTED	8:e69189866b597c1581ddb7986636f4ed	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-CIP-en	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.975239	103	EXECUTED	8:b139ca47813b69e1d0654d9385b4235e	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
update-cfz_ser_eml-1	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.981668	104	MARK_RAN	8:7dad969c3fbff91b5faf511f9ae32b1c	update tableName=cfz_ser_eml_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-TEMPLATE_TEST-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.991528	105	EXECUTED	8:fa4f688ca810ca26fe4e80665dd02fb6	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-NO_TEMPLATE_TEST-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:03.999507	106	EXECUTED	8:459fb6010796c9267ffadd4cd2e77aee	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-GENERIC-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:04.016324	107	EXECUTED	8:20cc32173291bf129fbd3893d4477c7c	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-APPROVAL-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:04.067104	108	EXECUTED	8:78e0a6d7af46e605328eb5bd2c97f125	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-BOOKING_APPROVED-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:04.131188	109	EXECUTED	8:e3b9a91c043d6911997e2a51fcc616f7	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-BOOKING_REJECTED-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:04.142459	110	EXECUTED	8:e7c1a6e32ccef0b97971cefec576a55d	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
seed-ana_tmt-BOOKING_REQUEST-it	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:04.152915	111	EXECUTED	8:6ffe70f015a316127a6abb67a0a00960	insert tableName=ana_tmt_tab		\N	4.20.0	\N	\N	6555261945
000-schema-zoon-entity	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.205315	112	EXECUTED	8:223d82dc91610ad9f99e74fdf295e739	sql		\N	4.20.0	\N	\N	6555274073
010-ana_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.250882	113	EXECUTED	8:5f6f7a0dbb075d4e70ee46b3c52a6b13	createTable tableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
011-idx-ana_ent_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.270761	114	EXECUTED	8:4ae12508f67df29d143c5efb725f6b15	createIndex indexName=ana_ent_idx, tableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
012-idx-ana_ent_tab-jcr_nom_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.294194	115	EXECUTED	8:df3ddbbf49591cc545aabde83ebddaf1	createIndex indexName=ana_ent_idx2, tableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
013-idx-ana_ent_tab-tpl_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.315731	116	EXECUTED	8:3a8e1ad4f93b5764d57f88643847224f	createIndex indexName=ana_ent_idx3, tableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
020-cfz_lis_dto_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.346163	117	EXECUTED	8:6506a544b36602d673157c07100aeec1	createTable tableName=cfz_lis_dto_tab		\N	4.20.0	\N	\N	6555274073
021-idx-cfz_lis_dto_tab-ord_vsb	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.36832	118	EXECUTED	8:db2d3ae2541dabd4f45132ee22387851	createIndex indexName=cfz_lis_dto_idx, tableName=cfz_lis_dto_tab		\N	4.20.0	\N	\N	6555274073
030-cfz_frm_dto_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.394546	119	EXECUTED	8:735fa62eab112d71562e8bc100d4fe7f	createTable tableName=cfz_frm_dto_tab		\N	4.20.0	\N	\N	6555274073
031-idx-cfz_frm_dto_tab-ord_vsb	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.413775	120	EXECUTED	8:d97614202d22de4454cb22987416554d	createIndex indexName=cfz_frm_dto_idx, tableName=cfz_frm_dto_tab		\N	4.20.0	\N	\N	6555274073
040-wid_cpt_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.438424	121	EXECUTED	8:717dfd21df7e0444245e4314b48b3966	createTable tableName=wid_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
050-cpt_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.460251	122	EXECUTED	8:7d25661c9521bff48180b58a6ccdef66	createTable tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
051-fk-cpt_ent-ide_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.488984	123	EXECUTED	8:eac28073454c98b56375684264076f0f	addForeignKeyConstraint baseTableName=cpt_ent_tab, constraintName=fk_cpt_ent_ide_ent, referencedTableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
052-fk-cpt_ent-self-pad	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.516559	124	EXECUTED	8:cbafcd548169eef13d3489c004d237f4	addForeignKeyConstraint baseTableName=cpt_ent_tab, constraintName=fk_cpt_ent_pad, referencedTableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
053-fk-cpt_ent-lis_dto	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.547425	125	EXECUTED	8:1b01436f18b0150967df4fb8a26f69ae	addForeignKeyConstraint baseTableName=cpt_ent_tab, constraintName=fk_cpt_ent_lis_dto, referencedTableName=cfz_lis_dto_tab		\N	4.20.0	\N	\N	6555274073
030-ana_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.091623	155	EXECUTED	8:be06fc0554544877559e342b774c3710	createTable tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
054-fk-cpt_ent-frm_dto	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.577835	126	EXECUTED	8:f1e1efb7a311dcf376b76220f435cad2	addForeignKeyConstraint baseTableName=cpt_ent_tab, constraintName=fk_cpt_ent_frm_dto, referencedTableName=cfz_frm_dto_tab		\N	4.20.0	\N	\N	6555274073
055-fk-cpt_ent-wid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.606692	127	EXECUTED	8:349e8c455fc65344d140f0f64c472844	addForeignKeyConstraint baseTableName=cpt_ent_tab, constraintName=fk_cpt_ent_wid, referencedTableName=wid_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
056-idx-cpt_ent-ide_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.624369	128	EXECUTED	8:9b5ebf04d69ee8d62fa2871bda586f03	createIndex indexName=cpt_ent_idx, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
057-idx-cpt_ent-ide_cpt_ent_pad	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.644751	129	EXECUTED	8:dabc382be0e4ff04b978fe9bc31207e6	createIndex indexName=cpt_ent_idx1, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
058-idx-cpt_ent-ide_cfz_lis_dto	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.662917	130	EXECUTED	8:bc15fd62fe70dd743b09d6173dd80df0	createIndex indexName=cpt_ent_idx2, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
059-idx-cpt_ent-ide_cfz_frm_dto	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.68213	131	EXECUTED	8:31093757bbdd240ba8ae236368d13e66	createIndex indexName=cpt_ent_idx3, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
060-idx-cpt_ent-jcr_nom_cpt_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.701312	132	EXECUTED	8:c1d0ec9f0ecc19b37bb388bfa691be5e	createIndex indexName=cpt_ent_idx4, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
061-idx-cpt_ent-ide_wid_cpt_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.718581	133	EXECUTED	8:df942dc06a094aea6542195554468080	createIndex indexName=cpt_ent_idx5, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
062-idx-cpt_ent-flg_dto_rif	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.735918	134	EXECUTED	8:9ddcb87d577d1666708560fd835f0774	createIndex indexName=cpt_ent_idx6, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
063-idx-cpt_ent-ord_vsb	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.75383	135	EXECUTED	8:c747f618b51487f16aed2b8b393cd709	createIndex indexName=cpt_ent_idx7, tableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
070-rag_cpt_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.774556	136	EXECUTED	8:4b4cab9c54e412b19c172c3c4ad7cdb4	createTable tableName=rag_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
071-fk-rag_cpt_ent-ide_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.801421	137	EXECUTED	8:3f4149a5477b7120d5586e8515630ac4	addForeignKeyConstraint baseTableName=rag_cpt_ent_tab, constraintName=fk_rag_ent_ide_ent, referencedTableName=ana_ent_tab		\N	4.20.0	\N	\N	6555274073
072-idx-rag_cpt_ent-ide_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.822921	138	EXECUTED	8:11dc87ee6a8ecb973feca1f11f72a87a	createIndex indexName=rag_cpt_ent_idx, tableName=rag_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
073-idx-rag_cpt_ent-jcr_nom_rag_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.839235	139	EXECUTED	8:15317941485ee515c09f4267424725d1	createIndex indexName=rag_cpt_ent_idx2, tableName=rag_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
074-idx-rag_cpt_ent-ord_vsb	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.854557	140	EXECUTED	8:bb8a8d607b4b7f37b41eb3a0e29bfd1a	createIndex indexName=rag_cpt_ent_idx3, tableName=rag_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
080-cpt_ent_rag_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.873627	141	EXECUTED	8:bb090b9267faa3cbe5975a1031a74631	createTable tableName=cpt_ent_rag_tab; addPrimaryKey constraintName=cpt_ent_rag_pk, tableName=cpt_ent_rag_tab		\N	4.20.0	\N	\N	6555274073
081-fk-cpt_ent_rag-ide_rag_cpt_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.90012	142	EXECUTED	8:1f9a10677e13067b508ff0ce06de3521	addForeignKeyConstraint baseTableName=cpt_ent_rag_tab, constraintName=fk_cpt_ent_rag_rag, referencedTableName=rag_cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
082-fk-cpt_ent_rag-ide_cpt_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:14.92717	143	EXECUTED	8:a994910accd8a16defde5ec271e33c41	addForeignKeyConstraint baseTableName=cpt_ent_rag_tab, constraintName=fk_cpt_ent_rag_cpt, referencedTableName=cpt_ent_tab		\N	4.20.0	\N	\N	6555274073
000-schema-zoon-user-manager	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:24.15841	144	EXECUTED	8:4b28fafa20829cc2bbbd207792559398	sql		\N	4.20.0	\N	\N	6555284115
001-set-search-path	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:24.168738	145	EXECUTED	8:bb25398475101a701c40bd67d61c4a65	sql		\N	4.20.0	\N	\N	6555284115
002-create-user-login	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:21:24.199749	146	EXECUTED	8:badbbb3495e2c68fe25fda74074256ba	createTable tableName=user_login		\N	4.20.0	\N	\N	6555284115
000-schema	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.719776	147	EXECUTED	8:df2b24ff50183120c40d6514013f5aca	sql		\N	4.20.0	prod	\N	6555877525
010-ana_ppo_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.810688	148	EXECUTED	8:040011980876d4391676f58dfa27a241	createTable tableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
011-idx-ana_ppo_tab-nom_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.835356	149	EXECUTED	8:ff87be0c192de8646b80987396bbe8cc	createIndex indexName=ana_ppo_idx, tableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
012-idx-ana_ppo_tab-flg_att	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.85403	150	EXECUTED	8:36e90b982081393fdce5d89698f1b78d	createIndex indexName=ana_ppo_idx2, tableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
020-cfz_mnu_adm_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.984118	151	EXECUTED	8:28271d7fcdc4002c84d2120a71ba5f4c	createTable tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
021-idx-cfz_mnu_adm_tab-ide_mnu_adm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:17.999318	152	EXECUTED	8:8783292c48e1d7ebc6a72abc55641a99	createIndex indexName=cfz_mnu_adm_idx1, tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
022-idx-cfz_mnu_adm_tab-ide_mnu_adm_pad	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.018327	153	EXECUTED	8:5861aa4055dc495e9d10349c3978c2f3	createIndex indexName=cfz_mnu_adm_idx2, tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
023-fk-cfz_mnu_adm_tab-self	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.065672	154	EXECUTED	8:0b2ad5ebde5d57bd75549cb5be39979f	addForeignKeyConstraint baseTableName=cfz_mnu_adm_tab, constraintName=fk_cfz_mnu_adm_pad, referencedTableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
031-fk-ana_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.117205	156	EXECUTED	8:5de520935339de5c84c38f6d365d8da6	addForeignKeyConstraint baseTableName=ana_utn_tab, constraintName=fk_ana_utn_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
032-idx-ana_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.131572	157	EXECUTED	8:7e6d18b78dc6d6532e40fa58dae0659b	createIndex indexName=ana_utn_idx, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
033-idx-ana_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.147194	158	EXECUTED	8:b4e4d34987ab3a0c0d45cd32652b579d	createIndex indexName=ana_utn_idx1, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
034-idx-ana_utn_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.163356	159	EXECUTED	8:a7dd5ba7e884c2b12ac5d13daaf3f118	createIndex indexName=ana_utn_idx2, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
035-idx-ana_utn_tab-usd_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.177901	160	EXECUTED	8:ac6cbe73efee520d9c4ca43c290809b1	createIndex indexName=ana_utn_idx3, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
036-idx-ana_utn_tab-idz_eml	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.195488	161	EXECUTED	8:83dd18eff95780f48e9a5cc1b7f3fea3	createIndex indexName=ana_utn_idx4, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
037-idx-ana_utn_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.212511	162	EXECUTED	8:e3806d9b3093159cd0de282cccef6284	createIndex indexName=ana_utn_idx5, tableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
040-ana_grp_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.230974	163	EXECUTED	8:fbca112f65d2be28777b7617d1dcda0a	createTable tableName=ana_grp_tab		\N	4.20.0	\N	\N	6555877525
041-fk-ana_grp_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.259559	164	EXECUTED	8:7517d5ab62c23b7d061bcdf67d0d987a	addForeignKeyConstraint baseTableName=ana_grp_tab, constraintName=fk_ana_grp_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
042-idx-ana_grp_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.27579	165	EXECUTED	8:242f3105efb593e454e1bbbc841f0a36	createIndex indexName=ana_grp_idx, tableName=ana_grp_tab		\N	4.20.0	\N	\N	6555877525
043-idx-ana_grp_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.294352	166	EXECUTED	8:4b21c15b24c2939d516cac2b96b500b4	createIndex indexName=ana_grp_idx2, tableName=ana_grp_tab		\N	4.20.0	\N	\N	6555877525
044-idx-ana_grp_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.314845	167	EXECUTED	8:bc155f6fb1bde3f8791c294352e822de	createIndex indexName=ana_grp_idx3, tableName=ana_grp_tab		\N	4.20.0	\N	\N	6555877525
045-idx-ana_grp_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.333101	168	EXECUTED	8:d2118b80922bceed3c8638594f20b52e	createIndex indexName=ana_grp_idx4, tableName=ana_grp_tab		\N	4.20.0	\N	\N	6555877525
050-ana_rol_def_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.352295	169	EXECUTED	8:8b9ba0fba33afaebd353e43d9cd8807e	createTable tableName=ana_rol_def_tab		\N	4.20.0	\N	\N	6555877525
051-fk-ana_rol_def_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.379791	170	EXECUTED	8:5bb88adccf0d32707658a3b6fd36c1d2	addForeignKeyConstraint baseTableName=ana_rol_def_tab, constraintName=fk_ana_rol_def_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
052-idx-ana_rol_def_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.400221	171	EXECUTED	8:0ad74a21332a3009fdddc7813272742e	createIndex indexName=ana_rol_def_idx, tableName=ana_rol_def_tab		\N	4.20.0	\N	\N	6555877525
053-idx-ana_rol_def_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.415497	172	EXECUTED	8:f14c30ff075381698c65b946d8b7b349	createIndex indexName=ana_rol_def_idx1, tableName=ana_rol_def_tab		\N	4.20.0	\N	\N	6555877525
054-idx-ana_rol_def_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.430098	173	EXECUTED	8:5040f4443fb45f13d19d593f4c4610d9	createIndex indexName=ana_rol_def_idx2, tableName=ana_rol_def_tab		\N	4.20.0	\N	\N	6555877525
055-idx-ana_rol_def_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.444878	174	EXECUTED	8:64c0ca1a63d9b3373fd936da18d659f4	createIndex indexName=ana_rol_def_idx3, tableName=ana_rol_def_tab		\N	4.20.0	\N	\N	6555877525
060-ana_rol_def_adm_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.462853	175	EXECUTED	8:8727b4a2cb4b523f689e2345e552c5d0	createTable tableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
061-fk-ana_rol_def_adm_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.487406	176	EXECUTED	8:94e5a9af161abc160eb665e423a070de	addForeignKeyConstraint baseTableName=ana_rol_def_adm_tab, constraintName=fk_ana_rol_def_adm_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
062-idx-ana_rol_def_adm_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.502419	177	EXECUTED	8:95849be5458b1a97f18acc348f82cae9	createIndex indexName=ana_rol_def_adm_idx, tableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
063-idx-ana_rol_def_adm_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.518851	178	EXECUTED	8:d9bce359dcd7d67d84124c60051a4d3d	createIndex indexName=ana_rol_def_adm_idx1, tableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
064-idx-ana_rol_def_adm_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.534808	179	EXECUTED	8:7f8477251c2824084d73464aed112d9c	createIndex indexName=ana_rol_def_adm_idx2, tableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
065-idx-ana_rol_def_adm_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.549172	180	EXECUTED	8:046d49336125dc93a44e452a1edb85d6	createIndex indexName=ana_rol_def_adm_idx3, tableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
070-rol_def_adm_mnu_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.569759	181	EXECUTED	8:2c54ef6908124350dcf32500072d3847	createTable tableName=rol_def_adm_mnu_tab		\N	4.20.0	\N	\N	6555877525
071-fk-rol_def_adm_mnu_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.59233	182	EXECUTED	8:dd4d9d8a873b226643f33a9353915498	addForeignKeyConstraint baseTableName=rol_def_adm_mnu_tab, constraintName=fk_rdam_mnu_mnu, referencedTableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
072-fk-rol_def_adm_mnu_tab2	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.612361	183	EXECUTED	8:a430be244fb670ff57ca1d3c7e1aec23	addForeignKeyConstraint baseTableName=rol_def_adm_mnu_tab, constraintName=fk_rdam_mnu_adm, referencedTableName=ana_rol_def_adm_tab		\N	4.20.0	\N	\N	6555877525
073-idx-rol_def_adm_mnu_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.626682	184	EXECUTED	8:c1f7d6dabab98ba86e050968bb996f06	createIndex indexName=rol_def_adm_mnu_idx, tableName=rol_def_adm_mnu_tab		\N	4.20.0	\N	\N	6555877525
080-ana_rol_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.646754	185	EXECUTED	8:d721e15eef8972cd5d98334f8fc78f6c	createTable tableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
081-fk-ana_rol_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.670779	186	EXECUTED	8:576b6687b425f51204d240b204188bd7	addForeignKeyConstraint baseTableName=ana_rol_tab, constraintName=fk_ana_rol_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
082-idx-ana_rol_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.68604	187	EXECUTED	8:240bdc8f2898051ddc9a91fff907fbbd	createIndex indexName=ana_rol_idx, tableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
083-idx-ana_rol_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.701911	188	EXECUTED	8:23c06de15fe35a927c00898059940a1d	createIndex indexName=ana_rol_idx1, tableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
084-idx-ana_rol_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.718087	189	EXECUTED	8:764d063be63fa52c8c1782ccbbcd17f9	createIndex indexName=ana_rol_idx2, tableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
085-idx-ana_rol_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.735698	190	EXECUTED	8:36668fd6df77036156786d5b987cddc0	createIndex indexName=ana_rol_idx3, tableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
090-ana_pfl_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.759883	191	EXECUTED	8:2a77540a16e51c33aa715fed4a85eacc	createTable tableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
091-fk-ana_pfl_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.786857	192	EXECUTED	8:bedf6964d17b778dea2091723c4de83f	addForeignKeyConstraint baseTableName=ana_pfl_utn_tab, constraintName=fk_ana_pfl_utn_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
092-idx-ana_pfl_utn_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.801535	193	EXECUTED	8:6eaaeb16f43112557e4f28db73f98743	createIndex indexName=ana_pfl_utn_idx, tableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
093-idx-ana_pfl_utn_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.817391	194	EXECUTED	8:464fc1278ee357e45b231dc2abe16e28	createIndex indexName=ana_pfl_utn_idx1, tableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
094-idx-ana_pfl_utn_tab-jcr_uuid	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.834306	195	EXECUTED	8:05a8a26abec795c86f5ea1e44a15b1be	createIndex indexName=ana_pfl_utn_idx2, tableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
095-idx-ana_pfl_utn_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.851609	196	EXECUTED	8:f960b33f3c1724ed2240cc427773a3e6	createIndex indexName=ana_pfl_utn_idx3, tableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
100-ana_utn_onl_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.874065	197	EXECUTED	8:fa9762c4873b27a14948cb66445365d4	createTable tableName=ana_utn_onl_tab		\N	4.20.0	\N	\N	6555877525
101-uk-ana_utn_onl_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.893805	198	EXECUTED	8:089ddafefcbbdff2c698e807e1942ba7	addUniqueConstraint constraintName=unique_ana_utn_onl_tab, tableName=ana_utn_onl_tab		\N	4.20.0	\N	\N	6555877525
102-fk-ana_utn_onl_tab-ide_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.918876	199	EXECUTED	8:c7f6563ebb5b1cbbe518033c96e9e148	addForeignKeyConstraint baseTableName=ana_utn_onl_tab, constraintName=fk_ana_utn_onl_ide_utn, referencedTableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
103-idx-ana_utn_onl_tab-ide_utn_onl	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.933946	200	EXECUTED	8:bf6a39414ca7d5fc500981f1be3cb756	createIndex indexName=ana_utn_onl_idx1, tableName=ana_utn_onl_tab		\N	4.20.0	\N	\N	6555877525
104-idx-ana_utn_onl_tab-ide_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.950518	201	EXECUTED	8:552d026a2910fc3e15400b4ea65177b9	createIndex indexName=ana_utn_onl_idx2, tableName=ana_utn_onl_tab		\N	4.20.0	\N	\N	6555877525
110-ana_ntf_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:18.979218	202	EXECUTED	8:1e26abacda67375b746f88acc8962028	createTable tableName=ana_ntf_tab		\N	4.20.0	\N	\N	6555877525
111-fk-ana_ntf_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.001719	203	EXECUTED	8:4ec30b20a60bd757e8b1953ec95e45a1	addForeignKeyConstraint baseTableName=ana_ntf_tab, constraintName=fk_ana_ntf_utn, referencedTableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
112-fk-ana_ntf_tab2	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.024684	204	EXECUTED	8:4b8b4449c4adec28d7b4f58d7599e075	addForeignKeyConstraint baseTableName=ana_ntf_tab, constraintName=fk_ana_ntf_pfl, referencedTableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
113-idx-ana_ntf_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.045148	205	EXECUTED	8:c466711f5fe270b1a24018aee805513d	createIndex indexName=ana_ntf_idx, tableName=ana_ntf_tab		\N	4.20.0	\N	\N	6555877525
114-idx-ana_ntf_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.062934	206	EXECUTED	8:c56abff21e360d549b76158293ceacfd	createIndex indexName=ana_ntf_idx2, tableName=ana_ntf_tab		\N	4.20.0	\N	\N	6555877525
115-idx-ana_ntf_tab-flg_ltt	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.076146	207	EXECUTED	8:696f8f982c8265432004fa52d1a494b5	createIndex indexName=ana_ntf_idx3, tableName=ana_ntf_tab		\N	4.20.0	\N	\N	6555877525
116-idx-ana_ntf_tab-tms_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.091009	208	EXECUTED	8:7d6adfeccc38bb8db0d2140565c9518c	createIndex indexName=ana_ntf_idx4, tableName=ana_ntf_tab		\N	4.20.0	\N	\N	6555877525
120-prt_vsb_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.112053	209	EXECUTED	8:fb976406030c8579985bee844ebaf328	createTable tableName=prt_vsb_ent_tab		\N	4.20.0	\N	\N	6555877525
121-fk-prt_vsb_ent_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.13781	210	EXECUTED	8:85c7061a5577678577c4af9a4121465d	addForeignKeyConstraint baseTableName=prt_vsb_ent_tab, constraintName=fk_prt_vsb_ent_pfl, referencedTableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
122-idx-prt_vsb_ent_tab-ses_crm	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.24571	211	EXECUTED	8:b43397bef715f59775f347a1160c427e	createIndex indexName=prt_vsb_ent_idx, tableName=prt_vsb_ent_tab		\N	4.20.0	\N	\N	6555877525
123-idx-prt_vsb_ent_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.263277	212	EXECUTED	8:88d15083d0fe5e69c47a3d2e4daa94fd	createIndex indexName=prt_vsb_ent_idx2, tableName=prt_vsb_ent_tab		\N	4.20.0	\N	\N	6555877525
124-idx-prt_vsb_ent_tab-jcr_nom_ent	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.282653	213	EXECUTED	8:da19829a2aef6ebc243d2fd89d67d275	createIndex indexName=prt_vsb_ent_idx3, tableName=prt_vsb_ent_tab		\N	4.20.0	\N	\N	6555877525
130-app_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.303545	214	EXECUTED	8:3e7c60e4b9d69e9445fa936dbf09a5d0	createTable tableName=app_tab		\N	4.20.0	\N	\N	6555877525
131-fk-app_tab-ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.327785	215	EXECUTED	8:02781fb7f1d7329610702a3afe2773ab	addForeignKeyConstraint baseTableName=app_tab, constraintName=fk_app_ide_ppo, referencedTableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
132-fk-app_tab-utn_cre	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.350649	216	EXECUTED	8:9499ede40acd6ea30430433ab260a749	addForeignKeyConstraint baseTableName=app_tab, constraintName=fk_app_utn_cre, referencedTableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
133-fk-app_tab-utn_mod	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.374278	217	EXECUTED	8:d3a4d8c980f2c0504cc91efede81a70f	addForeignKeyConstraint baseTableName=app_tab, constraintName=fk_app_utn_mod, referencedTableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
134-idx-app_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.38859	218	EXECUTED	8:3a7018fc4055cd901227fa8aa1079e5e	createIndex indexName=app_idx, tableName=app_tab		\N	4.20.0	\N	\N	6555877525
135-idx-app_tab-ide_ppo	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.40345	219	EXECUTED	8:05a1b9232d117f474111117275306675	createIndex indexName=app_idx2, tableName=app_tab		\N	4.20.0	\N	\N	6555877525
136-idx-app_tab-ide_utn_cre_app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.418031	220	EXECUTED	8:63de93e798abe79352a9a754a9b5a20f	createIndex indexName=app_idx3, tableName=app_tab		\N	4.20.0	\N	\N	6555877525
137-idx-app_tab-ide_utn_ult_mod_app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.433696	221	EXECUTED	8:70df5470b56e3667da4bca1e025d6c63	createIndex indexName=app_idx4, tableName=app_tab		\N	4.20.0	\N	\N	6555877525
138-idx-app_tab-cod	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.448328	222	EXECUTED	8:bc1eaf20bda56e1661fa2decb63b713b	createIndex indexName=app_idx5, tableName=app_tab		\N	4.20.0	\N	\N	6555877525
140-app_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.469581	223	EXECUTED	8:9f5d03666baf3137a6338928f6ab5100	createTable tableName=app_ent_tab		\N	4.20.0	\N	\N	6555877525
141-fk-app_ent_tab-app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.497648	224	EXECUTED	8:f85b76c17df985d4b1900a8d06493de5	addForeignKeyConstraint baseTableName=app_ent_tab, constraintName=fk_app_ent_app, referencedTableName=app_tab		\N	4.20.0	\N	\N	6555877525
142-fk-app_ent_tab-pfl	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.521926	225	EXECUTED	8:1d8aa21d981eda7972c4692087dbb53d	addForeignKeyConstraint baseTableName=app_ent_tab, constraintName=fk_app_ent_pfl, referencedTableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
143-idx-app_ent_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.545068	226	EXECUTED	8:59c6c79cc833a79d2dcabc6388650b66	createIndex indexName=ana_ent_app_idx, tableName=app_ent_tab		\N	4.20.0	\N	\N	6555877525
144-idx-app_ent_tab-ide_app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.560375	227	EXECUTED	8:a39f4bfb996a1ecd3095d5a928b492c8	createIndex indexName=ana_ent_app_idx2, tableName=app_ent_tab		\N	4.20.0	\N	\N	6555877525
145-idx-app_ent_tab-ide_pfl_utn	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.574939	228	EXECUTED	8:c43ce4112d3f651a041e92edb2505e0a	createIndex indexName=ana_ent_app_idx3, tableName=app_ent_tab		\N	4.20.0	\N	\N	6555877525
150-app_rol_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.595332	229	EXECUTED	8:fb14948de6d378fb03c899df048dd361	createTable tableName=app_rol_tab		\N	4.20.0	\N	\N	6555877525
151-fk-app_rol_tab-app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.620366	230	EXECUTED	8:0e550dfcf2d47433d0751b31d1ed6ebf	addForeignKeyConstraint baseTableName=app_rol_tab, constraintName=fk_app_rol_app, referencedTableName=app_tab		\N	4.20.0	\N	\N	6555877525
152-fk-app_rol_tab-rol	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.64464	231	EXECUTED	8:40f8f2c23947215cab2be7b5480f439f	addForeignKeyConstraint baseTableName=app_rol_tab, constraintName=fk_app_rol_rol, referencedTableName=ana_rol_tab		\N	4.20.0	\N	\N	6555877525
153-idx-app_rol_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.65876	232	EXECUTED	8:093ac1f96f3b4fdd8259e67af5c938b9	createIndex indexName=app_rol_idx, tableName=app_rol_tab		\N	4.20.0	\N	\N	6555877525
154-idx-app_rol_tab-ide_app	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.675377	233	EXECUTED	8:cb0ccb814ddb0020613824577cd12824	createIndex indexName=app_rol_idx2, tableName=app_rol_tab		\N	4.20.0	\N	\N	6555877525
155-idx-app_rol_tab-ide_rol	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.692534	234	EXECUTED	8:bb886878315d76b97827cbfdd66a3d14	createIndex indexName=app_rol_idx3, tableName=app_rol_tab		\N	4.20.0	\N	\N	6555877525
160-app_pfl_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.714388	235	EXECUTED	8:98581a88e692a9e95a7029a6086aaad1	createTable tableName=app_pfl_tab		\N	4.20.0	\N	\N	6555877525
161-fk-app_pfl_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.738044	236	EXECUTED	8:38761a73adcc2b8efd3d9bdf70ed12d3	addForeignKeyConstraint baseTableName=app_pfl_tab, constraintName=fk_app_pfl_pfl, referencedTableName=ana_pfl_utn_tab		\N	4.20.0	\N	\N	6555877525
162-fk-app_pfl_tab-def	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.773758	237	EXECUTED	8:d759f85f7896cb9ec17804ca0f144231	addForeignKeyConstraint baseTableName=app_pfl_tab, constraintName=fk_app_pfl_app_def, referencedTableName=app_tab		\N	4.20.0	\N	\N	6555877525
163-fk-app_pfl_tab-last	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.796239	238	EXECUTED	8:f0097ace91bec33f82c757d0ba7ae932	addForeignKeyConstraint baseTableName=app_pfl_tab, constraintName=fk_app_pfl_app_last, referencedTableName=app_tab		\N	4.20.0	\N	\N	6555877525
164-idx-app_pfl_tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.810317	239	EXECUTED	8:278f6e309f17059e5f45a36244d4fa5e	createIndex indexName=app_pfl_idx, tableName=app_pfl_tab		\N	4.20.0	\N	\N	6555877525
165-idx-app_pfl_tab-ide_pfl	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.825566	240	EXECUTED	8:db77b4e1289b2ee0c02e26901699a59d	createIndex indexName=app_pfl_idx2, tableName=app_pfl_tab		\N	4.20.0	\N	\N	6555877525
170-mnu_adm_usr_fav	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.843017	241	EXECUTED	8:9b53dd897abe87b7f054cd2c3765cb04	createTable tableName=mnu_adm_usr_fav		\N	4.20.0	\N	\N	6555877525
171-fk-mnu_adm_usr_fav-usr	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.865385	242	EXECUTED	8:65e1b0368adc06c9d1cafad3f1488be4	addForeignKeyConstraint baseTableName=mnu_adm_usr_fav, constraintName=fk_mnu_adm_usr_fav_usr, referencedTableName=ana_utn_tab		\N	4.20.0	\N	\N	6555877525
172-fk-mnu_adm_usr_fav-mnu	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.891587	243	EXECUTED	8:d22fd624e8cc97199368400d371287e8	addForeignKeyConstraint baseTableName=mnu_adm_usr_fav, constraintName=fk_mnu_adm_usr_fav_mnu, referencedTableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
173-idx-mnu_adm_usr_fav	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.909673	244	EXECUTED	8:30c1648d4d7a7c2648a3931e1560da2d	createIndex indexName=mnu_adm_usr_fav_idx, tableName=mnu_adm_usr_fav		\N	4.20.0	\N	\N	6555877525
174-idx-mnu_adm_usr_fav-ide_usr	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.926033	245	EXECUTED	8:1122be0a9579a3ee2fc02c73d82ddc15	createIndex indexName=mnu_adm_usr_fav_idx2, tableName=mnu_adm_usr_fav		\N	4.20.0	\N	\N	6555877525
175-idx-mnu_adm_usr_fav-ide_usr_dupe	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.942531	246	EXECUTED	8:3b6c5fb866ff69a37e85cc04a79dfda9	createIndex indexName=mnu_adm_usr_fav_idx3, tableName=mnu_adm_usr_fav		\N	4.20.0	\N	\N	6555877525
200-default-ana_ppo-tab	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.953381	247	EXECUTED	8:ee4bb203c1ffc4da48673ca0b9c12d1c	insert tableName=ana_ppo_tab		\N	4.20.0	\N	\N	6555877525
210-default-mnu-root-1-home	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.965559	248	EXECUTED	8:d755d48d0f543218cadc25e708bd2cc3	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
211-default-mnu-root-2-entity	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.975581	249	EXECUTED	8:b8fceb5f788ffabd9fdfd4486076bce3	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
212-default-mnu-root-3-rules	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.984292	250	EXECUTED	8:62b82b18a0177dd0ba63b316a880e39d	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
213-default-mnu-root-4-org-chart	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:19.993413	251	EXECUTED	8:9d9d8ac2a6507c70276f4e572f9cd43c	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
220-default-mnu-child-5-roleDefinitionList	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.014454	252	EXECUTED	8:991e16a5726ae0a890d0b9f51b63c370	sql		\N	4.20.0	\N	\N	6555877525
221-default-mnu-child-6-adminRoleDefinition	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.026596	253	EXECUTED	8:59b39bde7c25b13c96f17ae1b1d9dfd4	sql		\N	4.20.0	\N	\N	6555877525
222-default-mnu-child-7-userManagement	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.045943	254	EXECUTED	8:178d4ab115af81d2768e1d002f2481d9	sql		\N	4.20.0	\N	\N	6555877525
223-default-mnu-child-8-profileManagement	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.05734	255	EXECUTED	8:1ddd82b25a905c542692ee06499cf371	sql		\N	4.20.0	\N	\N	6555877525
224-default-mnu-child-9-groupManagement	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.069138	256	EXECUTED	8:37b563a61b69f2b1bee8eabc772afa3f	sql		\N	4.20.0	\N	\N	6555877525
225-default-mnu-child-10-organizationChartManagement	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.082734	257	EXECUTED	8:780adaf47552ed3b9e8773f308bce276	sql		\N	4.20.0	\N	\N	6555877525
230-default-mnu-root-11-apps	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.090707	258	EXECUTED	8:7adb04bba2edb55e023d2cbb77c9db3c	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
231-default-mnu-root-12-related-item	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.100847	259	EXECUTED	8:7e3ef62ae529d67392948b53372afa05	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
232-default-mnu-root-13-settings	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.110259	260	EXECUTED	8:4f62ce89311a93970c4df838b879d540	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
233-default-mnu-root-14-documentation	stefano.pirone	liquibase/changelog/db.changelog_001_v0.0.1.xml	2026-08-12 17:31:20.118846	261	EXECUTED	8:80499c876d777a7074b836b880a53ca2	insert tableName=cfz_mnu_adm_tab		\N	4.20.0	\N	\N	6555877525
900-ana_utn_tab-pwd_hash	local-auth	liquibase/changelog/db.changelog_002_local-auth.xml	2026-08-13 07:45:09.620718	262	EXECUTED	8:671653765d3a2986173d57d6afa1c089	addColumn tableName=ana_utn_tab		\N	4.20.0	\N	\N	6607109474
\.


--
-- Data for Name: databasechangeloglock; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.databasechangeloglock (id, locked, lockgranted, lockedby) FROM stdin;
1	f	\N	\N
\.


--
-- Data for Name: user_login; Type: TABLE DATA; Schema: zoon_client; Owner: postgres
--

COPY zoon_client.user_login (id, user_id, username, login_at) FROM stdin;
\.


--
-- Data for Name: all_tmt_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.all_tmt_tab (ide_all_tmt, nom_all, fil_all, ide_tmt) FROM stdin;
\.


--
-- Data for Name: ana_dto_flt_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.ana_dto_flt_tab (ide_dto_flt, key, lbl_flt_mul_lng, flg_att, flg_sel, rsql) FROM stdin;
2	0	{"it":"Tutti Items", "en":"All Items"}	1	1	==0
3	1	{"it":"Miei Items", "en":"My Items"}	1	0	==1
4	2	{"it":"Items del mio team", "en":"My team Items"}	1	0	==2
5	3	{"it":"Items preferiti", "en":"My favorite Items"}	1	0	==3
6	0	{"it":"In qualsiasi momento", "en":"At any time"}	1	1	==ANY
7	1	{"it":"Oggi", "en":"Today"}	1	0	==TODAY
8	2	{"it":"Ieri", "en":"Yesterday"}	1	0	==YESTERDAY
9	3	{"it":"Ultimi 7 giorni", "en":"Last 7 days"}	1	0	==LASTWEEK
10	4	{"it":"Personalizzato", "en":"Custom"}	1	0	rsqlFilter=ge=dateFrom;rsqlFilter=le=dateTo
11	0	{"it":"In qualsiasi momento", "en":"At any time"}	1	1	==ANY
12	1	{"it":"Oggi", "en":"Today"}	1	0	==TODAY
13	2	{"it":"Ieri", "en":"Yesterday"}	1	0	==YESTERDAY
14	3	{"it":"Ultimi 7 giorni", "en":"Last 7 days"}	1	0	==LASTWEEK
15	4	{"it":"Personalizzato", "en":"Custom"}	1	0	rsqlFilter=ge=dateFrom;rsqlFilter=le=dateTo
16	0	{"it":"Aperto", "en":"Open"}	1	0	==false
17	1	{"it":"Chiuso", "en":"Closed"}	1	0	==true
18	0	{"it":"Tag", "en":"Tag"}	1	1	generalTAG==generalString
19	1	{"it":"Asset", "en":"Asset"}	1	0	generalASSET==generalString
\.


--
-- Data for Name: ana_tmt_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.ana_tmt_tab (ide_tmt, ide_ppo, nom_tmt, flg_att, tmt, lng_tmt, ogg_tmt) FROM stdin;
1	\N	NEW_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Gentile utente zoon,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;la presente mail viene inviata per darti il benvenuto nella Piattaforma zoon.</p>\n<p>La invitiamo ad accedere all'applicativo zoom per attivare il suo account Temporaneo.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="http://localhost/zoon/">clicca qui per accedere a zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Benvenuto nella Piattaforma zoon
2	\N	NEW_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Dear zoon user,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;this email is sent to welcome you to the zoon Platform.</p>\n<p>We invite you to access the zoom application to activate your Temporary account.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="http://localhost/zoon/">click here to access zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	en	zoon: Welcome to the zoon Platform
3	\N	RESET_PASSWORD_REQUEST_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Gentile utente zoon,</p>\n<p>abbiamo ricevuto una richiesta di reimpostazione della tua password.</p>\n<br><br>\n<p><a href="${baseUrl}/authentication/recovery-password/${tokenRecovery}">clicca qui per cambiare la password</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Richiesta ripristino Password Utente
4	\N	RESET_PASSWORD_REQUEST_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Dear zoon user,</p>\n<p>we have received a request to reset your password.</p>\n<br><br>\n<p><a href="${baseUrl}/authentication/recovery-password/${tokenRecovery}">click here to change your password</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	en	zoon: Request reset User Password
5	\N	RESET_PASSWORD_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Gentile utente zoon,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;la sua password della Piattaforma zoon è stata ripristinata con successo.</p>\n<p>La invitiamo ad accedere all'applicativo zoon e cambiare la password entro un giorno dalla ricezione di questa email.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="${baseUrl}/zoon/">clicca qui per accedere a zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Ripristino Password Utente
6	\N	RESET_PASSWORD_USER	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Dear zoon user,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;your zoon Platform password has been successfully reset.</p>\n<p>We invite you to access the zoon application and change your password within one day of receiving this email.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="${baseUrl}/zoon/">click here to access zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAOAAAAA9CAIAAAA77/JHAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQUAAAAJcEhZcwAAEnQAABJ0Ad5mH3gAADJvSURBVHhe7Z0HgFXVtf55/yRGOgwDMzDDdNoAooDBgi2WPKMmaowRhQGGOpRQBhgYmqBgjCYxGksSk9j1xa5UKUMXEAw2Okhnern93nPuXf/fvutymDgDakyMeW++t9/JPufsvdbaa3177b3vvYON5CsgcgbEXovYVsQftIJWOCxCaUADviz++QSVcMQK+iKhgNhBU6yAWH4JByUSinVrQAO+MP4lBJWIJWHLXE0JxYodiHWrhViXBjTgDPhKBLVPFeUZMLw0yTIgYZ/4KsVTJv4KCVZKoFy8pbFuDWjAF8a/hKCRgEuCbrG9EubqErtGrGpoGmvUkDIb8IXxlQjKppJiOSt1xJZwSMJ+8VeJDTVrxFcSKt4bOPaxlO4R91HbtsNRNHC0AV8Q/xqC+ipDlceO73xvzevPPP2bu5/+1Zyiv/7hwJZllmUpRxsI2oAviNMEDUZLBMpFPBKujJVItYjPFgsWniYixyDbooTcMFLcIVMCPEOKt0Qqd8m7z8kjI8qG9aj8Wcfw4CwZ1jU8JDswpEv1/CxZM0DKNkhVhRwz7PaJVEVcfjnqlU9DkcO2sE8NIygcNiWqk6IToXbhIdoaPrn634+vRFBIUlUZ0I7VPrva4+IwVLLsqfdmDdgz9rKy4T0jo86TUT3gaOCuLP/gzsWFHT+Zn+R+aZ4cPyY1EvJIleFo0CuH/XJY5IRIhaEdgqMcbSBoA04TVI875vMgDuDhGlMi7oj4YEsAkkaLctFmfYajYfPBJqWquljCpeL6UMo3uF8uPDz/v3cN61SSkxYYmiWju9vDu7nvyqoZ1M09+oKTwzvt+XmXiseul/dnStXLIjtEagKBgD8gVjT9irjDUh2SajSi6O8BHWuXBvyfwFclaHWAi99fuktC+/a/cs/79/30wykXV83s78nr7s1J9w/JDA3rGhzazTu0Z/XIXodzUsvnXRJ85vaqRUOLN80PVa2BoMFg0BeQkEV6doXtKitcafOwgaANiOI0Qc25hbibxTVoDjphP8t9dL0Xt4grWpSmUNIQNBKwxOMLHxPvdnGvOPDg1RVzOwfz28nP20lunH1nm8AdHawh3STvwtCYvjUjepQN7uwa0tmdm+l/MEne7FdddNmJD24Ilf9e5COjB6FQ0kcqhfJ+t3iq2QQ04P88vhJBw+Kv9h+0j6/a8eTwj++55NDk9rKwq4xuFbzjXPuuNpGctPDQbP/Qnq7cHjUjenpGn2fl9Sod0KFkTnN5q59n/VV7N15xcMec6uNLxec3QqMlHEapIWiVsP1twP91nCaoWblNsaMctSJiQRjoSB6jwE52iLb5JInFPSC2R0LF4n5PDjz/0W+v/2RqmndGc1mYKSPOMWVIe8nNjgy7KDCoj2tAtmdgJ8nNkLw0GZ0sQ1vIrA7yXA9Z0aVmU7fi93rue6+3dWKeeFcIW1E2E36xwkyJCpeUGauYNmcqp8HE0uNUA/634SsR1Hto2drHczbMv/Tkfb1Dc9vImO/KhFYy8ruSkyA5nUOD+1pDLgwPuzAy8nwIag+Kl5EdrDu/GyxoK8/3hKAlRelHNnU9sL3vgS3Dgsf+avJoQMIeCQQNQSnGqs+QsnY5jQaC/q9FXYJGi/koPcKe0M8xyDJXgh/2VUmw1JTA4cjeNXJw6ScLriqd171mTlawoJ1MaiGTWspYNqDpwaF9vEMv9wy5hmIP6SM5mTKoWbS0kuFxrtFN5Lk+sqxzaG185YZGpdv/68TmuJJtl8uBe8S/VUKVEbfLHQiiEVPCEQtLwuGwbZkZE4GKUXYGAxGLSSQSCASCIbPvqKwqoV4v/GdA7HUdILaiwkwPDnDO1wo+n8/rZZIa1NTU8JyKXm3bDoVC2szj8ezcuXPdunWrVq1avHjx2rVr9+3bR1/eqkZtz61lPrszKrgCOmqlLrQlKrSx3iLNuMW2uaXv3r170bho0aJ33nmnqKgIpS6XC73aWNsjgfbUdVxUVKljDO25ut3s6Yw6wJBVEXUE0p7G3AKE8EpHDfAJNqxZs+bNN9/kSr2ystIxlSvdow2jITs16s/F5xOUgtWeIOxg9S2n2Ac2SemOzQ/lfTT/iuK7s6tnZ4Wmt5PJLWVyKxmXQLL051zgzulfk3MVJTjofBmYLnc2NmVIGxkV785rKs/0liVZobVtqjY1Kn//W2XbE45tuqjk3fG+va+K64Tgc9xkPmDFicaPBhhFZieBh6O5nT1wzDPmXPXW26927ZZ53hnQ80uiU6dO/fr1e/nll4kK8nE9jjYOibrVoalCvxt7/vnnr7nmmoSEhPbt22dkZKSnpyclJWVlZVFPSUnp0KEDldtuu+2NN95wenGtqqrS28/I/AyU1gAbaKlWcX388ccHDhyYmZnZtm1bdHXv3h0tiYmJqampDKFz5849evS4+eabn3jiiaNHj6oEcODAAa2UlZU59FJ71Az4RJsrr7yyV69eyETI+eefj1u6du3Kk/79+9eeS6+//voNN9ygGhmyVkBycjK3vXv3/vGPf7xly5ZY688baV3UPiR9FvprOV6F/S6xKsX/qRxYbsrhtz6+7ycHp/e1JifKlASZmiBT2snUDjI1Izwp253Xq3LUlZSakVf4hl8eHtZTctNkaDNTBqUFRmSWjmkkzyXL0jayrnV4Y4vItjaBTS1q1jctX9O2cstFcnSu2OvNnHDDBqYyhRvqxoNMe9gZIyhbVbc7Gjx72fK3OiS1xTv1Aop8KUAvrk8++STMQ6nmFYVyVP1DBdePHz8ecsCSLl26EEhCCDMgCtf4+PiOHTtmZ2fzkDbQl7B169Zt4sSJZDgni6h81XUmFBcXc9WW1HNyctCFRkxNS0vjyjCZBtShFEp11Ghs164ddPn+979/55137tq1Kyrs9IjgJT6E684ccAC9kIYo5CCNW+Qj6sILL+Qtk/aFF1647LLLmBukgL59+6KLZnTBFTSjI6q5wm+Gf8UVV+zfv59e9K3tz8/F5xPUZGaSKQQ9slVOrKN89ODA9+fddGzOJXZ+e5maKNMSDUch6JR0a0K3mlE9i4deQikbcnF1DuekLpGBHeSucyiRu1INQcf+lzybJEviZF0ra32z0OaWnnVN3JtauDYllW7sW7J1pHffs1Lm40RvRaptqbHDbsv2GnOMlYadfp/ZCUfnjjHb7/e88ebL3bLhQP3AZfUi9roOyBZcX3zxRV2hUMFVsx3LFleeE9cHH3zwggsugBw05qosIYMSMwIDEckfMJXIEV3UQVmuNNNU99RTTyFKY6brL5Uzoby8XCu//e1vIQpAEZKpIIrcBifM3EpJwRiuEAX6Qg5uaQlQfckllyxYsAAh2I862KmJE+gYAezRtZi+yKQ7ZgPMRiaT7eKLL6bB5MmT27RpQ7bmCURs1aoV42VcqOahjpEndOFWyU39f/7nf3S8QD35uThNUD0AGUAMU0LRrz0D4q+UYLGc3CYlRYd/cTPl+NTz/IVdZEa6TGwncHRax8i0FP/0DN/0zjX5WaXjUqvy0lyj0nwjUn0jUnwjO3pHJrtGJ1XnJVWMbF8zIe3wlG/Li2myOFlWJgeXtw8ubytr42VtG9nUTja3rVzTo3TtTbL/fpF3bWFhKotIWShcZoUZmAmhjWlsQ2y2oTHnBgLe555/KiExDn7Ui2jg6kHsdR3gekj217/+VUmjUSSoWmFl5Pl1113XokULCIr3oQLeRyDhdAIDJ3gFU4mW8pJbokWoEE4XsumPfvQjZOqq52zR6kLnxu7du0mE9CWHQQtA6oKdqkjnG+pgLcKp8FyHow14S0bn9sYbb4SF8OMzWbO6ulqzOByiAXYihPaowHisVZKht0+fPjxkLHrLeGlAYzxAM6681SHTQIfPnCflc/vYY4+xAvwje9AzEpRz9cmd4t6967Fxu+ZcSykt7OOamiH5STIpwRB0arI9paOvIM03vZNrSqfyn6dDUPeoNP+IVL8SdBQETa7JSz45tE3FmKRPJ7HEdzQEXZMua9JkTbJsSZai1pE1reTdttXrzju28gc1Wwuk5E3LfEFP5igPS9VpgrJFjqbPUDCMH6OkCb+zYnHnLhnM+HpBbOoFfqwXBB63QtDPLEZ6yw6MSJO04EHz5s2hCyGhPQKJBHXYQJwILTHjCS2BBgxjYDAVogVvaEbklKBnX+JZnVkoId+ll17atGlTaEpWgyKowGDqSEYFoAIPdG6gF/nYiUbsoUIShWfUVayu77qnZHS1x0tj5CBQfaUSnGFGJ0g2DTCJgfDcaR9NuGatwDCMgb50Icu2bt0aCdR37NjBkOtuKurFaYJCRkr0dxqWbdgZMKci2yUVn4rvwI7HJu++98eVcy+hRKamyITGMu4cmdBB8tOtqRk1U9PKZ6RXz+7kntXBP7VVKK+RPbpReFSj8MhvVY+JOzE+Zdfk8ygnCv5fxexz9xa0Cj71Pf+rF8nyflIEQRNkdbwsbymL0mVpd2tVL/ea89xbMiv29ih3bY1y9ARpy45wrMZ9FoGsqXbHlnhoas62/pdfebFNfEscVC/wS72Iva4Dwo9/OYM7pwHyjZ5tOW2o33E0rlceQAIeQhdAR02iVDRmxE/XYtXoXNm3sTLS96qrruLMq4rqBapJWi1btuSKCuWZplIoiGTd7WESZlBhdYYiSinAE+ykmZIJ43nLVfe1oPZumM0Go+aKFvqqqQqtMwORgxnIZIzo0uEzadGILhTxipY85EodXex2ICg7UYbMtESXbp8+F1+AoFbFe889sOGXI3fOu7Hq7ksoMiNTJjaR/OYyPlEmpgYnp1Xlp0DQmjmd/XM72jPi5RcdZWFHWZAqCzLk/gvkwf7eh26kyO9S5dG04ntTrGcuqn7hfO+r3V2vt6p+7ZzQa9+Wpc1lWSdZ1NW/rDsErd6UemBr8u5Pl1a6P47IsYiUWqcIalJ8LIPa7KO4DYett95+LTPLRKJe4JF6gUPrBT4dMGCA7pY0eM50v/XWW3E3bXA9kskiyKE9T5S1POcJQSKEVDROPI+mFZNXCDAtudIAHsMtYjxt2rSzrHpDhgzR+QD19eDFLaIgCqRRtmEAMgEa0U4bKnpLS9XOlIiLMxsh2oNRo0bpB0Cg9sE8OueDEBTLVSzSUKRKVSMVXlFXcKuEpoJkbUYDKvTCHoznVolLdxb6mLLPw2mCstVx2yerzN9qCMZ6ghHxuKV8vzy/UApvlJw0GZYqo9NMGZxQk5scHJMlufEyvJ0MTpUhGZHcTNfwdP/cDHmld2RZqmtt6/JNjSlV69p4V6VGFp9PCa7N9Bely5Js3+/iXbOahmfHWVNbyMx4U7k7Ljg/PnRvO5mfIndnyZyuMvsCuf8yeXWcVKyQ8B6PBMtt23zmxf8Ty3C1yEk7ciwgVZ6wf//h6jUbPlp5BqxaterNN98sKipaunTp2rVrqffv3x834TsQDavZPqpPYdW111576NAhdYpGi40EM+GBBx5QirAHwNHqd/oSG6IC1XjL2p2bm4tSDgSvvPIKGkeMGMHzfv36kfNIeKhQ9vCQCmZQRyCNlSWo06VWZ8UzzzyDSZhHYwJMe2UG2nmIXmh00UUXTZo06emnn3777beXL1/O+ZpbZNIRLbSHykoR2jOpqDMKJLz22musSM7uovaKoR3rBTMKyZAPMHxa3nTTTcOGDWMi4Tq8oUYyWHxiXJyVpUNQxlO58sorVdHn4u8IGjJfMNrkDThq8m91lWxfdXD6gLKhvcO3t5ehHWVUqilDEtzDU85CUHknw7OhTeXmppSaDe0MKZf2pgTXRAm6NNv3aFvX7FMELWwTKmzhn9XSO6eVb26cNbuDzEyV6RlS0N2a2cvzu5/YGx+RwMduCUBJd9j8CoBDrxLUso/4jdk2s6kidjqsH7qgcBDhKPDwww+TvVjs8CPrprINRxM5OPS9731v+/btNIaa0a6x3SEnlWuuuYa4AlwPXQAVXI80QoW0uXPnKqucQ7eGvKKiYvz48WhxQoU6uhA/GMMtx7LbbrtNuwCsVaXIufzyy1GEcJqpnUoOntCXeOfn5x88eFA7AsymO5s8ZtSsWbNUPl2gI4015SuroDvEOnGCHVRsjM5Cweqhc6leYDYURyDdH3nkERQxgVGqB3O2K5iEUjysexKs1bHTF9UMB4p/9NFHquvsqEXQiI+CmZ6A34STcmhn6Z8XfDzy8qrBXSUnSYalSW4KJTykQ9Xwzq7R3exhHSMjUqyhne3czoHhnStHZnjuzpRX+siKTqEN8d7NzSjBjXERjkHvZJuyMi2yIlUWdbceTvTNbCWFHezJCVLQMVSQ6J+R4J7Vzj0rwcsutrCjPT3NLsjyTsmonpq97/FBUrzay1neJPmIISjnd5NMK4L2SZfN87B5GDa5p16YwUUimpYWLVqEgzh94z4ch/sAk56HulSx9Yy6w5xqdd9JtOj+0EMPERIa42iCh6MB7Yk3iYGAvfzyyzSGkaoR6ALKLeFH+3PPPUcXdGkv5CANAjFDWHl5hWo9y6NOK3Rh04Z8uiiwM6rZnJSZTuRdo+nURw3AmVeAISABjWRQdopopBe8RDsE5fbcc88l09MSCx0JAGs1C9YL+mL2LbfcogPEWq7ObgFgA4kfU/EYcnRpQh0VLOc5NvzpT3+KtT4r6iGoLxgwtlqWb9u6LbOH75/wg9CYvjIiQwYnR+5KoNiD29eM6uoenX1Ggq7sZG1o69vSjBLaGCdrIWh3U04R1H4k0a8EnQRBk8OFScGZHbxzEim+2UmBmSlKULuwa+mErC0LbqjY8YInUorja7zRDOolaRqChqXMHa7whgPBkIRO++ezwF8EgOvWrVuVGU2aNCFgTGtcBtsgCnOaeD/55JPaXkmmGYXpyi0bfPpCRA0PHtfukIbro48+qnEi0WovrvCbvspyQNQXLFigyxyi0EidgCETCdQJuWZctRZ6sRQSYE3YzCgsRx23ZHEkkL2UVWRoKhig39CqRk2N4Je//CUa4QQdW7RogV7s170vxP3Zz35m8tGpRUbloP0sBIV2nNKOHTtGe532zoea2KxPqBQUFDA6vITx0clltq0ME+2MZcaMGdrl7KhFUCJCYbw2B5CAVB6qXvqnjeN/cHhsv9CITpLTPvKzuPCABIoM7eTL6+seeYGV2yU8vFtwaHf/sB6ekdkleemu+VGCLu8cWRsf2tiYYm9oKmtbyaoOsjJJ3kmU5YmyqEv4kUTvrDiZkR6ekCZTsqSgU2RGpjUzNTgrxT+ro39Wsn9mSqAwRWZl2ePb7rznin2vzRbroJA9ox+GmcNSiKnktQxVA2RQsyMJGufWC3U9yyUhgZfKKnxHkPT7GFyG0xcuXEgzFkfoSISo42ulXUlJCdHVjrhbWc4tdZ5DI2cp5wpUI9BoAQKGKOjLFoK+0IXVlr6EijpRxAaoj1666IKLUuUTXEERZKIjMeYWy6+//nra0FgTfFTJZ4FVNCAZX3bZZTq7mjVrxuqhBGUs1JF58uRJGqvNzCukUce2KBvrAdND2en8YoGrflgGtDuVXbt2IZxp77hLHcjAGQ57Vm1/dvw9QT0c36MctYJyYk/x649B0ENjvhcYlimDEk0ZkmLK8C6uEeeXD84+M0E7hdfEBzeeS7HWN42sbSkr28vKDqcI2jXyu/a+2W2kEIKmSn6WTM20C9KDMzr6C5O9hUkUX2FH/4yOMj1NJibuuvfK7U9NCAf2mi83+T/GTiHFh2v8kZqA+GIEDemnuPWAwR04cODCCy9k+gJc3Lt3b+UZlcaNG1MZO3Ys5CA8Sg5dqYku/EYC6yBtiCtMIt1CbuUrtMbjr7/+etSDMZC6EAJUNVF0tqTgV7/6FdGCbQjU5V4zMVYhdvfu3dqMLu+++y7yMZjnylEMQLvGmzXUYT/LK3XUwQx9COewnEpZmfnV4uOPPw47EaJ9EQhL4Ch1xK5evZo22l674woaRNlYDzAbsbW/WdD5TB6FpshRHyIKg3GUYz99GSndMeMnP/lJtOvn4DRBwyHzzyhFfy4UNp8ulX1cs+ThrZOvOTbhwsCIrCgv02VYlik5nf2DunsHZktOtgzpERmcHRjW3TOqS8mYJNf8NEPQpV1ldWJ4XYvQBvagTU1Z38pa3zpU1EJWtJDl6YEn4qvntbZmp4UmpsnkLJmYKZMyZHJHmdI+Mi3RLkiwppsikxMlP3XP3ZfsezFfXDskHDB/fWJyvNlx+iTsiQQoPpZ7phblDMBlt956K8HWjIXXyAEEADC/8d3VV19NM5zrhJxgq9MVY8aMwae0VH7DKiomIUSXZk0hEFGzCOo0hSAEmP5RDmlEDx8+DC0gJZYgCpMQi0nUMUa//wSlpaX3338/b5GP5bohoSV10KtXLxroXgKxmr9B7Y/GlHA6Chq0bt1aLYcoiIKvZG7mCU8efPBB2qjNTjo8C0GnTZtGGx0OpGRx0C4qAWCGJtfbb78dRWq5zg3qjAjVN9xwgzY+O04T1CYDMaKIREJBCVWLa1+o6I/bplz36Zjzq3M6Civ74GTJSTFlQHpgcE8ZdeEZCbqsmxS1D69vaW1sFtrU1JQNra31cacJ+vv46vm1CDoJgmZKfopMTZKC9pEZ7cOFphiCzui0c3a/8qX3SvXfIKi7kt2n+T0q+ZJLwPz6P/rXpdwEz5hBp0yZQlAJNt7Bv8xgkoc6Dq+x/OkWSmMDR3UPR0e9JcYwmEDSmC7qZUKLKM43cIXuygMyh1IEOIcGXTS1gUrGErYWdMcqsguA6PAGyfPmzYNMGmkWQTUYvSiiMTxWKpP4jehTAgFalK+auTWHKXFRDZshHIpUCwa0adOGHYXKz8vLo41aqLRGLP7hVb3goKnfvuqEBM5+l8yqqgFmjBs3jnmIXsxGNXpVAvUvTVBmQWnYfALq57wRLBXrqOxevOWeOz7Ov/JkXi//yK4ysrMu8aEBCaGBHWR4ptyRJCOzJTe9amB85ajE0knx7vuS5fW+8nY3WZYqK9pbRW0D6+K8G9q4NsVTrI2tZXM7WZHs+nNc6cIWrjnt7RkZMilVRiXKpCzJT5O8eBkbx7leClNDUxJlft/jEy/Y9eAtob89Q+qRsD+MQ3CgZeYSpnqiJzvzk6tAtESBo/Gykwt/85vfaMrRr9p0fSE26inCwMmJZg6x6I6LkaB8hWfQ5brrriO9KTud9KnHjh/84AdEwkkeuprXDjZX560+YRuKGYQNOUp36ojlmpubq425DhkyhLiS7AknFW2PzVRuvPFGnT/AqUAXZYxqcYjC0BgLQ8Zm9GoCQ45yndsBAwbQDI06ZIAch0x18cEHH2iz2oqcWQF0CDzhJMToUIHNqg5gBoPFb9r47DhNUOKDa4m6T4Ju7wlD0Iqt/jcWbBvT7+jI7q7crCB5lCRKGZbOch8Zkiq3t5chmeYXyqNSXWOTD41qfHx6c3mumyzpKSsypShZ1iVaG9sF3m3n3ZJAca9qHC5qEVzUtuL3zU/e27R6VoJVwC4zRSZmSF6SjEkwSXRaSvQr/kSZm+n6eVrVjEvdL42Xw4sMQUMe+6wE1fA41IQlr776KtTEQXBUDwdkPq7c4jgqNKAlrtT0QxflFi7WwCu9oBRC8Cx8ogJwNERn5eKERGBozKLm9CV1aXc1CegEoCVP+vbtS0clnBIUUOFJfn4+HXUIt912G0zSLxJRR51muh+45ppr1ELMU5Y4cFiCEBZfNam4uLhPnz7IRwLSoClCqCMT9t9xxx20UVHaneX7G0dQMii7BrYVBL4iSAKvFrtYDm/c9ptxO+bc/Mnki45N6FYxKZVSM75l+ehG5cMayYS4yPhWNeObVOY3OTHtu7snNyq5v4Us7iev95Q3suXNrvJ2F1maJcszQ6syrVXpUpQhRVk89P8huWJBW/fMJGtKqozvKOMzZUSSjEqWSZ1larY9ISswsZNnTt+tYy4+/Pvp8smbEtqPUVbIaz5cYuyc5cP6d3wRr9mbsMRbppxaWHEQvuPAgXdwDU4hDKyqzZs3x+94h1ueP/TQQ9Ghx2jEVcMJ1MV6y7Vfv37kWvUsVwRSUdfDXSU3UDnO4g6c3aG+0ogyZ5SOSlAEAiowvqCggAaayXJycphIPCe0NKYNZqMXXHrppTRwgFgn+cESDNbp4VQgK0JQpxvfHtGf4aEOsYxi+PDhSKAloAJg9lmW+H8PQaEkGVQJ6hHiXm4IWvGB7Fokb94TenyQPH6rPHaNKfd1lXkJ5tv2qe1lUlvvpBZVU5pC0EOF3y57oJU820neOE/e7C5vdePAbr5hfyfLWp1lr86ILOkgi5Psv6bUPNquZH5cVUGCfyKJs4PkJsiYNBmXLiM6hEcmhcZneMdnHBmX8endP5blT0jNNgl/Go6UhC3zI9Ew0T8zQZUHJLN9+/aRqAiDRoJN2znnnEPm0CcEfvr06co//ZAF6K4ft3Kt7Xr4N3ToUByNc/EsFVys7qbO0gk5dC9IS2dTCBxRGjDewl1uib3GTAWaoEU/x2bycDBy5sbChQsRztZCG/MWdeQ8wGqgonQIKlxtBjx0lhGgPwphq0D2pS9CHMbrKFDkUApQZxTfuAxq1IXNXwIxYhKCJ8yZ2YqY39JXyNEiz6aHXMtGh5bcSJElvWV5kixJklc7ydvdZQULend5p4ss7xJ6OaXskZZlC5q67m7lnxMXmNPGNzfOPT+uckHLyoUtA/NaB+e1885KrMhvVzK2bdWoDoGRKTI8TQYmy/BOMqpbILfr8aFd94/uvW/8RZumXlu2+NXQ8X0ScYXEW2l7vCzlYQn6bLPKG4JGKJ7oP+EswRBFswixwTWXX345LMQXeIeE0aJFC84Z+IgnnJDYdSmVncSDT9W/rMUmSqe2lRrsl156iQCrZ/E4INjU8TvE2rZtG41hDL00Ztw61EGsUl81Pvvss3QhTgjhinnRqBmmQtwNGzbQETl0WbJkCU9oRhtyJxq1wnzDEk4qGI9tDi8BulQvV97q6BhRUVER3nAmgwpBGpZQQRHNHOOpMBbUaeO6+LcRlOIPW96wRZKKrqUc6QNSfVg8O2T/CxVvDyt/6TKKLL/QLNavtJZXsuQNcmS2LOkkizNlZbb/peRPZjcqX9jMPa91YG6b4Nx4/91tPPe0qVrYquq+VjWFTaqnN6+Y2qp4QuuTefEVIxJ9w5MkN1WGZUQGdLAHptgje5SM6Lkzt8fRqVdWPDlWDu40//5txOWxqissl8kJYbH85l8Xq5egvFfXcLxgLSP9cFYlBuw72YHxRJdI1nrakHKckBBIjasmHnW0RpdQUTly5AhexrNI4+oQFIE8/+lPf6q9tKPaoFe0cK1N1iuuuELjVBdYqCzX9iwC+nE6SjVxEmPqqCatqlKVSS+tq1IFqlU7uP7665GPBGU5dEEsA4GdyNRfxiDHsRM5Dp/q4t9E0KDXFL8/5A0GbfNlDWsVxQsXhDVie/Wh+45uuYlSubW75/1m7nXflo2pgVUJ7vUJNWvbVhbFBzZnhN5JP/GbxmVzmwQK4mViB5mYLBOSZaL5gNOUad1l8nkyobuMybZGdPUP7RQe3EkGd5FhPcN3ZPnu6lY1+tKD467+qOAW91MzZfcK1ONg9h5lIiXRLbL5mNaw0/xZX5SglltCZuHHs6fWtXvuuYcDO6u5uoOI4h2cAvAUrCWjkJ/UuVyJrrMua8VxNHB49sMf/hBfq5e1gpepcI2Li3vnnXdoptIIDHWEcKsmAZ0DpE84QS+EYAxXNQzw8Nprr9WO2gVRzCtemWFEf5EEvRiLfgJA+6VLlyo1GZEORyeVXhUY8MYbbzBR6UISZeFWb+AH/QDo1ltvVR6j1+nIqBmX6q2LfxNBayoMQVnpzNJuCFoZNicnvzkxHxd5T+xnQ58Opxxfm1G8rpF8ECcbUtzL4ryb2kf+luHdlOxal1zzRsKh+79VOb+5VchJvKPkp5oPjygFyaZM6CRju0hep/CozsFhnX1Ds+wcCNpVBnWR3J4yvHfxkD57864o+02evPuMuHeSJD0hw0s4WhnlqP653JkIikf++Mc/EgZIoFlHr+oRslF2dvbmzZthp0YCxjg5g/VX6+pchUMveDBhwgS8rIkTgQ5BUaFfGH700UcYoF0gOsFTgTxEJk+2b99OMyKEHK50J3KIAsjh4V/+8hdaKuf00+9p06bBJIbDWk+2hl4tW5rfZXPMYpi8WrlyJc0cODPNGSB7hp49eyqz0YIEeEkFCWxauNW/UoJbQA3GcrpjXpRO9eDfRFBso4SZ/v7o1zIUy3z1jS6K+UT8oLiXUqqO/GLf33I/3NBHNjSTdU2CK8+VjUmyNs38JP6vncsWxtXMTgwVpMiUdJlMgaPJ0b+qS/CP6C7T+kvhZf68blWDk62RnIpS7UEJMiLTzskqG3bBjrHX7Pj15MCezSEJ1ARj59964VAH4E31LNHq379/06ZNNX3qmkggOSE1a9aMbMRWUiOnnsWD9QJpDk015OSY48eP65crpGc8zo5Wv4bB9TAA3lx88cXkKu2un2OjS0/xdH/qqafYWrAVhhm6sBInpCEKQL5LLrlEP4rCNjUPlJeXw36GoB+W0R6KMxYs4bZVq1ZstZ944glls04DrXBlyr3wwgs0SIz+FRuAjoiiIxWmKxUsLylh4p8mmdYx+CyneOeXcg4R9epU9DmjgKBoAf9CggZYspjS5kvGwyLrTal5/OS+Cfu29w+u+JZsbS0bWoVWtg4tbScru3F+Kl3Q+kwElemX23m9qnOzPCM7WWO7QNBwTkLorrYyNFVGdC8Z2qvy/lz5ZLnUHKrwmh/RxQw7M3CEnjzA+vXrOQyxljF4gkrINU9wC3sISWFh4Z49e/AaGZTAw4bKMwCGcbTXP8MgnxEwANtmzpyJNIKKi7/zne9cdtllxJvkxExANTFgblx55ZUvv/xyRUUFHCVUbO8effRRWEK60gmDVdAL8+jCVpJpwxWBpE9n8miAUYqEX/7yl7T/7ne/C2OYG/pproac0ZEOEXvzzTf/+c9/3r17N0oZF0ofe+wx9p2YB5vRSK6lGbf0BdSZw0ywp59+2vjuP4OgyKREQhHxRsRti9sy3yJKMMDB2XwgjkKJnDAltM1X+mr5gXsrFt9gv3uFb10v95pkz5rGsjFOVrct+3WjqnnnBGckRvK7UcL53ewpXQIzkgMzkgTWjk+Q0e1lVJoMSbPuSA0MzPLlXXho5AXv5V26/+E8+XCR+I5zVLM5DMWSSD1w4sdVc+fHH398ww03sBfUwEMavE8d18AMnuAdgkSFh7wiZjzhWi80zVx00UVEWrUoSFTwiUSIu3ExbeAHHtdtJUoJKhmO7ihlqjRp0oQ6GslhRIWONOA5T5QlTBuIAvQX5hpgUHtoZG743a9fP3IeQgB9qXNVsaiG4gwK1cjHMATqb0pgtpqEqVhCnQqvqNBG/8Jdk/1/MEGx3A6K+Y7R5xf7qCmRHWIXSfAvsnVIcEP/yne62FuyZGubyOqmsqSZ+7EzEtQ/Ns78VH5GdxkJO9vLXRkyrIdrxAWfjji/9Bd3yvbnxP2JlO+TkJdNptsTi1Zd4AI8CPSWnDdnzpzGjRuz7DJyQqWRU8AbQkVEoQWEUJrykCc0rhfKNuKqwUMduY1NBSCzNm/enGCzl4CFEJRAktWIN70IA8EgEjwk0WIPGgG3WKIM05/bYQyKeIUQuiNZt6215wO3gMrOnTsZgm4lkc88JMyMAq6ji+cI5AnSMIOWSgieoAJFzAQqtGeDwSu1islTXFyMXtX1H0dQlyWu6NFDQua3y9F/kjGaR00qDQTF8kjkuBx717vjt/tX31m86arKre3cRefKynMCzzSquqdRsLClIejk7HB+dmhqtrcw1TsrXgq/IzPOlQlxMjQhktNZhvUvHXnd5hE//PjhaXJ4k8jJgGVWdpQG2LmZMZ4RZBfGrzs8rrfccgv8wBEMnggxfkIFeyAr8dBFGdCAaAEiDVP1Yb3QNbG0tBRqqt8VLKCbNm3CyxCLNmihDgkQiFI0op3wU2eDqPMEpdhGRWlEG3ohnAWaJZuOBw8erL13BMpL4Bx6ioqK6A5ptAvZHborZdGOIq40UBJoS7UNSwD8oI0OCnt49f777yPWGdp/MEE9HJL5H14ZtkaLPyhBl0ml3t1S+br744nH111+tKhpgDPT5tbW82cm6JzGMrGR5DWT0SkQtOa288pH/Xf5L8bLR0ulZicEFXEFxDL/Jj7J0YyxfuheDZA7tXL11VdDC3iggcEjuEAjB2MIGFdiySLLW54rb84ESIA3aenwA1/r4ZotL5X9+/dzJGJhRQuNka+5kyWVXpCAW91oIgeoOp5gJK/YE2MMHdmWsILrL9OABhh+MEBd36k4qrds2cKuV2cdIyWLU0EFopRMDBbVqIO7mMQTLFRG0gY28wSDIfe2bdsQyFiQ/5+zxCv5zCEpCEft2I/VIx7+x/w6WMLM6mixYW6AUxPJDjvKvNWryvf/6tDmARXrLpcNF1nPplXOa2pPj4t+zERJlikdrOnx1oyW4YIm9tRzQ9NSa/L77Btx6Xvjbj3+p1/Jzg+he0VlSZX5rypIWTBUg6/C4otxox44ByOHqddddx2R0EVWI4cXCAnrGr4gWsSV5zykgdIFyqq/6kKTMVQ7duyYckW3E3gcqEbW+kGDBiEZ0iOZxgAtunNQpmpIHHW8QjtpjNzJsj58+HAdiI7CmQyqS0kJNOq81QYDBw5EJkq5KoeQrOkTFqJIKYt2nqO6d+/eaMQhOp1uv/12Zc+RI0eM9FP4DyYoz4JhkzQDbEGj/3nYSOy/xGmHQ36JkPbeE3nLOjq1ePXF/qU95MWsMxFUZraQWS19k5OODM86NPZK72OzZMda8/mrmxRi1YhdGvKbvS5jI2TGY2cEpCG6uFK9eeeddzJ+oFGhgkccyioXIQ3PeUgd7+O1qLvqAcGmGeR2vqbXfKbQz3R4AodWr16NWA0AoCM5En6gV7VHo2OWeK48Rzg0Jd8vW7ZMpRFFJ8xaUWo6cw84O8UoByIbNmxgI8ugUMGI0IhwtEdVmQrhRxcV9FJnN0JyJftu3LgRIfrxAhVUoFHruFHla/0bTFBO6uYfRrAiJm/6Q6YQHPNrZoqhZbSYz0fNf6ImWCnuGv2uxzosR1b7Vv664o+5J+dd4insbE3rINPaRvJbhSe3kIJ4mZsiC753bNbFWyZdWDT7loNvPypVh9jb2gE7Ej79FVEkYv4kypIgJWZYfdA0o45gX3jTTTcRDBLYPwUsvmQgfOosvvplejQE9WD9+vVTp04lolCBXhoDoqJLPASCTBxo+vTpM3fuXGXJlwKMIdhMCc3faGRz/OGHH44bN04/6lKmoheNXAk/ZjAT4CVHdWyD00rBeqFurJ3OmYQIjLmjDvbt26ezFEu0L8A2brWi0aHNfffdx8AZPpbQkQpX6riXU2a03+fgqxK0QlxRgpZL5JhUbpWPnpcV847O6Vc9LdMQdFaSzE2SGe2s/NaeSa1KJ6YfnNb7xK9vDS17QA6uEddRCXrY9H5ZghIqdbezDv7tb3/b9U/FoUOHli9frsLV70SCSr3Qt2yI2ZsuXbr0gQceyM/Pnzx58oQJE6ZNm/brX/96yZIlBNVZxP9hKEG1otKYQtu3b0f+H/7whzlz5qC3oKCAvPXwww8vXrz4k08+gcokYKdjvdAhKDX18wQqmzdvjvmiDhipQ3d1i1Y+k+mpYB4Tae/evTt37qTjnj17MGnHjh27d+92Vqez4zRBY6SLcsUUo8HQNGL+Q14eO/rBU61iPsmvEne5+dcdzDfmhl7MwGKvHPjkyJNzDv7itp3Te+2d1u3YrJ6l8/uU3nNxyb1Xf3D3T/c+Oc+z9TVxHwyTlcQuixh2m+WT7kHzL9ZxRpKw+XNNStSueuDMWs7vepDX72CibvknICrbkICYMRlUHSGJva4D8qszVbSX1hXcOvwgtWgy/lJAhVaQgz3OLYY5ROE50DoaHRc5qPvkM4BeKtmRY8ZWHxyl1BHLlbrTCyN5iEP0EKYP6aK9aMwrTbFfBF+JoJXiokANtJFXBapUWlJyWA4Uycr7vY//6MicC/ZP6bQvP+vAtO6fzrhY3rpPdq4Uz24JHvXZZRCQviyiX5agOjx1hD7BEY4vvjrgkNJIfYpkFFE3PqkP0U6mMUHSLrRHAiF3LKxt7ZcF41WxgApygEN6DODW0Vv7BAkV1KTadtaFcotmDm8w3pFTF44oOqJR61pBae2O3Dpp9R9DLYJG/71FMw6HowzZFPN3dCynlChftdAYH4WsiPnYksLBys9hn8cBj4QqpXKP+WhzX5HsXW2u1E9+INUHxTb/IWTbV8M6Ev3vyosnYr7mDxl6It/8t28cG84EDQaOcPIWML3+SUCaE36Nrq56+rYusERN0ttov5iRnwFR/AcCVlusAuGIAtgJS2pPTkiGCuVcbTgjqgu661vEKr241YHXC33LFXBLe65oRDVPjMQ60F7a+EvhKxHUsoIOQZWjpovlNwQNHhP/fvHukcoP5OR7UrxdKnaZ/3KNv1S85dGfxSPFdodtwvVlCaqglXqE6a712IuvDA2YI5wn6ndjWH2IdoplLzPx/j6X05fnkEaF/GNQRjq6FLVvo4Z8Nvx0Qa/yte7b2tAZCGhML61/cWBe7WyqQyZ94AonLspprg70+dlxmqC2VFAMRYDh2SneUajXLTwndoyL05P4fVLukopqUyorxVvFLj4UXacptlmtKW7xV4SrAwGv6Q5FfWwfApDVL262s2XiLTNfAEQPR2Y6qF31AF/o1lNxdtf/A9D0ox5Up6NCY1wvtIFWFDQm5OyMaz/8KkAgkcYYrCLMKlankNMATqjlzsqur74IYFLt5QhoKv0iwBh06VUpGHsRhWOhwmn5mWZnwlcjKEOAJ8GIZXvcUlItZZVSViXlrPG8gWcUpo/bksqQVNlSbb6W4hmbWL9U+gwFOa/bvi9LUKDffyhNNWxEy1j+zwAyuZJLjKZTJzCgb+uCV7UDgz36UEGd8DvZRTn0ZeGQEiDBEYJYRzKorRdEaWBA99rNPgPHjbVJqRrPhJjcOpKp85AKzxGrpGf4dIm+/9I4TdAG/Nuhsa+L2OuvHTH1dRB7/bWggaDfIMTiXwex1187YurrIPb6a0EDQb9BiMW/DmKvv3bE1NdB7PXXggaCfoMQi38dxF5/7Yipr4PY668FDQT9BiEW/zqIvf7aEVNfB7HXXwsaCNqAbzBE/j8vkTXYAOlZwAAAAABJRU5ErkJggg==">\n</body>\n</html>	en	zoon: Reset User Password
7	\N	ADMIN_CHANGE_PASSWORD	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Gentile utente zoon,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;la sua password della Piattaforma zoon è stata modificata.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="${baseUrl}/zoon/">clicca qui per accedere a zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Cambio Password Utente
8	\N	ADMIN_CHANGE_PASSWORD	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Dear zoon user,</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;your zoon Platform password has been successfully modify.</p>\n<br><br>\n<p>Username: <span style="color:#cf7208;">${username}</span></p>\n<p>Password: <span style="color:#cf7208;">${password}</span></p>\n<br>\n<p><a href="${baseUrl}/zoon/">click here to access zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	en	zoon: Change User Password
9	\N	COLLABORATE_ITEM_PROFILE	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Gentile utente zoon,</p>\n<p>il profilo '${profile}' ti ha richiesto di collaborare sull' Item '${item}'</p>\n<br><br>\n<p><a href="http://localhost/zoon/">clicca qui per accedere a zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAOAAAAA9CAIAAAA77/JHAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQUAAAAJcEhZcwAAEnQAABJ0Ad5mH3gAADJvSURBVHhe7Z0HgFXVtf55/yRGOgwDMzDDdNoAooDBgi2WPKMmaowRhQGGOpRQBhgYmqBgjCYxGksSk9j1xa5UKUMXEAw2Okhnern93nPuXf/fvutymDgDakyMeW++t9/JPufsvdbaa3177b3vvYON5CsgcgbEXovYVsQftIJWOCxCaUADviz++QSVcMQK+iKhgNhBU6yAWH4JByUSinVrQAO+MP4lBJWIJWHLXE0JxYodiHWrhViXBjTgDPhKBLVPFeUZMLw0yTIgYZ/4KsVTJv4KCVZKoFy8pbFuDWjAF8a/hKCRgEuCbrG9EubqErtGrGpoGmvUkDIb8IXxlQjKppJiOSt1xJZwSMJ+8VeJDTVrxFcSKt4bOPaxlO4R91HbtsNRNHC0AV8Q/xqC+ipDlceO73xvzevPPP2bu5/+1Zyiv/7hwJZllmUpRxsI2oAviNMEDUZLBMpFPBKujJVItYjPFgsWniYixyDbooTcMFLcIVMCPEOKt0Qqd8m7z8kjI8qG9aj8Wcfw4CwZ1jU8JDswpEv1/CxZM0DKNkhVhRwz7PaJVEVcfjnqlU9DkcO2sE8NIygcNiWqk6IToXbhIdoaPrn634+vRFBIUlUZ0I7VPrva4+IwVLLsqfdmDdgz9rKy4T0jo86TUT3gaOCuLP/gzsWFHT+Zn+R+aZ4cPyY1EvJIleFo0CuH/XJY5IRIhaEdgqMcbSBoA04TVI875vMgDuDhGlMi7oj4YEsAkkaLctFmfYajYfPBJqWquljCpeL6UMo3uF8uPDz/v3cN61SSkxYYmiWju9vDu7nvyqoZ1M09+oKTwzvt+XmXiseul/dnStXLIjtEagKBgD8gVjT9irjDUh2SajSi6O8BHWuXBvyfwFclaHWAi99fuktC+/a/cs/79/30wykXV83s78nr7s1J9w/JDA3rGhzazTu0Z/XIXodzUsvnXRJ85vaqRUOLN80PVa2BoMFg0BeQkEV6doXtKitcafOwgaANiOI0Qc25hbibxTVoDjphP8t9dL0Xt4grWpSmUNIQNBKwxOMLHxPvdnGvOPDg1RVzOwfz28nP20lunH1nm8AdHawh3STvwtCYvjUjepQN7uwa0tmdm+l/MEne7FdddNmJD24Ilf9e5COjB6FQ0kcqhfJ+t3iq2QQ04P88vhJBw+Kv9h+0j6/a8eTwj++55NDk9rKwq4xuFbzjXPuuNpGctPDQbP/Qnq7cHjUjenpGn2fl9Sod0KFkTnN5q59n/VV7N15xcMec6uNLxec3QqMlHEapIWiVsP1twP91nCaoWblNsaMctSJiQRjoSB6jwE52iLb5JInFPSC2R0LF4n5PDjz/0W+v/2RqmndGc1mYKSPOMWVIe8nNjgy7KDCoj2tAtmdgJ8nNkLw0GZ0sQ1vIrA7yXA9Z0aVmU7fi93rue6+3dWKeeFcIW1E2E36xwkyJCpeUGauYNmcqp8HE0uNUA/634SsR1Hto2drHczbMv/Tkfb1Dc9vImO/KhFYy8ruSkyA5nUOD+1pDLgwPuzAy8nwIag+Kl5EdrDu/GyxoK8/3hKAlRelHNnU9sL3vgS3Dgsf+avJoQMIeCQQNQSnGqs+QsnY5jQaC/q9FXYJGi/koPcKe0M8xyDJXgh/2VUmw1JTA4cjeNXJw6ScLriqd171mTlawoJ1MaiGTWspYNqDpwaF9vEMv9wy5hmIP6SM5mTKoWbS0kuFxrtFN5Lk+sqxzaG185YZGpdv/68TmuJJtl8uBe8S/VUKVEbfLHQiiEVPCEQtLwuGwbZkZE4GKUXYGAxGLSSQSCASCIbPvqKwqoV4v/GdA7HUdILaiwkwPDnDO1wo+n8/rZZIa1NTU8JyKXm3bDoVC2szj8ezcuXPdunWrVq1avHjx2rVr9+3bR1/eqkZtz61lPrszKrgCOmqlLrQlKrSx3iLNuMW2uaXv3r170bho0aJ33nmnqKgIpS6XC73aWNsjgfbUdVxUVKljDO25ut3s6Yw6wJBVEXUE0p7G3AKE8EpHDfAJNqxZs+bNN9/kSr2ystIxlSvdow2jITs16s/F5xOUgtWeIOxg9S2n2Ac2SemOzQ/lfTT/iuK7s6tnZ4Wmt5PJLWVyKxmXQLL051zgzulfk3MVJTjofBmYLnc2NmVIGxkV785rKs/0liVZobVtqjY1Kn//W2XbE45tuqjk3fG+va+K64Tgc9xkPmDFicaPBhhFZieBh6O5nT1wzDPmXPXW26927ZZ53hnQ80uiU6dO/fr1e/nll4kK8nE9jjYOibrVoalCvxt7/vnnr7nmmoSEhPbt22dkZKSnpyclJWVlZVFPSUnp0KEDldtuu+2NN95wenGtqqrS28/I/AyU1gAbaKlWcX388ccHDhyYmZnZtm1bdHXv3h0tiYmJqampDKFz5849evS4+eabn3jiiaNHj6oEcODAAa2UlZU59FJ71Az4RJsrr7yyV69eyETI+eefj1u6du3Kk/79+9eeS6+//voNN9ygGhmyVkBycjK3vXv3/vGPf7xly5ZY688baV3UPiR9FvprOV6F/S6xKsX/qRxYbsrhtz6+7ycHp/e1JifKlASZmiBT2snUDjI1Izwp253Xq3LUlZSakVf4hl8eHtZTctNkaDNTBqUFRmSWjmkkzyXL0jayrnV4Y4vItjaBTS1q1jctX9O2cstFcnSu2OvNnHDDBqYyhRvqxoNMe9gZIyhbVbc7Gjx72fK3OiS1xTv1Aop8KUAvrk8++STMQ6nmFYVyVP1DBdePHz8ecsCSLl26EEhCCDMgCtf4+PiOHTtmZ2fzkDbQl7B169Zt4sSJZDgni6h81XUmFBcXc9WW1HNyctCFRkxNS0vjyjCZBtShFEp11Ghs164ddPn+979/55137tq1Kyrs9IjgJT6E684ccAC9kIYo5CCNW+Qj6sILL+Qtk/aFF1647LLLmBukgL59+6KLZnTBFTSjI6q5wm+Gf8UVV+zfv59e9K3tz8/F5xPUZGaSKQQ9slVOrKN89ODA9+fddGzOJXZ+e5maKNMSDUch6JR0a0K3mlE9i4deQikbcnF1DuekLpGBHeSucyiRu1INQcf+lzybJEviZF0ra32z0OaWnnVN3JtauDYllW7sW7J1pHffs1Lm40RvRaptqbHDbsv2GnOMlYadfp/ZCUfnjjHb7/e88ebL3bLhQP3AZfUi9roOyBZcX3zxRV2hUMFVsx3LFleeE9cHH3zwggsugBw05qosIYMSMwIDEckfMJXIEV3UQVmuNNNU99RTTyFKY6brL5Uzoby8XCu//e1vIQpAEZKpIIrcBifM3EpJwRiuEAX6Qg5uaQlQfckllyxYsAAh2I862KmJE+gYAezRtZi+yKQ7ZgPMRiaT7eKLL6bB5MmT27RpQ7bmCURs1aoV42VcqOahjpEndOFWyU39f/7nf3S8QD35uThNUD0AGUAMU0LRrz0D4q+UYLGc3CYlRYd/cTPl+NTz/IVdZEa6TGwncHRax8i0FP/0DN/0zjX5WaXjUqvy0lyj0nwjUn0jUnwjO3pHJrtGJ1XnJVWMbF8zIe3wlG/Li2myOFlWJgeXtw8ubytr42VtG9nUTja3rVzTo3TtTbL/fpF3bWFhKotIWShcZoUZmAmhjWlsQ2y2oTHnBgLe555/KiExDn7Ui2jg6kHsdR3gekj217/+VUmjUSSoWmFl5Pl1113XokULCIr3oQLeRyDhdAIDJ3gFU4mW8pJbokWoEE4XsumPfvQjZOqq52zR6kLnxu7du0mE9CWHQQtA6oKdqkjnG+pgLcKp8FyHow14S0bn9sYbb4SF8OMzWbO6ulqzOByiAXYihPaowHisVZKht0+fPjxkLHrLeGlAYzxAM6681SHTQIfPnCflc/vYY4+xAvwje9AzEpRz9cmd4t6967Fxu+ZcSykt7OOamiH5STIpwRB0arI9paOvIM03vZNrSqfyn6dDUPeoNP+IVL8SdBQETa7JSz45tE3FmKRPJ7HEdzQEXZMua9JkTbJsSZai1pE1reTdttXrzju28gc1Wwuk5E3LfEFP5igPS9VpgrJFjqbPUDCMH6OkCb+zYnHnLhnM+HpBbOoFfqwXBB63QtDPLEZ6yw6MSJO04EHz5s2hCyGhPQKJBHXYQJwILTHjCS2BBgxjYDAVogVvaEbklKBnX+JZnVkoId+ll17atGlTaEpWgyKowGDqSEYFoAIPdG6gF/nYiUbsoUIShWfUVayu77qnZHS1x0tj5CBQfaUSnGFGJ0g2DTCJgfDcaR9NuGatwDCMgb50Icu2bt0aCdR37NjBkOtuKurFaYJCRkr0dxqWbdgZMKci2yUVn4rvwI7HJu++98eVcy+hRKamyITGMu4cmdBB8tOtqRk1U9PKZ6RXz+7kntXBP7VVKK+RPbpReFSj8MhvVY+JOzE+Zdfk8ygnCv5fxexz9xa0Cj71Pf+rF8nyflIEQRNkdbwsbymL0mVpd2tVL/ea89xbMiv29ih3bY1y9ARpy45wrMZ9FoGsqXbHlnhoas62/pdfebFNfEscVC/wS72Iva4Dwo9/OYM7pwHyjZ5tOW2o33E0rlceQAIeQhdAR02iVDRmxE/XYtXoXNm3sTLS96qrruLMq4rqBapJWi1btuSKCuWZplIoiGTd7WESZlBhdYYiSinAE+ykmZIJ43nLVfe1oPZumM0Go+aKFvqqqQqtMwORgxnIZIzo0uEzadGILhTxipY85EodXex2ICg7UYbMtESXbp8+F1+AoFbFe889sOGXI3fOu7Hq7ksoMiNTJjaR/OYyPlEmpgYnp1Xlp0DQmjmd/XM72jPi5RcdZWFHWZAqCzLk/gvkwf7eh26kyO9S5dG04ntTrGcuqn7hfO+r3V2vt6p+7ZzQa9+Wpc1lWSdZ1NW/rDsErd6UemBr8u5Pl1a6P47IsYiUWqcIalJ8LIPa7KO4DYett95+LTPLRKJe4JF6gUPrBT4dMGCA7pY0eM50v/XWW3E3bXA9kskiyKE9T5S1POcJQSKEVDROPI+mFZNXCDAtudIAHsMtYjxt2rSzrHpDhgzR+QD19eDFLaIgCqRRtmEAMgEa0U4bKnpLS9XOlIiLMxsh2oNRo0bpB0Cg9sE8OueDEBTLVSzSUKRKVSMVXlFXcKuEpoJkbUYDKvTCHoznVolLdxb6mLLPw2mCstVx2yerzN9qCMZ6ghHxuKV8vzy/UApvlJw0GZYqo9NMGZxQk5scHJMlufEyvJ0MTpUhGZHcTNfwdP/cDHmld2RZqmtt6/JNjSlV69p4V6VGFp9PCa7N9Bely5Js3+/iXbOahmfHWVNbyMx4U7k7Ljg/PnRvO5mfIndnyZyuMvsCuf8yeXWcVKyQ8B6PBMtt23zmxf8Ty3C1yEk7ciwgVZ6wf//h6jUbPlp5BqxaterNN98sKipaunTp2rVrqffv3x834TsQDavZPqpPYdW111576NAhdYpGi40EM+GBBx5QirAHwNHqd/oSG6IC1XjL2p2bm4tSDgSvvPIKGkeMGMHzfv36kfNIeKhQ9vCQCmZQRyCNlSWo06VWZ8UzzzyDSZhHYwJMe2UG2nmIXmh00UUXTZo06emnn3777beXL1/O+ZpbZNIRLbSHykoR2jOpqDMKJLz22musSM7uovaKoR3rBTMKyZAPMHxa3nTTTcOGDWMi4Tq8oUYyWHxiXJyVpUNQxlO58sorVdHn4u8IGjJfMNrkDThq8m91lWxfdXD6gLKhvcO3t5ehHWVUqilDEtzDU85CUHknw7OhTeXmppSaDe0MKZf2pgTXRAm6NNv3aFvX7FMELWwTKmzhn9XSO6eVb26cNbuDzEyV6RlS0N2a2cvzu5/YGx+RwMduCUBJd9j8CoBDrxLUso/4jdk2s6kidjqsH7qgcBDhKPDwww+TvVjs8CPrprINRxM5OPS9731v+/btNIaa0a6x3SEnlWuuuYa4AlwPXQAVXI80QoW0uXPnKqucQ7eGvKKiYvz48WhxQoU6uhA/GMMtx7LbbrtNuwCsVaXIufzyy1GEcJqpnUoOntCXeOfn5x88eFA7AsymO5s8ZtSsWbNUPl2gI4015SuroDvEOnGCHVRsjM5Cweqhc6leYDYURyDdH3nkERQxgVGqB3O2K5iEUjysexKs1bHTF9UMB4p/9NFHquvsqEXQiI+CmZ6A34STcmhn6Z8XfDzy8qrBXSUnSYalSW4KJTykQ9Xwzq7R3exhHSMjUqyhne3czoHhnStHZnjuzpRX+siKTqEN8d7NzSjBjXERjkHvZJuyMi2yIlUWdbceTvTNbCWFHezJCVLQMVSQ6J+R4J7Vzj0rwcsutrCjPT3NLsjyTsmonpq97/FBUrzay1neJPmIISjnd5NMK4L2SZfN87B5GDa5p16YwUUimpYWLVqEgzh94z4ch/sAk56HulSx9Yy6w5xqdd9JtOj+0EMPERIa42iCh6MB7Yk3iYGAvfzyyzSGkaoR6ALKLeFH+3PPPUcXdGkv5CANAjFDWHl5hWo9y6NOK3Rh04Z8uiiwM6rZnJSZTuRdo+nURw3AmVeAISABjWRQdopopBe8RDsE5fbcc88l09MSCx0JAGs1C9YL+mL2LbfcogPEWq7ObgFgA4kfU/EYcnRpQh0VLOc5NvzpT3+KtT4r6iGoLxgwtlqWb9u6LbOH75/wg9CYvjIiQwYnR+5KoNiD29eM6uoenX1Ggq7sZG1o69vSjBLaGCdrIWh3U04R1H4k0a8EnQRBk8OFScGZHbxzEim+2UmBmSlKULuwa+mErC0LbqjY8YInUorja7zRDOolaRqChqXMHa7whgPBkIRO++ezwF8EgOvWrVuVGU2aNCFgTGtcBtsgCnOaeD/55JPaXkmmGYXpyi0bfPpCRA0PHtfukIbro48+qnEi0WovrvCbvspyQNQXLFigyxyi0EidgCETCdQJuWZctRZ6sRQSYE3YzCgsRx23ZHEkkL2UVWRoKhig39CqRk2N4Je//CUa4QQdW7RogV7s170vxP3Zz35m8tGpRUbloP0sBIV2nNKOHTtGe532zoea2KxPqBQUFDA6vITx0clltq0ME+2MZcaMGdrl7KhFUCJCYbw2B5CAVB6qXvqnjeN/cHhsv9CITpLTPvKzuPCABIoM7eTL6+seeYGV2yU8vFtwaHf/sB6ekdkleemu+VGCLu8cWRsf2tiYYm9oKmtbyaoOsjJJ3kmU5YmyqEv4kUTvrDiZkR6ekCZTsqSgU2RGpjUzNTgrxT+ro39Wsn9mSqAwRWZl2ePb7rznin2vzRbroJA9ox+GmcNSiKnktQxVA2RQsyMJGufWC3U9yyUhgZfKKnxHkPT7GFyG0xcuXEgzFkfoSISo42ulXUlJCdHVjrhbWc4tdZ5DI2cp5wpUI9BoAQKGKOjLFoK+0IXVlr6EijpRxAaoj1666IKLUuUTXEERZKIjMeYWy6+//nra0FgTfFTJZ4FVNCAZX3bZZTq7mjVrxuqhBGUs1JF58uRJGqvNzCukUce2KBvrAdND2en8YoGrflgGtDuVXbt2IZxp77hLHcjAGQ57Vm1/dvw9QT0c36MctYJyYk/x649B0ENjvhcYlimDEk0ZkmLK8C6uEeeXD84+M0E7hdfEBzeeS7HWN42sbSkr28vKDqcI2jXyu/a+2W2kEIKmSn6WTM20C9KDMzr6C5O9hUkUX2FH/4yOMj1NJibuuvfK7U9NCAf2mi83+T/GTiHFh2v8kZqA+GIEDemnuPWAwR04cODCCy9k+gJc3Lt3b+UZlcaNG1MZO3Ys5CA8Sg5dqYku/EYC6yBtiCtMIt1CbuUrtMbjr7/+etSDMZC6EAJUNVF0tqTgV7/6FdGCbQjU5V4zMVYhdvfu3dqMLu+++y7yMZjnylEMQLvGmzXUYT/LK3XUwQx9COewnEpZmfnV4uOPPw47EaJ9EQhL4Ch1xK5evZo22l674woaRNlYDzAbsbW/WdD5TB6FpshRHyIKg3GUYz99GSndMeMnP/lJtOvn4DRBwyHzzyhFfy4UNp8ulX1cs+ThrZOvOTbhwsCIrCgv02VYlik5nf2DunsHZktOtgzpERmcHRjW3TOqS8mYJNf8NEPQpV1ldWJ4XYvQBvagTU1Z38pa3zpU1EJWtJDl6YEn4qvntbZmp4UmpsnkLJmYKZMyZHJHmdI+Mi3RLkiwppsikxMlP3XP3ZfsezFfXDskHDB/fWJyvNlx+iTsiQQoPpZ7phblDMBlt956K8HWjIXXyAEEADC/8d3VV19NM5zrhJxgq9MVY8aMwae0VH7DKiomIUSXZk0hEFGzCOo0hSAEmP5RDmlEDx8+DC0gJZYgCpMQi0nUMUa//wSlpaX3338/b5GP5bohoSV10KtXLxroXgKxmr9B7Y/GlHA6Chq0bt1aLYcoiIKvZG7mCU8efPBB2qjNTjo8C0GnTZtGGx0OpGRx0C4qAWCGJtfbb78dRWq5zg3qjAjVN9xwgzY+O04T1CYDMaKIREJBCVWLa1+o6I/bplz36Zjzq3M6Civ74GTJSTFlQHpgcE8ZdeEZCbqsmxS1D69vaW1sFtrU1JQNra31cacJ+vv46vm1CDoJgmZKfopMTZKC9pEZ7cOFphiCzui0c3a/8qX3SvXfIKi7kt2n+T0q+ZJLwPz6P/rXpdwEz5hBp0yZQlAJNt7Bv8xgkoc6Dq+x/OkWSmMDR3UPR0e9JcYwmEDSmC7qZUKLKM43cIXuygMyh1IEOIcGXTS1gUrGErYWdMcqsguA6PAGyfPmzYNMGmkWQTUYvSiiMTxWKpP4jehTAgFalK+auTWHKXFRDZshHIpUCwa0adOGHYXKz8vLo41aqLRGLP7hVb3goKnfvuqEBM5+l8yqqgFmjBs3jnmIXsxGNXpVAvUvTVBmQWnYfALq57wRLBXrqOxevOWeOz7Ov/JkXi//yK4ysrMu8aEBCaGBHWR4ptyRJCOzJTe9amB85ajE0knx7vuS5fW+8nY3WZYqK9pbRW0D6+K8G9q4NsVTrI2tZXM7WZHs+nNc6cIWrjnt7RkZMilVRiXKpCzJT5O8eBkbx7leClNDUxJlft/jEy/Y9eAtob89Q+qRsD+MQ3CgZeYSpnqiJzvzk6tAtESBo/Gykwt/85vfaMrRr9p0fSE26inCwMmJZg6x6I6LkaB8hWfQ5brrriO9KTud9KnHjh/84AdEwkkeuprXDjZX560+YRuKGYQNOUp36ojlmpubq425DhkyhLiS7AknFW2PzVRuvPFGnT/AqUAXZYxqcYjC0BgLQ8Zm9GoCQ45yndsBAwbQDI06ZIAch0x18cEHH2iz2oqcWQF0CDzhJMToUIHNqg5gBoPFb9r47DhNUOKDa4m6T4Ju7wlD0Iqt/jcWbBvT7+jI7q7crCB5lCRKGZbOch8Zkiq3t5chmeYXyqNSXWOTD41qfHx6c3mumyzpKSsypShZ1iVaG9sF3m3n3ZJAca9qHC5qEVzUtuL3zU/e27R6VoJVwC4zRSZmSF6SjEkwSXRaSvQr/kSZm+n6eVrVjEvdL42Xw4sMQUMe+6wE1fA41IQlr776KtTEQXBUDwdkPq7c4jgqNKAlrtT0QxflFi7WwCu9oBRC8Cx8ogJwNERn5eKERGBozKLm9CV1aXc1CegEoCVP+vbtS0clnBIUUOFJfn4+HXUIt912G0zSLxJRR51muh+45ppr1ELMU5Y4cFiCEBZfNam4uLhPnz7IRwLSoClCqCMT9t9xxx20UVHaneX7G0dQMii7BrYVBL4iSAKvFrtYDm/c9ptxO+bc/Mnki45N6FYxKZVSM75l+ehG5cMayYS4yPhWNeObVOY3OTHtu7snNyq5v4Us7iev95Q3suXNrvJ2F1maJcszQ6syrVXpUpQhRVk89P8huWJBW/fMJGtKqozvKOMzZUSSjEqWSZ1larY9ISswsZNnTt+tYy4+/Pvp8smbEtqPUVbIaz5cYuyc5cP6d3wRr9mbsMRbppxaWHEQvuPAgXdwDU4hDKyqzZs3x+94h1ueP/TQQ9Ghx2jEVcMJ1MV6y7Vfv37kWvUsVwRSUdfDXSU3UDnO4g6c3aG+0ogyZ5SOSlAEAiowvqCggAaayXJycphIPCe0NKYNZqMXXHrppTRwgFgn+cESDNbp4VQgK0JQpxvfHtGf4aEOsYxi+PDhSKAloAJg9lmW+H8PQaEkGVQJ6hHiXm4IWvGB7Fokb94TenyQPH6rPHaNKfd1lXkJ5tv2qe1lUlvvpBZVU5pC0EOF3y57oJU820neOE/e7C5vdePAbr5hfyfLWp1lr86ILOkgi5Psv6bUPNquZH5cVUGCfyKJs4PkJsiYNBmXLiM6hEcmhcZneMdnHBmX8endP5blT0jNNgl/Go6UhC3zI9Ew0T8zQZUHJLN9+/aRqAiDRoJN2znnnEPm0CcEfvr06co//ZAF6K4ft3Kt7Xr4N3ToUByNc/EsFVys7qbO0gk5dC9IS2dTCBxRGjDewl1uib3GTAWaoEU/x2bycDBy5sbChQsRztZCG/MWdeQ8wGqgonQIKlxtBjx0lhGgPwphq0D2pS9CHMbrKFDkUApQZxTfuAxq1IXNXwIxYhKCJ8yZ2YqY39JXyNEiz6aHXMtGh5bcSJElvWV5kixJklc7ydvdZQULend5p4ss7xJ6OaXskZZlC5q67m7lnxMXmNPGNzfOPT+uckHLyoUtA/NaB+e1885KrMhvVzK2bdWoDoGRKTI8TQYmy/BOMqpbILfr8aFd94/uvW/8RZumXlu2+NXQ8X0ScYXEW2l7vCzlYQn6bLPKG4JGKJ7oP+EswRBFswixwTWXX345LMQXeIeE0aJFC84Z+IgnnJDYdSmVncSDT9W/rMUmSqe2lRrsl156iQCrZ/E4INjU8TvE2rZtG41hDL00Ztw61EGsUl81Pvvss3QhTgjhinnRqBmmQtwNGzbQETl0WbJkCU9oRhtyJxq1wnzDEk4qGI9tDi8BulQvV97q6BhRUVER3nAmgwpBGpZQQRHNHOOpMBbUaeO6+LcRlOIPW96wRZKKrqUc6QNSfVg8O2T/CxVvDyt/6TKKLL/QLNavtJZXsuQNcmS2LOkkizNlZbb/peRPZjcqX9jMPa91YG6b4Nx4/91tPPe0qVrYquq+VjWFTaqnN6+Y2qp4QuuTefEVIxJ9w5MkN1WGZUQGdLAHptgje5SM6Lkzt8fRqVdWPDlWDu40//5txOWxqissl8kJYbH85l8Xq5egvFfXcLxgLSP9cFYlBuw72YHxRJdI1nrakHKckBBIjasmHnW0RpdQUTly5AhexrNI4+oQFIE8/+lPf6q9tKPaoFe0cK1N1iuuuELjVBdYqCzX9iwC+nE6SjVxEmPqqCatqlKVSS+tq1IFqlU7uP7665GPBGU5dEEsA4GdyNRfxiDHsRM5Dp/q4t9E0KDXFL8/5A0GbfNlDWsVxQsXhDVie/Wh+45uuYlSubW75/1m7nXflo2pgVUJ7vUJNWvbVhbFBzZnhN5JP/GbxmVzmwQK4mViB5mYLBOSZaL5gNOUad1l8nkyobuMybZGdPUP7RQe3EkGd5FhPcN3ZPnu6lY1+tKD467+qOAW91MzZfcK1ONg9h5lIiXRLbL5mNaw0/xZX5SglltCZuHHs6fWtXvuuYcDO6u5uoOI4h2cAvAUrCWjkJ/UuVyJrrMua8VxNHB49sMf/hBfq5e1gpepcI2Li3vnnXdoptIIDHWEcKsmAZ0DpE84QS+EYAxXNQzw8Nprr9WO2gVRzCtemWFEf5EEvRiLfgJA+6VLlyo1GZEORyeVXhUY8MYbbzBR6UISZeFWb+AH/QDo1ltvVR6j1+nIqBmX6q2LfxNBayoMQVnpzNJuCFoZNicnvzkxHxd5T+xnQ58Opxxfm1G8rpF8ECcbUtzL4ryb2kf+luHdlOxal1zzRsKh+79VOb+5VchJvKPkp5oPjygFyaZM6CRju0hep/CozsFhnX1Ds+wcCNpVBnWR3J4yvHfxkD57864o+02evPuMuHeSJD0hw0s4WhnlqP653JkIikf++Mc/EgZIoFlHr+oRslF2dvbmzZthp0YCxjg5g/VX6+pchUMveDBhwgS8rIkTgQ5BUaFfGH700UcYoF0gOsFTgTxEJk+2b99OMyKEHK50J3KIAsjh4V/+8hdaKuf00+9p06bBJIbDWk+2hl4tW5rfZXPMYpi8WrlyJc0cODPNGSB7hp49eyqz0YIEeEkFCWxauNW/UoJbQA3GcrpjXpRO9eDfRFBso4SZ/v7o1zIUy3z1jS6K+UT8oLiXUqqO/GLf33I/3NBHNjSTdU2CK8+VjUmyNs38JP6vncsWxtXMTgwVpMiUdJlMgaPJ0b+qS/CP6C7T+kvhZf68blWDk62RnIpS7UEJMiLTzskqG3bBjrHX7Pj15MCezSEJ1ARj59964VAH4E31LNHq379/06ZNNX3qmkggOSE1a9aMbMRWUiOnnsWD9QJpDk015OSY48eP65crpGc8zo5Wv4bB9TAA3lx88cXkKu2un2OjS0/xdH/qqafYWrAVhhm6sBInpCEKQL5LLrlEP4rCNjUPlJeXw36GoB+W0R6KMxYs4bZVq1ZstZ944glls04DrXBlyr3wwgs0SIz+FRuAjoiiIxWmKxUsLylh4p8mmdYx+CyneOeXcg4R9epU9DmjgKBoAf9CggZYspjS5kvGwyLrTal5/OS+Cfu29w+u+JZsbS0bWoVWtg4tbScru3F+Kl3Q+kwElemX23m9qnOzPCM7WWO7QNBwTkLorrYyNFVGdC8Z2qvy/lz5ZLnUHKrwmh/RxQw7M3CEnjzA+vXrOQyxljF4gkrINU9wC3sISWFh4Z49e/AaGZTAw4bKMwCGcbTXP8MgnxEwANtmzpyJNIKKi7/zne9cdtllxJvkxExANTFgblx55ZUvv/xyRUUFHCVUbO8effRRWEK60gmDVdAL8+jCVpJpwxWBpE9n8miAUYqEX/7yl7T/7ne/C2OYG/pproac0ZEOEXvzzTf/+c9/3r17N0oZF0ofe+wx9p2YB5vRSK6lGbf0BdSZw0ywp59+2vjuP4OgyKREQhHxRsRti9sy3yJKMMDB2XwgjkKJnDAltM1X+mr5gXsrFt9gv3uFb10v95pkz5rGsjFOVrct+3WjqnnnBGckRvK7UcL53ewpXQIzkgMzkgTWjk+Q0e1lVJoMSbPuSA0MzPLlXXho5AXv5V26/+E8+XCR+I5zVLM5DMWSSD1w4sdVc+fHH398ww03sBfUwEMavE8d18AMnuAdgkSFh7wiZjzhWi80zVx00UVEWrUoSFTwiUSIu3ExbeAHHtdtJUoJKhmO7ihlqjRp0oQ6GslhRIWONOA5T5QlTBuIAvQX5hpgUHtoZG743a9fP3IeQgB9qXNVsaiG4gwK1cjHMATqb0pgtpqEqVhCnQqvqNBG/8Jdk/1/MEGx3A6K+Y7R5xf7qCmRHWIXSfAvsnVIcEP/yne62FuyZGubyOqmsqSZ+7EzEtQ/Ns78VH5GdxkJO9vLXRkyrIdrxAWfjji/9Bd3yvbnxP2JlO+TkJdNptsTi1Zd4AI8CPSWnDdnzpzGjRuz7DJyQqWRU8AbQkVEoQWEUJrykCc0rhfKNuKqwUMduY1NBSCzNm/enGCzl4CFEJRAktWIN70IA8EgEjwk0WIPGgG3WKIM05/bYQyKeIUQuiNZt6215wO3gMrOnTsZgm4lkc88JMyMAq6ji+cI5AnSMIOWSgieoAJFzAQqtGeDwSu1islTXFyMXtX1H0dQlyWu6NFDQua3y9F/kjGaR00qDQTF8kjkuBx717vjt/tX31m86arKre3cRefKynMCzzSquqdRsLClIejk7HB+dmhqtrcw1TsrXgq/IzPOlQlxMjQhktNZhvUvHXnd5hE//PjhaXJ4k8jJgGVWdpQG2LmZMZ4RZBfGrzs8rrfccgv8wBEMnggxfkIFeyAr8dBFGdCAaAEiDVP1Yb3QNbG0tBRqqt8VLKCbNm3CyxCLNmihDgkQiFI0op3wU2eDqPMEpdhGRWlEG3ohnAWaJZuOBw8erL13BMpL4Bx6ioqK6A5ptAvZHborZdGOIq40UBJoS7UNSwD8oI0OCnt49f777yPWGdp/MEE9HJL5H14ZtkaLPyhBl0ml3t1S+br744nH111+tKhpgDPT5tbW82cm6JzGMrGR5DWT0SkQtOa288pH/Xf5L8bLR0ulZicEFXEFxDL/Jj7J0YyxfuheDZA7tXL11VdDC3iggcEjuEAjB2MIGFdiySLLW54rb84ESIA3aenwA1/r4ZotL5X9+/dzJGJhRQuNka+5kyWVXpCAW91oIgeoOp5gJK/YE2MMHdmWsILrL9OABhh+MEBd36k4qrds2cKuV2cdIyWLU0EFopRMDBbVqIO7mMQTLFRG0gY28wSDIfe2bdsQyFiQ/5+zxCv5zCEpCEft2I/VIx7+x/w6WMLM6mixYW6AUxPJDjvKvNWryvf/6tDmARXrLpcNF1nPplXOa2pPj4t+zERJlikdrOnx1oyW4YIm9tRzQ9NSa/L77Btx6Xvjbj3+p1/Jzg+he0VlSZX5rypIWTBUg6/C4otxox44ByOHqddddx2R0EVWI4cXCAnrGr4gWsSV5zykgdIFyqq/6kKTMVQ7duyYckW3E3gcqEbW+kGDBiEZ0iOZxgAtunNQpmpIHHW8QjtpjNzJsj58+HAdiI7CmQyqS0kJNOq81QYDBw5EJkq5KoeQrOkTFqJIKYt2nqO6d+/eaMQhOp1uv/12Zc+RI0eM9FP4DyYoz4JhkzQDbEGj/3nYSOy/xGmHQ36JkPbeE3nLOjq1ePXF/qU95MWsMxFUZraQWS19k5OODM86NPZK72OzZMda8/mrmxRi1YhdGvKbvS5jI2TGY2cEpCG6uFK9eeeddzJ+oFGhgkccyioXIQ3PeUgd7+O1qLvqAcGmGeR2vqbXfKbQz3R4AodWr16NWA0AoCM5En6gV7VHo2OWeK48Rzg0Jd8vW7ZMpRFFJ8xaUWo6cw84O8UoByIbNmxgI8ugUMGI0IhwtEdVmQrhRxcV9FJnN0JyJftu3LgRIfrxAhVUoFHruFHla/0bTFBO6uYfRrAiJm/6Q6YQHPNrZoqhZbSYz0fNf6ImWCnuGv2uxzosR1b7Vv664o+5J+dd4insbE3rINPaRvJbhSe3kIJ4mZsiC753bNbFWyZdWDT7loNvPypVh9jb2gE7Ej79FVEkYv4kypIgJWZYfdA0o45gX3jTTTcRDBLYPwUsvmQgfOosvvplejQE9WD9+vVTp04lolCBXhoDoqJLPASCTBxo+vTpM3fuXGXJlwKMIdhMCc3faGRz/OGHH44bN04/6lKmoheNXAk/ZjAT4CVHdWyD00rBeqFurJ3OmYQIjLmjDvbt26ezFEu0L8A2brWi0aHNfffdx8AZPpbQkQpX6riXU2a03+fgqxK0QlxRgpZL5JhUbpWPnpcV847O6Vc9LdMQdFaSzE2SGe2s/NaeSa1KJ6YfnNb7xK9vDS17QA6uEddRCXrY9H5ZghIqdbezDv7tb3/b9U/FoUOHli9frsLV70SCSr3Qt2yI2ZsuXbr0gQceyM/Pnzx58oQJE6ZNm/brX/96yZIlBNVZxP9hKEG1otKYQtu3b0f+H/7whzlz5qC3oKCAvPXwww8vXrz4k08+gcokYKdjvdAhKDX18wQqmzdvjvmiDhipQ3d1i1Y+k+mpYB4Tae/evTt37qTjnj17MGnHjh27d+92Vqez4zRBY6SLcsUUo8HQNGL+Q14eO/rBU61iPsmvEne5+dcdzDfmhl7MwGKvHPjkyJNzDv7itp3Te+2d1u3YrJ6l8/uU3nNxyb1Xf3D3T/c+Oc+z9TVxHwyTlcQuixh2m+WT7kHzL9ZxRpKw+XNNStSueuDMWs7vepDX72CibvknICrbkICYMRlUHSGJva4D8qszVbSX1hXcOvwgtWgy/lJAhVaQgz3OLYY5ROE50DoaHRc5qPvkM4BeKtmRY8ZWHxyl1BHLlbrTCyN5iEP0EKYP6aK9aMwrTbFfBF+JoJXiokANtJFXBapUWlJyWA4Uycr7vY//6MicC/ZP6bQvP+vAtO6fzrhY3rpPdq4Uz24JHvXZZRCQviyiX5agOjx1hD7BEY4vvjrgkNJIfYpkFFE3PqkP0U6mMUHSLrRHAiF3LKxt7ZcF41WxgApygEN6DODW0Vv7BAkV1KTadtaFcotmDm8w3pFTF44oOqJR61pBae2O3Dpp9R9DLYJG/71FMw6HowzZFPN3dCynlChftdAYH4WsiPnYksLBys9hn8cBj4QqpXKP+WhzX5HsXW2u1E9+INUHxTb/IWTbV8M6Ev3vyosnYr7mDxl6It/8t28cG84EDQaOcPIWML3+SUCaE36Nrq56+rYusERN0ttov5iRnwFR/AcCVlusAuGIAtgJS2pPTkiGCuVcbTgjqgu661vEKr241YHXC33LFXBLe65oRDVPjMQ60F7a+EvhKxHUsoIOQZWjpovlNwQNHhP/fvHukcoP5OR7UrxdKnaZ/3KNv1S85dGfxSPFdodtwvVlCaqglXqE6a712IuvDA2YI5wn6ndjWH2IdoplLzPx/j6X05fnkEaF/GNQRjq6FLVvo4Z8Nvx0Qa/yte7b2tAZCGhML61/cWBe7WyqQyZ94AonLspprg70+dlxmqC2VFAMRYDh2SneUajXLTwndoyL05P4fVLukopqUyorxVvFLj4UXacptlmtKW7xV4SrAwGv6Q5FfWwfApDVL262s2XiLTNfAEQPR2Y6qF31AF/o1lNxdtf/A9D0ox5Up6NCY1wvtIFWFDQm5OyMaz/8KkAgkcYYrCLMKlankNMATqjlzsqur74IYFLt5QhoKv0iwBh06VUpGHsRhWOhwmn5mWZnwlcjKEOAJ8GIZXvcUlItZZVSViXlrPG8gWcUpo/bksqQVNlSbb6W4hmbWL9U+gwFOa/bvi9LUKDffyhNNWxEy1j+zwAyuZJLjKZTJzCgb+uCV7UDgz36UEGd8DvZRTn0ZeGQEiDBEYJYRzKorRdEaWBA99rNPgPHjbVJqRrPhJjcOpKp85AKzxGrpGf4dIm+/9I4TdAG/Nuhsa+L2OuvHTH1dRB7/bWggaDfIMTiXwex1187YurrIPb6a0EDQb9BiMW/DmKvv3bE1NdB7PXXggaCfoMQi38dxF5/7Yipr4PY668FDQT9BiEW/zqIvf7aEVNfB7HXXwsaCNqAbzBE/j8vkTXYAOlZwAAAAABJRU5ErkJggg==">\n</body>\n</html>	it	zoon: Collabora Item
10	\N	COLLABORATE_ITEM_PROFILE	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding: 10px; font-family: "Roboto", sans-serif;} p {line-height: 1.4;}</style>\n</head>\n<body>\n<p>Dear zoon user,</p>\n<p>the profile '${profile}' has requested you to collaborate on the Item '${item}'</p>\n<br><br>\n<p><a href="http://localhost/zoon/">click here to access zoon</a></p>\n<br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	en	zoon: Collaborate Item
11	\N	TEMPLATE_TEST	1	<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">\n<html xmlns="http://www.w3.org/1999/xhtml">\n<head>\n    <title>Sending Email with Freemarker HTML Template Example</title>\n    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />\n    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>\n    <link href="http://fonts.googleapis.com/css?family=Roboto" rel="stylesheet" type="text/css">\n    <style>body {font-family: Roboto, sans-serif; font-size: 48px;}</style>\n</head>\n<body style="margin:0;padding:0;">\n<table align="center" border="0" cellpadding="0" cellspacing="0" width="600" style="border-collapse:collapse;">\n    <tr>\n        <td bgcolor="#eaeaea" style="padding:40px 30px;">\n            <p>Sending Email using Spring Boot with <b>FreeMarker template !!!</b></p>\n            <p>${text}</p>\n            <p>Thanks</p>\n        </td>\n    </tr>\n    <tr><td bgcolor="#777777" style="padding:30px;"></td></tr>\n</table>\n</body>\n</html>	it	zoon: test corpo email con template
12	\N	NO_TEMPLATE_TEST	1	<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">\n<html xmlns="http://www.w3.org/1999/xhtml">\n<head>\n    <title>Sending Email with Freemarker HTML Template Example</title>\n    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />\n    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>\n    <link href="http://fonts.googleapis.com/css?family=Roboto" rel="stylesheet" type="text/css">\n    <style>body {font-family: Roboto, sans-serif; font-size: 48px;}</style>\n</head>\n<body style="margin:0;padding:0;">\n<table align="center" border="0" cellpadding="0" cellspacing="0" width="600" style="border-collapse:collapse;">\n    <tr>\n        <td bgcolor="#eaeaea" style="padding:40px 30px;">\n            <p>Sending Email using Spring Boot with <b>FreeMarker template !!!</b></p>\n            <p>Thanks</p>\n        </td>\n    </tr>\n    <tr><td bgcolor="#777777" style="padding:30px;"></td></tr>\n</table>\n</body>\n</html>	it	zoon: test corpo email senza template
13	\N	GENERIC	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding:10px;font-family:"Roboto",sans-serif;} p{line-height:1.4;}</style>\n</head>\n<body>\n<p>Gentile ${destinatario},</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;${text}</p>\n<br><br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Comunicazione
14	\N	APPROVAL	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding:10px;font-family:"Roboto",sans-serif;} p{line-height:1.4;}</style>\n</head>\n<body>\n<p>Gentile ${destinatario},</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;c'è una nuova Richiesta di Approvazione ${entity} da: ${mittente}</p>\n<br><br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Richiesta Approvazione
15	\N	BOOKING_APPROVED	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding:10px;font-family:"Roboto",sans-serif;} p{line-height:1.4;}</style>\n</head>\n<body>\n<p>Gentile ${destinatario},</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; la sua richiesta per la postazione ${postazioneNome} è stata accettata.</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; Il codice per la conferma è: ${postazioneCodice}.</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; Nei trenta minuti precedenti l’inizio della prenotazione la preghiamo di avvicinarsi alla postazione e seguire le istruzioni disponibili al link seguente per la conferma definitiva.</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; ${link}</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; Per qualunque necessità ulteriore la preghiamo di contattare il servizio di Help Desk.</p>\n<p>Buona giornata</p>\n<p>Il Team zoon Booking</p>\n<br><br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Prenotazione Approvata
16	\N	BOOKING_REJECTED	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding:10px;font-family:"Roboto",sans-serif;} p{line-height:1.4;}</style>\n</head>\n<body>\n<p>Gentile ${destinatario},</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; la sua richiesta è stata Rifiutata.</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; Per qualunque necessità ulteriore la preghiamo di contattare il servizio di Help Desk.</p>\n<p>Buona giornata</p>\n<p>Il Team zoon Booking</p>\n<br><br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Prenotazione Rifiutata
17	\N	BOOKING_REQUEST	1	<html>\n<head>\n<link href="https://fonts.googleapis.com/css2?family=Roboto:wght@300&display=swap" rel="stylesheet">\n<style>body {padding:10px;font-family:"Roboto",sans-serif;} p{line-height:1.4;}</style>\n</head>\n<body>\n<p>Gentile ${destinatario},</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; c'è una nuova richiesta di approvazione per una Prenotazione</p>\n<p>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; Per qualunque necessità ulteriore la preghiamo di contattare il servizio di Help Desk.</p>\n<p>Buona giornata</p>\n<p>Il Team zoon Booking</p>\n<br><br><br>\n<img src="data:image/png;base64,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">\n</body>\n</html>	it	zoon: Richiesta Approvazione Prenotazione
\.


--
-- Data for Name: cfz_flt_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.cfz_flt_tab (ide_cfz_flt, ide_ppo, nom_flt, lbl_mul_lng, flg_rag, flg_att, tpl, ord_vsb, rsql) FROM stdin;
1	\N	entity	{"it":"Entità", "en":"Entity"}	0	1	combobox	1	entity
2	\N	item	{"it":"Item", "en":"Item"}	0	1	combobox	2	item
3	\N	creationDate	{"it":"Data creazione", "en":"Creation date"}	0	1	combobox	3	creationDate
4	\N	lastModified	{"it":"Data aggiornamento", "en":"Update date"}	0	1	combobox	4	lastModified
5	\N	state	{"it":"Stato", "en":"State"}	1	1	checkbox	5	workflow_ended
6	\N	include	{"it":"Includi", "en":"Include"}	0	1	checkbox	6	
\.


--
-- Data for Name: cfz_ser_eml_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.cfz_ser_eml_tab (ide_cfz_ser_eml, ide_ppo, tpl_cfz, tpl_inv_cfz, flg_tls, idz_eml_mit, tpl_srv_usc, idz_nom_srv_usc, prt_srv_usc, usd_utn, pwd_utn, flg_att) FROM stdin;
1	\N	ALL	EMAIL	1	applicationTech8@gmail.com	smtp	smtp.gmail.com	587	applicationTech8@gmail.com	applicationtech	1
\.


--
-- Data for Name: cfz_sis_fwk_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.cfz_sis_fwk_tab (ide_cfz_sis_fwk, ide_ppo, idz_nom_srv, prt_srv, url_web, url_dom, usd_utn_adm, pwd_utn_adm) FROM stdin;
1	1	localhost	8085	/ws-impl	localhost	admin	eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJQQHNzdzByZEFkbSJ9.qC2UxagMYyzvevYdejjcM7RcVpUjAm-r8AUpkLMaGPEF3DG8UnOJvnYpfNkGwNAC
\.


--
-- Data for Name: cfz_utn_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.cfz_utn_tab (ide_cfz_utn, ide_utn, ntf_qta_max, ntf_qta_vld, lng_app) FROM stdin;
1	2	300	1	it
\.


--
-- Data for Name: dto_flt_tab; Type: TABLE DATA; Schema: zoon_configurator; Owner: postgres
--

COPY zoon_configurator.dto_flt_tab (ide_cfz_flt, ide_dto_flt) FROM stdin;
2	2
2	3
2	4
2	5
3	6
3	7
3	8
3	9
3	10
4	11
4	12
4	13
4	14
4	15
5	16
5	17
6	18
6	19
\.


--
-- Data for Name: ana_ent_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.ana_ent_tab (ide_ent, ide_ppo, jcr_uuid_ent, con_jcr_uuid, flg_ver, jcr_nom_ent, lbl_ent_mul_lng, pth_ent, ent_cle, ent_ico, tit_ent_mul_lng, sti_ent_mul_lng, pma_crm_cod, tpl_ent, flg_cre, flg_flt_utz, flg_flt_nst, flg_flt_ape, flg_fav, flg_mul_sel, flg_ent, flg_azn, flg_rcc) FROM stdin;
1	1	\N	\N	0	Documento	{"it":"Documento","en":"Document"}	-documento	do	fa fa-file	{"it":"Documento","en":"Document"}	{"it":"Documenti","en":"Documents"}	\N	0	1	1	0	1	1	1	0	1	0
\.


--
-- Data for Name: cfz_frm_dto_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.cfz_frm_dto_tab (ide_cfz_frm_dto, ord_vsb, tpl, cls, lbl_mul_lng, plh_mul_lng, cab_eve_cod, flg_val_lis, flg_agi_azn, vdz, dto_agi) FROM stdin;
\.


--
-- Data for Name: cfz_lis_dto_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.cfz_lis_dto_tab (ide_cfz_lis_dto, ord_vsb, tpl, flg_ord, flg_vsb, flg_nst, flg_ent_tab, flg_ref_tab, lbl_mul_lng, stl, pos_fss) FROM stdin;
\.


--
-- Data for Name: cpt_ent_rag_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.cpt_ent_rag_tab (ide_rag_cpt_ent, ide_cpt_ent) FROM stdin;
\.


--
-- Data for Name: cpt_ent_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.cpt_ent_tab (ide_cpt_ent, ide_ent, ord_vsb, jcr_nom_cpt_ent, lbl_mul_lng, tpl_cpt, flt, tpl, max_mul, flg_dto_rif, flg_rcc, ide_cfz_lis_dto, ide_cfz_frm_dto, ide_wid_cpt_ent, ide_cpt_ent_pad) FROM stdin;
\.


--
-- Data for Name: rag_cpt_ent_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.rag_cpt_ent_tab (ide_rag_cpt_ent, ide_ent, ord_vsb, jcr_nom_rag_ent, lbl_rag_mul_lng) FROM stdin;
\.


--
-- Data for Name: wid_cpt_ent_tab; Type: TABLE DATA; Schema: zoon_entity; Owner: postgres
--

COPY zoon_entity.wid_cpt_ent_tab (ide_wid_cpt_ent, tpl, dis_val_tpl, dis_val_tso, max_lun, dcm_num, min_val, max_val, rig, col, htm_tso_ctl, min_que_lun_atm, dat_ptn, map_alt, cst_mar_ico_url, flg_att_pth_mar) FROM stdin;
\.


--
-- Data for Name: ana_grp_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_grp_tab (ide_grp, ide_ppo, jcr_uuid, ses_crm) FROM stdin;
\.


--
-- Data for Name: ana_ntf_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_ntf_tab (ide_ntf, ide_utn_cre_ntf, ide_pfl_utn, msg_ntf, tms_cre, flg_ltt, jcr_uuid_ite, tit_ite, jcr_nom_ent, ent_cle, jcr_nom_ent_mul_lng) FROM stdin;
\.


--
-- Data for Name: ana_pfl_utn_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_pfl_utn_tab (ide_pfl_utn, ide_ppo, jcr_uuid, ses_crm) FROM stdin;
1	1	6a805ce18540b645f1c08b45	\N
\.


--
-- Data for Name: ana_ppo_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_ppo_tab (ide_ppo, nom_ppo, idz_ppo, num_tel, idz_eml, idz_pec, sit_web, ref_nom, ref_num_tel, ref_num_cel, ref_idz_eml, flg_att, ref_nom_int, blb_fil_img) FROM stdin;
1	Humanativa S.p.A.	\N	\N	piero.geraci@humanativaspa.it	\N	\N	Piero Geraci	\N	\N	\N	1	Direttore Tecnico	\N
\.


--
-- Data for Name: ana_rol_def_adm_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_rol_def_adm_tab (ide_rol_def_adm, ide_ppo, jcr_uuid, ses_crm) FROM stdin;
\.


--
-- Data for Name: ana_rol_def_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_rol_def_tab (ide_rol_def, ide_ppo, jcr_uuid, ses_crm) FROM stdin;
\.


--
-- Data for Name: ana_rol_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_rol_tab (ide_rol, ide_ppo, jcr_uuid, ses_crm) FROM stdin;
1	1	6a805cc58540b645f1c08b42	\N
\.


--
-- Data for Name: ana_utn_onl_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_utn_onl_tab (ide_utn_onl, ide_utn, unc_key, sis, tms_ace, jcr_tkn, tkn) FROM stdin;
\.


--
-- Data for Name: ana_utn_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.ana_utn_tab (ide_utn, ide_ppo, jcr_uuid, usd_utn, idz_eml, blb_fil_img, nom_fil_img, ets_fil_img, ses_crm, pwd_hash) FROM stdin;
1	1	local-test-uuid-001	testadmin	testadmin@example.com	\N	\N	\N	\N	$2a$10$cqYc/eyTwn64FNlyJAdPI.5ZDy7/beaNT5kXmWuYMnkpGJNQRQtxy
3	1	ffe16281-17a0-412a-b757-add3421f1c24	e2euser-QlSe	e2euser-QlSe@test.local	\N	\N	\N	\N	$2a$10$9nQOcYV5mxH1Z.XiImgDoOVZY9idOnxWdYXLYUFfaY0E7dDnoD5XW
2	1	local-admin-uuid-001	admin	admin@localhost	\N	\N	\N	\N	$2a$10$mXGMtJR5zt6mgpXqsbP3vOFscBpIoX8sZTsERIf2cE443h3ptQgj2
\.


--
-- Data for Name: app_ent_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.app_ent_tab (ide_app_ent, jcr_nom_ent, ord, ide_app, ide_pfl_utn) FROM stdin;
\.


--
-- Data for Name: app_pfl_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.app_pfl_tab (ide_app_pfl, ide_pfl, ide_app_default, ide_app_last_open) FROM stdin;
\.


--
-- Data for Name: app_rol_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.app_rol_tab (ide_app_rol, ide_app, ide_rol) FROM stdin;
\.


--
-- Data for Name: app_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.app_tab (ide_app, ide_ppo, nom_app_mul_lng, des_app_mul_lng, cle, img, cod, tms_cre, tms_ult_mod_app, ide_utn_cre_app, ide_utn_ult_mod_app) FROM stdin;
\.


--
-- Data for Name: cfz_mnu_adm_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.cfz_mnu_adm_tab (ide_mnu_adm, ide_mnu_adm_pad, ico, flg_esr_pth, flg_fss, pth, ord_vsb, key, cls, lbl_mul_lng) FROM stdin;
1	\N	pie_chart_outline	0	1	/home	1	home	\N	{"it": "Sintesi di progetto", "en": "Project summary"}
2	\N	view_agenda	0	0	/entity/entity-list	2	entity	\N	{"it": "Entità", "en": "Entity"}
3	\N	rule	0	0	/rules	3	rules	\N	{"it": "Regole", "en": "Rules"}
4	\N	schema	0	0	\N	4	organization-chart	\N	{"it": "Organigramma", "en": "Organization chart"}
5	4	\N	0	0	/organization-chart/role-definition-list	5	roleDefinitionList	\N	{"it": "Definizione ruoli", "en": "Role definition"}
6	4	\N	0	0	/organization-chart/administrator-role-definition-list	6	adminRoleDefinition	\N	{"it": "Definizione ruoli amministratore", "en": "Admin role definition"}
7	4	\N	0	0	/organization-chart/user-management-list	7	userManagement	\N	{"it": "Gestione utenti", "en": "User management"}
8	4	\N	0	0	/organization-chart/profile-management	8	profileManagement	\N	{"it": "Gestione profilo", "en": "Profile management"}
9	4	\N	0	0	/organization-chart/group-management	9	groupManagement	\N	{"it": "Gestione gruppi", "en": "Group management"}
10	4	\N	0	0	/organization-chart/dashboard-organization-chart	10	organizationChartManagement	\N	{"it": "Gestione organigramma", "en": "Group chart management"}
11	\N	domain_verification	0	0	/apps	11	apps	\N	{"it": "Applicazioni", "en": "Applications"}
12	\N	category	0	0	/related-item	12	item-related	\N	{"it": "Item Relazionati", "en": "Related Item"}
13	\N	settings	0	0	/settings	13	settings	\N	{"it": "Impostazioni", "en": "Settings"}
14	\N	grading	0	0	/documentation	14	documentation	\N	{"it": "Documentazione", "en": "Documentation"}
\.


--
-- Data for Name: mnu_adm_usr_fav; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.mnu_adm_usr_fav (ide_mnu_adm_usr_fav, ide_usr, ide_cfz_mnu_adm) FROM stdin;
\.


--
-- Data for Name: prt_vsb_ent_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.prt_vsb_ent_tab (ide_prt_vsb_ent, ide_pfl_utn, jcr_nom_ent, jcr_nom_prt_ent, jcr_nom_prt_ent_pad, ses_crm) FROM stdin;
\.


--
-- Data for Name: rol_def_adm_mnu_tab; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.rol_def_adm_mnu_tab (ide_rol_def_adm_mnu, ide_mnu_adm, ide_rol_def_adm) FROM stdin;
\.


--
-- Data for Name: user_login; Type: TABLE DATA; Schema: zoon_user_manager; Owner: postgres
--

COPY zoon_user_manager.user_login (id, user_id, username, login_at) FROM stdin;
8d8fe06d-7901-4d5f-964c-28430a3dd78b	aafa74c5-bdc5-446c-95af-14c5344fe704	e2euser-QlSe	2026-08-15 10:44:34.163494+00
052d2d86-43d5-4e2a-8252-369d2a2c9c49	d3683a30-120c-46f2-82ee-05c8e490532f	admin	2026-08-16 14:15:39.28211+00
\.


--
-- Name: all_eml_tab_ide_all_eml_seq; Type: SEQUENCE SET; Schema: communicator; Owner: postgres
--

SELECT pg_catalog.setval('communicator.all_eml_tab_ide_all_eml_seq', 1, false);


--
-- Name: ana_eml_tab_ide_eml_seq; Type: SEQUENCE SET; Schema: communicator; Owner: postgres
--

SELECT pg_catalog.setval('communicator.ana_eml_tab_ide_eml_seq', 1, false);


--
-- Name: cda_inv_eml_tab_ide_cda_inv_eml_seq; Type: SEQUENCE SET; Schema: communicator; Owner: postgres
--

SELECT pg_catalog.setval('communicator.cda_inv_eml_tab_ide_cda_inv_eml_seq', 1, false);


--
-- Name: ana_log_sis_tab_ide_log_sis_seq; Type: SEQUENCE SET; Schema: log_manager; Owner: postgres
--

SELECT pg_catalog.setval('log_manager.ana_log_sis_tab_ide_log_sis_seq', 1, false);


--
-- Name: ana_log_utn_tab_ide_log_utn_seq; Type: SEQUENCE SET; Schema: log_manager; Owner: postgres
--

SELECT pg_catalog.setval('log_manager.ana_log_utn_tab_ide_log_utn_seq', 1, false);


--
-- Name: cfz_log_tab_ide_cfz_log_seq; Type: SEQUENCE SET; Schema: log_manager; Owner: postgres
--

SELECT pg_catalog.setval('log_manager.cfz_log_tab_ide_cfz_log_seq', 11, true);


--
-- Name: stc_log_sis_tab_ide_stc_log_sis_seq; Type: SEQUENCE SET; Schema: log_manager; Owner: postgres
--

SELECT pg_catalog.setval('log_manager.stc_log_sis_tab_ide_stc_log_sis_seq', 1, false);


--
-- Name: stc_log_utn_tab_ide_stc_log_utn_seq; Type: SEQUENCE SET; Schema: log_manager; Owner: postgres
--

SELECT pg_catalog.setval('log_manager.stc_log_utn_tab_ide_stc_log_utn_seq', 1, false);


--
-- Name: all_tmt_tab_ide_all_tmt_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.all_tmt_tab_ide_all_tmt_seq', 1, false);


--
-- Name: ana_dto_flt_tab_ide_dto_flt_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.ana_dto_flt_tab_ide_dto_flt_seq', 1, false);


--
-- Name: ana_tmt_tab_ide_tmt_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.ana_tmt_tab_ide_tmt_seq', 17, true);


--
-- Name: cfz_flt_tab_ide_cfz_flt_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.cfz_flt_tab_ide_cfz_flt_seq', 1, false);


--
-- Name: cfz_ser_eml_tab_ide_cfz_ser_eml_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.cfz_ser_eml_tab_ide_cfz_ser_eml_seq', 1, true);


--
-- Name: cfz_sis_fwk_tab_ide_cfz_sis_fwk_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.cfz_sis_fwk_tab_ide_cfz_sis_fwk_seq', 1, true);


--
-- Name: cfz_utn_tab_ide_cfz_utn_seq; Type: SEQUENCE SET; Schema: zoon_configurator; Owner: postgres
--

SELECT pg_catalog.setval('zoon_configurator.cfz_utn_tab_ide_cfz_utn_seq', 1, true);


--
-- Name: ana_ent_tab_ide_ent_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.ana_ent_tab_ide_ent_seq', 1, true);


--
-- Name: cfz_frm_dto_tab_ide_cfz_frm_dto_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.cfz_frm_dto_tab_ide_cfz_frm_dto_seq', 1, false);


--
-- Name: cfz_lis_dto_tab_ide_cfz_lis_dto_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.cfz_lis_dto_tab_ide_cfz_lis_dto_seq', 1, false);


--
-- Name: cpt_ent_tab_ide_cpt_ent_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.cpt_ent_tab_ide_cpt_ent_seq', 1, false);


--
-- Name: rag_cpt_ent_tab_ide_rag_cpt_ent_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.rag_cpt_ent_tab_ide_rag_cpt_ent_seq', 1, false);


--
-- Name: wid_cpt_ent_tab_ide_wid_cpt_ent_seq; Type: SEQUENCE SET; Schema: zoon_entity; Owner: postgres
--

SELECT pg_catalog.setval('zoon_entity.wid_cpt_ent_tab_ide_wid_cpt_ent_seq', 1, false);


--
-- Name: ana_grp_tab_ide_grp_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_grp_tab_ide_grp_seq', 1, false);


--
-- Name: ana_ntf_tab_ide_ntf_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_ntf_tab_ide_ntf_seq', 1, false);


--
-- Name: ana_pfl_utn_tab_ide_pfl_utn_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_pfl_utn_tab_ide_pfl_utn_seq', 1, true);


--
-- Name: ana_ppo_tab_ide_ppo_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_ppo_tab_ide_ppo_seq', 1, true);


--
-- Name: ana_rol_def_adm_tab_ide_rol_def_adm_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_rol_def_adm_tab_ide_rol_def_adm_seq', 1, false);


--
-- Name: ana_rol_def_tab_ide_rol_def_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_rol_def_tab_ide_rol_def_seq', 1, false);


--
-- Name: ana_rol_tab_ide_rol_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_rol_tab_ide_rol_seq', 1, true);


--
-- Name: ana_utn_onl_tab_ide_utn_onl_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_utn_onl_tab_ide_utn_onl_seq', 1, false);


--
-- Name: ana_utn_tab_ide_utn_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.ana_utn_tab_ide_utn_seq', 3, true);


--
-- Name: app_ent_tab_ide_app_ent_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.app_ent_tab_ide_app_ent_seq', 1, false);


--
-- Name: app_pfl_tab_ide_app_pfl_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.app_pfl_tab_ide_app_pfl_seq', 1, false);


--
-- Name: app_rol_tab_ide_app_rol_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.app_rol_tab_ide_app_rol_seq', 1, false);


--
-- Name: app_tab_ide_app_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.app_tab_ide_app_seq', 1, false);


--
-- Name: cfz_mnu_adm_tab_ide_mnu_adm_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.cfz_mnu_adm_tab_ide_mnu_adm_seq', 14, true);


--
-- Name: mnu_adm_usr_fav_ide_mnu_adm_usr_fav_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.mnu_adm_usr_fav_ide_mnu_adm_usr_fav_seq', 1, false);


--
-- Name: prt_vsb_ent_tab_ide_prt_vsb_ent_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.prt_vsb_ent_tab_ide_prt_vsb_ent_seq', 1, false);


--
-- Name: rol_def_adm_mnu_tab_ide_rol_def_adm_mnu_seq; Type: SEQUENCE SET; Schema: zoon_user_manager; Owner: postgres
--

SELECT pg_catalog.setval('zoon_user_manager.rol_def_adm_mnu_tab_ide_rol_def_adm_mnu_seq', 1, false);


--
-- Name: all_eml_tab all_eml_pk; Type: CONSTRAINT; Schema: communicator; Owner: postgres
--

ALTER TABLE ONLY communicator.all_eml_tab
    ADD CONSTRAINT all_eml_pk PRIMARY KEY (ide_all_eml);


--
-- Name: ana_eml_tab ana_eml_pk; Type: CONSTRAINT; Schema: communicator; Owner: postgres
--

ALTER TABLE ONLY communicator.ana_eml_tab
    ADD CONSTRAINT ana_eml_pk PRIMARY KEY (ide_eml);


--
-- Name: cda_inv_eml_tab cda_inv_eml_pk; Type: CONSTRAINT; Schema: communicator; Owner: postgres
--

ALTER TABLE ONLY communicator.cda_inv_eml_tab
    ADD CONSTRAINT cda_inv_eml_pk PRIMARY KEY (ide_cda_inv_eml);


--
-- Name: ana_log_sis_tab ana_log_sis_pk; Type: CONSTRAINT; Schema: log_manager; Owner: postgres
--

ALTER TABLE ONLY log_manager.ana_log_sis_tab
    ADD CONSTRAINT ana_log_sis_pk PRIMARY KEY (ide_log_sis);


--
-- Name: ana_log_utn_tab ana_log_utn_pk; Type: CONSTRAINT; Schema: log_manager; Owner: postgres
--

ALTER TABLE ONLY log_manager.ana_log_utn_tab
    ADD CONSTRAINT ana_log_utn_pk PRIMARY KEY (ide_log_utn);


--
-- Name: cfz_log_tab cfz_log_pk; Type: CONSTRAINT; Schema: log_manager; Owner: postgres
--

ALTER TABLE ONLY log_manager.cfz_log_tab
    ADD CONSTRAINT cfz_log_pk PRIMARY KEY (ide_cfz_log);


--
-- Name: stc_log_sis_tab stc_log_sis_pk; Type: CONSTRAINT; Schema: log_manager; Owner: postgres
--

ALTER TABLE ONLY log_manager.stc_log_sis_tab
    ADD CONSTRAINT stc_log_sis_pk PRIMARY KEY (ide_stc_log_sis);


--
-- Name: stc_log_utn_tab stc_log_utn_pk; Type: CONSTRAINT; Schema: log_manager; Owner: postgres
--

ALTER TABLE ONLY log_manager.stc_log_utn_tab
    ADD CONSTRAINT stc_log_utn_pk PRIMARY KEY (ide_stc_log_utn);


--
-- Name: databasechangeloglock databasechangeloglock_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.databasechangeloglock
    ADD CONSTRAINT databasechangeloglock_pkey PRIMARY KEY (id);


--
-- Name: user_login user_login_pkey; Type: CONSTRAINT; Schema: zoon_client; Owner: postgres
--

ALTER TABLE ONLY zoon_client.user_login
    ADD CONSTRAINT user_login_pkey PRIMARY KEY (id);


--
-- Name: all_tmt_tab all_tmt_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.all_tmt_tab
    ADD CONSTRAINT all_tmt_pk PRIMARY KEY (ide_all_tmt);


--
-- Name: ana_dto_flt_tab ana_dto_flt_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.ana_dto_flt_tab
    ADD CONSTRAINT ana_dto_flt_pk PRIMARY KEY (ide_dto_flt);


--
-- Name: ana_tmt_tab ana_tmt_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.ana_tmt_tab
    ADD CONSTRAINT ana_tmt_pk PRIMARY KEY (ide_tmt);


--
-- Name: cfz_flt_tab cfz_flt_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.cfz_flt_tab
    ADD CONSTRAINT cfz_flt_pk PRIMARY KEY (ide_cfz_flt);


--
-- Name: cfz_ser_eml_tab cfz_ser_eml_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.cfz_ser_eml_tab
    ADD CONSTRAINT cfz_ser_eml_pk PRIMARY KEY (ide_cfz_ser_eml);


--
-- Name: cfz_sis_fwk_tab cfz_sis_fwk_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.cfz_sis_fwk_tab
    ADD CONSTRAINT cfz_sis_fwk_pk PRIMARY KEY (ide_cfz_sis_fwk);


--
-- Name: cfz_utn_tab cfz_utn_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.cfz_utn_tab
    ADD CONSTRAINT cfz_utn_pk PRIMARY KEY (ide_cfz_utn);


--
-- Name: dto_flt_tab dto_flt_pk; Type: CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.dto_flt_tab
    ADD CONSTRAINT dto_flt_pk PRIMARY KEY (ide_cfz_flt, ide_dto_flt);


--
-- Name: ana_ent_tab ana_ent_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.ana_ent_tab
    ADD CONSTRAINT ana_ent_pk PRIMARY KEY (ide_ent);


--
-- Name: cfz_frm_dto_tab cfz_frm_dto_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cfz_frm_dto_tab
    ADD CONSTRAINT cfz_frm_dto_pk PRIMARY KEY (ide_cfz_frm_dto);


--
-- Name: cfz_lis_dto_tab cfz_lis_dto_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cfz_lis_dto_tab
    ADD CONSTRAINT cfz_lis_dto_pk PRIMARY KEY (ide_cfz_lis_dto);


--
-- Name: cpt_ent_tab cpt_ent_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT cpt_ent_pk PRIMARY KEY (ide_cpt_ent);


--
-- Name: cpt_ent_rag_tab cpt_ent_rag_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_rag_tab
    ADD CONSTRAINT cpt_ent_rag_pk PRIMARY KEY (ide_rag_cpt_ent, ide_cpt_ent);


--
-- Name: rag_cpt_ent_tab rag_cpt_ent_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.rag_cpt_ent_tab
    ADD CONSTRAINT rag_cpt_ent_pk PRIMARY KEY (ide_rag_cpt_ent);


--
-- Name: wid_cpt_ent_tab wid_cpt_ent_pk; Type: CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.wid_cpt_ent_tab
    ADD CONSTRAINT wid_cpt_ent_pk PRIMARY KEY (ide_wid_cpt_ent);


--
-- Name: ana_grp_tab ana_grp_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_grp_tab
    ADD CONSTRAINT ana_grp_pk PRIMARY KEY (ide_grp);


--
-- Name: ana_ntf_tab ana_ntf_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_ntf_tab
    ADD CONSTRAINT ana_ntf_pk PRIMARY KEY (ide_ntf);


--
-- Name: ana_pfl_utn_tab ana_pfl_utn_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_pfl_utn_tab
    ADD CONSTRAINT ana_pfl_utn_pk PRIMARY KEY (ide_pfl_utn);


--
-- Name: ana_ppo_tab ana_ppo_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_ppo_tab
    ADD CONSTRAINT ana_ppo_pk PRIMARY KEY (ide_ppo);


--
-- Name: ana_rol_def_adm_tab ana_rol_def_adm_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_def_adm_tab
    ADD CONSTRAINT ana_rol_def_adm_pk PRIMARY KEY (ide_rol_def_adm);


--
-- Name: ana_rol_def_tab ana_rol_def_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_def_tab
    ADD CONSTRAINT ana_rol_def_pk PRIMARY KEY (ide_rol_def);


--
-- Name: ana_rol_tab ana_rol_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_tab
    ADD CONSTRAINT ana_rol_pk PRIMARY KEY (ide_rol);


--
-- Name: ana_utn_onl_tab ana_utn_onl_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_utn_onl_tab
    ADD CONSTRAINT ana_utn_onl_pk PRIMARY KEY (ide_utn_onl);


--
-- Name: ana_utn_tab ana_utn_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_utn_tab
    ADD CONSTRAINT ana_utn_pk PRIMARY KEY (ide_utn);


--
-- Name: app_ent_tab app_ent_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_ent_tab
    ADD CONSTRAINT app_ent_pk PRIMARY KEY (ide_app_ent);


--
-- Name: app_pfl_tab app_pfl_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_pfl_tab
    ADD CONSTRAINT app_pfl_pk PRIMARY KEY (ide_app_pfl);


--
-- Name: app_tab app_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_tab
    ADD CONSTRAINT app_pk PRIMARY KEY (ide_app);


--
-- Name: app_rol_tab app_rol_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_rol_tab
    ADD CONSTRAINT app_rol_pk PRIMARY KEY (ide_app_rol);


--
-- Name: cfz_mnu_adm_tab cfz_mnu_adm_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.cfz_mnu_adm_tab
    ADD CONSTRAINT cfz_mnu_adm_pk PRIMARY KEY (ide_mnu_adm);


--
-- Name: mnu_adm_usr_fav mnu_adm_usr_fav_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.mnu_adm_usr_fav
    ADD CONSTRAINT mnu_adm_usr_fav_pk PRIMARY KEY (ide_mnu_adm_usr_fav);


--
-- Name: prt_vsb_ent_tab prt_vsb_ent_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.prt_vsb_ent_tab
    ADD CONSTRAINT prt_vsb_ent_pk PRIMARY KEY (ide_prt_vsb_ent);


--
-- Name: rol_def_adm_mnu_tab rol_def_adm_mnu_pk; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.rol_def_adm_mnu_tab
    ADD CONSTRAINT rol_def_adm_mnu_pk PRIMARY KEY (ide_rol_def_adm_mnu);


--
-- Name: ana_utn_onl_tab unique_ana_utn_onl_tab; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_utn_onl_tab
    ADD CONSTRAINT unique_ana_utn_onl_tab UNIQUE (ide_utn, sis);


--
-- Name: user_login user_login_pkey; Type: CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.user_login
    ADD CONSTRAINT user_login_pkey PRIMARY KEY (id);


--
-- Name: all_eml_idx; Type: INDEX; Schema: communicator; Owner: postgres
--

CREATE INDEX all_eml_idx ON communicator.all_eml_tab USING btree (ide_eml);


--
-- Name: ana_eml_idx; Type: INDEX; Schema: communicator; Owner: postgres
--

CREATE INDEX ana_eml_idx ON communicator.ana_eml_tab USING btree (tms_inv);


--
-- Name: cda_inv_eml_idx; Type: INDEX; Schema: communicator; Owner: postgres
--

CREATE INDEX cda_inv_eml_idx ON communicator.cda_inv_eml_tab USING btree (tms_inv);


--
-- Name: cda_inv_eml_idx1; Type: INDEX; Schema: communicator; Owner: postgres
--

CREATE INDEX cda_inv_eml_idx1 ON communicator.cda_inv_eml_tab USING btree (ide_eml);


--
-- Name: ana_log_sis_idx; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx ON log_manager.ana_log_sis_tab USING btree (ide_ppo);


--
-- Name: ana_log_sis_idx2; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx2 ON log_manager.ana_log_sis_tab USING btree (ide_pfl_utn);


--
-- Name: ana_log_sis_idx3; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx3 ON log_manager.ana_log_sis_tab USING btree (usd);


--
-- Name: ana_log_sis_idx4; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx4 ON log_manager.ana_log_sis_tab USING btree (tms_cre);


--
-- Name: ana_log_sis_idx5; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx5 ON log_manager.ana_log_sis_tab USING btree (liv);


--
-- Name: ana_log_sis_idx6; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx6 ON log_manager.ana_log_sis_tab USING btree (flg_eli);


--
-- Name: ana_log_sis_idx7; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_sis_idx7 ON log_manager.ana_log_sis_tab USING btree (ide_app_col);


--
-- Name: ana_log_utn_idx; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx ON log_manager.ana_log_utn_tab USING btree (ide_ppo);


--
-- Name: ana_log_utn_idx2; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx2 ON log_manager.ana_log_utn_tab USING btree (ide_pfl_utn);


--
-- Name: ana_log_utn_idx3; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx3 ON log_manager.ana_log_utn_tab USING btree (usd);


--
-- Name: ana_log_utn_idx4; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx4 ON log_manager.ana_log_utn_tab USING btree (tms_cre);


--
-- Name: ana_log_utn_idx5; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx5 ON log_manager.ana_log_utn_tab USING btree (liv);


--
-- Name: ana_log_utn_idx6; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx6 ON log_manager.ana_log_utn_tab USING btree (flg_eli);


--
-- Name: ana_log_utn_idx7; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX ana_log_utn_idx7 ON log_manager.ana_log_utn_tab USING btree (ide_app_col);


--
-- Name: cfz_log_idx; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX cfz_log_idx ON log_manager.cfz_log_tab USING btree (ide_ppo);


--
-- Name: cfz_log_idx2; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX cfz_log_idx2 ON log_manager.cfz_log_tab USING btree (sis);


--
-- Name: cfz_log_idx3; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX cfz_log_idx3 ON log_manager.cfz_log_tab USING btree (tpl);


--
-- Name: stc_log_sis_idx; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx ON log_manager.stc_log_sis_tab USING btree (ide_ppo);


--
-- Name: stc_log_sis_idx2; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx2 ON log_manager.stc_log_sis_tab USING btree (ide_pfl_utn);


--
-- Name: stc_log_sis_idx3; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx3 ON log_manager.stc_log_sis_tab USING btree (usd);


--
-- Name: stc_log_sis_idx4; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx4 ON log_manager.stc_log_sis_tab USING btree (tms_cre);


--
-- Name: stc_log_sis_idx5; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx5 ON log_manager.stc_log_sis_tab USING btree (liv);


--
-- Name: stc_log_sis_idx6; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx6 ON log_manager.stc_log_sis_tab USING btree (flg_eli);


--
-- Name: stc_log_sis_idx7; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_sis_idx7 ON log_manager.stc_log_sis_tab USING btree (ide_app_col);


--
-- Name: stc_log_utn_idx; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx ON log_manager.stc_log_utn_tab USING btree (ide_ppo);


--
-- Name: stc_log_utn_idx2; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx2 ON log_manager.stc_log_utn_tab USING btree (ide_pfl_utn);


--
-- Name: stc_log_utn_idx3; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx3 ON log_manager.stc_log_utn_tab USING btree (usd);


--
-- Name: stc_log_utn_idx4; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx4 ON log_manager.stc_log_utn_tab USING btree (tms_cre);


--
-- Name: stc_log_utn_idx5; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx5 ON log_manager.stc_log_utn_tab USING btree (liv);


--
-- Name: stc_log_utn_idx6; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx6 ON log_manager.stc_log_utn_tab USING btree (flg_eli);


--
-- Name: stc_log_utn_idx7; Type: INDEX; Schema: log_manager; Owner: postgres
--

CREATE INDEX stc_log_utn_idx7 ON log_manager.stc_log_utn_tab USING btree (ide_app_col);


--
-- Name: all_tmt_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX all_tmt_idx ON zoon_configurator.all_tmt_tab USING btree (ide_tmt);


--
-- Name: ana_dto_flt_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX ana_dto_flt_idx ON zoon_configurator.ana_dto_flt_tab USING btree (flg_att);


--
-- Name: ana_dto_flt_idx1; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX ana_dto_flt_idx1 ON zoon_configurator.ana_dto_flt_tab USING btree (key);


--
-- Name: ana_tmt_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX ana_tmt_idx ON zoon_configurator.ana_tmt_tab USING btree (ide_ppo);


--
-- Name: cfz_flt_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_flt_idx ON zoon_configurator.cfz_flt_tab USING btree (ide_ppo);


--
-- Name: cfz_flt_idx2; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_flt_idx2 ON zoon_configurator.cfz_flt_tab USING btree (flg_att);


--
-- Name: cfz_flt_idx3; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_flt_idx3 ON zoon_configurator.cfz_flt_tab USING btree (ord_vsb);


--
-- Name: cfz_ser_eml_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_ser_eml_idx ON zoon_configurator.cfz_ser_eml_tab USING btree (ide_ppo);


--
-- Name: cfz_ser_eml_idx1; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_ser_eml_idx1 ON zoon_configurator.cfz_ser_eml_tab USING btree (tpl_cfz);


--
-- Name: cfz_ser_eml_idx2; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_ser_eml_idx2 ON zoon_configurator.cfz_ser_eml_tab USING btree (tpl_inv_cfz);


--
-- Name: cfz_sis_fwk_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_sis_fwk_idx ON zoon_configurator.cfz_sis_fwk_tab USING btree (ide_ppo);


--
-- Name: cfz_utn_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX cfz_utn_idx ON zoon_configurator.cfz_utn_tab USING btree (ide_utn);


--
-- Name: dto_flt_idx; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX dto_flt_idx ON zoon_configurator.dto_flt_tab USING btree (ide_cfz_flt);


--
-- Name: dto_flt_idx2; Type: INDEX; Schema: zoon_configurator; Owner: postgres
--

CREATE INDEX dto_flt_idx2 ON zoon_configurator.dto_flt_tab USING btree (ide_dto_flt);


--
-- Name: ana_ent_idx; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX ana_ent_idx ON zoon_entity.ana_ent_tab USING btree (ide_ppo);


--
-- Name: ana_ent_idx2; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX ana_ent_idx2 ON zoon_entity.ana_ent_tab USING btree (jcr_nom_ent);


--
-- Name: ana_ent_idx3; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX ana_ent_idx3 ON zoon_entity.ana_ent_tab USING btree (tpl_ent);


--
-- Name: cfz_frm_dto_idx; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cfz_frm_dto_idx ON zoon_entity.cfz_frm_dto_tab USING btree (ord_vsb);


--
-- Name: cfz_lis_dto_idx; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cfz_lis_dto_idx ON zoon_entity.cfz_lis_dto_tab USING btree (ord_vsb);


--
-- Name: cpt_ent_idx; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx ON zoon_entity.cpt_ent_tab USING btree (ide_ent);


--
-- Name: cpt_ent_idx1; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx1 ON zoon_entity.cpt_ent_tab USING btree (ide_cpt_ent_pad);


--
-- Name: cpt_ent_idx2; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx2 ON zoon_entity.cpt_ent_tab USING btree (ide_cfz_lis_dto);


--
-- Name: cpt_ent_idx3; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx3 ON zoon_entity.cpt_ent_tab USING btree (ide_cfz_frm_dto);


--
-- Name: cpt_ent_idx4; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx4 ON zoon_entity.cpt_ent_tab USING btree (jcr_nom_cpt_ent);


--
-- Name: cpt_ent_idx5; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx5 ON zoon_entity.cpt_ent_tab USING btree (ide_wid_cpt_ent);


--
-- Name: cpt_ent_idx6; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx6 ON zoon_entity.cpt_ent_tab USING btree (flg_dto_rif);


--
-- Name: cpt_ent_idx7; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX cpt_ent_idx7 ON zoon_entity.cpt_ent_tab USING btree (ord_vsb);


--
-- Name: rag_cpt_ent_idx; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX rag_cpt_ent_idx ON zoon_entity.rag_cpt_ent_tab USING btree (ide_ent);


--
-- Name: rag_cpt_ent_idx2; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX rag_cpt_ent_idx2 ON zoon_entity.rag_cpt_ent_tab USING btree (jcr_nom_rag_ent);


--
-- Name: rag_cpt_ent_idx3; Type: INDEX; Schema: zoon_entity; Owner: postgres
--

CREATE INDEX rag_cpt_ent_idx3 ON zoon_entity.rag_cpt_ent_tab USING btree (ord_vsb);


--
-- Name: ana_ent_app_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ent_app_idx ON zoon_user_manager.app_ent_tab USING btree (ide_app_ent);


--
-- Name: ana_ent_app_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ent_app_idx2 ON zoon_user_manager.app_ent_tab USING btree (ide_app);


--
-- Name: ana_ent_app_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ent_app_idx3 ON zoon_user_manager.app_ent_tab USING btree (ide_pfl_utn);


--
-- Name: ana_grp_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_grp_idx ON zoon_user_manager.ana_grp_tab USING btree (ide_grp);


--
-- Name: ana_grp_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_grp_idx2 ON zoon_user_manager.ana_grp_tab USING btree (ide_ppo);


--
-- Name: ana_grp_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_grp_idx3 ON zoon_user_manager.ana_grp_tab USING btree (jcr_uuid);


--
-- Name: ana_grp_idx4; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_grp_idx4 ON zoon_user_manager.ana_grp_tab USING btree (ses_crm);


--
-- Name: ana_ntf_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ntf_idx ON zoon_user_manager.ana_ntf_tab USING btree (ide_utn_cre_ntf);


--
-- Name: ana_ntf_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ntf_idx2 ON zoon_user_manager.ana_ntf_tab USING btree (ide_pfl_utn);


--
-- Name: ana_ntf_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ntf_idx3 ON zoon_user_manager.ana_ntf_tab USING btree (flg_ltt);


--
-- Name: ana_ntf_idx4; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ntf_idx4 ON zoon_user_manager.ana_ntf_tab USING btree (tms_cre);


--
-- Name: ana_pfl_utn_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_pfl_utn_idx ON zoon_user_manager.ana_pfl_utn_tab USING btree (ide_pfl_utn);


--
-- Name: ana_pfl_utn_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_pfl_utn_idx1 ON zoon_user_manager.ana_pfl_utn_tab USING btree (ide_ppo);


--
-- Name: ana_pfl_utn_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_pfl_utn_idx2 ON zoon_user_manager.ana_pfl_utn_tab USING btree (jcr_uuid);


--
-- Name: ana_pfl_utn_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_pfl_utn_idx3 ON zoon_user_manager.ana_pfl_utn_tab USING btree (ses_crm);


--
-- Name: ana_ppo_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ppo_idx ON zoon_user_manager.ana_ppo_tab USING btree (nom_ppo);


--
-- Name: ana_ppo_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_ppo_idx2 ON zoon_user_manager.ana_ppo_tab USING btree (flg_att);


--
-- Name: ana_rol_def_adm_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_adm_idx ON zoon_user_manager.ana_rol_def_adm_tab USING btree (ide_rol_def_adm);


--
-- Name: ana_rol_def_adm_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_adm_idx1 ON zoon_user_manager.ana_rol_def_adm_tab USING btree (jcr_uuid);


--
-- Name: ana_rol_def_adm_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_adm_idx2 ON zoon_user_manager.ana_rol_def_adm_tab USING btree (ide_ppo);


--
-- Name: ana_rol_def_adm_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_adm_idx3 ON zoon_user_manager.ana_rol_def_adm_tab USING btree (ses_crm);


--
-- Name: ana_rol_def_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_idx ON zoon_user_manager.ana_rol_def_tab USING btree (ide_rol_def);


--
-- Name: ana_rol_def_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_idx1 ON zoon_user_manager.ana_rol_def_tab USING btree (jcr_uuid);


--
-- Name: ana_rol_def_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_idx2 ON zoon_user_manager.ana_rol_def_tab USING btree (ide_ppo);


--
-- Name: ana_rol_def_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_def_idx3 ON zoon_user_manager.ana_rol_def_tab USING btree (ses_crm);


--
-- Name: ana_rol_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_idx ON zoon_user_manager.ana_rol_tab USING btree (ide_rol);


--
-- Name: ana_rol_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_idx1 ON zoon_user_manager.ana_rol_tab USING btree (jcr_uuid);


--
-- Name: ana_rol_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_idx2 ON zoon_user_manager.ana_rol_tab USING btree (ide_ppo);


--
-- Name: ana_rol_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_rol_idx3 ON zoon_user_manager.ana_rol_tab USING btree (ses_crm);


--
-- Name: ana_utn_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx ON zoon_user_manager.ana_utn_tab USING btree (ide_utn);


--
-- Name: ana_utn_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx1 ON zoon_user_manager.ana_utn_tab USING btree (ide_ppo);


--
-- Name: ana_utn_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx2 ON zoon_user_manager.ana_utn_tab USING btree (jcr_uuid);


--
-- Name: ana_utn_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx3 ON zoon_user_manager.ana_utn_tab USING btree (usd_utn);


--
-- Name: ana_utn_idx4; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx4 ON zoon_user_manager.ana_utn_tab USING btree (idz_eml);


--
-- Name: ana_utn_idx5; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_idx5 ON zoon_user_manager.ana_utn_tab USING btree (ses_crm);


--
-- Name: ana_utn_onl_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_onl_idx1 ON zoon_user_manager.ana_utn_onl_tab USING btree (ide_utn_onl);


--
-- Name: ana_utn_onl_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX ana_utn_onl_idx2 ON zoon_user_manager.ana_utn_onl_tab USING btree (ide_utn);


--
-- Name: app_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_idx ON zoon_user_manager.app_tab USING btree (ide_app);


--
-- Name: app_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_idx2 ON zoon_user_manager.app_tab USING btree (ide_ppo);


--
-- Name: app_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_idx3 ON zoon_user_manager.app_tab USING btree (ide_utn_cre_app);


--
-- Name: app_idx4; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_idx4 ON zoon_user_manager.app_tab USING btree (ide_utn_ult_mod_app);


--
-- Name: app_idx5; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_idx5 ON zoon_user_manager.app_tab USING btree (cod);


--
-- Name: app_pfl_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_pfl_idx ON zoon_user_manager.app_pfl_tab USING btree (ide_app_pfl);


--
-- Name: app_pfl_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_pfl_idx2 ON zoon_user_manager.app_pfl_tab USING btree (ide_pfl);


--
-- Name: app_rol_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_rol_idx ON zoon_user_manager.app_rol_tab USING btree (ide_app_rol);


--
-- Name: app_rol_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_rol_idx2 ON zoon_user_manager.app_rol_tab USING btree (ide_app);


--
-- Name: app_rol_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX app_rol_idx3 ON zoon_user_manager.app_rol_tab USING btree (ide_rol);


--
-- Name: cfz_mnu_adm_idx1; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX cfz_mnu_adm_idx1 ON zoon_user_manager.cfz_mnu_adm_tab USING btree (ide_mnu_adm);


--
-- Name: cfz_mnu_adm_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX cfz_mnu_adm_idx2 ON zoon_user_manager.cfz_mnu_adm_tab USING btree (ide_mnu_adm_pad);


--
-- Name: mnu_adm_usr_fav_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX mnu_adm_usr_fav_idx ON zoon_user_manager.mnu_adm_usr_fav USING btree (ide_mnu_adm_usr_fav);


--
-- Name: mnu_adm_usr_fav_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX mnu_adm_usr_fav_idx2 ON zoon_user_manager.mnu_adm_usr_fav USING btree (ide_usr);


--
-- Name: mnu_adm_usr_fav_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX mnu_adm_usr_fav_idx3 ON zoon_user_manager.mnu_adm_usr_fav USING btree (ide_usr);


--
-- Name: prt_vsb_ent_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX prt_vsb_ent_idx ON zoon_user_manager.prt_vsb_ent_tab USING btree (ses_crm);


--
-- Name: prt_vsb_ent_idx2; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX prt_vsb_ent_idx2 ON zoon_user_manager.prt_vsb_ent_tab USING btree (ide_pfl_utn);


--
-- Name: prt_vsb_ent_idx3; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX prt_vsb_ent_idx3 ON zoon_user_manager.prt_vsb_ent_tab USING btree (jcr_nom_ent);


--
-- Name: rol_def_adm_mnu_idx; Type: INDEX; Schema: zoon_user_manager; Owner: postgres
--

CREATE INDEX rol_def_adm_mnu_idx ON zoon_user_manager.rol_def_adm_mnu_tab USING btree (ide_rol_def_adm_mnu);


--
-- Name: all_eml_tab fk_all_eml_ide_eml; Type: FK CONSTRAINT; Schema: communicator; Owner: postgres
--

ALTER TABLE ONLY communicator.all_eml_tab
    ADD CONSTRAINT fk_all_eml_ide_eml FOREIGN KEY (ide_eml) REFERENCES communicator.ana_eml_tab(ide_eml);


--
-- Name: cda_inv_eml_tab fk_cda_inv_eml_ide_eml; Type: FK CONSTRAINT; Schema: communicator; Owner: postgres
--

ALTER TABLE ONLY communicator.cda_inv_eml_tab
    ADD CONSTRAINT fk_cda_inv_eml_ide_eml FOREIGN KEY (ide_eml) REFERENCES communicator.ana_eml_tab(ide_eml);


--
-- Name: all_tmt_tab fk_all_tmt_ide_tmt; Type: FK CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.all_tmt_tab
    ADD CONSTRAINT fk_all_tmt_ide_tmt FOREIGN KEY (ide_tmt) REFERENCES zoon_configurator.ana_tmt_tab(ide_tmt);


--
-- Name: dto_flt_tab fk_dto_flt_cfz; Type: FK CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.dto_flt_tab
    ADD CONSTRAINT fk_dto_flt_cfz FOREIGN KEY (ide_cfz_flt) REFERENCES zoon_configurator.cfz_flt_tab(ide_cfz_flt);


--
-- Name: dto_flt_tab fk_dto_flt_dto; Type: FK CONSTRAINT; Schema: zoon_configurator; Owner: postgres
--

ALTER TABLE ONLY zoon_configurator.dto_flt_tab
    ADD CONSTRAINT fk_dto_flt_dto FOREIGN KEY (ide_dto_flt) REFERENCES zoon_configurator.ana_dto_flt_tab(ide_dto_flt);


--
-- Name: cpt_ent_tab fk_cpt_ent_frm_dto; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT fk_cpt_ent_frm_dto FOREIGN KEY (ide_cfz_frm_dto) REFERENCES zoon_entity.cfz_frm_dto_tab(ide_cfz_frm_dto);


--
-- Name: cpt_ent_tab fk_cpt_ent_ide_ent; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT fk_cpt_ent_ide_ent FOREIGN KEY (ide_ent) REFERENCES zoon_entity.ana_ent_tab(ide_ent);


--
-- Name: cpt_ent_tab fk_cpt_ent_lis_dto; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT fk_cpt_ent_lis_dto FOREIGN KEY (ide_cfz_lis_dto) REFERENCES zoon_entity.cfz_lis_dto_tab(ide_cfz_lis_dto);


--
-- Name: cpt_ent_tab fk_cpt_ent_pad; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT fk_cpt_ent_pad FOREIGN KEY (ide_cpt_ent_pad) REFERENCES zoon_entity.cpt_ent_tab(ide_cpt_ent) ON DELETE SET NULL;


--
-- Name: cpt_ent_rag_tab fk_cpt_ent_rag_cpt; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_rag_tab
    ADD CONSTRAINT fk_cpt_ent_rag_cpt FOREIGN KEY (ide_cpt_ent) REFERENCES zoon_entity.cpt_ent_tab(ide_cpt_ent);


--
-- Name: cpt_ent_rag_tab fk_cpt_ent_rag_rag; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_rag_tab
    ADD CONSTRAINT fk_cpt_ent_rag_rag FOREIGN KEY (ide_rag_cpt_ent) REFERENCES zoon_entity.rag_cpt_ent_tab(ide_rag_cpt_ent);


--
-- Name: cpt_ent_tab fk_cpt_ent_wid; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.cpt_ent_tab
    ADD CONSTRAINT fk_cpt_ent_wid FOREIGN KEY (ide_wid_cpt_ent) REFERENCES zoon_entity.wid_cpt_ent_tab(ide_wid_cpt_ent);


--
-- Name: rag_cpt_ent_tab fk_rag_ent_ide_ent; Type: FK CONSTRAINT; Schema: zoon_entity; Owner: postgres
--

ALTER TABLE ONLY zoon_entity.rag_cpt_ent_tab
    ADD CONSTRAINT fk_rag_ent_ide_ent FOREIGN KEY (ide_ent) REFERENCES zoon_entity.ana_ent_tab(ide_ent);


--
-- Name: ana_grp_tab fk_ana_grp_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_grp_tab
    ADD CONSTRAINT fk_ana_grp_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_ntf_tab fk_ana_ntf_pfl; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_ntf_tab
    ADD CONSTRAINT fk_ana_ntf_pfl FOREIGN KEY (ide_pfl_utn) REFERENCES zoon_user_manager.ana_pfl_utn_tab(ide_pfl_utn);


--
-- Name: ana_ntf_tab fk_ana_ntf_utn; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_ntf_tab
    ADD CONSTRAINT fk_ana_ntf_utn FOREIGN KEY (ide_utn_cre_ntf) REFERENCES zoon_user_manager.ana_utn_tab(ide_utn);


--
-- Name: ana_pfl_utn_tab fk_ana_pfl_utn_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_pfl_utn_tab
    ADD CONSTRAINT fk_ana_pfl_utn_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_rol_def_adm_tab fk_ana_rol_def_adm_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_def_adm_tab
    ADD CONSTRAINT fk_ana_rol_def_adm_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_rol_def_tab fk_ana_rol_def_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_def_tab
    ADD CONSTRAINT fk_ana_rol_def_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_rol_tab fk_ana_rol_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_rol_tab
    ADD CONSTRAINT fk_ana_rol_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_utn_tab fk_ana_utn_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_utn_tab
    ADD CONSTRAINT fk_ana_utn_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: ana_utn_onl_tab fk_ana_utn_onl_ide_utn; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.ana_utn_onl_tab
    ADD CONSTRAINT fk_ana_utn_onl_ide_utn FOREIGN KEY (ide_utn) REFERENCES zoon_user_manager.ana_utn_tab(ide_utn);


--
-- Name: app_ent_tab fk_app_ent_app; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_ent_tab
    ADD CONSTRAINT fk_app_ent_app FOREIGN KEY (ide_app) REFERENCES zoon_user_manager.app_tab(ide_app);


--
-- Name: app_ent_tab fk_app_ent_pfl; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_ent_tab
    ADD CONSTRAINT fk_app_ent_pfl FOREIGN KEY (ide_pfl_utn) REFERENCES zoon_user_manager.ana_pfl_utn_tab(ide_pfl_utn);


--
-- Name: app_tab fk_app_ide_ppo; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_tab
    ADD CONSTRAINT fk_app_ide_ppo FOREIGN KEY (ide_ppo) REFERENCES zoon_user_manager.ana_ppo_tab(ide_ppo);


--
-- Name: app_pfl_tab fk_app_pfl_app_def; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_pfl_tab
    ADD CONSTRAINT fk_app_pfl_app_def FOREIGN KEY (ide_app_default) REFERENCES zoon_user_manager.app_tab(ide_app);


--
-- Name: app_pfl_tab fk_app_pfl_app_last; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_pfl_tab
    ADD CONSTRAINT fk_app_pfl_app_last FOREIGN KEY (ide_app_last_open) REFERENCES zoon_user_manager.app_tab(ide_app);


--
-- Name: app_pfl_tab fk_app_pfl_pfl; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_pfl_tab
    ADD CONSTRAINT fk_app_pfl_pfl FOREIGN KEY (ide_pfl) REFERENCES zoon_user_manager.ana_pfl_utn_tab(ide_pfl_utn);


--
-- Name: app_rol_tab fk_app_rol_app; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_rol_tab
    ADD CONSTRAINT fk_app_rol_app FOREIGN KEY (ide_app) REFERENCES zoon_user_manager.app_tab(ide_app);


--
-- Name: app_rol_tab fk_app_rol_rol; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_rol_tab
    ADD CONSTRAINT fk_app_rol_rol FOREIGN KEY (ide_rol) REFERENCES zoon_user_manager.ana_rol_tab(ide_rol);


--
-- Name: app_tab fk_app_utn_cre; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_tab
    ADD CONSTRAINT fk_app_utn_cre FOREIGN KEY (ide_utn_cre_app) REFERENCES zoon_user_manager.ana_utn_tab(ide_utn);


--
-- Name: app_tab fk_app_utn_mod; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.app_tab
    ADD CONSTRAINT fk_app_utn_mod FOREIGN KEY (ide_utn_ult_mod_app) REFERENCES zoon_user_manager.ana_utn_tab(ide_utn);


--
-- Name: cfz_mnu_adm_tab fk_cfz_mnu_adm_pad; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.cfz_mnu_adm_tab
    ADD CONSTRAINT fk_cfz_mnu_adm_pad FOREIGN KEY (ide_mnu_adm_pad) REFERENCES zoon_user_manager.cfz_mnu_adm_tab(ide_mnu_adm) ON DELETE SET NULL;


--
-- Name: mnu_adm_usr_fav fk_mnu_adm_usr_fav_mnu; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.mnu_adm_usr_fav
    ADD CONSTRAINT fk_mnu_adm_usr_fav_mnu FOREIGN KEY (ide_cfz_mnu_adm) REFERENCES zoon_user_manager.cfz_mnu_adm_tab(ide_mnu_adm);


--
-- Name: mnu_adm_usr_fav fk_mnu_adm_usr_fav_usr; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.mnu_adm_usr_fav
    ADD CONSTRAINT fk_mnu_adm_usr_fav_usr FOREIGN KEY (ide_usr) REFERENCES zoon_user_manager.ana_utn_tab(ide_utn);


--
-- Name: prt_vsb_ent_tab fk_prt_vsb_ent_pfl; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.prt_vsb_ent_tab
    ADD CONSTRAINT fk_prt_vsb_ent_pfl FOREIGN KEY (ide_pfl_utn) REFERENCES zoon_user_manager.ana_pfl_utn_tab(ide_pfl_utn);


--
-- Name: rol_def_adm_mnu_tab fk_rdam_mnu_adm; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.rol_def_adm_mnu_tab
    ADD CONSTRAINT fk_rdam_mnu_adm FOREIGN KEY (ide_rol_def_adm) REFERENCES zoon_user_manager.ana_rol_def_adm_tab(ide_rol_def_adm);


--
-- Name: rol_def_adm_mnu_tab fk_rdam_mnu_mnu; Type: FK CONSTRAINT; Schema: zoon_user_manager; Owner: postgres
--

ALTER TABLE ONLY zoon_user_manager.rol_def_adm_mnu_tab
    ADD CONSTRAINT fk_rdam_mnu_mnu FOREIGN KEY (ide_mnu_adm) REFERENCES zoon_user_manager.cfz_mnu_adm_tab(ide_mnu_adm);


--
-- PostgreSQL database dump complete
--

\unrestrict UiLsJmB6EU2M8714OpPr6ZT1YuQLilPrWRk9lPgR75DdOzwlmGw7eBDVJ0jknXi

