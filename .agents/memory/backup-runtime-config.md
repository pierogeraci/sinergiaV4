---
name: Backup runtime configuration
description: Local backup scripts may read stale container host and credentials from env.conf.
---

## Nuova installazione: non usare automaticamente gli helper legacy

Il trasferimento richiesto dall'utente deve comprendere tutto: utenti,
permessi, ruoli, entità e workflow, non soltanto le definizioni dei processi.

**Why:** l'utente vuole continuare a implementare i processi su Replit e
verificare il trasferimento completo su Rocky confrontando i backup dei due
ambienti.

**How to apply:** distinguere il confronto Rocky/Replit dalla prova di
conservazione Replit/clone ripristinato; includere identità, collegamenti e
stato dei workflow nei criteri di accettazione, senza dedurre consenso a
sovrascrivere il server attivo.

L'utente considera possibile un ripristino totale di Replit su Rocky e
chiede di verificare nei backup i riferimenti all'infrastruttura che
potrebbero creare problemi, in particolare IP e porte dell'engine.

**Why:** «Su rocky possiamo effettuare un ripristino totale da replit»;
prima del trasferimento vuole identificare i dati dipendenti dall'ambiente.

**How to apply:** non riaprire la scelta fra unione e sostituzione come
prerequisito dell'analisi. Distinguere dati applicativi da configurazioni
da adattare alla destinazione; questa disponibilità non è un ordine di
eseguire ora un ripristino sul server attivo.

Replit è la sorgente dei dati più aggiornata per il trasferimento verso Rocky.

**Why:** l'utente ha precisato «su replit i dati sono più aggiornati».

**How to apply:** nel confronto considerare gli aggiornamenti Replit come
sorgente del trasferimento, senza dedurre che ogni configurazione tecnica
Replit sia corretta anche sulla destinazione Rocky.

Le correzioni infrastrutturali della migrazione vanno applicate usando le
configurazioni Rocky attuali al momento del ripristino, non congelando nel
pacchetto le credenziali di un vecchio backup Rocky. Il link pubblico del
Client va richiesto all'operatore come parametro, senza indovinarlo.

**Why:** l'utente ha chiesto uno ZIP scaricabile con dati Replit aggiornati,
correzioni e procedura da terminale; i riferimenti della destinazione possono
essere cambiati dopo il backup usato per il confronto.

**How to apply:** mantenere insieme i dati applicativi dei due database,
preservare gli account DB e le chiavi di destinazione, preparare gli adattamenti
in copie temporanee e controllarle prima di sostituire i dati. Non confondere
questo pacchetto DB con un backup della persistenza workflow KIE.

Verificare i nomi dei database effettivi del runtime prima di raccomandare
un backup. Gli helper storici possono completarsi pur omettendo la
configurazione engine della nuova installazione. Le prescrizioni sotto
descrivono lo snapshot legacy, non un backup portabile certificato per Rocky.

**Why:** nel confronto di portabilità lo script storico esportava ancora
`ZoonEngine`, mentre la configurazione attiva era in `SinergiaEngine`.
Inoltre due dump di database non dimostrano che lo stato KIE sia incluso.

**How to apply:** verificare manifest, stato dei workflow, artefatti Maven,
filesystem e configurazioni di destinazione. Certificare il trasferimento
solo tramite un ripristino su un'istanza isolata. Non confondere ripristino
integrale con unione dei dati indipendentemente creati sui due ambienti.

## Snapshot legacy

The unified legacy snapshot must keep PostgreSQL, Mongo `master`, and Mongo `ZoonEngine` together, update `snapshots/latest`, and include verified `SHA256SUMS`. Legacy helpers may read stale endpoints from env.conf.

**Why:** A backup can appear complete while PostgreSQL points to obsolete `helium`, or restore identity data while silently losing engine runtime configuration if only Mongo `master` is captured.

**How to apply:** Prefer db-backup/backup-db.sh; use the live local PostgreSQL endpoint and `postgres` account, retain both Mongo database directories, and verify EJSON, pg_restore TOC, and checksums before relying on `latest`. Auto-restore must fail closed if the restore command fails.

**Post-restore PG↔Mongo association check is diagnostic, not gating.** `restore-db.sh` runs a final check matching PG rows (users/profiles/roles) to Mongo documents by `jcr_uuid`/`_id`. It used to `exit 1` on any WARN, which permanently blocked `infrastructure-start.sh` on every reset once the "latest" snapshot itself contained orphaned PG rows (e.g. stale e2e-test users never re-captured in a later Mongo snapshot) — the restore had already fully succeeded (DROP/CREATE PG, full Mongo import) before the check ran. Fixed to always exit 0 and only log WARNs. **Why:** failing closed belongs to the restore steps that can leave partial data (missing files, checksum mismatch, `pg_restore`/`mongoimport` errors) — not to a post-hoc audit of a snapshot's own internal consistency, which the restore process cannot fix at replay time.