# Esportare MongoDB e PostgreSQL da Rocky verso Replit

La procedura produce un unico ZIP con i dump dei due motori della nuova
installazione nativa Sinergia. Non modifica i database, non effettua restore,
non ferma o avvia servizi e non avvia Keycloak.

L'esempio usa l'istanza **test**, configurata in
`/etc/sinergia/test/instance.json`. Se il nome è diverso, sostituire `test`
nei comandi. Non stampare questo file: contiene credenziali.

## Precauzioni

- Evitare utenti, timer e integrazioni che scrivono durante l'esportazione.
  Lo script non sospende gli scrittori. I dump sono live, acquisiti in
  successione: non certificano una fotografia simultanea MongoDB/PostgreSQL.
- Non fermare KIE alla cieca: lo stato del workflow potrebbe dipendere
  dalla configurazione di persistenza.
- Servono Python 3, `runuser`, `psql`, `pg_dump`, `pg_dumpall`, `pg_restore`
  e `mongodump`, già previsti dall'installazione Rocky.
- PostgreSQL e MongoDB dell'istanza devono essere raggiungibili.
- Riservare spazio per dump temporanei e ZIP insieme, almeno due volte la
  dimensione prevista dei dump più margine.
- Lo ZIP NON è cifrato: contiene dati applicativi, hash di password e
  possibili credenziali. Trasferirlo con SFTP/SCP, conservarlo privatamente,
  non inserirlo in Git e non pubblicarlo.

## 1. Portare il pacchetto sul server

Scaricare `procedura-export-db-rocky.zip` fornito con questa procedura
e trasferirlo con SFTP nella home dell'utente Rocky autorizzato.
Il pacchetto contiene soltanto lo script e questa guida, NON i database.

Sul terminale Rocky:

```bash
cd "$HOME"
unzip procedura-export-db-rocky.zip
```

Viene creata la directory `export-db-rocky`.

In alternativa, dalla Shell del progetto Replit con accesso SSH al server,
trasferire direttamente lo script esistente:

```bash
scp sinergia-infra/linux/backup-databases-for-comparison.py \
  UTENTE@SERVER_ROCKY:/tmp/backup-databases-for-comparison.py
```

Sostituire UTENTE e SERVER_ROCKY con i valori effettivi. In questo caso nel
comando di esportazione usare `/tmp/backup-databases-for-comparison.py`
al posto del percorso nella home.

## 2. Verificare istanza e spazio

Sul terminale Rocky:

```bash
sudo test -f /etc/sinergia/test/instance.json \
  && echo "Configurazione istanza test presente"

df -h "$HOME"
```

Se la configurazione non esiste, verificare il nome dell'istanza prima
di procedere. Non usare `set -x` e non mostrare password o URI in terminale.

## 3. Esportare i due motori e creare lo ZIP

Sul terminale Rocky, nella stessa sessione:

```bash
umask 077
ZIP="$HOME/sinergia-db-rocky-$(date -u +%Y%m%dT%H%M%SZ).zip"

sudo python3 "$HOME/export-db-rocky/backup-databases-for-comparison.py" \
  --instance test \
  --output "$ZIP"
```

Lo script esegue automaticamente:

1. Lettura della configurazione dell'istanza, senza mostrare le credenziali.
2. Esportazione dei globali PostgreSQL e di ogni database non template
   in formato custom `pg_dump -Fc`.
3. Verifica di ciascun dump con `pg_restore --list`.
4. Esportazione MongoDB con BSON e metadati compressi, inclusi gli indici
   e le collection GridFS. Il database tecnico `local` non viene esportato.
5. Controllo della presenza del tenant configurato e di `SinergiaEngine`.
6. Creazione di manifest, checksum dei file interni e ZIP con verifica CRC.

NON serve un altro comando `zip`: viene già prodotto dal programma.
Il nome storico dello script contiene “comparison”, ma lo ZIP contiene
i veri dump esportati, non soltanto un rapporto.

In caso di successo vengono mostrati percorso e SHA-256. Con `sudo` normale
il file finale appartiene all'utente che ha lanciato il comando e ha
permessi `600`; eseguendo direttamente come root resta di root.
Un file già esistente non viene sovrascritto. In caso di errore non
considerare la procedura riuscita e non proseguire con un restore.

## 4. Verificare ZIP e salvare il checksum

Continuare nella stessa sessione Rocky:

```bash
python3 -m zipfile -t "$ZIP"
ls -lh "$ZIP"

cd "$(dirname "$ZIP")"
sha256sum "$(basename "$ZIP")" > "$(basename "$ZIP").sha256"
sha256sum -c "$(basename "$ZIP").sha256"

printf 'ZIP: %s\nChecksum: %s.sha256\n' "$ZIP" "$ZIP"
```

Il file SHA-256 contiene il nome relativo dello ZIP, così può essere
verificato anche dopo aver spostato entrambi i file in un'altra directory.

## 5. Trasferire Rocky → Replit

Scaricare con SFTP lo ZIP e il corrispondente `.sha256` sul computer fidato.
Trasferirli poi nel progetto Replit con accesso privato autorizzato.
Conservare l'originale sul server Rocky fino alla conclusione del lavoro.

Se si usa la Shell Replit con accesso SSH al server, l'alternativa è:

```bash
scp UTENTE@SERVER_ROCKY:/PERCORSO_ESATTO/sinergia-db-rocky-DATA.zip .
scp UTENTE@SERVER_ROCKY:/PERCORSO_ESATTO/sinergia-db-rocky-DATA.zip.sha256 .
```

Sostituire percorso e nome con quelli stampati nel passaggio precedente.
Eseguire questi comandi in una directory privata esclusa da Git.

Dalla directory Replit contenente entrambi i file:

```bash
sha256sum -c sinergia-db-rocky-DATA.zip.sha256
python3 -m zipfile -t sinergia-db-rocky-DATA.zip
```

Usare naturalmente il nome effettivo del file. Non importare ancora nulla.

## Contenuto dell'archivio dei database

```text
manifest.json
SHA256SUMS
postgres/
  globals.sql
  database-001.dump
  database-002.dump
  ...
mongo/
  SinergiaEngine/
  NOME_TENANT/
  ...altri database esportabili...
```

`manifest.json` associa ogni `database-NNN.dump` al nome PostgreSQL reale,
elenca i database MongoDB e riporta versioni dei tool e intervallo di
esportazione. Il manifest non contiene le password di connessione.

## Limiti e ripristino su Replit

Questa è un'esportazione dei database, non un backup completo dei file
dell'applicazione o della persistenza KIE/Business Central esterna ai
database esportati. Non garantisce il trasferimento dello stato di tutti
i workflow attivi.

Lo ZIP non è direttamente accettato da `install.py --restore` e non va
passato automaticamente agli helper legacy Replit. Un ripristino deve
essere preparato separatamente: confrontare versioni dei motori, nomi dei
database, tenant, account di destinazione e configurazioni tecniche.
Gli URL/IP/porte Rocky presenti nei dati possono dover essere adattati
a Replit. Non importare alla cieca i ruoli PostgreSQL o gli utenti MongoDB
sovrascrivendo gli account locali.

Nessun comando di questa procedura cancella o sostituisce dati su Replit.

## Verifica della procedura

Lo script autonomo ha superato otto test locali con comandi DB simulati:
inventario, checksum, riservatezza dei parametri, errori nei dump,
database mancanti/non collegabili e rifiuto di sovrascrivere ZIP esistenti.
Questi test non equivalgono a un'esportazione o a un ripristino eseguiti
sul server Rocky.
