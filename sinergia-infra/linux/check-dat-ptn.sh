#!/usr/bin/env bash
# Verifica in sola lettura la lunghezza di sinergia_entity.wid_cpt_ent_tab.dat_ptn.
# Esito: 0 = 50 (aggiornata), 1 = 10 (da aggiornare), 2 = altro/assente/errore.
set -uo pipefail

# Uso: sudo bash check-dat-ptn.sh NOME_ISTANZA   (es. test)
# PostgreSQL gira per istanza: socket in /opt/sinergia-NOME/data/socket,
# porta e utente di sistema in /etc/sinergia/NOME/instance.json.
instance=${1:-}
if [[ -z "$instance" ]]; then
  echo "Uso: sudo bash $0 NOME_ISTANZA" >&2; exit 2
fi
conf="/etc/sinergia/$instance/instance.json"
[[ -r "$conf" ]] || { echo "ERRORE: $conf non leggibile (usare sudo e il nome istanza corretto)." >&2; exit 2; }
read -r port owner < <(python3 -c 'import json,sys;c=json.load(open(sys.argv[1]));print(c["ports"]["postgres"],c["user"])' "$conf") \
  || { echo "ERRORE: instance.json non valido." >&2; exit 2; }
psql_cmd=(runuser -u "$owner" -- psql -h "/opt/sinergia-$instance/data/socket" -p "$port" -U postgres -w -X -qAt -v ON_ERROR_STOP=1)

databases=$("${psql_cmd[@]}" -d postgres -c \
  "SELECT datname FROM pg_database WHERE datallowconn AND NOT datistemplate ORDER BY 1;") || {
  echo "ERRORE: impossibile leggere l'elenco dei database." >&2; exit 2; }

found=0; status=0
for db in $databases; do
  row=$("${psql_cmd[@]}" -d "$db" -c \
    "SELECT data_type, coalesce(character_maximum_length::text,'-')
       FROM information_schema.columns
      WHERE table_schema='sinergia_entity' AND table_name='wid_cpt_ent_tab' AND column_name='dat_ptn';" 2>/dev/null) || continue
  [[ -z "$row" ]] && continue
  found=$((found+1))
  type=${row%%|*}; len=${row##*|}
  if [[ "$type" == "character varying" && "$len" == "50" ]]; then
    echo "[$db] dat_ptn = varchar(50): OK, già aggiornata."
  elif [[ "$type" == "character varying" && "$len" == "10" ]]; then
    echo "[$db] dat_ptn = varchar(10): DA AGGIORNARE a 50."
    [[ $status -eq 0 ]] && status=1
  else
    echo "[$db] dat_ptn = $type($len): stato NON previsto, non modificare senza verifica."
    status=2
  fi
done

if [[ $found -eq 0 ]]; then
  echo "ERRORE: colonna sinergia_entity.wid_cpt_ent_tab.dat_ptn non trovata in nessun database." >&2
  exit 2
fi
exit $status
