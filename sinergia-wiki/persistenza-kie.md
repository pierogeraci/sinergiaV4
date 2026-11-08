# Persistenza delle istanze KIE (Replit)

[Indice](README.md) · [Workflow](workflow.md) · [Prova di compatibilità dell'editor BPMN](prova-compatibilita-editor-bpmn.md) · [Installazione e ambienti](installazione-ambienti.md)

Su Replit, KIE Server salva istanze di processo, task, timer e storico in
PostgreSQL, nel database `sinergia_jbpm`. Prima usava `ExampleDS`, cioè H2 in
memoria: a ogni riavvio dell'infrastruttura le istanze andavano perse e la
numerazione ripartiva da 1.

**Ambito.** Questa pagina descrive l'ambiente Replit. L'installer Rocky
(`sinergia-infra/linux/install.py`) non è stato modificato: leggendo il codice
risulta che su Rocky KIE usa H2 in memoria, ma non è stato provato sul server.
Per un server Rocky già installato la stessa configurazione si applica con
`bin/kie-persistence.py`, vedi la sezione 9 di
[Aggiornamento su Rocky](aggiornamento-rocky-build-e-schema.md). Differenze su Rocky:
l'utente `sinergia_jbpm` ha una password casuale (TCP SCRAM, non trust), passata a
WildFly con `${env.KIE_DB_PASSWORD}`, driver e schema sono nello ZIP e non si scarica nulla.

Le istanze create prima del passaggio non sono recuperabili: esistevano solo in
memoria.

## Componenti

| Elemento | Valore |
|----------|--------|
| Database | `sinergia_jbpm` su PostgreSQL 127.0.0.1:55433 |
| Proprietario dello schema | `sinergia_jbpm_owner`, senza login |
| Utente di KIE | `sinergia_jbpm`: solo lettura e scrittura dei dati, nessun DDL |
| Schema | `postgresql-bytea-jbpm-schema.sql` ufficiale di `org.jbpm:jbpm-db-scripts:7.74.1.Final` |
| Driver JDBC | `org.postgresql:postgresql:42.7.14`, modulo WildFly `org.postgresql` |
| Datasource | `java:jboss/datasources/SinergiaJbpmDS` in `standalone-full.xml` |
| Script | `sinergia-infra/scripts/replit_kie_persistence.py` (`install`, `prepare`) |
| Avvio | `sinergia-infra/scripts/start-replit-kie.sh` |
| Collaudo | `docs/collaudo-persistenza-kie/collaudo.py` |

Il database usa le trust auth del PostgreSQL locale (accesso solo da
127.0.0.1), come gli altri database del workspace: non c'è alcuna password da
gestire.

Driver e script SQL vengono scaricati da Maven Central nella cache
`sinergia-infra/linux/cache/kie-persistence/`, esclusa da Git. Se il file non
corrisponde allo SHA-256 fissato nello script, viene rifiutato.

## Installazione (una sola volta)

```bash
python3 sinergia-infra/scripts/replit_kie_persistence.py install
```

Serve PostgreSQL attivo (workflow `infrastructure`) e MongoDB raggiungibile.
Il comando:

1. crea i due ruoli e il database;
2. applica lo schema ufficiale come `sinergia_jbpm_owner`, in un'unica transazione;
3. concede all'utente di KIE solo `SELECT/INSERT/UPDATE/DELETE` sulle tabelle e l'uso
   delle sequenze, e toglie a tutti il diritto di creare oggetti nello schema;
4. legge da MongoDB gli id più alti di istanze e task già citati dagli item
   Sinergia (`taskSummary.processInstanceId`, `taskSummary.taskId`, `processInstanceId`,
   `jbpmId`) e porta le sequenze `process_instance_info_id_seq` e `task_id_seq` oltre
   quei valori;
5. scrive sul database un identificativo di installazione (commento
   `sinergia-kie-install:<uuid>`).

Rieseguirlo su un database già installato non cambia nulla. Se il database
esiste ma è incompleto, il comando si ferma senza cancellare: va esaminato a mano.

Gli id generati da jBPM corrispondono al valore della sequenza (provato: istanze
1, 2, 3 con sequenza a 1, 2, 3). Per questo l'allineamento usa `setval`
direttamente.

## Avvio di KIE

`start-replit-kie.sh` esegue `replit_kie_persistence.py prepare` prima di WildFly:

* attende PostgreSQL, fino a 120 s;
* **se il database non è installato, KIE non parte.** Non esiste un ritorno
  automatico a H2;
* installa o riallinea il modulo del driver e scrive datasource e driver in
  `standalone-full.xml`. Il file è nella cache esclusa da Git, quindi lo script lo
  ricostruisce anche dopo una reinstallazione di WildFly;
* passa a KIE `org.kie.server.persistence.ds`, il dialetto `PostgreSQL95Dialect` e
  `org.kie.persistence.postgresql.useBytea/useText=true`, necessari per lo schema
  `bytea`.

`ExampleDS` resta definito perché è il datasource predefinito di WildFly (`default-bindings`),
ma KIE non lo usa più.

### Timer e id di sessione

WildFly conserva i timer EJB in file (`standalone/data/timer-service-data`), e
per ogni container un file `*-jbpmSessionId.ser` con l'id della sessione da
ricaricare dal database. Questi file sono validi solo insieme al database che li
ha prodotti. Un timer creato con H2 per l'istanza 3 scatterebbe sulla nuova
istanza 3 di PostgreSQL.

`prepare` confronta l'identificativo di installazione con
`standalone/data/sinergia-kie-persistence.json`. Se manca o è diverso, sposta
timer e file di sessione in `standalone/data/quarantena-kie-<data>/` senza
cancellarli e registra il nuovo identificativo. Agli avvii successivi con lo
stesso database non sposta nulla.

Se `sinergia_jbpm` viene ripristinato da un backup, anche questi file devono
appartenere allo stesso momento, altrimenti timer e sessioni non corrispondono.

### Avviso atteso nel log

A ogni avvio Hibernate, che in KIE ha `hibernate.hbm2ddl.auto=update` fissato nel
pacchetto, tenta:

```
create index IDX_EventTypes_element on EventTypes (element)
```

Il tentativo fallisce con `permission denied` e compare come `WARN
GenerationTarget encountered exception`. jBPM ha eliminato quell'indice di
proposito nella 7.73 (`jbpm-7.72-to-7.73.sql`), ma la mappatura non è
aggiornata. I permessi impediscono questa e qualunque altra modifica dello
schema all'avvio. Qualsiasi **altro** errore DDL nel log significa invece che
schema e mappatura divergono e va esaminato.

## Collaudo eseguito (25/10/2026)

```bash
source sinergia-infra/linux/cache/replit-kie.env
export KIE_SERVER_USER KIE_SERVER_PASSWORD
python3 docs/collaudo-persistenza-kie/collaudo.py prepara --secondi 300
# riavvio del workflow infrastructure
python3 docs/collaudo-persistenza-kie/collaudo.py verifica
python3 docs/collaudo-persistenza-kie/collaudo.py pulisci
```

| Verifica | Esito |
|----------|-------|
| Istanza con task utente aperto, attraverso il riavvio | Istanza 1 ancora attiva, task 1 `Reserved` con lo stesso id |
| Completamento del task dopo il riavvio | Avvio e completamento HTTP 201, istanza completata |
| Timer di 5 minuti avviato prima del riavvio | Scattato alla scadenza (10:22:46), 4 minuti dopo il riavvio delle 10:18 |
| Numerazione | Nuova istanza 3 e nuovo task 2: nessuna ripartenza da 1 |
| Container `sinergia-workflows_1.0.0` | `STARTED` dopo entrambi i riavvii |
| Utente KIE e DDL | `create table` rifiutato (`permission denied for schema public`) |
| Altri servizi dopo il riavvio | Tutte le porte rispondono |

## Limiti noti

* **Backup.** `backup-replit-runtime.py` salva solo `postgres` e
  `sinergia_acceptance` e dichiara `externalKieStateIncluded: false`. Il database
  `sinergia_jbpm` e i file di timer/sessione non sono inclusi: un ripristino
  riporta gli item Sinergia ma non le istanze di workflow corrispondenti.
* **Rocky.** Procedura preparata, non eseguita su un server reale (sezione 9 della guida di aggiornamento).
* **Timer.** Restano nel file store di WildFly, non nel database. È adatto a un
  solo nodo KIE, come su Replit.
