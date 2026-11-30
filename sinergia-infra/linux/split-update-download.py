#!/usr/bin/env python3
"""Produce downloadable ZIP containers that reconstruct one large update ZIP."""
import argparse
import hashlib
import math
from pathlib import Path
import zipfile

LIMIT = 90 * 1024 * 1024
REASSEMBLE = """#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
target=ARCHIVE_NAME
count=PART_COUNT
[[ ! -e "$target" && ! -e "$target.tmp" ]] || {
  echo "$target o $target.tmp esiste già: spostarlo prima di ricomporre." >&2; exit 1;
}
work=$(mktemp -d ./.ricomponi.XXXXXX)
trap 'rm -rf "$work"' EXIT
parts=()
for i in $(seq 1 "$count"); do
  number=$(printf '%02d' "$i")
  volume="sinergia-update-parte-${number}-di-$(printf '%02d' "$count").zip"
  duplicate="sinergia-update-parte-${number}-di-$(printf '%02d' "$count") (1).zip"
  if [[ -f "$duplicate" ]]; then
    volume="$duplicate"
  elif [[ ! -f "$volume" ]]; then
    echo "Parte mancante: $volume (oppure $duplicate)." >&2; exit 1
  fi
  unzip -tq "$volume" >/dev/null || { echo "ZIP parte non valido: $volume" >&2; exit 1; }
  payload="${target}.part${number}"
  checksum="${payload}.sha256"
  listing=$(unzip -Z1 "$volume")
  grep -Fxq "$payload" <<< "$listing" || {
    echo "Contenuto atteso assente in $volume." >&2; exit 1;
  }
  grep -Fxq "$checksum" <<< "$listing" || {
    echo "Checksum della parte assente in $volume." >&2; exit 1;
  }
  unzip -p "$volume" "$payload" > "$work/$payload"
  unzip -p "$volume" "$checksum" > "$work/$checksum"
  if [[ "$i" == "1" ]]; then
    unzip -p "$volume" "${target}.sha256" > "$work/${target}.sha256"
  else
    unzip -p "$volume" "${target}.sha256" | cmp - "$work/${target}.sha256" || {
      echo "I checksum ZIP nelle parti non coincidono." >&2; exit 1;
    }
  fi
  parts+=("$work/$payload")
done
for i in $(seq 1 "$count"); do
  number=$(printf '%02d' "$i")
  (cd "$work" && sha256sum -c "${target}.part${number}.sha256")
done
cat "${parts[@]}" > "$work/$target"
(cd "$work" && sha256sum -c "${target}.sha256")
mv "$work/$target" "$target"
echo "ZIP unico ricomposto e verificato. Ora: unzip $target"
"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--guide", default="docs/aggiornamento-codice-rocky.html",
                        help="guida dentro la cartella estratta")
    args = parser.parse_args()
    args.output.mkdir()
    count = math.ceil(args.archive.stat().st_size / LIMIT)
    if count > 99:
        raise ValueError("Troppe parti")
    checksum = args.archive.with_name(args.archive.name + ".sha256").read_text()
    script = REASSEMBLE.replace("PART_COUNT", str(count)).replace("ARCHIVE_NAME", args.archive.name)
    folder = args.archive.name.removesuffix(".zip")
    instruction = (
        f"Scaricare tutte le {count} parti ZIP nella stessa directory dello script.\\n"
        "I nomi con suffisso browser \" (1)\" sono supportati.\\n"
        "Eseguire: bash ricomponi-update.sh\\n"
        f"Viene creato {args.archive.name} con checksum verificato.\\n"
        f"Estrarre: unzip {args.archive.name}\\n"
        f"Poi seguire {args.guide} dentro {folder}.\\n"
        "Non eseguire la procedura di aggiornamento finché mancano parti o fallisce un checksum.\\n"
    ).replace("\\n", "\n")
    with args.archive.open("rb") as source:
        for number in range(1, count + 1):
            data = source.read(LIMIT)
            name = args.archive.name + f".part{number:02d}"
            volume = args.output / f"sinergia-update-parte-{number:02d}-di-{count:02d}.zip"
            with zipfile.ZipFile(volume, "x", compression=zipfile.ZIP_STORED) as bundle:
                bundle.writestr(name, data)
                bundle.writestr(name + ".sha256", hashlib.sha256(data).hexdigest() + "  " + name + "\n")
                bundle.writestr(args.archive.name + ".sha256", checksum)
                bundle.writestr("ricomponi-update.sh", script)
                bundle.writestr("LEGGIMI-PARTI.txt", instruction)
            if volume.stat().st_size >= 100 * 1024 * 1024:
                raise ValueError("Volume troppo grande")
            with zipfile.ZipFile(volume) as bundle:
                if bundle.testzip():
                    raise ValueError("Volume corrotto")
            print(volume)
        if source.read(1):
            raise ValueError("Archivio modificato durante la divisione")


if __name__ == "__main__":
    main()