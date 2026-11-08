\set ON_ERROR_STOP on
BEGIN;
DO $$
BEGIN
 IF (SELECT count(*) FROM pg_namespace WHERE nspname IN
   ('sinergia_user_manager','sinergia_entity','sinergia_configurator','log_manager','communicator')) <> 5
 OR EXISTS (SELECT FROM pg_namespace WHERE nspname LIKE 'zoon%' OR nspname='sinergia_client') THEN
   RAISE EXCEPTION 'Unexpected schemas';
 END IF;
 IF (SELECT count(*) FROM information_schema.tables WHERE table_name='user_login') <> 1
 OR to_regclass('sinergia_user_manager.user_login') IS NULL THEN
   RAISE EXCEPTION 'user_login must exist exactly once, owned by user manager';
 END IF;
 IF EXISTS (SELECT FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
   WHERE n.nspname IN ('sinergia_user_manager','sinergia_entity','sinergia_configurator','log_manager','communicator')
     AND pg_get_userbyid(c.relowner) <> 'sinergia') THEN
   RAISE EXCEPTION 'Incorrect table/index/sequence owner';
 END IF;
 IF (SELECT count(*) FROM information_schema.columns WHERE table_schema='sinergia_user_manager'
     AND table_name='ana_utn_tab' AND column_name IN ('pwd_hash','first_name','last_name')) <> 3 THEN
   RAISE EXCEPTION 'Local auth fields missing';
 END IF;
 IF has_database_privilege('sinergia',current_database(),'CREATE')
   OR NOT has_database_privilege('sinergia',current_database(),'CONNECT') THEN
   RAISE EXCEPTION 'Unexpected runtime database privileges';
 END IF;
 IF EXISTS (SELECT FROM pg_constraint k JOIN pg_class c ON c.oid=k.conrelid
   JOIN pg_namespace n ON n.oid=c.relnamespace WHERE k.contype='f'
   AND n.nspname LIKE 'sinergia_%' AND NOT k.convalidated) THEN
   RAISE EXCEPTION 'Unvalidated foreign key';
 END IF;
END $$;
SET LOCAL ROLE sinergia;
INSERT INTO sinergia_user_manager.user_login VALUES
 ('10000000-0000-0000-0000-000000000001','test-user','test-login',now());
DO $$
BEGIN
 BEGIN
   INSERT INTO sinergia_user_manager.user_login VALUES
    ('10000000-0000-0000-0000-000000000002','another-user','test-login',now());
   RAISE EXCEPTION 'Duplicate username accepted';
 EXCEPTION WHEN unique_violation THEN NULL;
 END;
 BEGIN
   INSERT INTO sinergia_user_manager.user_login VALUES
    ('10000000-0000-0000-0000-000000000003','test-user','another-login',now());
   RAISE EXCEPTION 'Duplicate user_id accepted';
 EXCEPTION WHEN unique_violation THEN NULL;
 END;
END $$;
UPDATE sinergia_user_manager.user_login SET login_at=now() WHERE username='test-login';
DELETE FROM sinergia_user_manager.user_login WHERE username='test-login';
ROLLBACK;
\echo 'PASS: schemas, ownership, user_login uniqueness/CRUD, auth columns, privileges and foreign keys'