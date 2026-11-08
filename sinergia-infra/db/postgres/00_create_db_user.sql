-- Legacy helper disabled: it implicitly selected a database and fixed credentials.
DO $$ BEGIN
  RAISE EXCEPTION 'Create a NEW EMPTY database explicitly, then use install.sql with CONFIRM_NEW_DATABASE. No implicit database or password is provisioned.';
END $$;