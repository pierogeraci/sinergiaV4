#!/usr/bin/env bash
# Verifica in sola lettura la lunghezza di sinergia_entity.wid_cpt_ent_tab.dat_ptn.
# Esito: 0 = 50 (aggiornata), 1 = 10 (da aggiornare), 2 = altro/assente/errore.
# Uso sul server:  sudo bash check-dat-ptn.sh
# Variabili opzionali: PGHOST, PGPORT, PGUSER (predefinito: utente postgres via sudo).
set -uo pipefail

if [[ -n "${PGHOST:-}" ]]; then
  psql_cmd=(psql -X -qAt -v ON_ERROR_STOP=1)
elif [[ $EUID -eq 0 ]]; then
  psql_cmd=(sudo -u postgres psql -X -qAt -v ON_ERROR_STOP=1)
else
  psql_cmd=(psql -X -qAt -v ON_ERROR_STOP=1 -U "${PGUSER:-postgres}")
fi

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
