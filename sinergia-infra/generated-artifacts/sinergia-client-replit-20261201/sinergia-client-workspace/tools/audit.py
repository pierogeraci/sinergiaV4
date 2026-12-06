"""Private PostgreSQL content fingerprints, independent of row storage order."""
import hashlib
import os
import subprocess


def quote(value):
    return '"' + value.replace('"', '""') + '"'


def inventory(database, port):
    prefix = ["psql", "-X", "-h", "127.0.0.1", "-p", str(port), "-U", "postgres",
              "--no-password", "-d", database, "-v", "ON_ERROR_STOP=1", "-At"]
    env = {**os.environ, "PGTZ": "UTC"}

    def query(sql):
        return subprocess.run(prefix + ["-c", sql], env=env, text=True,
                              capture_output=True, check=True).stdout.strip()

    tables = query("SELECT json_build_array(schemaname,tablename) FROM pg_tables "
                   "WHERE schemaname NOT IN ('pg_catalog','information_schema') "
                   "AND schemaname NOT LIKE 'pg_toast%' ORDER BY schemaname,tablename")
    import json
    result = {"tables": {}, "sequences": {}}
    for row in tables.splitlines():
        schema, table = json.loads(row)
        identifier = quote(schema) + "." + quote(table)
        count = int(query("SELECT count(*) FROM " + identifier))
        # Only hashes cross the pipe; no rows/credentials enter logs or manifests.
        sql = ("COPY (SELECT md5(row_to_json(ROW(t.*))::text) AS h FROM " + identifier +
               " t ORDER BY h) TO STDOUT")
        process = subprocess.Popen(prefix + ["-c", sql], stdout=subprocess.PIPE,
                                   stderr=subprocess.DEVNULL, env=env)
        h = hashlib.sha256()
        for block in iter(lambda: process.stdout.read(1 << 20), b""):
            h.update(block)
        process.stdout.close()
        if process.wait() != 0:
            raise RuntimeError("Impronta tabella PostgreSQL non completata")
        result["tables"][identifier] = {"rows": count, "sha256": h.hexdigest()}
    sequences = query("SELECT json_build_array(sequence_schema,sequence_name) "
                      "FROM information_schema.sequences "
                      "ORDER BY sequence_schema,sequence_name")
    for row in sequences.splitlines():
        schema, name = json.loads(row)
        identifier = quote(schema) + "." + quote(name)
        result["sequences"][identifier] = query("SELECT last_value,is_called FROM " + identifier)
    return result
