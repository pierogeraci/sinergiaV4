# Importazione dei dati Rocky nel runtime Replit

## Importazione eseguita il 9 ottobre 2026

L'archivio fornito è stato verificato con i checksum originali, quindi caricato
in database temporanei prima della sostituzione dei dati applicativi.

- PostgreSQL: `sinergia_test` importato come `sinergia_acceptance`.
- MongoDB: `master` e `SinergiaEngine`, inclusi indici e file GridFS.
- Esclusi gli account Mongo `admin`, i ruoli globali Rocky e i database
  `sinergia_previous_*`: sono dati tecnici o copie storiche, non il database attivo.
- Conservati gli identificativi applicativi, gli endpoint e le credenziali
  tecniche di Replit. Gli schemi, le tabelle e le sequenze sono assegnati
  all'utente applicativo locale `sinergia`.
- SMTP disattivato per evitare invii durante il collaudo. Business Central
  non è configurato nel runtime locale e non è stato abilitato.
- I collegamenti dei template al Client Rocky sono stati sostituiti con
  l'origine del Client Replit. Gli altri link non sono stati riscritti.
- Keycloak rimane spento; l'autenticazione è locale.

## Verifiche

- Confronto BSON canonico, indici e opzioni delle collection prima dell'avvio.
- Secondo ripristino PostgreSQL e confronto di dati, schema, indici e sequenze.
- 38 vincoli FK validati e 38 sequenze associate alle colonne senza collisioni
  con gli identificativi esistenti.
- Collegamenti SQL/Mongo fra utenti e profili, profili embedded e ruoli.
- Definizioni delle entità, padri e antenati degli elementi, assenza di cicli.
- GridFS: assenza di chunk orfani, sequenza dei chunk e lunghezza dei file.
- 2 utenti, 2 profili, 22 entità correnti, 25 elementi e 14 file GridFS.
- Verifica dell'accesso SQL con il ruolo locale, non soltanto con `postgres`.
- Workflow standard: artefatto locale installato nel repository Maven,
  container `sinergia-workflows_1.0.0` STARTED e definizione
  `sinergia.ApprovalProcess` disponibile tramite KIE REST.

Il dump Rocky è stato prodotto a servizi attivi, senza una fotografia coordinata
fra PostgreSQL e Mongo. I controlli descritti non possono dimostrare che
l'archivio originario rappresenti un unico istante transazionale.
Lo ZIP non contiene la persistenza esterna KIE; negli elementi importati
non sono stati trovati riferimenti a istanze esterne (`processId` valorizzato).
Non sono state avviate nuove istanze workflow per effettuare il collaudo.
Le schermate dopo l'accesso non sono state collaudate.
Nei log restano segnalazioni del lookup legacy
`/ws-impl/entity-types/...`, non disponibile nel motore corrente.
La sincronizzazione principale termina comunque con 16 successi e zero
fallimenti; l'importazione non ha modificato questo endpoint.

## Backup e prossimo avvio completo

Backup preventivo, prima della sostituzione:

`sinergia-infra/db-backup/snapshots/20261009T082714Z-pre-rocky-import/`

Backup definitivo dei dati verificati e delle correzioni locali:

`sinergia-infra/db-backup/snapshots/20261009T084607Z-rocky-ready/`

I backup sono privati nel workspace, esclusi da Git, con dump PostgreSQL,
ruoli **locali**, BSON originale, indici, inventario e checksum SHA-256.
Non vanno condivisi: contengono dati e configurazioni riservate.
Il database SQL precedente è conservato anche come
`sinergia_pre_rocky_20261009`.

Il ripristino richiesto per il prossimo **avvio completo** è autorizzato dal file
`sinergia-infra/db-backup/restore-next-start.json`, che fissa percorso e checksum.
Lo snapshot definitivo è stato effettivamente ripristinato durante un riavvio
completo di prova; dati, accesso SQL del ruolo applicativo e avvio dei servizi
sono stati nuovamente verificati. L'autorizzazione è stata poi riarmata per
il prossimo avvio completo richiesto dall'utente.
È una tantum: dopo il completamento di entrambi i database l'autorizzazione
viene consumata. I riavvii successivi riutilizzano i database persistenti.

**Attenzione:** quel ripristino sostituisce i dati con la fotografia del backup.
Eventuali modifiche successive alla fotografia non sono incluse.
Per avviarlo devono essere fermi tutti i microservizi e KIE; non è sufficiente
riavviare soltanto `infrastructure` lasciando altri servizi in esecuzione.
Il controllo rifiuta la sostituzione in presenza di servizi ancora attivi.
Se il ripristino fallisce, i backend rimangono bloccati: non eliminare il
segnale di errore per forzare un avvio su database non allineati.

Un backup aggiuntivo, dopo avere fermato tutti i writer, si crea con:

```bash
python3 sinergia-infra/scripts/backup-replit-runtime.py backup-manuale
```

Questo comando crea e verifica il backup, ma **non** modifica l'autorizzazione
di ripristino né sostituisce database. Non usare gli helper legacy
`backup-db.sh` e `restore-db.sh` per questi snapshot.
