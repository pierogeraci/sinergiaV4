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
target=sinergia-rocky-code-update.zip
for part in sinergia-rocky-code-update.zip.part*.sha256; do
  [[ -f "$part" ]] || { echo "Parti mancanti." >&2; exit 1; }
  sha256sum -c "$part"
done
[[ $(find . -maxdepth 1 -name 'sinergia-rocky-code-update.zip.part[0-9][0-9]' | wc -l) -eq PART_COUNT ]] || {
  echo "Numero di parti non corretto." >&2; exit 1;
}
cat sinergia-rocky-code-update.zip.part[0-9][0-9] > "$target.tmp"
mv "$target.tmp" "$target"
sha256sum -c "$target.sha256"
echo "ZIP unico ricomposto e verificato. Ora: unzip $target"
"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    args.output.mkdir()
    count = math.ceil(args.archive.stat().st_size / LIMIT)
    if count > 99:
        raise ValueError("Troppe parti")
    checksum = args.archive.with_name(args.archive.name + ".sha256").read_text()
    script = REASSEMBLE.replace("PART_COUNT", str(count))
    instruction = (
        f"Scaricare tutte le {count} parti ZIP nella stessa directory privata del server.\\n"
        "Estrarre tutte le parti: for f in sinergia-update-parte-*.zip; do unzip -o \"$f\"; done\\n"
        "Eseguire: bash ricomponi-update.sh\\n"
        "Viene creato sinergia-rocky-code-update.zip con checksum verificato.\\n"
        "Estrarre: unzip sinergia-rocky-code-update.zip\\n"
        "Poi seguire docs/aggiornamento-codice-rocky.html dentro sinergia-rocky-code-update.\\n"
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