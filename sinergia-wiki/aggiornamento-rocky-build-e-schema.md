# Aggiornamento di Sinergia su Rocky: build, schema e persistenza KIE

Questa procedura aggiorna un server Rocky già installato con un unico ZIP,
`sinergia-rocky-aggiornamento.zip`. Lo ZIP contiene:

- i build degli undici servizi (compresi `sinergia-client-doc` e `sinergia-client-api`) e di Admin UI, Client UI e Client Documentale (`client-doc`);
- la correzione dello schema PostgreSQL rispetto alla versione installata;
- lo script che esegue backup, correzione, verifica dei dati e sostituzione dei build;
- lo script `bin/kie-persistence.py`, con driver e schema jBPM, che crea le strutture
  PostgreSQL per KIE e ne attiva la persistenza (sezione 9, passo separato);
- il KJAR dei workflow e lo script `bin/kie-kjar-update.py`, che lo installa e ricrea
  il container su KIE (sezione 10, passo separato).

Lo script è `bin/update-with-schema.py` e fa tutto in un'unica esecuzione, in
quest'ordine:

1. Ferma i servizi applicativi presenti nell'istanza. PostgreSQL, MongoDB,
   KIE e Business Central restano attivi.
2. Crea il backup dei dati in `/opt/sinergia-NOME/backups/aggiornamento-DATA-ID/`:
   - PostgreSQL: utenti e ruoli, più un dump per ogni database;
   - MongoDB: il tenant e `SinergiaEngine`.
3. Verifica il backup prima di cambiare qualunque cosa:
   - MongoDB: il backup viene confrontato documento per documento con il database
     in uso, inclusi indici e opzioni;
   - PostgreSQL: ogni dump viene ripristinato in un database temporaneo e
     confrontato tabella per tabella con quello in uso. Il database temporaneo
     viene poi eliminato.
4. Corregge lo schema. Ogni correzione gira in una transazione e solo se un
   controllo preliminare riconosce lo stato previsto. Se la correzione è già
   presente viene saltata. Se lo stato è diverso da quello previsto, la procedura
   si ferma prima di fermare i servizi.
5. Verifica che non ci sia perdita di dati, confrontando con lo stato prima della
   correzione:
   - in PostgreSQL, numero di righe, contenuto di ogni tabella e stato di ogni
     sequenza devono essere identici;
   - in MongoDB, i documenti devono coincidere con il backup.
6. Sostituisce i build con `bin/update-code.py`, che crea anche il backup del codice.
7. Riavvia solo i servizi che erano attivi prima dell'aggiornamento.

Lo script non tocca configurazioni in `/etc/sinergia/NOME`, file `.env`, unità
systemd, password, chiavi JWT, runtime Java, KIE, Business Central, Keycloak,
SELinux, LAN e firewall. Di Admin e Client conserva l'`environment.json` già
presente sul server.

## Correzioni di schema incluse

| Correzione | Effetto | Rischio sui dati |
| --- | --- | --- |
| `20261010-expand-entity-date-pattern` | `sinergia_entity.wid_cpt_ent_tab.dat_ptn` (formato data/ora delle proprietà delle entità) passa da 10 a 50 caratteri | Nessuno: allargare la colonna non cambia i valori salvati |
| `20261107-add-entity-open-property` | Aggiunge `sinergia_entity.ana_ent_tab.nom_cpt_ape`, il campo scelto per Apri | Non riscrive le colonne o le righe già esistenti |

Il controllo preliminare legge la lunghezza della colonna. Con 10 la correzione
viene applicata, con 50 viene saltata. Con qualunque altro valore, o se la
colonna manca, la procedura si rifiuta di proseguire.

Per `nom_cpt_ape` il controllo verifica se la colonna esiste: se presente,
la migrazione viene saltata; altrimenti viene aggiunta. Le migrazioni effettive
sono elencate nel file `schema/migrations.json` incluso nello ZIP.

Le collection MongoDB non richiedono correzioni.

## Servizi Client originale non avviati

`sinergia-client` e `sinergia-client-ui` (unità `client-ui`) non vengono mai
avviati. L'aggiornamento ne sostituisce i file, li ferma e crea per ciascuno un
drop-in systemd (`10-non-avviare.conf`) con una condizione di avvio non
soddisfatta: restano fermi anche con `--start-all`, con il target dell'istanza
e dopo il riavvio del server. Per riabilitarli creare
`/etc/sinergia/NOME/ABILITA-<servizio>` e avviare l'unità. Il Documentale non è
interessato.

## 1. Preparare lo ZIP (su Replit)

**Comando unico.** Ricompila `sinergia-utils`, gli undici servizi (Java 11, engine con Java 24),
il KJAR e le tre UI, poi genera lo ZIP e il file `.sha256`:

```bash
bash sinergia-infra/linux/build-update-all.sh            # output in linux/out/aggiornamento-rocky-DATA
bash sinergia-infra/linux/build-update-all.sh /percorso/nuova-dir
```

Si ferma al primo errore e scrive i log in `sinergia-infra/linux/out/`. Le build sono
lunghe: lanciarlo in background. Il build production delle UI sostituisce la `dist`
servita in sviluppo; per la preview rifare `ng build --configuration development`.
Con `USE_INSTALLED_NODE_MODULES=0` le UI usano `npm ci` invece dei moduli installati.

**Passi manuali (equivalenti).** Compilare `sinergia-utils` (con `install`), i nove servizi e le due UI.
Ogni log va scritto in `sinergia-infra/linux/out/update-build-NOME.log`. Usare
Java 11 per i servizi e Java 24 per `sinergia-engine`. Poi, entro un'ora dalla
compilazione:

```bash
python3 sinergia-infra/linux/build-update-package.py --output /tmp/stage-codice
python3 sinergia-infra/linux/build-full-update-package.py \
  --code-package /tmp/stage-codice/sinergia-rocky-code-update \
  --output sinergia-infra/linux/out/aggiornamento-rocky-DATA
```

Il primo comando rifiuta un build vecchio, incompleto o compilato per il Java
sbagliato. Il secondo aggiunge lo script, le correzioni di schema, il driver
MongoDB per Node.js, lo script e gli artefatti per la persistenza KIE (sezione 9)
e questa guida. Poi controlla lo ZIP e scrive il file `.sha256`.

Test della procedura su PostgreSQL 16 e MongoDB temporanei, senza toccare i
database in uso:

```bash
python3 sinergia-infra/linux/test_update_with_schema.py -v
python3 sinergia-infra/linux/test_kie_persistence.py -v
```

## 2. Prima di iniziare (sul server)

- Concordare una finestra di manutenzione: i servizi restano fermi durante
  backup, verifica e sostituzione, di solito per qualche minuto.
- Copiare sul server lo ZIP e il file `.sha256`.
- Servono `sudo`, `python3`, `node`, `unzip` e gli strumenti PostgreSQL 16
  (`psql`, `pg_dump`, `pg_dumpall`, `pg_restore`). Sono già presenti in
  un'installazione Rocky standard.
- Spazio libero: almeno tre volte la dimensione dei database PostgreSQL più
  1 GB. Il preflight lo controlla.

## 3. Controlli senza modifiche

```bash
umask 077
mkdir -p "$HOME/aggiornamento-sinergia" && cd "$HOME/aggiornamento-sinergia"
sha256sum -c sinergia-rocky-aggiornamento.zip.sha256
unzip sinergia-rocky-aggiornamento.zip
cd sinergia-rocky-aggiornamento
python3 bin/update-with-schema.py --check
sudo python3 bin/update-with-schema.py --instance test --preflight
```

Il preflight verifica:

- installazione, unità systemd e runtime;
- PostgreSQL 16 e MongoDB attivi e raggiungibili;
- lo spazio disco.

Poi mostra, per ogni correzione, se è `da-applicare` o `gia-applicata`. Non ferma
servizi e non modifica dati.

## 4. Aggiornare

```bash
sudo python3 bin/update-with-schema.py --instance test \
  --maintenance --confirm-update test
```

Annotare i due percorsi stampati:

- `BACKUP_DATI=...`: backup e impronte dei database. Serve per il ripristino dei dati.
- `BACKUP_CODICE=...`: backup dei build precedenti. Serve per il rollback del codice.

Opzioni:

- `--leave-stopped`: lascia i servizi fermi alla fine, per un collaudo manuale
  prima dell'avvio;
- `--start-all`: avvia tutti i servizi, anche quelli che prima erano fermi;
- `--timeout SECONDI`: attesa per l'apertura della porta di ogni servizio
  (predefinita 240).

Esito atteso, in sintesi:

```text
BACKUP_DATI=/opt/sinergia-test/backups/aggiornamento-...
Servizi applicativi fermati (KIE e Business Central non toccati).
Backup creato.
Backup verificato: MongoDB uguale al live, PostgreSQL ripristinato e confrontato.
Schema: 20261010-expand-entity-date-pattern applicata
Verifica dati: righe, contenuti e sequenze PostgreSQL e documenti MongoDB identici ...
BACKUP_CODICE=/opt/sinergia-test/backups/code-update-...
...
Aggiornamento completato.
```

## 5. Che cosa succede se qualcosa va storto

| Momento dell'errore | Stato lasciato | Azione |
| --- | --- | --- |
| Preflight | Nulla è cambiato | Correggere la causa indicata e ripetere |
| Backup o sua verifica | Dati invariati; servizi riavviati con i build precedenti | Correggere la causa (spazio, permessi) e ripetere |
| Correzione di schema | La transazione è annullata; se i dati risultano identici, servizi riavviati con i build precedenti | Correggere la causa e ripetere |
| Verifica dei dati dopo la correzione | Servizi **fermi** | Ripristinare i dati (sezione 6) |
| Sostituzione dei build | Schema corretto e dati verificati; servizi **fermi** | Rollback del codice: `sudo python3 bin/update-code.py --instance test --maintenance --confirm-update test --rollback BACKUP_CODICE` |

La fase raggiunta è scritta in `state.json` dentro `BACKUP_DATI`. Lo schema
allargato è compatibile anche con i build precedenti, quindi un rollback del
solo codice non richiede di ripristinare il database.

## 6. Ripristino dei dati (solo se necessario)

```bash
sudo python3 bin/update-with-schema.py --instance test \
  --maintenance --restore-db /opt/sinergia-test/backups/aggiornamento-... \
  --confirm-restore test
```

Il ripristino:

- controlla i checksum del backup e ferma i servizi applicativi;
- per ogni database PostgreSQL dell'istanza:
  - **rinomina** quello in uso (suffisso `_pr_ID`), senza cancellarlo;
  - ricrea il database dal backup con proprietario e permessi originali;
  - lo confronta con l'impronta presa prima della correzione;
- ripristina e verifica le collection MongoDB del tenant e di `SinergiaEngine`;
- lascia i servizi fermi e non cambia il codice.

I database rinominati restano disponibili per un confronto. Eliminarli solo
dopo il collaudo.

## 7. Dopo l'aggiornamento: Admin UI

Nessuna configurazione nuova è obbligatoria. Dopo l'aggiornamento conviene
conoscere queste impostazioni. Dopo ogni modifica, **pubblicare** di nuovo
l'entità.

1. **Formato data/ora.** Con la colonna allargata si possono usare formati
   completi, per esempio `dd/MM/yyyy HH:mm`. I formati esistenti restano invariati.
2. **Layout dell'entità.** La form del Client usa il layout associato
   all'entità. Se non c'è, usa il primo disponibile; se non ce ne sono, nessuno.
   Le entità esistenti non hanno ancora un layout associato.
3. **Colonne di audit nelle liste.** L'interruttore **Mostra colonne di audit
   nelle liste** è disattivo per le entità esistenti. Le colonne sono Creato
   il/da e Modificato il/da.
4. **Cambio del tipo base.** Il salvataggio aggiunge i campi mancanti e conserva
   quelli esistenti. In caso di conflitto di nome il salvataggio viene bloccato.
5. **Elenchi delle tendine.** I valori già salvati restano quelli letterali.

Al primo avvio il motore risincronizza automaticamente le entità verso il
servizio entità. Non serve ripubblicare tutto.

## 8. Collaudo

- Login in Client UI e Admin UI. Gli indirizzi e le impostazioni restano quelli
  di prima.
- Aprire un item di ogni entità principale e verificare ricerca, note e allegati.
- Nell'Admin, salvare una proprietà data/ora con un formato lungo (per esempio
  `dd/MM/yyyy HH:mm`), pubblicare e verificare nel Client che compaiano data e ora.
- Nei log di `sinergia-engine` e `sinergia-entity` non devono comparire errori
  di sincronizzazione:
  `sudo journalctl -u sinergia-test-sinergia-entity --since "-15 min"`.

## 9. Persistenza di KIE su PostgreSQL

L'installazione Rocky originale lascia KIE su H2 in memoria (dedotto dal codice
dell'installer, non verificato sul server): a ogni riavvio di KIE istanze, task e
timer vanno persi. Questo passo, **separato e facoltativo**, porta KIE su
PostgreSQL con la stessa configurazione collaudata su Replit
([Persistenza delle istanze KIE](persistenza-kie.md)). Si esegue **dopo**
l'aggiornamento dei build, con gli script dello stesso ZIP. Non serve accesso a
Internet: driver JDBC (`postgresql-42.7.14`) e schema ufficiale jBPM 7.74.1
(variante `bytea`) sono nello ZIP, con checksum.

**Che cosa cambia sul server**

| Elemento | Dopo il passo |
| --- | --- |
| Database | nuovo `sinergia_jbpm` nel PostgreSQL dell'istanza, proprietario `sinergia_jbpm_owner` (senza login) |
| Utente di KIE | `sinergia_jbpm`, password casuale, solo `SELECT/INSERT/UPDATE/DELETE`, nessun DDL; password in `/etc/sinergia/NOME/kie-db.env` (solo root) e in `kie.env` |
| KIE | modulo WildFly `org.postgresql` in `/opt/sinergia-NOME/kie/modules`, datasource `SinergiaJbpmDS` in `standalone-full.xml` (la password è `${env.KIE_DB_PASSWORD}`, mai scritta nel file), quattro proprietà `-Dorg.kie...` aggiunte a `JAVA_OPTS` in `kie.env` |
| Sequenze | `process_instance_info_id_seq` e `task_id_seq` portate oltre gli id già citati negli item in MongoDB, per non riusare numeri |
| Timer e id di sessione | i file di KIE che non appartengono al nuovo database sono **spostati** in `standalone/data/quarantena-kie-DATA/`, non cancellati |

Non cambiano Business Central, Keycloak, SELinux, firewall, build e altre configurazioni.
Se il database non esiste o è incompleto KIE non viene portato su H2 né avviato in
modo silenzioso: lo script si ferma.

**Attenzione: le istanze KIE attive ora vanno perse.** Esistono solo in memoria e
non sono migrabili: spariscono comunque a ogni riavvio di KIE. Gli item Sinergia
che le citano restano, ma il loro workflow non è più recuperabile. Il passo
`--activate` rifiuta di procedere se ci sono istanze attive (o se KIE non risponde
e non si può contarle) a meno di `--accept-lost-instances`. Meglio completarle
prima.

### 9.1 Controlli senza modifiche

```bash
python3 bin/kie-persistence.py --check
sudo python3 bin/kie-persistence.py --instance test --preflight
```

Mostra lo stato del database (`assente`, `installato`, `INCOMPLETO`), la
configurazione KIE corrente (H2 o PostgreSQL) e il numero di istanze attive.

### 9.2 Creare le strutture PostgreSQL (KIE non viene toccato)

```bash
sudo python3 bin/kie-persistence.py --instance test --create-db --confirm test
```

Crea ruoli e database, applica lo schema ufficiale in un'unica transazione come
`sinergia_jbpm_owner`, concede all'utente di KIE solo i diritti sui dati,
allinea le sequenze e registra l'identificativo di installazione nel commento del
database. Poi verifica con un login SCRAM che l'utente legga i dati e **non**
possa creare tabelle. Si può rieseguire: su un database già installato non cambia
nulla; su uno incompleto si ferma senza cancellare.

### 9.3 Attivare la persistenza (manutenzione di pochi minuti)

```bash
sudo python3 bin/kie-persistence.py --instance test --activate \
  --maintenance --confirm test
```

Ordine: backup di `standalone-full.xml` e `kie.env` in
`/opt/sinergia-NOME/backups/kie-persistence-DATA-ID/` (percorso stampato come
`BACKUP_KIE=`), arresto dei servizi applicativi e di KIE, scrittura della
configurazione, quarantena dei file di timer/sessione, riavvio di KIE, attesa
dei container `STARTED` e controllo che KIE abbia sessioni aperte sul database,
riavvio dei servizi applicativi che erano attivi. Con `--leave-stopped` i
servizi applicativi restano fermi.

Dopo l'avvio il log di KIE mostra un `WARN GenerationTarget encountered
exception` per `IDX_EventTypes_element` (`permission denied`): è atteso. Qualunque
altro errore DDL no.

### 9.4 Ritorno a H2

```bash
sudo python3 bin/kie-persistence.py --instance test --rollback \
  /opt/sinergia-test/backups/kie-persistence-... --maintenance --confirm test
```

Ripristina `standalone-full.xml` e `kie.env`, sposta timer e sessioni del periodo
PostgreSQL in quarantena e riavvia. Il database `sinergia_jbpm` non viene toccato.
Anche dopo il ritorno le istanze create in PostgreSQL non sono visibili a KIE.

### 9.5 Collaudo

- `sudo systemctl status sinergia-test-kie.service` attivo e porta KIE aperta.
- Business Central: il server `sinergia-test` risulta connesso e il container
  `sinergia-workflows_1.0.0` è `STARTED`.
- Avviare un workflow con un task utente, riavviare **solo** KIE
  (`sudo systemctl restart sinergia-test-kie.service`) e verificare che istanza e
  task siano ancora presenti con lo stesso id.
- Nel Client UI aprire un item con workflow e completare il task.
- Con SELinux attivo: `sudo ausearch -m avc -ts recent` non deve mostrare rifiuti per
  la connessione di KIE alla porta PostgreSQL.

### 9.6 Backup e aggiornamenti successivi

`update-with-schema.py` **non** ferma KIE: `sinergia_jbpm` cambia anche durante
l'aggiornamento e non può essere confrontato prima e dopo. Per questo è escluso da
verifica e ripristino automatico, ma ne viene salvato un dump separato
(`data/postgres/sinergia_jbpm.kie.dump`) nel backup dati. Il dump va ripristinato
a mano, insieme ai file di timer/sessione dello stesso momento, solo se serve
tornare a uno stato coerente con MongoDB.

## 10. Aggiornamento del KJAR e del container KIE

Il KJAR (`sinergia-workflows`, processi BPMN) è nello ZIP in `kjar/`, con checksum.
`bin/kie-kjar-update.py` non ferma servizi e non riavvia KIE: copia il KJAR nel
repository Maven dell'istanza (`/opt/sinergia-NOME/maven/it/csa/sinergia/sinergia-workflows/VERSIONE`)
e ricrea il container `sinergia-workflows_VERSIONE` con l'API REST di KIE.

```bash
python3 bin/kie-kjar-update.py --check
sudo python3 bin/kie-kjar-update.py --instance test --preflight
sudo python3 bin/kie-kjar-update.py --instance test --apply --confirm test
```

- Il preflight mostra se il container esiste, le istanze attive e se il KJAR installato
  coincide. Non modifica nulla.
- `--apply` salva i file precedenti in `/opt/sinergia-NOME/backups/kjar-DATA`
  (`BACKUP_KJAR=`), installa il KJAR, elimina e ricrea il container e verifica
  `STARTED`, la release attesa e la definizione `sinergia.ApprovalProcess`. Se il KJAR è
  già identico e il container esiste, non fa nulla.
- Se il container ha istanze attive la procedura si ferma: completarle, oppure
  ripetere con `--accept-active-instances`. Con la persistenza PostgreSQL (sezione 9)
  le istanze restano nel database; senza, il ricaricamento del container non le conserva.
- Rollback: `sudo python3 bin/kie-kjar-update.py --instance test --rollback BACKUP_KJAR --confirm test`.
- Ordine consigliato: aggiornamento dei build, persistenza KIE (se non attiva), KJAR.

Questa procedura non è stata eseguita su una VM Rocky.

## 11. Client Documentale (sinergia-client-doc e client-doc-ui)

Il Client Documentale è composto da due servizi, affiancati al Client standard:

| Servizio | Porta (offset 0) | Funzione |
| --- | --- | --- |
| `sinergia-client-doc` | 8086 | BFF Documentale (stesso database e chiavi JWT di `sinergia-client`) |
| `client-doc-ui` | 5000 | UI Documentale |
| `client-ui` | 5001 | UI del Client standard (spostata dalla 5000) |

Le porte seguono l'offset dell'istanza. Entrambi sono gestiti da `manage.py`
come tutti gli altri servizi (`start|stop|restart|status|logs|doctor`, nome servizio
`sinergia-client-doc` o `client-doc-ui`).

**Installazioni nuove** (`install.py`): li creano già. **Istanze esistenti**:
l'aggiornamento dei build (sezione 4) sostituisce jar e UI Documentale in `release/` ma,
finché non esistono le unità systemd, li salta senza errori. Per crearli, una sola volta,
dopo l'aggiornamento:

```bash
sudo python3 bin/install-client-doc.py --instance test --preflight
sudo python3 bin/install-client-doc.py --instance test --apply --confirm test
```

Lo script copia ambiente e unità da quelli di `sinergia-client` e `client-ui` (nessuna
nuova credenziale), imposta `environment.json` della UI (tenant, `AUTH_MODE=local`),
aggiunge le porte a `instance.json` e le unità al target, avvia solo i due servizi nuovi e
attende l'apertura delle porte. Se sono già installati non fa nulla. Non modifica database,
KIE, Client, Admin, SELinux, firewall: le porte delle UI (5000 e 5001) vanno aperte nel firewall
solo se serve l'accesso dalla LAN. Sulle istanze esistenti lo script sposta `client-ui`
dalla 5000 alla 5001 (file ambiente, CORS di `sinergia-client`, `instance.json`) e lo riavvia:
il Client standard cambia indirizzo, quindi avvisare gli utenti.

Dopo l'installazione, gli aggiornamenti successivi (sezione 4) fermano, sostituiscono e
riavviano anche i due servizi Documentale, se erano attivi. Il rollback del codice li include.
Il Documentale non richiede correzioni di schema proprie.

Collaudo: `sudo python3 bin/manage.py --instance test doctor` mostra i due servizi;
aprire `http://SERVER:5000/` e accedere con un utente Sinergia.

Non eseguito su una VM Rocky.

## 12. Collegamento KIE → engine (Business Rule Task)

Il Business Rule Task funziona solo se la JVM di KIE conosce l'indirizzo dell'engine e il
segreto condiviso, e se l'engine ha lo stesso segreto e un profilo tecnico con cui eseguire
la regola. Le installazioni create prima di questa versione non scrivono queste impostazioni:
senza, il processo resta fermo sul nodo, l'item non mostra errori e nei log dell'engine non
compare nulla.

`bin/kie-workflow-callback.py` imposta in `kie.env` `-Dsinergia.callback.url` (con la porta
reale dell'engine) e `-Dsinergia.callback.token`, e in `sinergia-engine.env`
`WORKFLOW_CALLBACK_TOKEN`, `WORKFLOW_RULE_TASK_USER_ID` (`admin`) e
`WORKFLOW_RULE_TASK_PROFILE_ID` (il primo profilo attivo dell'utente `admin`, come risolve l'engine, oppure `--profile-id`).
Il segreto viene generato una volta e non viene stampato; prima di scrivere salva una copia
dei due file (`.bak-DATA`).

```bash
sudo python3 bin/kie-workflow-callback.py --instance test --preflight
sudo python3 bin/kie-workflow-callback.py --instance test --apply --confirm test
```

- Il preflight non modifica nulla: mostra l'indirizzo attuale e quello da impostare, e se KIE
  salva le istanze su PostgreSQL (sezione 9).
- `--apply` riavvia l'engine e poi KIE (non Business Central) e verifica che l'engine
  risponda sul callback. Senza persistenza PostgreSQL il riavvio di KIE perde le istanze aperte:
  attivare prima la sezione 9.
- Gli item rimasti fermi prima della correzione non ripartono da soli: creare un nuovo item.
- Rollback: ripristinare le copie `.bak-DATA` e riavviare engine e KIE.

Questa procedura non è stata eseguita su una VM Rocky.

## Limiti

- Il backup automatico dei dati non ripristina KIE e Business Central (vedi 9.6).
- Il passo 9 è stato collaudato su PostgreSQL e MongoDB temporanei e, per datasource
  e driver, su un WildFly 26.1.3 reale (connessione SCRAM con password da variabile
  d'ambiente: riuscita). Non è stato eseguito su una VM Rocky: restano da
  verificare permessi SELinux, unità systemd e avvio completo di KIE.
- Il backup MongoDB rifiuta viste e collection speciali: in quel caso la
  procedura si ferma prima di cambiare i dati e riavvia i servizi.
- Il backup contiene dati personali e credenziali. Resta nella cartella privata
  `backups` dell'istanza e non va copiato fuori dal server senza cifrarlo.
- Lo ZIP è stato collaudato su PostgreSQL 16 e MongoDB temporanei, non su una VM Rocky.
