# Installazione Sinergia su Rocky Linux 10.1

## Scopo e limiti

Installazione nativa **di test**, Rocky Linux **10.1 x86_64**, con systemd.
Database nuovi: nessuno snapshot storico è incluso o ripristinato.
Occorrono accesso sudo, Internet per i repository RPM, almeno 16 GB di RAM
(24 GB consigliati), 4 CPU e 30 GB liberi, oltre allo spazio dei dati.

La compilazione è eseguita nel workspace o in CI. Sul server di test non servono
Maven, npm install o Angular CLI. Le operazioni di sviluppo di nuovi workflow
in Business Central possono invece comportare compilazioni proprie del prodotto.

La procedura richiede una prova sul server Rocky reale: l'esecuzione in Replit
non certifica SELinux, firewall, riavvio del sistema e compatibilità end-to-end.
Java 24 e KIE 7.74 sono mantenuti per compatibilità applicativa, non costituiscono
una scelta aggiornata per un sistema esposto in produzione.

## Componenti

- PostgreSQL 16, installato dai repository della distribuzione.
- MongoDB 8.0, repository ufficiale EL10, replica set singolo con autenticazione.
- Java 11 per otto microservizi e WildFly; Java 24 per l'engine.
- WildFly 26.1.3.Final, due istanze distinte per KIE Server e Business Central
  7.74.1.Final.
- Nove microservizi eseguibili, libreria condivisa e KJAR precompilato.
- Due UI statiche, servite con Node e proxy HTTP verso i rispettivi backend.

I runtime scaricati sono verificati con checksum del distributore; il pacchetto
registra URL e SHA-256 in `runtime/runtime-lock.json`. Gli RPM usano firme GPG.

## 1. Creare il pacchetto nel workspace

```bash
bash sinergia-infra/linux/build-release.sh
```

Il comando compila da sorgente, interrompe il confezionamento in caso di errore,
scarica i runtime e produce sotto `sinergia-infra/linux/out`:

- directory di distribuzione;
- archivio `.tar.gz` e checksum `.sha256`;
- `release.json`, `SHA256SUMS`, JAR, UI e runtime.

La compilazione di distribuzione esclude compilazione/esecuzione dei test Java.
Non equivale al superamento della suite di test.
L'opzione `USE_INSTALLED_NODE_MODULES=1` riutilizza esplicitamente le dipendenze
già installate nel workspace; altrimenti si usa `npm ci`.

Non includere backup, chiavi o file di configurazione del workspace. Non usare
vecchi JAR al posto di una compilazione fallita.

### Contratti della nuova distribuzione

Gli script sorgente in `sinergia-infra/linux` sono stati recuperati dagli strumenti
della release locale conservata in `out`, confrontati con i sorgenti attuali e
corretti. Gli helper UI, Mongo e KIE già presenti nel repository sono copiati
dalle loro posizioni autorevoli, non duplicati come nuovi sorgenti Linux.
Cache, archivi, runtime, JAR, log di build e dati restano esclusi da Git.

Il builder percorre ricorsivamente tutti gli include SQL `\ir`, anche condizionali,
e conserva i percorsi relativi. Include quindi `upgrade-history-identity.sql`,
`client-app-preferences.sql` e gli eventuali include futuri. Un file mancante,
un ciclo o un percorso esterno interrompe il confezionamento.

Nelle unità generate `NoNewPrivileges=false` è limitato a PostgreSQL, per
consentire la transizione SELinux osservata sul server; gli altri servizi
conservano `NoNewPrivileges=true`. SELinux non viene disabilitato.
`mongo.conf` e `maven-settings.xml` restano di root, con gruppo dell'istanza
e modo `0640`. Le directory runtime di root ricevono accesso di gruppo in
lettura/attraversamento, senza scrittura. Questo intervento non amplia i
permessi di dati, credenziali dell'operatore o keyfile MongoDB; il contratto
separato delle chiavi JWT resta `0640` per i servizi.

Business Central è predisposto per il login locale WildFly. Il WAR originale
rimane intatto in `release/runtime/business-central.war`; soltanto dalla copia
di deployment viene rimosso
`WEB-INF/lib/uberfire-security-management-keycloak-7.74.1.Final.jar`.
Il provider WildFly, gli altri JAR e il descriptor `WEB-INF/web.xml`, inclusi
i vincoli di login, vengono conservati byte per byte. Non è una configurazione
SSO Keycloak.

Il builder esegue i test offline prima della build e sul contenuto distribuito
prima di emettere i checksum. Per ripeterli senza installare servizi:

```bash
python3 -m unittest discover -s sinergia-infra/linux -p 'test_*.py' -v
SINERGIA_SOURCE="$PWD" SINERGIA_RELEASE="$PWD/sinergia-infra/linux/out/sinergia-rocky10-<timestamp>" \
  python3 -m unittest discover -s sinergia-infra/linux -p 'test_*.py' -v
```

La prima esecuzione salta esplicitamente i controlli che richiedono il pacchetto.
La seconda verifica anche SQL e helper rispetto ai sorgenti, dipendenze Node,
runtime contro il lock del distributore e preparazione del WAR reale.
I test dei permessi usano file temporanei e simulano `chgrp`/`chown`: controllano
modi e comandi generati, non l'applicazione effettiva di SELinux su Rocky.
Vedere [esiti e limiti delle prove](verifica-installazione-rocky.md).

## 2. Trasferire e verificare

Trasferire archivio e checksum su una VM di test dedicata. Nella cartella di arrivo:

```bash
sha256sum -c sinergia-rocky10-*.tar.gz.sha256
tar -xzf sinergia-rocky10-<timestamp>.tar.gz
cd sinergia-rocky10-<timestamp>
sha256sum -c SHA256SUMS
```

Nel file `.sha256` il nome può includere il percorso del workspace: in tal caso
confrontare l'hash stampato da `sha256sum ARCHIVIO` con quello del file.
Sostituire `<timestamp>` con il nome effettivo del pacchetto.

## 3. Scaricare e installare MongoDB e PostgreSQL

```bash
sudo bash bin/install-os.sh
```

Lo script controlla sistema operativo, architettura e systemd; configura il
repository MongoDB EL10 e installa i pacchetti con `dnf`. Non avvia e non
inizializza le eventuali istanze PostgreSQL/MongoDB preesistenti.
Le directory dati della nuova installazione sono private e distinte.

## 4. Installare tutte le istanze

```bash
sudo python3 bin/install.py --instance test --tenant master
```

Lo script:

1. verifica i checksum del pacchetto, le porte e l'assenza di un'istanza omonima;
2. crea l'utente di sistema e `/opt/sinergia-test`;
3. estrae Java, WildFly e le due applicazioni KIE già scaricate;
4. genera chiavi JWT e password casuali sotto `/etc/sinergia/test`;
5. crea cluster PostgreSQL privato e replica set MongoDB autenticato;
6. esegue lo SQL autorevole e l'inizializzatore Mongo, senza DDL automatico
   nei microservizi e senza restore;
7. crea l'amministratore locale, con password casuale, e i widget iniziali;
8. configura e pubblica il KJAR sul KIE Server e registra il tenant;
9. installa/abilita i servizi indipendenti e il target di avvio.

Un'istanza o una porta già presente causa un rifiuto, non una cancellazione.
Per una seconda istanza utilizzare un nome diverso e `--offset 10000`.
In caso di installazione parziale, i servizi già avviati restano disponibili:
conservarne i log e correggere la causa. Il comando non cancella automaticamente
lo stato parziale e non deve essere rilanciato sopra di esso.

L'installazione è vuota: entità, ruoli, profili, permessi e workflow applicativi
vanno configurati attraverso l'Admin. Il KJAR iniziale non crea automaticamente
documenti o una configurazione aziendale. Il login Client richiede profili
applicativi configurati; non equivale al solo accesso amministrativo.

## 5. Accesso protetto alle UI

Le porte HTTP e dei database sono su `127.0.0.1`, non pubblicate in Internet.
Dal proprio PC:

```bash
ssh -L 4200:127.0.0.1:4200 -L 5000:127.0.0.1:5000 -L 5001:127.0.0.1:5001 \
    -L 18081:127.0.0.1:18081 -L 18180:127.0.0.1:18180 utente@SERVER
```

- Admin: `http://localhost:4200`.
- Client: `http://localhost:5001`.
- Client Documentale: `http://localhost:5000`.
- Business Central: `http://localhost:18081/business-central`.
- KIE Server: `http://localhost:18180/kie-server/services/rest/server`.

Credenziali: `/etc/sinergia/test/access.txt`, leggibile solo da root.
Non copiarlo nei repository o nella documentazione. L'Admin usa l'utente `admin`;
KIE e Business Central usano `sinergia`. Non sono impostate password fisse.

Per pubblicare su una rete di test occorrono reverse proxy, TLS, CORS coerente e
regole firewall limitate ai client autorizzati: non disabilitare SELinux o firewalld.

## 6. Gestione persistente e diagnostica

```bash
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test status
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test doctor
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test logs sinergia-engine
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test restart sinergia-engine
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test stop all
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test start all
```

Ogni processo ha `Restart=always`, intervallo 10 secondi e nessun limite di
tentativi systemd. Un arresto esplicito dell'operatore non provoca riavvio
automatico. Nessun `Requires`, `BindsTo` o `PartOf` collega la vita dei servizi.
Un crash di un componente non arresta gli altri; può comunque renderne
temporaneamente non disponibili le funzioni dipendenti.

Il target `sinergia-test.target` è abilitato al boot. `doctor` controlla processi,
porte, query PostgreSQL, UI, Business Central e stato semantico del container KIE.
Non certifica tutti i workflow applicativi. `install-os.sh` configura journald
con storage persistente e limite complessivo di 1 GB, e riavvia soltanto journald.

Se un servizio non riparte, controllare anche `journalctl`, spazio disco, memoria
e `ausearch -m AVC -ts recent` per eventuali dinieghi SELinux. Non usare
`setenforce 0` come soluzione automatica.

Per consultare dal browser i log di tutti i servizi, con ricerca e
conservazione di 30 giorni, vedere
[Centralizzazione dei log su Rocky Linux](centralizzazione-log-rocky.md).

## 7. Backup della nuova installazione

Nessun backup dei vecchi dati viene incluso. Dopo aver configurato il nuovo test:

```bash
sudo python3 /opt/sinergia-test/release/bin/backup.py \
  --instance test --output /percorso-protetto/backup-test --maintenance
```

`--maintenance` autorizza una pausa esplicita dei servizi applicativi: serve a
coordinare i dati fra PostgreSQL, MongoDB e KIE. I database restano avviati.
I servizi precedentemente attivi vengono riavviati anche se il backup fallisce.
Non effettuare scritture esterne durante questa finestra.

Il backup contiene dump PostgreSQL, MongoDB con GridFS e indici, stato KIE e
Business Central, repository Maven, configurazione e chiavi. Ha checksum e
permessi privati: **contiene credenziali**. Trasferirlo con canali sicuri e
conservarlo cifrato. Un backup senza manifest completo non è ripristinabile.

## 8. Ripristino su una macchina nuova

Preparare una nuova VM con gli stessi prerequisiti e il pacchetto:

```bash
sudo bash bin/install-os.sh
sudo python3 bin/install.py --instance test --tenant master \
  --restore /percorso-protetto/backup-test
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test doctor
```

Sono richiesti lo stesso nome, tenant e offset del backup. Il ripristino è
ammesso solo se l'istanza di destinazione non esiste; non sovrascrive dati.
Non sono supportati dump storici, conversioni di schemi o restore sopra
l'installazione attiva. Le credenziali e le chiavi del backup vengono conservate.

## Checklist di accettazione sul server

- Tutti i servizi attivi, nessun marker di deployment fallito.
- Login Admin e apertura Business Central.
- Container KIE in stato STARTED e prova di un processo di test.
- Configurazione di ruoli/profili e prova Client.
- Riavvio della VM e successivo controllo `doctor`.
- Arresto anomalo controllato di un servizio: riavvio automatico, altri attivi.
- Backup e ripristino su una seconda VM vuota; confronto dei dati.

## Fonti

- [MongoDB 8.0 su EL10](https://www.mongodb.com/docs/v8.0/tutorial/install-mongodb-on-red-hat/)
- [Distribuzioni Rocky Linux](https://download.rockylinux.org/pub/rocky/10/)
- [Repository KIE/WildFly](https://repository.jboss.org/nexus/repository/public/)
- [Archivio OpenJDK](https://jdk.java.net/archive/)