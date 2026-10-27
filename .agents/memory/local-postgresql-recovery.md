---
name: PostgreSQL locale su Replit
description: Vincoli dell'avvio PostgreSQL locale e del restore automatico dopo un reset dell'ambiente.
---

PostgreSQL deve essere inizializzato e avviato esplicitamente dall'infrastruttura locale prima di qualunque restore o microservizio. Usare una directory dati persistente sotto `services`, collegarsi via TCP locale e configurare un socket sotto `/tmp`.

**Why:** Il modulo Replit rende disponibili i binari PostgreSQL ma non avvia un server; inoltre la directory socket standard non esiste in questo ambiente. Senza il server, un login locale può sembrare una credenziale errata perché il servizio utenti non può verificare l'hash nel database.

**How to apply:** In caso di reset o modifica all'avvio, mantenere PostgreSQL prima del restore e dei servizi Java. Fare fallire il workflow se il restore fallisce: una pipeline che filtra l'output può altrimenti mascherare l'errore e lasciare il database assente.

## Lock obsoleti dopo il riavvio del workspace

Dopo un riavvio del workspace, `postmaster.pid` può contenere un PID riutilizzato da un processo non PostgreSQL; possono restare anche il socket Unix e il relativo file `.lock`. Verificare l'identità del processo e che la porta TCP sia chiusa prima di rimuovere soltanto questi lock, senza toccare i file dati.

**Why:** PostgreSQL può rifiutare l'avvio per lock appartenenti al vecchio processo anche quando il PID esiste ancora ma ora identifica un altro programma.

**How to apply:** Controllare il comando del processo indicato dal lock, lo stato del server e la porta configurata. Se non esiste un PostgreSQL attivo, eliminare solo `postmaster.pid` e i residui del socket; preservare integralmente la directory dati.