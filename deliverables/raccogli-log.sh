#!/usr/bin/env bash
# Raccolta log dei servizi Sinergia (sola lettura).
# Uso: ./raccogli-log.sh ORA_INIZIO ORA_FINE [ISTANZA]
# Esempi:
#   ./raccogli-log.sh 14:30 14:45
#   ./raccogli-log.sh "2026-10-13 14:30" "2026-10-13 14:45" test
set -u
if [ $# -lt 2 ]; then
  echo "Uso: $0 ORA_INIZIO ORA_FINE [ISTANZA]"
  echo "Esempio: $0 14:30 14:45"
  exit 1
fi
INI="$1"; FINE="$2"; ISTANZA="${3:-test}"
SERVIZI="configurator engine entity core client user-manager log-manager communicator api"
OUT=/root/log-servizi-$(date +%Y%m%dT%H%M%S)
mkdir -m 700 "$OUT" || exit 1

for s in $SERVIZI; do
  UNIT="sinergia-$ISTANZA-sinergia-$s"
  journalctl -u "$UNIT" --since "$INI" --until "$FINE" --no-pager 2>/dev/null \
    | cut -c1-1500 > "$OUT/$s.log"
  [ -s "$OUT/$s.log" ] || rm -f "$OUT/$s.log"
done

grep -hE " ERROR | WARN |Exception|Caused by|HTTP 4|HTTP 5| 500 | 400 | 404 " "$OUT"/*.log 2>/dev/null \
  | cut -c1-600 | head -300 > "$OUT/errori.txt"

echo "Intervallo: $INI -> $FINE (istanza $ISTANZA)"
echo "File prodotti:"
wc -l "$OUT"/*.log 2>/dev/null || echo "  nessun log nell'intervallo: controlla orari e nomi unita (systemctl list-units 'sinergia-$ISTANZA-*' --no-pager)"

echo
echo "Controllo dati sensibili (se compaiono righe, oscurale prima di inviare):"
grep -iE "password|token|secret" "$OUT"/*.log 2>/dev/null | cut -c1-120 | head -5

( cd /root && tar czf "$(basename "$OUT").tar.gz" "$(basename "$OUT")" )
echo
echo "Archivio da inviare: /root/$(basename "$OUT").tar.gz"
