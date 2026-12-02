---
name: npm firewall workarounds
description: Gestire i blocchi di sicurezza npm senza aggirarli e preservare la provenienza dei moduli importati.
---

# npm package-firewall (Socket Security Policy)

Un errore npm `403 Blocked by Security Policy` richiede una dipendenza aggiornata,
non un canale alternativo di download.

**Why:** un precedente appunto suggeriva di eludere il controllo usando download
diretti o copie di pacchetti già installati; non è un approccio da seguire.

**How to apply:** controllare prima la versione aggiornata dello stesso pacchetto;
per una dipendenza transitiva aggiornare il pacchetto principale o usare un override
compatibile ammesso dal registry. Non scaricare il tarball da un altro canale né
ricostruire il pacchetto bloccato da vecchi `node_modules`.

Quando l'utente chiede una sostituzione integrale da ZIP, distinguere l'importazione
dei file dall'eventuale aggiornamento delle dipendenze necessario alla compilazione.
Se si è concordato di mantenere i file forniti invariati, chiedere prima di cambiare
`package.json` e lockfile.

**Why:** i manifest importati possono conservare versioni ora bloccate; modificarli
silenziosamente romperebbe la corrispondenza con gli archivi autorevoli.

**How to apply:** conservare il backup e verificare gli hash dei sorgenti importati;
se la ricompilazione è bloccata, riportarlo senza ripristinare vecchi sorgenti o
riusare le vecchie dipendenze per aggirare la policy.

**Maven**: repo.spring.io/release dà 401 — mirror in `~/.m2/settings.xml` con `mirrorOf=spring-release,...` → repo1.maven.org risolve (serve per zoon-api).

## Reset: evitare override con archivi vendor non conservati

**Regola:** prima di ripristinare le dipendenze della Client UI, preferire le versioni aggiornate ammesse dal registry ai riferimenti assoluti a tarball `vendor/` assenti.

**Why:** dopo un reset gli archivi locali possono mancare anche se gli override sono rimasti nel package e nel lockfile; npm ci allora non riesce a installare. Un npm install senza lockfile su node_modules parziale può fallire con ENOTEMPTY.

**How to apply:** aggiornare gli override e il lockfile, verificare che nessun `resolved` rimandi ancora a `file:vendor/`, poi usare npm ci da zero. Se il lockfile conserva un riferimento locale per una versione invariata, sostituirlo con URL e integrity ufficiali del registry.
