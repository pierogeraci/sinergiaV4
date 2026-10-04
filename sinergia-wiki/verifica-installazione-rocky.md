# Verifica e accesso all'installazione Rocky Linux

## Esito comunicato dal server

Il 4 ottobre 2026 l'operatore ha fornito l'output di `doctor` dell'istanza
`test` su Rocky Linux 10.1. Non è una verifica eseguita tramite accesso remoto
dell'Agent al server.

Tutti i quindici servizi risultano attivi e in ascolto:

| Servizio | Porta locale |
|---|---:|
| log-manager | 8080 |
| communicator | 8099 |
| sinergia-user-manager | 8082 |
| sinergia-configurator | 8087 |
| sinergia-entity | 8084 |
| sinergia-client | 8083 |
| sinergia-core | 8088 |
| sinergia-api | 8090 |
| sinergia-engine | 8085 |
| Admin UI | 4200 |
| Client UI | 5000 |
| KIE Server | 18180 |
| Business Central | 18081 |
| PostgreSQL | 15432 |
| MongoDB | 37017 |

Il controllo ha inoltre confermato la query PostgreSQL, le pagine delle due UI,
Business Central e il container KIE. Il provisioning precedente ha verificato
il container `sinergia-workflows_1.0.0` in stato `STARTED` e la definizione
`sinergia.ApprovalProcess` per il tenant `master`.

È un'installazione nuova senza dati storici. Non sono stati creati documenti
o avviate istanze di workflow di prova durante il provisioning.

## Cosa resta da verificare

Il risultato certifica questi controlli di avvio, non il login autenticato,
le schermate interne o un percorso applicativo completo. Il primo accesso
all'Admin UI e la configurazione degli utenti e profili del Client sono
passaggi distinti.

Le correzioni manuali non modificano il pacchetto originario. Sono state ora
integrate nel generatore recuperato in `sinergia-infra/linux`, per le nuove
installazioni; non è stato eseguito alcun aggiornamento del server operativo.


## Verifica offline del nuovo pacchetto

È stata ricostruita una nuova distribuzione dai sorgenti attuali: libreria
condivisa, nove microservizi, KJAR e due UI. I runtime sono verificati contro
`runtime-lock.json`, senza modificare gli archivi del distributore.
Il percorso effettivo è stampato come `RELEASE_READY` nel log locale
`sinergia-infra/linux/build.log`; la distribuzione è sotto `linux/out`.
`release.json` registra commit, presenza di modifiche locali, grafo SQL e
limiti della verifica. `SHA256SUMS` copre i file distribuiti; l'archivio ha
un checksum esterno `.tar.gz.sha256`. Entrambi sono verificati dal builder.

La suite Python viene eseguita anche dagli script copiati nel pacchetto, con
`SINERGIA_RELEASE` e `SINERGIA_SOURCE`, senza saltare i controlli distribuiti.
Controlla:

- include SQL completi, percorsi e identità byte per byte con il repository,
  inclusi history identity e preferenze Client;
- eccezione `NoNewPrivileges` solo per PostgreSQL e indipendenza dei servizi;
- modi `0640` di `mongo.conf` e Maven, attraversamento delle directory runtime
  e mancato ampliamento dei permessi dei file privati;
- WAR originale intatto, rimozione del solo provider Keycloak opzionale e
  conservazione byte per byte del provider WildFly, del descriptor di login
  e di tutte le altre voci, anche sul WAR reale del pacchetto;
- helper distribuiti uguali alle fonti correnti, host/porta UI configurabili,
  dipendenze Node disponibili e assenza di configurazioni private/dump.

Questi test lavorano in directory temporanee. Le operazioni di ownership sono
simulate: non certificano utenti/gruppi reali né policy SELinux. Non sono
eseguiti DDL o importazioni di dati, né contattato il server Rocky.
La compilazione esclude i test Java; gli avvisi Angular su dipendenze CommonJS
non sono una prova di errore operativo né una certificazione end-to-end.

**Non verificato sul nuovo pacchetto:** installazione pulita su VM Rocky,
deployment effettivo Business Central/KIE, login autenticati, primo percorso
operativo, firewall, riavvio VM, crash/restart e backup/ripristino.
L'esito `doctor` riportato sopra appartiene all'istanza corretta manualmente
e non va attribuito al nuovo archivio. Non è stato aggiunto un comando di
ripresa e non si deve rilanciare l'installer sull'istanza già funzionante.

## Accesso dal computer dell'operatore

Le applicazioni ascoltano su `127.0.0.1`. Per consultarle da un altro computer,
aprire un tunnel SSH senza esporre ulteriori porte sul server. Sostituire
`UTENTE_SSH` e `SERVER_ROCKY` con il proprio account e l'indirizzo del server.

Eseguire dal computer sul quale si usa il browser:

```bash
ssh -N -o ExitOnForwardFailure=yes -L 4200:127.0.0.1:4200 -L 5000:127.0.0.1:5000 -L 18081:127.0.0.1:18081 -l UTENTE_SSH SERVER_ROCKY
```

Lasciare il terminale aperto e visitare:

- Admin UI: `http://localhost:4200`
- Client UI: `http://localhost:5000`
- Business Central: `http://localhost:18081/business-central/`

Il login iniziale dell'Admin UI è `admin`; quello di Business Central è
`sinergia`. Le password sono quelle casuali generate dall'installer.
L'account iniziale SQL dell'Admin non va considerato automaticamente un utente
Client già completo di profilo.

Le credenziali dell'operatore sono previste in
`/etc/sinergia/test/access.txt`, leggibile solo da root. Se il recupero manuale
non ha ancora creato questo file, completare quel passaggio usando la
configurazione privata già presente, senza rigenerare password o ripetere
il bootstrap. Non inviare in chat il contenuto dei file delle credenziali
o dell'istanza.

## Ripetere il controllo

Per confrontare le configurazioni infrastrutturali prima di trasferire i DB,
vedere [Controllo degli endpoint prima della migrazione](controllo-endpoint-migrazione.md).
Il controllo è in sola lettura e non autorizza né certifica un ripristino.

### Recuperare l'amministratore locale

La password del nuovo installer è casuale: la password del seed di sviluppo
non è necessariamente valida sul server Rocky.

Lo script sorgente `sinergia-infra/linux/recover-admin.py` si esegue sul server,
da un terminale interattivo:

```bash
sudo python3 recover-admin.py --instance test
```

Richiede e conferma una nuova password senza mostrarla. Crea l'account SQL
`admin` se manca oppure aggiorna solo la sua password, conservando l'identità
esistente e senza creare un ruolo PostgreSQL. L'Admin UI usa il ruolo
applicativo `admin`, assegnato dall'engine nel bootstrap locale.

Lo script conserva backup riservati nella configurazione dell'istanza e
aggiorna le credenziali private dopo la transazione. Se necessario aggiunge
`admin` alla lista locale di bootstrap e riavvia solo l'engine, con una breve
interruzione anche delle operazioni Client. Non modifica profili Mongo,
utenti Client, KIE o altri account.

Verifica il login attraverso il proxy dell'Admin UI e controlla il ruolo nel
token restituito, senza stampare password o token. Un profilo applicativo
esistente senza ruolo admin, o un errore nella risoluzione dei profili,
non viene aggirato: lo script segnala il fallimento. La password SQL può
essere già stata aggiornata; il backup rimane disponibile per il recupero.

I token già emessi non sono revocati dal cambio password. Eseguire un nuovo
login, preferibilmente in una finestra privata. Non inviare in chat i backup
o i file delle credenziali.

Le prove automatiche verificano i contratti dello script, non il recupero
effettivo sul server Rocky o le schermate autenticate.

### Controllo di avvio

Sul server:

```bash
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test doctor
```

Non ripetere l'installazione SQL, il bootstrap MongoDB o il provisioning KIE
su questa istanza già inizializzata.

## Smoke test operativo: ambito e stato

Questa è una **procedura manuale eseguibile dall'operatore nel browser**,
non un test automatico di login. Si può svolgere sul server con un browser
locale oppure dal proprio computer attraverso il tunnel sopra riportato.
Non richiede né presume che Replit raggiunga il server LAN.

| Controllo | Evidenza disponibile | Stato |
|---|---|---|
| Servizi, porte, query PostgreSQL, pagine UI/Business Central, container KIE | Output doctor comunicato dall'operatore | Prova precedente riportata |
| Form utenti/profili, pubblicazione entità, configurazione workflow e cataloghi | Sorgenti del repository e manuali correnti | Verificato staticamente, non sul server |
| Login Admin autenticato | Nessuna sessione Rocky ispezionata | NON ESEGUITO |
| Configurazione minima e identità Client | Nessun dato di prova creato dall'Agent | NON ESEGUITO |
| Login Client con profilo proprio | Nessuna sessione Rocky ispezionata | NON ESEGUITO |
| Item sintetico: primo salvataggio e rilettura | Nessun item Rocky creato dall'Agent | NON ESEGUITO |
| Login e pagina interna Business Central | Doctor verifica la pagina, non la sessione | NON ESEGUITO |
| Pulizia mirata dei dati di prova | Nessuna scrittura eseguita dall'Agent | NON ESEGUITO |

La revisione degli accessi alle azioni dirette sulle entità, i permessi
calcolati tramite regole e le quote API distribuite sono esclusi.
Il pulsante **Salva dell'item** viene usato solo per provare persistenza e
rilettura; non certifica la sicurezza di tutti i canali di azione.

## 1. Preparazione, consenso e registro

1. Concordare una finestra di collaudo sull'istanza `test`. Verificare il
   nome dell'istanza e il tenant effettivo prima di aprire i form.
2. Ripetere doctor con il comando precedente e registrarne data ed esito.
   Se un prerequisito fallisce, segnare BLOCCATO e risolverlo senza bootstrap,
   restore dello storico, ricreazione di database o rigenerazione password.
3. Aprire il tunnel sul computer del browser. Usare inizialmente le porte
   indicate; se sono occupate, chiudere il conflitto locale. Porte alternative
   richiedono verifica degli origin/CORS, non un cambio dei servizi Rocky.
   Nei pannelli Network verificare che le UI usino i propri proxy relativi,
   non indirizzi backend LAN irraggiungibili dal browser.
4. Recuperare le credenziali private già generate con gli strumenti locali
   dell'operatore. Non copiarle nel verbale, in comandi shell, chat, screenshot
   o registrazioni. Non esportare HAR: può contenere password, cookie e JWT.
   Inserire le password solo nei campi mascherati delle rispettive login.
5. Prima di **qualsiasi creazione o modifica**, ottenere un consenso esplicito:
   “Autorizzo la creazione dei soli dati sintetici di questa esecuzione
   sull'istanza test e la loro successiva rimozione mirata”.
   Registrarvi data/ora e SI/NO, senza dati personali dell'operatore.
   Senza consenso si possono provare i login esistenti; configurazione,
   utente e item nuovi restano NON ESEGUITI. Non considerarli superati.

Generare sul server o sul computer dell'operatore un identificativo non
segreto e usarlo come prefisso di **tutti** i nomi di prova:

```bash
python3 -c 'from datetime import datetime, timezone; import secrets; print("smoke_" + datetime.now(timezone.utc).strftime("%Y%m%d%H%M%S") + "_" + secrets.token_hex(4))'
```

Nel seguito `RUN` indica il valore stampato, non la stringa letterale RUN.
Usare `RUN_user`, `RUN_group`, `RUN_role`, `RUN_ar`, `RUN_entity`,
`RUN_app` e `RUN_profile`. Le etichette devono dichiarare “SMOKE — sintetico”.
Per l'email obbligatoria usare `RUN_user@example.invalid`; non attivare invii
email o notifiche. Usare una password nuova custodita localmente
dall'operatore per il solo utente sintetico, mai la password dell'Admin.

Nel registro annotare subito **tipo, nome, ID persistito, tenant e creato
SI/NO** di ogni oggetto. Registrare anche gli ID delle nuove versioni dopo
modifica/pubblicazione, gli eventuali riferimenti SQL, l'item, il processo e
il task KIE. Non registrare solo un prefisso da usare poi in una cancellazione.
Un errore dopo un salvataggio può aver lasciato un oggetto: prima di riprovare,
ricercarlo e riconciliarlo col registro, senza duplicare la creazione.

## 2. Login Admin

1. Aprire `http://localhost:4200` in una sessione pulita.
2. Accedere come `admin` con la password privata dell'installazione.
3. Attendere la pagina interna, aprire **Entità**, **Ruoli applicativi** e
   **Utenti** dalla home. Verificare che le liste si carichino senza errori
   o spinner permanente; una lista vuota su un'installazione nuova è lecita.
4. Registrare PASS soltanto se si arriva a una pagina protetta e almeno una
   lista protetta viene caricata. Annotare ora UTC e percorso, non il token.
   HTTP 200 della pagina di login non è prova di autenticazione.

In caso di errore registrare FAIL, codice HTTP e messaggio ripulito da dati
privati. Un 401 non va risolto cambiando password o ripetendo l'installazione.

## 3. Configurazione minima e utente/profilo Client

Eseguire solo dopo il consenso. La sequenza segue i form correnti;
se il pacchetto Rocky differisce, registrare il punto BLOCCATO, non
inventare payload o inserire documenti MongoDB a mano.

### 3.1 Identità sintetica

1. Da **Ruoli applicativi** creare `RUN_ar`, con descrizione sintetica.
2. In **Organigramma** creare il gruppo `RUN_group`, poi il ruolo
   `RUN_role` sotto quel gruppo, associato al ruolo applicativo `RUN_ar`.
   Abilitare gruppo/ruolo e la ricercabilità dove presente.
3. Da **Utenti** creare `RUN_user`: nome “Smoke”, cognome “Sintetico”,
   email non recapitabile sopra indicata, username col prefisso RUN,
   password privata, abilitato e ricercabile. Salvare e riaprire l'utente.
4. Nel ramo **del ruolo appena creato**, aggiungere il profilo
   `RUN_profile` scegliendo quell'utente. Il ruolo deriva dal ramo:
   non è un ruolo da digitare a caso nel form profilo.
   Abilitare e rendere ricercabile il profilo.
5. Riaprire l'utente, selezionare `RUN_profile` come **profilo predefinito**,
   salvare e riaprire ancora. Confermare che associazione al ruolo,
   profilo predefinito e flag abilitato siano persistiti.

Annotare gli ID effettivi di utente, gruppo, ruolo, ruolo applicativo e
profilo. L'utente SQL `admin` dell'installer non sostituisce questa sequenza.
Non usare gli ID o le credenziali degli script di regressione Replit.

### 3.2 Entità minima pubblicata

Seguire anche [Modello delle entità](modello-entita.md) e i passaggi
[permessi/Job/policy](manuale-workflow-sinergia.md#accessi) e
[workflow](manuale-workflow-sinergia.md#admin).

1. Da **Entità** creare `RUN_entity`, senza padre né contenuti, con etichette
   singolare/plurale “SMOKE — sintetico”, ricercabile, creabile e visibile
   nel catalogo Client. Non modificare entità esistenti.
2. Creare una proprietà STRING `smokeText`, etichetta “Testo sintetico”,
   ricercabile e colonna tabella. Usare un controllo testo; non inserire
   regole Java, listener, lookup, tag o allegati.
3. Creare un layout `RUN_layout` con quel campo, scegliendolo come default.
4. Creare un permesso `RUN_permission` con il solo campo leggibile e
   scrivibile; creare l'azione built-in **Salva**, **senza regola**.
   Creare `RUN_job` che includa permesso e Salva.
   Se si vuole rimuovere l'item dal Client, includere anche l'azione
   built-in Elimina senza regola nel Job di prova.
5. Creare `RUN_policy` con un'ACE per il solo **ruolo di prova** e il Job
   appena creato, usando il soggetto effettivamente offerto dal form.
   Non selezionare “Chiunque” per aggirare un errore di visibilità.
6. Nella sezione Workflow creare `RUN_workflow` scegliendo il container
   già provisionato `sinergia-workflows_1.0.0` e il processo
   `sinergia.ApprovalProcess`. Verificare il diagramma effettivo:
   il BPMN nel repository ha Start `_start`, task umano Approve `_approve`
   ed End `_end`. Associare la policy di prova a Start e al task Approve,
   e configurare gli altri nodi secondo il form/manuale, con etichette
   esplicite. Non distribuire di nuovo il container.
7. Salvare il workflow, selezionarlo come **workflow predefinito**,
   salvare e pubblicare l'entità. Una pubblicazione senza workflow/default
   valido non è un'alternativa ammessa. Riaprire dalla lista corrente e
   confermare stato PUBLISHED, default, campo e layout.
8. Associare il Job al ruolo applicativo di prova se richiesto dal relativo
   form. Registrare tutti gli ID/versioni e i collegamenti.

Il test non richiede completamento del task, approvazione, regole Custom o
modifiche agli attori BPMN. La creazione di un item può avviare un processo:
registrarne l'ID anche se il successivo passo fallisce. La pulizia deve
considerare anche quel processo.

### 3.3 Applicazione Client: collegamento minimo

L'applicazione deve appartenere all'organizzazione corrente dell'Admin,
essere associata al **ruolo engine del profilo** (non al solo ruolo
applicativo) e avere il tab dell'entità pubblicata.
Nel repository attuale la pagina Admin “Applicazioni” è un segnaposto,
non un editor funzionante: non dichiarare creata un'app da quella pagina.

Se la distribuzione Rocky dispone di un editor operativo, creare soltanto
`RUN_app` con quel ruolo e quella entità, registrando gli ID.
Altrimenti l'operatore DB può usare la seguente transazione mirata nello
schema autorevole, **solo con consenso che comprenda queste scritture SQL**.
Non è installazione, seed globale o bootstrap. Non altera app già esistenti.
Se manca autorizzazione DB, segnare BLOCCATO il percorso Client.

Aprire `psql` sul server con `-X -v ON_ERROR_STOP=1`, connessione e account
DB autorizzati dell'istanza `test`. La porta locale è 15432; database e utente
vanno letti dalla configurazione privata esistente, non dedotti dal tenant.
Se serve una password usare il prompt `-W`, mai password nella riga comando
o nel verbale. Salvare il blocco in un file locale e usare `-f` perché
ON_ERROR_STOP termini la sessione e annulli la transazione in caso di errore.
Passare anche `-v run=VALORE_RUN -v org=ID_ORGANIZZAZIONE -v role=ID_RUOLO_ENGINE`.
Questi tre valori non sono credenziali.

L'organizzazione è quella già esistente associata all'Admin; non crearne
un'altra. Il ruolo è l'ObjectId hex di 24 caratteri registrato al punto 3.1.
Prima di procedere verificare che **quel ruolo di prova** appartenga al
tenant/organizzazione del test. Eseguire una sola sessione di creazione
per RUN, senza concorrenti.

```sql
BEGIN;
-- Guardie: input e collisioni. Un errore abortisce tutto, non viene ignorato.
SELECT 1 / CASE WHEN
  :'run' ~ '^smoke_[0-9]{14}_[0-9a-f]{8}$'
  AND :'role' ~ '^[0-9a-f]{24}$'
  AND EXISTS (SELECT 1 FROM sinergia_user_manager.ana_ppo_tab
              WHERE ide_ppo = :'org'::integer)
  AND NOT EXISTS (SELECT 1 FROM sinergia_user_manager.app_tab
                  WHERE cod = :'run' || '_app')
  AND (SELECT count(*) FROM sinergia_user_manager.ana_rol_tab
       WHERE ide_ppo = :'org'::integer AND jcr_uuid = :'role') <= 1
THEN 1 ELSE 0 END AS guardia;

-- Il ponte SQL del ruolo può essere già stato sincronizzato dall'engine.
SELECT EXISTS (SELECT 1 FROM sinergia_user_manager.ana_rol_tab
  WHERE ide_ppo = :'org'::integer AND jcr_uuid = :'role') AS ponte_preesistente
\gset
INSERT INTO sinergia_user_manager.ana_rol_tab (ide_ppo, jcr_uuid)
SELECT :'org'::integer, :'role'
WHERE NOT EXISTS (SELECT 1 FROM sinergia_user_manager.ana_rol_tab
  WHERE ide_ppo = :'org'::integer AND jcr_uuid = :'role');
SELECT ide_rol AS ruolo_sql FROM sinergia_user_manager.ana_rol_tab
WHERE ide_ppo = :'org'::integer AND jcr_uuid = :'role'
\gset

INSERT INTO sinergia_user_manager.app_tab
  (ide_ppo, nom_app_mul_lng, des_app_mul_lng, cod)
VALUES (:'org'::integer,
  json_build_object('it', :'run' || '_app', 'en', :'run' || '_app')::text,
  '{"it":"SMOKE sintetico","en":"SMOKE synthetic"}', :'run' || '_app')
RETURNING ide_app AS app_sql
\gset
INSERT INTO sinergia_user_manager.app_rol_tab (ide_app, ide_rol)
VALUES (:app_sql, :ruolo_sql)
RETURNING ide_app_rol;
INSERT INTO sinergia_user_manager.app_ent_tab (ide_app, ord, jcr_nom_ent)
VALUES (:app_sql, 0, :'run' || '_entity')
RETURNING ide_app_ent;
COMMIT;
SELECT :app_sql AS app_creata, :ruolo_sql AS ruolo_sql,
  :'ponte_preesistente' AS ponte_preesistente, :'run' AS esecuzione;
```

Annotare gli ID restituiti e `ponte_preesistente` nel registro. Se COMMIT
non è confermato, verificare i record prima di ripetere; non cancellare per
prefisso. Questo SQL è **verificato sui nomi dello schema nel repository,
non eseguito sul database Rocky**. Se lo schema installato differisce,
fermarsi: non applicare DDL per far riuscire il collaudo.

## 4. Login Client

1. Aprire `http://localhost:5000` in un browser/profilo separato dall'Admin.
2. Accedere con `RUN_user` e la password privata di prova. Non iniettare JWT
   o profili manualmente nel browser.
3. Se richiesto, scegliere il proprio `RUN_profile`. Verificare il profilo
   corrente e la presenza di `RUN_app`.
4. Aprire l'app e il tab “SMOKE — sintetico”. Confermare caricamento della
   lista e disponibilità della creazione.
5. Registrare PASS solo dopo sessione protetta, profilo corretto e tab
   caricato. Se il login riesce ma app/tab manca, segnare il login PASS e
   il catalogo/configurazione FAIL o BLOCCATO separatamente.

Un'app visibile non garantisce un tab visibile: il Client interseca tab
configurati, pubblicazione e catalogo autorizzato. Consultare
[Cataloghi e applicazioni](cataloghi-applicazioni-engine.md), senza
allargare i permessi a utenti reali.

## 5. Primo item: salvataggio e rilettura

1. Nella lista di prova scegliere **Nuovo** per `RUN_entity`, senza padre.
2. Inserire nel campo Testo sintetico il valore esatto `RUN_primo_salvataggio`.
3. Eseguire **Salva** una sola volta e attendere l'esito. Registrare l'ID
   item persistito, il nome entità, l'eventuale ID istanza workflow e task.
   Con gli strumenti Network si possono annotare solo metodo, percorso,
   status, ID e il campo sintetico; non copiare header Authorization/cookie.
4. Uscire dalla scheda, ricaricare la lista dal server e riaprire **lo stesso
   ID**, senza affidarsi al messaggio “salvato” o al valore rimasto nel form.
   Verificare che il campo sia esattamente `RUN_primo_salvataggio`.
5. Fare logout, login nuovamente come lo stesso utente e riaprire quell'ID.
   Confermare ancora il valore e il profilo. Registrare ora della nuova
   lettura e ID; questo è il criterio minimo di PASS della persistenza.

Se Salva restituisce errore, non riprovare subito: verificare se item e
processo esistono già. Annotare eventuale successo parziale e segnare FAIL,
anche se dopo il refresh il dato appare. Non compensare con modifiche Mongo,
nuovi profili fittizi o avvio manuale di un secondo workflow.

## 6. Accesso autenticato Business Central

1. Aprire `http://localhost:18081/business-central/` in una sessione pulita.
2. Accedere come `sinergia` con la password WildFly privata dell'installer;
   non presumere che coincida con quella Admin o Client.
3. Aprire una pagina interna consentita, per esempio la lista dei progetti
   o la vista dei server di esecuzione, senza Build & Deploy o altre scritture.
4. Registrare PASS se la pagina interna protetta è caricata e il logout
   ritorna alla login. Annotare percorso e ora; un 200/redirect della
   pagina iniziale o il solo container STARTED non basta.

L'installazione locale usa il provider utenti WildFly. Non abilitare SSO
Keycloak per risolvere un errore di questo collaudo.

## 7. Pulizia esclusiva dei dati registrati

Confermare con l'operatore il consenso alla rimozione **prima di cancellare**.
Se si devono conservare le evidenze, disabilitare il solo utente sintetico
e riportare i residui; non dichiarare pulizia PASS.

1. Confrontare il registro con gli oggetti reali: ID esatto, tenant, nome
   e data di creazione. Non usare `deleteMany`, wildcard, ricerca per solo
   prefisso, svuotamento collection o cancellazione di database.
2. Rimuovere il solo item registrato attraverso l'applicazione. Controllare
   l'esito rileggendo quell'ID e ricaricando la lista. Registrare se la
   rimozione è logica, non spacciarla per cancellazione fisica.
3. Verificare il solo processo KIE associato all'item. Se è ancora attivo,
   un operatore autorizzato lo interrompe dalla gestione processi per
   **ID esatto**, dopo confronto col registro. Non arrestare il container.
   Se non si dispone di questa funzione/autorizzazione, annotare il residuo.
4. Rimuovere l'app di prova e le sole associazioni/preferenze che la
   riferiscono, poi profilo, utente, ruolo e gruppo di prova attraverso
   le funzioni di gestione disponibili, controllando ogni risposta.
   Per l'app creata via SQL occorre l'operatore DB: verificare i vincoli FK
   dello schema installato e gli ID del registro in una transazione mirata.
   Non usare CASCADE globale né eliminare preferenze di altre app/profili.
   Il ponte SQL del ruolo va rimosso solo se creato qui e non più usato;
   se `ponte_preesistente` è vero non cancellarlo alla cieca.
5. Rimuovere/ritirare, nei limiti delle funzioni disponibili, la sola entità
   sintetica e i componenti esclusivi dopo aver tolto i riferimenti.
   Non eliminare componenti condivisi, organizzazione esistente, credenziali
   iniziali, container/processo BPMN o configurazioni tecniche dei tenant.
   Se la UI non consente la rimozione di una definizione pubblicata,
   registrare gli ID residui e chiedere una rimozione mirata autorizzata.
6. Verificare che login del vecchio utente sintetico non sia più consentito,
   i dati attesi siano rimossi/ritirati e doctor resti regolare. Conservare
   il verbale ripulito, non le credenziali di prova.

La pulizia è PASS soltanto con controllo di tutti gli ID registrati.
Un vincolo o una funzione mancante non autorizza interventi globali:
segnare BLOCCATO e riportare i residui. Lo smoke applicativo può essere
PASS con pulizia BLOCCATA, ma il **collaudo complessivo non è chiuso**.

### Rimozione dell'app SQL di prova

Per l'app creata al punto 3.3, salvare questo blocco in un file locale e
usare la stessa connessione `psql -X -v ON_ERROR_STOP=1 -f FILE`, aggiungendo
`-v app=ID_APP -v role_sql=ID_PONTE -v profile=ID_PROFILO -v tenant=TENANT`
ai parametri `run`, `org`, `role` originali. Tutti gli ID devono provenire
dal registro. È una procedura non eseguita sul server Rocky.

Le guardie rifiutano associazioni/preferenze inattese, anziché cancellarle.
Eseguirla prima di rimuovere ruolo/profilo. Se fallisce, la transazione viene
annullata: annotare il residuo e chiedere verifica, non togliere la guardia.

```sql
BEGIN;
SELECT ide_app FROM sinergia_user_manager.app_tab
WHERE ide_app = :'app'::integer FOR UPDATE;
SELECT 1 / CASE WHEN
  :'run' ~ '^smoke_[0-9]{14}_[0-9a-f]{8}$'
  AND :'profile' ~ '^[0-9a-f]{24}$'
  AND EXISTS (SELECT 1 FROM sinergia_user_manager.app_tab
    WHERE ide_app = :'app'::integer AND ide_ppo = :'org'::integer
      AND cod = :'run' || '_app')
  AND EXISTS (SELECT 1 FROM sinergia_user_manager.ana_rol_tab
    WHERE ide_rol = :'role_sql'::integer
      AND ide_ppo = :'org'::integer AND jcr_uuid = :'role')
  AND (SELECT count(*) FROM sinergia_user_manager.app_rol_tab
    WHERE ide_app = :'app'::integer) = 1
  AND EXISTS (SELECT 1 FROM sinergia_user_manager.app_rol_tab
    WHERE ide_app = :'app'::integer AND ide_rol = :'role_sql'::integer)
  AND (SELECT count(*) FROM sinergia_user_manager.app_ent_tab
    WHERE ide_app = :'app'::integer) = 1
  AND EXISTS (SELECT 1 FROM sinergia_user_manager.app_ent_tab
    WHERE ide_app = :'app'::integer AND ide_pfl_utn IS NULL
      AND jcr_nom_ent = :'run' || '_entity')
  AND NOT EXISTS (SELECT 1 FROM sinergia_user_manager.client_app_preference
    WHERE app_id = :'app'::integer
      AND (tenant_id <> :'tenant' OR profile_id <> :'profile'))
  AND NOT EXISTS (SELECT 1 FROM sinergia_user_manager.app_pfl_tab
    WHERE ide_app_default = :'app'::integer
       OR ide_app_last_open = :'app'::integer)
THEN 1 ELSE 0 END AS guardia_pulizia;
DELETE FROM sinergia_user_manager.client_app_preference
WHERE app_id = :'app'::integer AND tenant_id = :'tenant' AND profile_id = :'profile';
DELETE FROM sinergia_user_manager.app_ent_tab
WHERE ide_app = :'app'::integer AND jcr_nom_ent = :'run' || '_entity'
  AND ide_pfl_utn IS NULL;
DELETE FROM sinergia_user_manager.app_rol_tab
WHERE ide_app = :'app'::integer AND ide_rol = :'role_sql'::integer;
DELETE FROM sinergia_user_manager.app_tab
WHERE ide_app = :'app'::integer AND ide_ppo = :'org'::integer
  AND cod = :'run' || '_app'
RETURNING ide_app AS app_rimossa;
COMMIT;
SELECT count(*) AS residui_app FROM sinergia_user_manager.app_tab
WHERE ide_app = :'app'::integer;
```

Attendere `app_rimossa` uguale all'ID atteso, COMMIT e `residui_app = 0`.
Questo blocco **non rimuove il ponte ruolo**: dopo la rimozione tramite
gestione identità verificarne l'eventuale residuo, senza cancellare un ponte
preesistente o riferito da altri record.

## Verbale copiabile ed esiti verificabili

Salvare localmente un file `RUN-verbale.md` in una directory privata.
Per ciascuna voce usare PASS, FAIL, BLOCCATO o NON ESEGUITO.
PASS richiede l'evidenza specificata sopra, mai una previsione.
Non allegare credenziali, file `access.txt`, configurazioni private, JWT,
cookie, HAR o log grezzi contenenti dati sensibili.

```text
Esecuzione RUN:
Istanza: test
Tenant / organizzazione:
Versione release installata:
Inizio / fine UTC:
Modalità: browser locale oppure tunnel SSH
Consenso scritture applicative (SI/NO, ora):
Consenso SQL mirato, se necessario (SI/NO, ora):
Consenso pulizia (SI/NO, ora):

Passo                  Stato          Ora UTC / evidenza minima
Doctor                 NON ESEGUITO    output ripulito, servizi/container
Admin login            NON ESEGUITO    percorso protetto e lista caricata
Identità Client        NON ESEGUITO    ID utente/ruolo/profilo riaperti
Entità pubblicata      NON ESEGUITO    ID corrente/default/layout/policy
Applicazione/tab       NON ESEGUITO    ID app, ruolo associato, tab
Client login           NON ESEGUITO    profilo e pagina protetta
Primo Salva            NON ESEGUITO    ID item/status/valore sintetico
Rilettura nuova login  NON ESEGUITO    stesso ID/valore/ora della lettura
Business Central       NON ESEGUITO    pagina interna/logout
Pulizia                NON ESEGUITO    confronto registro/residui

Registro (una riga per oggetto e versione):
tipo | nome | ID | tenant/organizzazione | creato SI/NO | rimosso/ritirato | ora
Ponte SQL ruolo: ID e ponte_preesistente SI/NO
Processo/task KIE: ID e stato finale
Residui (ID esatti e motivo):
Errori (passo, ora, HTTP e messaggio ripulito):
Esito applicativo:
Esito pulizia:
Esito complessivo:
```

Il verbale iniziale contiene solo NON ESEGUITO; compilarlo durante
l'esecuzione reale, non in anticipo. Il collaudo complessivo è PASS solo
quando tutte le prove richieste e la pulizia sono PASS. In caso di consenso
negato o prerequisiti mancanti riportare un esito parziale/BLOCCATO,
senza trasformare i passaggi omessi in successo.

## Verifiche svolte nel repository per questa procedura

- Rigenerazione delle pagine HTML e controllo `genera-html.py --check`:
  PASS, Markdown e HTML allineati.
- `test-genera-html.py`: PASS, cinque test di conversione/link.
- `verifica-wiki.py --self-test`: i controlli di sincronizzazione e link
  delle pagine aggiornate non segnalano errori. Il controllo generale
  della wiki resta FAIL per file preesistenti: `genera-manuale-rest.py`
  non è un formato pubblicabile ammesso dal verificatore;
  `sinergia-api.openapi.json` non è un formato ammesso e contiene un
  nome escluso dalle regole del verificatore.
- Nessun login Rocky, connessione al suo database, creazione di fixture,
  esecuzione dei blocchi SQL o pulizia remota è stato eseguito dall'Agent.

Questi esiti documentali non compilano né sostituiscono il verbale
operativo dell'installazione.
