#!/usr/bin/env python3
"""sanitize-dumps.py — Sostituisce i dati personali nei dump con valori sintetici.

Uso:
    python3 sinergia-infra/scripts/sanitize-dumps.py [--check] [--pg-dsn DSN] FILE...

Tipi di file gestiti:
    *.json, *.ejson, *.sql   testo (export Mongo, dump Postgres in chiaro)
    *.dump                   dump Postgres formato custom (pg_dump -Fc): serve un server
                             Postgres di appoggio, vuoto e usa e getta, indicato con --pg-dsn
                             (esempio: "host=/tmp/pgsan port=55432 user=postgres")
    *.tar.gz                 archivi di export Mongo: estratti, ripuliti e ricompressi

Regole (vedi sinergia-infra/db-dumps/DATI-SINTETICI.md):
    - email con dominio diverso da quelli di test -> utenteN@example.com
    - nome, cognome e nome completo degli utenti con quelle email -> Utente / DemoN
    - hash BCrypt -> hash della password locale documentata in local/seed-admin-user.sql
    - password in chiaro (colonne pwd*/password* non BCrypt) -> "changeme"

Lo script non stampa mai i valori trovati: solo conteggi. Con --check non modifica
nulla ed esce con codice 1 se trova ancora dati da sostituire.
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
from pathlib import Path

TEST_DOMAINS = {"example.com", "example.org", "example.net", "test.local", "sinergia.local", "localhost"}
EMAIL = re.compile(r"[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,})")
BCRYPT = re.compile(r"\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}")
NAME_KEYS = ("firstName", "lastName", "name", "fullName", "displayName", "givenName", "familyName",
             "first_name", "last_name", "nome", "cognome")
PWD_COLUMN = re.compile(r"(^|_)(pwd|password|passwd)(_|$)", re.I)
SEED_SQL = Path(__file__).resolve().parent.parent / "local" / "seed-admin-user.sql"


def demo_hash():
    found = BCRYPT.findall(SEED_SQL.read_text()) if SEED_SQL.exists() else []
    if not found:
        sys.exit("hash della password locale non trovato in local/seed-admin-user.sql")
    return BCRYPT.search(SEED_SQL.read_text()).group(0)


def real_email(addr):
    return addr.split("@", 1)[1].lower() not in TEST_DOMAINS


class Mapper:
    """Assegna a ogni valore reale un sostituto sintetico stabile."""

    def __init__(self):
        self.emails, self.names, self.secrets = {}, {}, set()

    def _n(self, value):
        # numero stabile e non reversibile in pratica (solo per distinguere gli utenti)
        return int(hashlib.sha256(value.lower().encode()).hexdigest(), 16) % 900 + 100

    def add_email(self, addr):
        if real_email(addr) and addr not in self.emails:
            self.emails[addr] = f"utente{self._n(addr)}@example.com"

    def add_person(self, email, fields):
        n = self._n(email)
        for key, value in fields.items():
            if not isinstance(value, str) or not value.strip() or "@" in value:
                continue
            low = key.lower()
            if low in ("firstname", "first_name", "nome", "givenname"):
                synth = "Utente"
            elif low in ("lastname", "last_name", "cognome", "familyname"):
                synth = f"Demo{n}"
            else:
                synth = f"Utente Demo{n}"
            if value not in ("Utente", f"Demo{n}", f"Utente Demo{n}") and len(value) >= 3:
                self.names.setdefault(value, synth)

    def pairs(self):
        # le stringhe più lunghe prima, così "Nome Cognome" precede "Nome"
        items = list(self.emails.items()) + list(self.names.items())
        return sorted(items, key=lambda kv: -len(kv[0]))

    def apply(self, text, bcrypt_to):
        for old, new in self.pairs():
            text = text.replace(old, new)
        return BCRYPT.sub(lambda m: bcrypt_to, text)


# ---------------------------------------------------------------- scoperta
def walk_json(node, mapper):
    if isinstance(node, dict):
        mails = [v for k, v in node.items() if isinstance(v, str) and EMAIL.fullmatch(v) and real_email(v)]
        for m in mails:
            mapper.add_email(m)
            mapper.add_person(m, {k: node.get(k) for k in NAME_KEYS if k in node})
        for v in node.values():
            walk_json(v, mapper)
    elif isinstance(node, list):
        for v in node:
            walk_json(v, mapper)


def parse_json_docs(text):
    try:
        return [json.loads(text)]
    except ValueError:
        docs = []
        for line in text.splitlines():
            line = line.strip().rstrip(",")
            if line.startswith("{"):
                try:
                    docs.append(json.loads(line))
                except ValueError:
                    pass
        return docs


def discover_text(text, mapper):
    for m in EMAIL.finditer(text):
        mapper.add_email(m.group(0))
    for doc in parse_json_docs(text):
        walk_json(doc, mapper)
    discover_sql_copy(text, mapper)


COPY = re.compile(r"^COPY (\S+) \(([^)]*)\) FROM stdin;\n(.*?)^\\\.$", re.S | re.M)


def discover_sql_copy(sql, mapper):
    for m in COPY.finditer(sql):
        cols = [c.strip().strip('"') for c in m.group(2).split(",")]
        for line in m.group(3).splitlines():
            row = dict(zip(cols, line.split("\t")))
            mails = [v for v in row.values() if EMAIL.fullmatch(v) and real_email(v)]
            for mail in mails:
                mapper.add_email(mail)
                mapper.add_person(mail, {k: row[k] for k in row if k.lower() in {n.lower() for n in NAME_KEYS}})
            for col, val in row.items():
                if PWD_COLUMN.search(col) and val not in ("\\N", "", "changeme") and not BCRYPT.fullmatch(val):
                    mapper.secrets.add(val)


def sanitize_sql_copy(sql):
    """Password in chiaro nelle colonne pwd*/password* dei blocchi COPY -> changeme."""
    def fix(m):
        cols = [c.strip().strip('"') for c in m.group(2).split(",")]
        idx = [i for i, c in enumerate(cols) if PWD_COLUMN.search(c)]
        out = []
        for line in m.group(3).splitlines():
            parts = line.split("\t")
            for i in idx:
                if i < len(parts) and parts[i] not in ("\\N", "") and not BCRYPT.fullmatch(parts[i]):
                    parts[i] = "changeme"
            out.append("\t".join(parts))
        body = "\n".join(out) + ("\n" if out else "")
        return f"COPY {m.group(1)} ({m.group(2)}) FROM stdin;\n{body}\\."
    return COPY.sub(fix, sql)


# ---------------------------------------------------------------- Postgres custom
def pg(dsn, db, sql, fetch=False):
    cmd = ["psql", f"{dsn} dbname={db}", "-v", "ON_ERROR_STOP=1", "-qAtX", "-c", sql]
    out = subprocess.run(cmd, check=True, capture_output=True, text=True).stdout
    return out if fetch else None


def literal(s):
    return "'" + s.replace("'", "''") + "'"


def sanitize_custom_dump(path, dsn, mapper, bcrypt_to, check):
    db = "san_" + hashlib.sha1(str(path).encode()).hexdigest()[:10]
    subprocess.run(["psql", f"{dsn} dbname=postgres", "-qAtX", "-c", f"DROP DATABASE IF EXISTS {db}"], check=True)
    subprocess.run(["psql", f"{dsn} dbname=postgres", "-qAtX", "-c", f"CREATE DATABASE {db}"], check=True)
    try:
        subprocess.run(["pg_restore", "--no-owner", "--no-privileges", "-d", f"{dsn} dbname={db}", str(path)],
                       capture_output=True, text=True)
        cols = pg(dsn, db, """SELECT table_schema||'.'||table_name, column_name FROM information_schema.columns
            WHERE data_type IN ('text','character varying','character')
              AND table_schema NOT IN ('pg_catalog','information_schema')""", fetch=True)
        before = pg(dsn, db, "SELECT string_agg(schemaname||'.'||relname||'='||n_live_tup, ',' ORDER BY 1) FROM pg_stat_user_tables", fetch=True)
        changed = 0
        for line in cols.splitlines():
            table, col = line.split("|")
            qt = ".".join('"' + p + '"' for p in table.split("."))
            qc = '"' + col + '"'
            expr = qc
            for old, new in mapper.pairs():
                expr = f"replace({expr}, {literal(old)}, {literal(new)})"
            expr = f"regexp_replace({expr}, {literal(BCRYPT.pattern)}, {literal(bcrypt_to.replace(chr(92), chr(92)*2))}, 'g')"
            if PWD_COLUMN.search(col):
                expr = f"CASE WHEN {qc} IS NULL OR {qc} = '' OR {qc} ~ {literal('^' + BCRYPT.pattern + '$')} THEN {expr} ELSE 'changeme' END"
            n = pg(dsn, db, f"WITH u AS (UPDATE {qt} SET {qc} = {expr} WHERE {qc} IS DISTINCT FROM {expr} RETURNING 1) SELECT count(*) FROM u", fetch=True)
            changed += int(n.strip() or 0)
        if check:
            return changed
        tmp = Path(str(path) + ".tmp")
        subprocess.run(["pg_dump", "--no-owner", "--no-privileges", "-Fc", "-f", str(tmp), f"{dsn} dbname={db}"], check=True)
        os.replace(tmp, path)
        return changed
    finally:
        subprocess.run(["psql", f"{dsn} dbname=postgres", "-qAtX", "-c", f"DROP DATABASE IF EXISTS {db}"], check=True)


def custom_dump_sql(path):
    return subprocess.run(["pg_restore", "-f", "-", str(path)], capture_output=True, text=True).stdout


# ---------------------------------------------------------------- main
def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("files", nargs="+", type=Path)
    ap.add_argument("--pg-dsn", help="server Postgres di appoggio per i .dump")
    ap.add_argument("--check", action="store_true", help="solo verifica, nessuna modifica")
    args = ap.parse_args()
    bcrypt_to = demo_hash()
    mapper = Mapper()
    work = Path(tempfile.mkdtemp(prefix="sanitize-"))
    try:
        # 1. scoperta su tutti i file, così le sostituzioni sono coerenti tra Mongo e Postgres
        texts, archives = {}, {}
        for f in args.files:
            name = f.name
            if name.endswith(".tar.gz"):
                dest = work / hashlib.sha1(str(f).encode()).hexdigest()[:10]
                with tarfile.open(f) as t:
                    t.extractall(dest, filter="data")
                archives[f] = dest
                for p in dest.rglob("*"):
                    if p.is_file():
                        texts[p] = p.read_text(errors="replace")
                        discover_text(texts[p], mapper)
            elif name.endswith(".dump"):
                discover_text(custom_dump_sql(f), mapper)
            else:
                texts[f] = f.read_text(errors="replace")
                discover_text(texts[f], mapper)
        print(f"[sanitize] email reali: {len(mapper.emails)}, nomi: {len(mapper.names)}, "
              f"password in chiaro: {len(mapper.secrets)}")

        # 2. sostituzione
        dirty = 0
        for p, text in texts.items():
            new = sanitize_sql_copy(mapper.apply(text, bcrypt_to)) if p.suffix == ".sql" else mapper.apply(text, bcrypt_to)
            if new != text:
                dirty += 1
                if not args.check:
                    p.write_text(new)
        for f in args.files:
            if f.name.endswith(".dump"):
                if not args.pg_dsn:
                    sys.exit(f"{f}: serve --pg-dsn per i dump formato custom")
                n = sanitize_custom_dump(f, args.pg_dsn, mapper, bcrypt_to, args.check)
                dirty += 1 if n else 0
        if not args.check:
            for f, dest in archives.items():
                tmp = Path(str(f) + ".tmp")
                with tarfile.open(tmp, "w:gz") as t:
                    for entry in sorted(dest.iterdir()):
                        t.add(entry, arcname=entry.name)
                os.replace(tmp, f)
        print(f"[sanitize] file {'da ripulire' if args.check else 'ripuliti'}: {dirty}")
        return 1 if (args.check and dirty) else 0
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
