---
name: Vincoli dell'installazione Rocky Linux
description: Scelta di database vuoti e lezioni native su SELinux e autenticazione locale.
---

## Nuova installazione

L'utente ha scelto un'installazione nuova senza i dati storici su Rocky Linux
10.1. Non ripristinare snapshot storici per risolvere un problema di avvio.

**Why:** l'utente ha richiesto esplicitamente database nuovi.

**How to apply:** preservare i dati già inizializzati durante il recupero di
una fase successiva; non ricreare cluster o password come tentativo di riparazione.

## Transizioni SELinux

Non imporre indiscriminatamente NoNewPrivileges ai demoni che devono cambiare
dominio SELinux, né aggirare un errore di transizione ampliando i permessi dei dati.

**Why:** sul server Rocky, PostgreSQL non passava da init_t a postgresql_t con
NoNewPrivileges attivo. L'eccezione limitata a PostgreSQL ha consentito l'avvio
senza disabilitare SELinux.

**How to apply:** distinguere AVC di transizione da dinieghi sui file; mantenere
le restrizioni degli altri servizi e usare etichette native.

## Business Central locale

La configurazione locale mantiene il provider utenti WildFly e i vincoli di
login. La gestione Keycloak del workbench richiede dipendenze coerenti e
non è implicita nell'autenticazione dei front-end.

**Why:** il provider opzionale Keycloak del WAR bloccava il deployment con bean
CDI non risolvibili, anche senza SSO configurato. Escludere quel solo provider
ha consentito il deployment sul server reale, conservando il login locale.

**How to apply:** preservare il WAR originale e non mescolare client RESTEasy
di generazioni diverse per far caricare un provider inutilizzato. Un'eventuale
richiesta SSO richiede una verifica dedicata, non l'applicazione cieca della
preparazione locale.


## Distinguere le prove del server da quelle della distribuzione

Un `doctor` positivo dell'istanza corretta manualmente non certifica che un
nuovo pacchetto si installi senza interventi su una VM vuota.

**Why:** l'esito fornito dall'operatore riguarda il server già recuperato;
ricostruire il generatore e verificare contenuto e permessi offline non
riesegue le transizioni SELinux o i deployment nativi.

**How to apply:** attribuire ogni prova all'ambiente e all'artefatto realmente
verificati. Non estendere i test offline a login, reboot o backup/ripristino
non eseguiti; non intervenire sul server operativo per verificare un pacchetto nuovo.
## Collaudo controllato dall'operatore

Non presumere accessibilità del server LAN da Replit e non chiedere password
in chat. I dati sintetici richiedono autorizzazione dell'operatore; identificarli
per rimuovere esclusivamente quelli. Il doctor comunicato dal server non
certifica login autenticati o percorsi applicativi.

**Why:** il collaudo richiesto distingue esplicitamente avvio dei servizi,
prove reali e procedure non eseguite, preservando l'installazione già avviata.

**How to apply:** predisporre procedure sul server o attraverso tunnel SSH,
tenere separati gli esiti documentali da quelli applicativi, e non trasformare
l'assenza di accesso remoto in un'autorizzazione a creare dati altrove.

## Accesso Client e Admin dalla LAN

Per questa installazione Rocky l'utente vuole raggiungere Client e Admin UI
direttamente dalla rete, senza dover usare un tunnel SSH.

**Why:** l'utente ha richiesto l'abilitazione dell'indirizzo LAN del Client dopo
aver confermato che l'accesso limitato a localhost non soddisfa questa esigenza.
Ha poi richiesto lo stesso accesso per l'Admin UI.

**How to apply:** esporre soltanto i front-end richiesti, con regole limitate
alle sorgenti autorizzate; aggiungere l'origine LAN alle origini consentite
del backend corrispondente e mantenere database e microservizi su localhost.
Non estendere questa scelta automaticamente a Business Central; distinguere
HTTP di rete fidata da HTTPS.

## Aggiornamento del codice distinto dalla migrazione dati

Per aggiornare un'istanza Rocky esistente distribuire binari e UI compilati,
non rieseguire l'installer. Conservare le impostazioni correnti della destinazione
e separare esplicitamente rollback del codice e ripristino dei dati.

**Why:** il server è già stato corretto dall'operatore; una sostituzione completa
potrebbe annullare gli accessi LAN e le correzioni KIE/SELinux. Le normali
sincronizzazioni all'avvio rendono un rollback dei soli file insufficiente a
garantire il ritorno dei dati.

**How to apply:** preparare backup codice e dati, riavviare soltanto i servizi
applicativi previsti e lasciare invariati i runtime e lo stato KIE/Business Central.

## Permessi dei rilasci compilati

Backup privati e codice eseguibile richiedono permessi distinti: non lasciare
che l'umask privata di staging o i metadati copiati dalle directory estratte
determinino l'accessibilità del codice dopo il deploy.

**Why:** sul server Rocky i servizi girano con un account diverso da root;
un preflight eseguito solo da root può riuscire mentre JAR e UI rimangono
inaccessibili. Le prove che simulano systemd non rilevano questa differenza.

**How to apply:** impostare esplicitamente i permessi del codice, tenere privati
i backup e verificare la lettura con l'effettivo account dei servizi prima
di dichiarare pronto un aggiornamento o un rollback.

## Compatibilità delle patch di riparazione

Le patch inviate a un server devono funzionare con i file originali già
installati, non soltanto con i moduli aggiornati presenti nel workspace.

**Why:** una riparazione distribuita come file separato può essere copiata
accanto al vecchio updater; dipendere da nuove funzioni presenti soltanto
nella patch completa introduce un ulteriore guasto durante il recupero.

**How to apply:** verificare esplicitamente la compatibilità con l'artefatto
originale e rendere autonome le operazioni nuove della riparazione. Rifiutare
una dipendenza incompatibile prima di fermare servizi.

## Aggiornamenti con modifica di schema

Ogni nuova differenza di schema rispetto alla versione installata va aggiunta
al manifest delle correzioni con una sonda che riconosca sia lo stato «da
applicare» sia quello «già applicato»; uno stato diverso deve bloccare prima
di fermare i servizi. Gli script dentro un pacchetto verificato file per file
non devono generare `__pycache__` (importare moduli fratelli rompe il --check).

**Why:** l'utente ha chiesto un unico ZIP che faccia backup, correzione dello
schema, verifica dell'assenza di perdita di dati e aggiornamento dei build; il
primo --check falliva per il bytecode scritto accanto agli script.

**How to apply:** il confronto dati usa righe+md5 per tabella e sequenze; il
ripristino rinomina i database correnti invece di cancellarli.

## Riferimenti a versioni chiuse (analisi log Rocky)
- Rocky non ha mongosh: usare mongoexport/mongodump/mongoimport con URI da instance.json in file 0600.
- I riferimenti salvati (weakreference, Permission2Entity.childrenIds) possono puntare a versioni chiuse dell'entità: `SinergiaEntityService.findById` cerca solo le attive e fallisce.
- Lo stesso schema ha causato due errori distinti: sync listener (EntityFormPayload) e aggiornamento contenuto (SinergiaContentService.createUpdatedPermission → SinergiaPermissionService.findById).
**Why:** cause trovate solo dai log; il fix dati su un punto non copre gli altri.
**How to apply:** davanti a "SinergiaEntity not found with id" verificare prima se l'id è una versione chiusa (endDate valorizzata).
- Decisione (13/10/2026, approvata dall'utente): le cascate content/property leggono il permesso dalla versione corrente per nome (findInCurrentEntityVersion); se la versione corrente non lo contiene più è superato e si salta con WARN. Le letture vanno fatte prima delle scritture.
- Nei dati Rocky lo stesso nome entità può avere decine di documenti con endDate nullo: per scegliere la versione corrente usare versione massima + latestVersion, mai solo endDate.
