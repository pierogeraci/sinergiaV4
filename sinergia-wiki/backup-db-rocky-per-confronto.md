# Backup MongoDB e PostgreSQL Rocky per il confronto con Replit

Questa procedura esporta tutti i database PostgreSQL non template e tutti i
database MongoDB esportati da `mongodump` nell'istanza Sinergia selezionata.
MongoDB `local`, che contiene stato tecnico della replica, è escluso dal tool.
Sono inclusi BSON, metadata/indici Mongo, GridFS, schemi e dati PostgreSQL,
sequenze, permessi e ruoli tecnici PostgreSQL.

Lo ZIP serve per analizzare IP, porte, URL, percorsi e confrontare i dati.
Non contiene configurazioni esterne, repository o persistenza KIE/Business
Central fuori dai database esportati. Non è il formato accettato da
`install.py --restore` e non è un backup completo dell'intera applicazione.

## Prima di iniziare

- Eseguire su Rocky della **nuova installazione nativa Sinergia**; non su
  Replit e non su installazioni storiche con una struttura diversa.
- Verificare il nome dell'istanza: per `test` esiste
  `/etc/sinergia/test/instance.json`.
- Servono Python 3, `runuser`, `psql`, `pg_dump`, `pg_dumpall`, `pg_restore` e
  `mongodump`. Sono strumenti dell'installazione; non viene installato nulla.
- I servizi non sono fermati né riavviati. Evitare attività e modifiche
  durante l'esportazione, per quanto possibile. Senza una sospensione
  coordinata di tutti gli scrittori, timer e integrazioni compresi, i due
  dump non sono una fotografia simultanea. Il manifest lo dichiara.
- Non fermare KIE prima di aver verificato la persistenza: lo stato in
  memoria potrebbe andare perso.
- Serve spazio per i dump temporanei e lo ZIP insieme: indicativamente
  almeno due volte la dimensione complessiva dei dump, più margine.
- Gli archivi contengono dati personali, hash di password e possibili
  credenziali tecniche. Lo ZIP **non è cifrato**. Non pubblicarlo, non
  inserirlo in Git e non incollare il contenuto in chat.

## 1. Copiare lo script sul server

Dalla Shell del progetto Replit, con accesso SSH al server:

```bash
scp sinergia-infra/linux/backup-databases-for-comparison.py \
  UTENTE@SERVER_ROCKY:/tmp/backup-databases-for-comparison.py
```

Sostituire `UTENTE` e `SERVER_ROCKY` con l'account e l'indirizzo effettivi.
In alternativa trasferire soltanto questo file con SFTP. Lo script è
autonomo: non richiede `common.py` né le configurazioni private di Replit.

## 2. Creare lo ZIP dal terminale Rocky

```bash
ZIP="$HOME/backup-rocky-db-$(date +%Y%m%d-%H%M%S).zip"
sudo python3 /tmp/backup-databases-for-comparison.py \
  --instance test \
  --output "$ZIP"
```

Se l'istanza non è `test`, cambiare solo il valore di `--instance`.
Non usare `set -x` e non stampare le configurazioni.

In caso di successo viene mostrato il percorso e lo SHA-256 dello ZIP.
Con `sudo` normale il file viene assegnato all'utente che ha eseguito il
comando, con permessi `600`. Eseguendo direttamente come root resta di root.
Un archivio esistente non viene sovrascritto. In caso di errore non viene
pubblicato uno ZIP come riuscito; correggere il problema prima di riprovare.

## 3. Verificare e trasferire

```bash
sha256sum "$ZIP"
ls -lh "$ZIP"
```

Scaricare lo ZIP con SFTP/SCP su un computer fidato e trasferirlo al progetto
solo con accesso privato autorizzato. Confrontare lo SHA-256 dopo il trasferimento.
Conservare la copia originale Rocky fino al termine dell'analisi.

## Contenuto dello ZIP

- `postgres/globals.sql`: ruoli e altre definizioni globali.
- `postgres/database-NNN.dump`: un dump custom per ciascun database.
- `mongo/`: tutti i database esportati, compreso il tenant e `SinergiaEngine`.
- `manifest.json`: associazione nomi database/file, ambito, versioni dei tool
  e intervallo temporale; nessuna password di connessione nel manifest.
- `SHA256SUMS`: checksum dei file interni.

I dump PostgreSQL sono verificati con `pg_restore --list`; lo ZIP è verificato
tramite CRC. Questi controlli non equivalgono a un ripristino di prova.
Lo script non controlla gli URL: produce gli archivi necessari all'analisi.

## Verifica locale dello script

```bash
python3 -m unittest discover -s sinergia-infra/linux \
  -p 'test_backup_databases_for_comparison.py' -v
```

I test usano comandi simulati, non i database attivi e non un server Rocky.