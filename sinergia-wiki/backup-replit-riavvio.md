# Backup dei database Replit per il prossimo riavvio

Il backup del 4 ottobre 2026 conserva il runtime nuovo, non i database legacy:

- PostgreSQL sulla porta 55433: dump custom di `sinergia_acceptance` e `postgres`,
  tutti gli schemi, dati, sequenze, vincoli e indici; ruoli in `postgres/globals.sql`.
- MongoDB sulla porta 27029: `master` e `SinergiaEngine`, documenti BSON originali,
  GridFS, indici e opzioni delle collection.
- Inventario, manifest e checksum SHA-256.

Il riferimento all'ultimo backup di questo runtime è
`sinergia-infra/db-backup/snapshots/latest-replit`.
Non usare `restore-db.sh`: è un helper legacy che si aspetta database e porte diversi.

## Verifica, senza cambiare i database

Dalla radice del progetto:

```bash
SNAP="$(readlink -f sinergia-infra/db-backup/snapshots/latest-replit)"
(cd "$SNAP" && sha256sum -c SHA256SUMS)
pg_restore --list "$SNAP/postgres/sinergia_acceptance.dump" >/dev/null
node sinergia-infra/db-backup/replit-mongo-snapshot.cjs verify "$SNAP"
```

## Ripristino manuale al prossimo riavvio

### Ripristino una tantum autorizzato

L'utente ha successivamente richiesto di ripristinare questo backup al prossimo
avvio Replit. L'autorizzazione è in
`sinergia-infra/db-backup/restore-next-start.json`, legata al checksum dello
snapshot del 4 ottobre alle 15:49 (Europe/Rome), non al puntatore modificabile
`latest-replit`.

Il prossimo avvio dell'infrastruttura:

1. Verifica il backup e i checksum prima di modificare i database.
2. Avvia PostgreSQL e MongoDB; se mancano i cluster, può inizializzare soltanto
   directory vuote. Non elimina directory parziali o danneggiate.
3. Rifiuta il ripristino se sono ancora attivi microservizi o KIE.
4. Ripristina i database e i ruoli PostgreSQL, poi `master` e `SinergiaEngine`.
   I nuovi backend aspettano; KIE e UI partono soltanto a ripristino completato.
5. Registra `restore-last-result.json` e consuma l'autorizzazione: il ripristino
   non si ripete agli avvii successivi.

**Le modifiche ai dati successive al backup verranno sovrascritte.**
Non riavviare soltanto l'infrastruttura con i vecchi backend ancora attivi:
il ripristino viene rifiutato per sicurezza. Occorre un avvio a servizi fermi.

In caso di errore, l'autorizzazione resta presente e i servizi non partono sui
dati parziali. Consultare `restore-next-start.log`; dopo aver risolto il problema,
riavviare l'infrastruttura e poi i backend. Il coordinatore rimuove il segnale
di errore quando ricomincia un tentativo valido.

Per annullare il ripristino prima del prossimo avvio, rimuovere
`restore-next-start.json`. Non creare una nuova autorizzazione per ogni riavvio.

### Procedura manuale, se necessaria

Non occorre ripristinare se i dati del workspace sono ancora presenti: avviare
normalmente il runtime esistente **quando non è presente l'autorizzazione una tantum**.

Se i dati sono mancanti o danneggiati, fermare prima tutti i microservizi che
scrivono nei database e KIE, lasciando attivi soltanto PostgreSQL e MongoDB.
Se sono scomparsi anche i cluster, occorre prima una nuova inizializzazione
esplicita e autorizzata con le stesse porte e versioni: questi dump non sono
cartelle fisiche da copiare nei data directory.

Verificare i checksum con il comando precedente. Conservare un backup separato
di eventuali dati più recenti prima di procedere.

**I comandi seguenti sostituiscono i dati correnti con quelli dello snapshot.
Non eseguirli sul database attivo mentre l'applicazione è in uso.**

```bash
# Eseguire dalla radice del progetto, con i servizi applicativi fermi.
SNAP="$(readlink -f sinergia-infra/db-backup/snapshots/latest-replit)"
(cd "$SNAP" && sha256sum -c SHA256SUMS) || exit 1

# Solo su un cluster PostgreSQL appena inizializzato: ricreare prima i ruoli.
# In un cluster già esistente non eseguire globals.sql alla cieca:
# contiene CREATE ROLE e impostazioni degli account.
# psql -X -h 127.0.0.1 -p 55433 -U postgres -d template1 \
#   -v ON_ERROR_STOP=1 -f "$SNAP/postgres/globals.sql"

# Ripristino del database applicativo completo (elimina e ricrea il database).
pg_restore --exit-on-error --clean --if-exists --create \
  -h 127.0.0.1 -p 55433 -U postgres -d template1 \
  "$SNAP/postgres/sinergia_acceptance.dump" || exit 1

# Verifica preventiva; poi sostituzione dei due database Mongo applicativi.
node sinergia-infra/db-backup/replit-mongo-snapshot.cjs verify "$SNAP" || exit 1
node sinergia-infra/db-backup/replit-mongo-snapshot.cjs restore "$SNAP" \
  --confirm-overwrite || exit 1
```

Il helper Mongo usa il driver già installato in `sinergia-infra/node_modules`,
senza dipendenze in `/tmp`. Non inizializza il server Mongo.
I file BSON e metadata sono anche utilizzabili con MongoDB Database Tools.

Riavviare i servizi soltanto dopo il successo di entrambi i ripristini e
controllare utenti, configurazioni, entità e selezione dei workflow.

## Limiti e riservatezza

- Backup eseguito a servizi attivi: non è una transazione atomica fra PostgreSQL
  e MongoDB. Scritture concorrenti possono introdurre differenze temporali.
- Sono verificati checksum, leggibilità dei dump PostgreSQL e integrità e
  conteggi BSON. Non è stato eseguito un ripristino sui database attivi.
- Non comprende i database interni Mongo `local`, `config`, `admin`, i binari
  installati, le chiavi dell'ambiente o la persistenza KIE esterna ai due database.
  Le definizioni applicative di workflow contenute in Mongo sono incluse.
- Contiene dati applicativi, dati personali e credenziali/hash memorizzati nei
  database. L'archivio non è cifrato: conservarlo privatamente.