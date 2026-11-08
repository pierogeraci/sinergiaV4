#!/usr/bin/env python3
"""Read-only endpoint inventory, for Rocky instances or the Replit runtime."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys
from urllib.parse import urlsplit


SQL = """
BEGIN READ ONLY;
SET LOCAL statement_timeout = '15s';
SELECT COALESCE(json_agg(t), '[]'::json) FROM (
 SELECT ide_cfz_sis_fwk AS id, ide_ppo AS organization,
        idz_nom_srv AS host, prt_srv AS port, url_web AS web_path,
        url_dom AS domain
 FROM sinergia_configurator.cfz_sis_fwk_tab ORDER BY ide_cfz_sis_fwk
) t;
ROLLBACK;
"""

# Connection credentials travel over stdin, never argv or output. No MongoDB
# writes, including index creation or initialization, are performed here.
MONGO_JS = r"""
const fs = require('fs');
const {createRequire} = require('module');
const input = JSON.parse(fs.readFileSync(0, 'utf8'));
const {MongoClient} = createRequire(input.moduleDir + '/package.json')('mongodb');
async function main() {
  const client = new MongoClient(input.uri, {
    serverSelectionTimeoutMS: 10000, connectTimeoutMS: 10000
  });
  try {
    await client.connect();
    const db = client.db('SinergiaEngine');
    const rows = [];
    for (const name of ['KieServerConfig', 'BusinessCentralServerConfig']) {
      const documents = await db.collection(name).find({}, {
        projection: {_id: 0, tenantId: 1, url: 1, type: 1},
        maxTimeMS: 15000
      }).limit(1001).toArray();
      if (documents.length > 1000) throw new Error('limit');
      rows.push({collection: name, documents});
    }
    process.stdout.write(JSON.stringify(rows));
  } finally { await client.close(); }
}
main().catch(() => {
  process.stderr.write('MongoDB check failed (details suppressed)\n');
  process.exitCode = 1;
});
"""


def endpoint(value):
    """Emit origin only: omit userinfo, paths, queries and fragments."""
    if not isinstance(value, str) or not value.strip():
        return {"origin": None, "warning": "Endpoint assente"}
    try:
        text = value.strip()
        parsed = urlsplit(text if "://" in text else "//" + text)
        host = parsed.hostname
        if not host or not re.fullmatch(r"[A-Za-z0-9._:%-]+", host):
            raise ValueError()
        scheme = parsed.scheme or "(schema non indicato)"
        if parsed.scheme and parsed.scheme not in ("http", "https"):
            return {"origin": None, "warning": "Schema endpoint inatteso"}
        port = parsed.port
        authority = "[" + host + "]" if ":" in host else host
        origin = scheme + "://" + authority + (":" + str(port) if port else "")
        local = host.lower() in ("localhost", "127.0.0.1", "::1")
        return {
            "origin": origin,
            "local": local,
            "warning": (
                "Locale: verificare porta, servizio e credenziali sul destinatario"
                if local else "Verificare che questo host sia corretto sul destinatario"
            ),
        }
    except (ValueError, TypeError):
        return {"origin": None, "warning": "Endpoint non interpretabile; valore non mostrato"}


def numeric(value):
    text = str(value)
    return text if re.fullmatch(r"[0-9]{1,10}", text) else "(valore non numerico)"


def inspect(pg_rows, mongo_rows):
    pg = []
    for row in pg_rows:
        pg.append({
            "id": row["id"], "organization": row["organization"],
            "server": endpoint(row.get("host")),
            "port": numeric(row.get("port")),
            "domain": endpoint(row.get("domain")),
            "web_path_present": bool(row.get("web_path")),
        })
    mongo = []
    for collection in mongo_rows:
        mongo.append({
            "collection": collection["collection"],
            "entries": [
                {"tenant": row.get("tenantId"), "endpoint": endpoint(row.get("url"))}
                for row in collection["documents"]
            ],
        })
    return {
        "read_only": True,
        "postgres": pg,
        "mongo_database": "SinergiaEngine",
        "mongo": mongo,
        "limits": [
            "Solo configurazioni infrastrutturali note; non scansione integrale dei DB.",
            "Utenti, password, token e credenziali non inclusi nel report.",
            "Userinfo, percorsi, query e frammenti degli URL omessi per riservatezza.",
            "Regole Java, template, URL personalizzati e filesystem non ispezionati.",
            "Nessuna prova di raggiungibilita, login o compatibilita del ripristino.",
            "Collection vuote o endpoint assenti richiedono verifica; non sono un PASS.",
        ],
    }


def execute(command, *, data=None, cwd=None):
    try:
        result = subprocess.run(command, input=data, text=True, capture_output=True,
                                cwd=cwd, timeout=60)
    except (OSError, subprocess.TimeoutExpired):
        raise RuntimeError("Comando non disponibile o scaduto; dettagli riservati omessi") from None
    if result.returncode:
        raise RuntimeError("Query fallita; dettagli riservati omessi") from None
    return result.stdout.strip()


def connection(args):
    if args.replit:
        required = ("PGHOST", "PGPORT", "PGDATABASE", "PGUSER", "SPRING_DATA_MONGODB_URI")
        if os.environ.get("SINERGIA_FRESH_INSTALLATION") != "1" or any(
                not os.environ.get(key) for key in required):
            raise RuntimeError("Caricare prima il runtime esplicito della nuova installazione")
        cmd = ["psql", "-X", "-q", "-A", "-t", "-w", "-v", "ON_ERROR_STOP=1"]
        return cmd, os.environ["SPRING_DATA_MONGODB_URI"], args.module_dir
    if os.geteuid() != 0:
        raise RuntimeError("Sul server Rocky eseguire con sudo")
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", args.instance):
        raise RuntimeError("Nome istanza non valido")
    root = Path("/opt") / ("sinergia-" + args.instance)
    config = json.loads((Path("/etc/sinergia") / args.instance / "instance.json").read_text())
    from urllib.parse import quote
    uri = (f"mongodb://sinergia:{quote(config['mongo_password'], safe='')}"
           f"@127.0.0.1:{config['ports']['mongo']}/{config['tenant']}"
           "?authSource=admin&replicaSet=sinergia&directConnection=true")
    cmd = ["runuser", "-u", config["user"], "--", "psql", "-X", "-q", "-A", "-t",
           "-w", "-v", "ON_ERROR_STOP=1", "-h", str(root / "data/socket"),
           "-p", str(config["ports"]["postgres"]), "-U", "postgres",
           "-d", config["database"]]
    return cmd, uri, args.module_dir or root / "release/bin"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", default="test")
    parser.add_argument("--replit", action="store_true")
    parser.add_argument("--module-dir", type=Path,
                        help="Directory containing node_modules/mongodb")
    args = parser.parse_args()
    pg_cmd, uri, module_dir = connection(args)
    if not module_dir or not (module_dir / "node_modules/mongodb").is_dir():
        raise RuntimeError("Indicare --module-dir con il driver MongoDB gia installato")
    pg = json.loads(execute(pg_cmd, data=SQL))
    mongo = json.loads(execute(
        ["node", "-e", MONGO_JS],
        data=json.dumps({"uri": uri, "moduleDir": str(module_dir.resolve())})))
    print(json.dumps(inspect(pg, mongo), indent=2, ensure_ascii=True))


if __name__ == "__main__":
    try:
        main()
    except RuntimeError as error:
        # Only our own fixed, non-sensitive operational messages use RuntimeError.
        print("ERRORE: " + str(error) + ". Controllo non completato.", file=sys.stderr)
        sys.exit(1)
    except (OSError, ValueError, KeyError, TypeError):
        # Never echo exceptions from config parsing, drivers or queries.
        print("ERRORE: controllo non completato. Verificare configurazione, strumenti, "
              "accessi DB e --module-dir. Nessun report di successo prodotto; "
              "dettagli riservati omessi.", file=sys.stderr)
        sys.exit(1)