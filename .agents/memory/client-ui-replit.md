---
name: Client UI su Replit
description: Come gira zoon-client-ui su Replit (porta, proxy, seed DB necessari).
---

# Client UI (zoon-client-ui) su Replit

- Il proxy Angular può mostrare 403 nel browser quando `zoon-client` è temporaneamente spento: verificare prima il log HPM (`ECONNREFUSED`) e il login diretto su 8083.

- Avviata da `infrastructure-start.sh` (come l'Admin UI) perché il limite di 10 workflow è pieno: `ng serve :4200 --disable-host-check --proxy-config proxy.conf.json`, log in `/tmp/client-ui.log`.
- Dopo un riavvio dell'infrastruttura, i processi Angular avviati in background possono terminare dopo la compilazione; verificare le porte 5000/4200 e, se necessario, mantenerli con processi persistenti separati.
- `proxy.conf.json`: `/zoon-client` → `http://localhost:8083`; `environment.json` ha `BASE_PATH_BE: "/zoon-client"` (relativo, il proxy fa il resto). Su Windows resta l'URL assoluto.
- **Why:** il browser dell'utente non raggiunge localhost:8083 — tutte le chiamate devono passare dall'origin di ng serve.
- Login client richiede la tabella `zoon_user_manager.user_login` che Liquibase non ricrea su DB già marcato aggiornato: applicare `zoon-client/src/main/resources/db/schema.sql` (idempotente). Correlato al task "login client in ambienti nuovi".
- Dopo reset DB: riapplicare anche il seed dell'utente admin (`zoon-infra/local/seed-admin-user.sql` — le credenziali sono documentate nel file stesso).
- Attenzione portabilità: gli `overrides` npm con path assoluti e il `BASE_PATH_BE` relativo valgono solo su Replit; su Windows/locale servono l'URL assoluto del backend e la rimozione degli override vendorizzati.
