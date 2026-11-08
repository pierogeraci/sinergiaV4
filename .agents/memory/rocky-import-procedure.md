---
name: Import ZIP Rocky su Replit
description: Sequenza collaudata per importare il backup DB Rocky nel runtime Replit con import-rocky-replit.py.
---

Sequenza: fermare servizi e KIE (apply rifiuta se 18180 è aperta) → riavviare solo i DB (`start-replit-databases.sh` in background, muore con la shell se non detached) → snapshot `backup-replit-runtime.py` → creare `sinergia_rocky_stage` dal dump del DB tenant (`sinergia_test`) con pg_restore → `prepare` con --client-url e --source-client-origin → `apply` → fermare i DB e riavviare il workflow `infrastructure`, poi i servizi in sequenza.

**Why:** prepare non crea lo stage SQL e non è rieseguibile (prepare/stage vanno ripuliti); lo script lasciava un nome fisso per il DB SQL precedente, ora porta la data odierna.

**How to apply:** l'unico riferimento a Rocky nei dati era l'origine del Client nei template email (replace mirato). Il difetto noto `profiles_without_role=1` va tollerato con `--accept-known profiles_without_role=1`. Mai `pkill -f` con pattern presente nel comando della shell: uccide la shell.
