# Ripristino dei database Replit su Rocky

Aggiornamento del 4 ottobre 2026: il nuovo ZIP riutilizza il backup Replit delle
**15:49 Europe/Rome**, verificato e lasciato immutato. Non riutilizza i vecchi
dump legacy. L'autorizzazione al ripristino una tantum su Replit resta separata
e non è inclusa nello ZIP Rocky.

## Ambito e conseguenze

Questo ZIP contiene i database applicativi aggiornati di Replit: PostgreSQL
`sinergia_acceptance`, MongoDB `master` e `SinergiaEngine`. Il dump PostgreSQL
comprende schemi, dati, indici, vincoli e sequenze. Mongo comprende documenti
BSON, indici e opzioni delle collection, inclusi gli allegati GridFS se presenti.
Non vengono importati account tecnici Mongo o ruoli globali PostgreSQL.

La procedura **sostituisce integralmente i dati applicativi dell'istanza Rocky**,
senza unire identità indipendenti. Utenti, password applicative, ruoli, profili,
permessi, entità e identificativi diventano quelli della sorgente Replit.
Le credenziali del server e le chiavi JWT Rocky non vengono cambiate.
I servizi rimangono fermi al termine, anche in caso di errore.

È una migrazione dei database, **non un backup completo del server**. Non contiene
la persistenza KIE/H2, timer, sessioni, repository Business Central, chiavi JWT,
JAR o build UI. Non certifica la continuazione di workflow già attivi.
La definizione di un processo in Mongo non equivale al suo deployment KIE.
Il pacchetto include ora il **KJAR e POM `it.csa.sinergia:sinergia-workflows:1.0.0`**
e un controllo del container `sinergia-workflows_1.0.0` e delle definizioni reali.
Questo aggiunge il necessario per distribuire il processo standard mancante,
non trasferisce istanze, task o timer già in esecuzione.
Usare prima un clone Rocky isolato. Non usarlo per trasferire processi in corso
senza una migrazione separata della loro persistenza.

Lo ZIP contiene password tecniche e dati personali nei dump, non nella guida.
**Non è cifrato:** trasferirlo tramite SSH/SFTP o un altro canale protetto,
conservarlo con permessi privati e non pubblicarlo in Git.

## Prerequisiti

- Installazione nativa Sinergia Rocky già completata, istanza `test` o nome scelto.
- Configurazione `/etc/sinergia/NOME/instance.json` e file `READY`.
- PostgreSQL 16 e MongoDB 8, tenant `master`, ruolo SQL applicativo `sinergia`.
- `python3`, `node`, `unzip`, `psql`, `pg_dump`, `pg_restore`, `runuser`, `systemctl`.
- Dipendenza MongoDB Node già inclusa nella release installata, sotto
  `/opt/sinergia-NOME/release/bin/node_modules`. Non serve installare pacchetti online.
- Spazio sufficiente per il backup completo preventivo Rocky, copie dei dump,
  due database PostgreSQL temporanei e due database Mongo temporanei.
- Release Rocky compatibile con la sorgente: in particolare configurazioni,
  indice di unicità delle entità e form trasferiti devono essere supportati dai JAR.
- KIE e Business Central Rocky configurati per il tenant `master`.
- Nessun writer esterno, job cron o accesso SQL/Mongo diretto durante la manutenzione.
- URL completo del Client Rocky raggiungibile dai destinatari, con `/` finale.

Il backup sorgente è stato acquisito a servizi attivi: non si dichiara una
transazione atomica fra i due database. Il suo timestamp è riportato nel manifest;
gli aggiornamenti Replit successivi alle 15:49 non sono in questo ZIP.

La procedura non installa servizi, non avvia Keycloak, non disabilita SELinux
e non cambia porte, password DB, unità systemd o file di configurazione.

## Correzioni precedenti mantenute

Le configurazioni tecniche vengono lette **dal Rocky attuale al momento del
ripristino**, non dal vecchio backup Rocky né da questo progetto:

- Conservazione dei record tecnici SQL engine e SMTP dell'istanza scelta:
  URL, porta, percorso dell'engine e credenziali corretti rimangono quelli Rocky.
- Configurazione KIE per tenant/tipo: si mantengono tutti i campi tecnici Rocky,
  credenziali, endpoint, indici e opzioni. Gli identificativi applicativi
  sorgente restano conservati; duplicati o abbinamenti assenti bloccano la procedura.
- Conservazione di Business Central Rocky, assente nel backup Replit.
- Nessuna importazione di ruoli globali PostgreSQL, account tecnici Mongo,
  password DB, chiavi JWT, file systemd, WAR o configurazioni del server.
  Le correzioni SELinux e del provider locale WildFly/Business Central non
  vengono sovrascritte. Non si disabilita SELinux.
- Il container KIE già distribuito e funzionante **non viene eliminato,
  sostituito o ridistribuito**. La verifica controlla anche `sinergia.ApprovalProcess`,
  non soltanto HTTP 200 o la presenza di un nome nel form.

Non sono incluse build di Client/Admin o JAR dei microservizi. In particolare,
la correzione recente del caricamento asincrono dei nodi nell'Admin Replit è
una modifica frontend, non un dato: per averla su Rocky serve aggiornare la
release UI, separatamente dal ripristino dei database. Gli accessi LAN e le
configurazioni proxy/firewall Rocky restano invariati.

## Scaricare, estrarre e verificare

Scaricare ZIP e file `.sha256` dal progetto e copiarli, per esempio con SFTP,
in una directory privata sul server. Eseguire come operatore:

```bash
umask 077
mkdir -p "$HOME/ripristino-sinergia"
cd "$HOME/ripristino-sinergia"
# Copiare qui sinergia-replit-rocky-db.zip e il relativo .sha256.
sha256sum -c sinergia-replit-rocky-db.zip.sha256
unzip sinergia-replit-rocky-db.zip
cd sinergia-replit-rocky
python3 bin/migrate-replit-rocky.py --check
```

Lo script controlla i checksum di **tutti** i file e rifiuta file aggiuntivi
o mancanti. Non modificare i file estratti. I checksum rilevano corruzioni:
non sostituiscono la provenienza attendibile dello ZIP.

## Eseguire il ripristino

Chiudere gli accessi degli utenti e sospendere eventuali writer esterni.
Individuare l'URL reale del Client tramite la configurazione del proxy/server;
non usare `localhost`. Sostituire l'URL di esempio nel comando:

```bash
sudo python3 bin/migrate-replit-rocky.py \
  --instance test \
  --maintenance \
  --confirm-replace test \
  --ack-workflow-excluded \
  --client-url 'https://CLIENT-REALE.example/sinergia/'
```

`--confirm-replace` deve coincidere con il nome dell'istanza.
`--ack-workflow-excluded` conferma che si è compreso il limite sulla
persistenza workflow esterna. Non risolve né certifica tale limite.
Il percorso pubblico dipende dal proxy Rocky: il comando non lo indovina.

La procedura:

1. Controlla pacchetto, configurazione e versione PostgreSQL; prende un lock
   per impedire migrazioni concorrenti.
2. Ferma solo i servizi dell'istanza scelta, inclusi KIE e Business Central;
   PostgreSQL e Mongo restano attivi. Non avvia alcun servizio.
3. Crea `/opt/sinergia-NOME/backups/pre-replit-IDENTIFICATIVO` con dump
   SQL, dump BSON applicativi, configurazione, stato locale KIE/Business Central,
   business-data, Maven e file XML/JSON di stato. Un backup incompleto blocca
   la procedura prima della sostituzione.
4. Prepara copie dei dump. Mantiene la configurazione tecnica dell'engine
   e SMTP Rocky; SMTP viene comunque disattivato.
5. Conserva l'intera configurazione tecnica KIE Rocky, abbinando tenant e tipo,
   e gli indici/opzioni delle due collection tecniche.
   Conserva Business Central Rocky, assente nei dati Replit. Rifiuta
   configurazioni KIE mancanti o ambigue: non usa credenziali Replit come fallback.
6. Importa PostgreSQL e Mongo in database temporanei; conserva tutti gli ID.
   Sostituisce nei template il vecchio collegamento locale con `--client-url`.
7. Riesporta il PostgreSQL corretto e ne prova un secondo ripristino.
   Confronta contenuti, colonne/default, vincoli, indici e stato delle sequenze.
   Mongo viene confrontato per contenuto BSON canonico, collection,
   indici e opzioni, non soltanto per conteggio.
8. Solo dopo i controlli cambia i database effettivi. Il precedente SQL rimane
   anche come `sinergia_previous_IDENTIFICATIVO`. Mongo viene sostituito soltanto
   per `master` e `SinergiaEngine`, mai `admin`, `local` o `config`.
9. Ripete il confronto finale e lascia i servizi fermi.

PostgreSQL e Mongo **non possono effettuare un commit comune**. Il file
`recovery.json` registra le fasi. Un errore durante la sostituzione può lasciare
i due database temporaneamente non allineati: non avviare i servizi; usare
la procedura di ritorno sotto. Non eseguire ripetutamente il ripristino sopra
uno stato parziale pensando che ripari automaticamente i dati.

## Avvio controllato e collaudo

Prima dell'avvio, verificare deployment e artefatti KIE necessari alle
definizioni trasferite. Lo script mantiene lo stato KIE Rocky: non importa
quello Replit e non dichiara presenti container che non ha controllato.
Consultare i manuali di installazione/collaudo per gli artefatti mancanti.

Il controllo e il recupero del precedente problema del container mancante
sono ora inclusi. Dopo il ripristino dei database, avviare **soltanto KIE e
Business Central** e verificare:

```bash
sudo systemctl start sinergia-test-kie.service sinergia-test-business-central.service
sudo python3 bin/check-rocky-workflows.py --instance test
```

Lo script legge la configurazione KIE corrente dal Mongo Rocky, usa l'account
Rocky senza mostrarlo e controlla catalogo, stato STARTED, coordinate Maven e
definizioni dei processi richiesti dalle entità correnti. Un HTTP 200 con
esito KIE FAILURE non è considerato successo. Nessuna istanza viene avviata.

**Solo se il container standard è realmente assente**, eseguire:

```bash
sudo python3 bin/check-rocky-workflows.py --instance test --deploy-missing
```

Questo installa il KJAR/POM incluso nel repository Maven locale dell'istanza e
distribuisce `sinergia-workflows_1.0.0`, usando l'endpoint/credenziali Rocky.
Non sostituisce un container esistente, non sovrascrive artefatti differenti
con le stesse coordinate e non inventa deployment per altri processi custom.
Se il container è FAILED, punta a un altro artefatto o non espone il processo
atteso, lasciare i servizi applicativi fermi e correggere il deployment
localmente. Dopo il controllo positivo avviare i microservizi e le UI.

### KJAR 1.0.0 locale diverso da quello incluso

Il messaggio «Artefatto Rocky diverso» non autorizza a cancellare o sostituire
il JAR/POM sul server. Un hash ZIP diverso può dipendere dalla compilazione:
non dimostra né un errore né equivalenza del processo.

Se il container è assente ma il server conserva un artefatto locale già
preparato, usare esplicitamente quello Rocky:

```bash
sudo python3 bin/check-rocky-workflows.py \
  --instance test \
  --deploy-missing \
  --use-existing-artifact
```

Il controllo legge soltanto JAR/POM locali e verifica le coordinate Maven,
il modulo KIE e gli identificativi BPMN richiesti dai dati. Solo dopo questi
controlli richiede il deployment del container assente; quindi verifica
STARTED e le definizioni reali attraverso KIE. Non certifica equivalenza
semantica fra i BPMN Rocky e Replit e non invia richieste API di avvio istanze.
Il deployment può attivare eventuali timer o avvii automatici definiti nel BPMN
locale: usare questa opzione solo se si intende riattivare quel workflow Rocky.
Non cambia JAR/POM,
credenziali o database e non sostituisce container esistenti.
Se l'artefatto non supera i controlli, il deployment non viene tentato:
lasciare i servizi applicativi fermi. Non serve ripetere il ripristino DB.

Nel backup preventivo, `recovery.json` elenca i servizi precedentemente attivi.
Riaprire prima KIE/Business Central solo se necessari e controllarne i log:

```bash
sudo systemctl start sinergia-test-kie.service sinergia-test-business-central.service
sudo journalctl -u sinergia-test-kie.service -n 80 --no-pager
sudo systemctl start sinergia-test-log-manager.service
sudo systemctl start sinergia-test-communicator.service \
  sinergia-test-sinergia-user-manager.service \
  sinergia-test-sinergia-configurator.service \
  sinergia-test-sinergia-entity.service
sudo systemctl start sinergia-test-sinergia-engine.service
sudo systemctl start sinergia-test-sinergia-core.service \
  sinergia-test-sinergia-client.service sinergia-test-sinergia-api.service
sudo systemctl start sinergia-test-admin-ui.service sinergia-test-client-ui.service
```

Avviare soltanto i servizi previsti nell'istanza. Questi comandi assumono
il nome `test`: cambiarlo in tutti i nomi se diverso.
Aspettare la disponibilità dei servizi, non solo l'esito di `systemctl start`.
Su un clone bloccare anche le altre integrazioni reali esterne.

Verificare login Admin/Client con le credenziali **applicative Replit**, utenti,
gruppi, profili, ruoli, permessi consentiti e negati, entità pubblicate e bozze,
form e sincronizzazione Client. Creare/modificare un record di prova, controllare
i link nei template e l'avvio di un workflow con il corretto container KIE.
Verificare allegati se presenti. Ripetere dopo un riavvio.
Chiavi JWT Rocky conservate possono invalidare sessioni Replit: fare un login nuovo.

La configurazione SMTP è preservata ma `flg_att='0'`. Riabilitarla nella
configurazione applicativa solo dopo aver verificato destinatari, account e invii.
Non cancellare il backup preventivo o il database precedente prima del collaudo.

## Ritorno ai database precedenti

Se un controllo fallisce, tenere chiusi gli accessi. Non perdere nuove scritture:
questa procedura è pensata prima di ammettere gli utenti dopo la migrazione.
Individuare il percorso stampato dal primo ripristino, non usare automaticamente
il backup più recente creato da una ripetizione fallita.

```bash
sudo python3 bin/migrate-replit-rocky.py \
  --instance test \
  --maintenance \
  --confirm-replace test \
  --ack-workflow-excluded \
  --rollback /opt/sinergia-test/backups/pre-replit-IDENTIFICATIVO-ORIGINALE
```

Il ritorno verifica i checksum del backup originale, salva preventivamente
anche lo stato corrente e usa database temporanei per controllare il ripristino.
Ripristina le configurazioni SQL/Mongo originali, incluso lo stato SMTP originale.
Lascia i servizi fermi.

La migrazione non modifica filesystem KIE, repository Business Central o file
di configurazione. Il comando opzionale `check-rocky-workflows.py --deploy-missing`
può invece aggiungere il KJAR nel repository Maven e il deployment nello stato
KIE: annotare se è stato usato. Il ritorno sopra ripristina soltanto i database. Se dopo
l'avvio sono cambiati anche quei file o lo stato KIE, il ritorno DB non basta:
mantenere tutti i servizi fermi e ripristinare anche `config` e `state` dal
backup originale con una procedura amministrativa dedicata, verificando
proprietari, etichette SELinux e coerenza dello stato. Non copiare quei file
sopra processi attivi e non usare un backup live come certificazione.

## Limiti della verifica

Il pacchetto è controllato su Replit tramite ricomposizione del backup verificato e ripristino isolato dei
database. La prova Mongo è stata eseguita su MongoDB 7 di Replit; la destinazione
prevista è MongoDB 8 Rocky e il suo confronto viene eseguito dalla procedura
durante il ripristino. Tale prova non sostituisce il collaudo su Rocky, i controlli di release,
proxy, SELinux, login e workflow. Non si promette un ripristino “senza problemi”
in un ambiente non collaudato. Una copia identica dei dati non prova che KIE
abbia tutti i processi né che un account SMTP sia ancora valido.