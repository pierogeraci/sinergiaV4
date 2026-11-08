# Manuale API esterna Sinergia / CSA

Edizione 1 · 4 ottobre 2026 · servizio sinergia-api 1.9.0 · contratto /v1/api.

[PDF scaricabile](manuale-api-esterna-sinergia.pdf) · [Specifica Swagger/OpenAPI JSON](sinergia-api.openapi.json)

Verifica statica dei quattro controller, filtri, servizi, DTO e test correnti. Copertura: **57 operazioni su 44 percorsi**. Gli esempi sono illustrativi e sintetici, non prove su dati reali. Le divergenze segnalate non sono state corrette nei servizi.

## Manuale dei servizi REST Sinergia

### Ambito e indirizzi

`sinergia-api` è il confine per le integrazioni esterne. Inoltra le operazioni al
Core e verifica l'identità corrente tramite Engine. Questa guida riguarda
sinergia-api, non le API interne degli altri microservizi.

Base applicativa: `<origine-del-servizio>/sinergia-api/v1/api`.
Nell'ambiente locale il servizio ascolta sulla porta interna 8090. Questo non
significa che sia pubblicato su Internet né che il proxy del Client UI lo esponga.

- Swagger UI: `/sinergia-api/swagger-ui/index.html`
- Specifica JSON: `/sinergia-api/v3/api-docs`
- Specifica YAML: `/sinergia-api/v3/api-docs.yaml`
- [Specifica JSON esportata](sinergia-api.openapi.json)
- [Dettagli autenticazione e limiti](api-esterna-autenticazione.md)

Swagger UI è abilitato nel profilo `dev` e disabilitato nel profilo `prod`.
La disponibilità del JSON va gestita separatamente quando si configura l'esposizione.

### Autenticazione e primo utilizzo

Il login locale non richiede Keycloak. Richiede credenziali valide e `x-tenant-id`,
non il vecchio `domainUrl`. Il tenant deve contenere l'utente e un profilo attivo
di sua proprietà con ruolo e gruppo risolvibili.

Esempio illustrativo, con valori da sostituire:

```http
POST /sinergia-api/v1/api/authenticate/login/
Content-Type: application/json
x-tenant-id: TENANT_APPLICATIVO

{"username":"UTENTE_INTEGRAZIONE","password":"PASSWORD"}
```

Il token è nel campo `data` della risposta. Non copiarlo in documenti o repository.
Le richieste successive usano:

```http
GET /sinergia-api/v1/api/users/profiles/
Authorization: Bearer JWT_RICEVUTO
```

In Swagger aprire il login, impostare il tenant e il corpo, eseguire e copiare il
token in **Authorize**, senza il prefisso `Bearer`. Provare prima operazioni di
lettura. **Try it out invia richieste vere**, incluse cancellazioni e scritture.

`POST /authenticate/login/token/` verifica e restituisce il token attuale, senza
rinnovo della scadenza. Non assumere che il logout revochi anticipatamente ogni
JWT già emesso: la revoca è fuori dalla prima fase.

### Tenant, profilo e parametri

Il JWT determina utente e tenant. `x-profile-id` è facoltativo ma, se fornito,
deve indicare un profilo attivo proprio. Altrimenti l'Engine risolve il profilo
predefinito secondo le proprie regole.

Non inventare `x-role-id`, `x-group-id` o `x-username`: sono derivati dai dati
verificati; valori discordanti causano 403. `KeySession` e `keyApi` non autenticano.

Molti parametri legacy, compresi identificativi, filtri e paginazione, sono
**header**, non query string. La posizione esatta è indicata nel catalogo.
I nomi `jcrUUID`/`itemJCRUUID` sono mantenuti nel contratto: usare gli identificativi
restituiti dai servizi, senza dedurne il formato dal nome.

### Flussi applicativi

1. Login → elenco profili → eventuale selezione di un profilo proprio.
2. Catalogo entità → configurazione dell'entità → ricerca paginata.
3. Lettura item → azioni consentite → eventuale esecuzione dell'azione.
4. Upload/versioni/download: rispettare il tipo di corpo dichiarato per ciascun
   endpoint. Non presumere che ogni download restituisca un URL o un JSON uniforme.

I corpi di item, regole, azioni e filtri dipendono dalla configurazione
dell'entità. La specifica usa schemi generici dove il codice espone `Object`:
non esiste un JSON universale di creazione valido per tutte le entità.
Anche una risposta 200 va interpretata secondo il risultato applicativo.

### Errori e uso affidabile

| Stato | Significato al confine API | Comportamento del chiamante |
|---|---|---|
| 400 | Parametri obbligatori mancanti o JSON non leggibile | Correggere la richiesta |
| 401 | Autenticazione assente/non valida o token scaduto | Autenticarsi nuovamente |
| 403 | Tenant, identità o profilo non ammesso | Correggere il contesto o i permessi |
| 503 | Verifica dell'identità indisponibile | Ritentare con attesa e limite |

Esempio: `{"message":"IDENTITY_HEADER_MISMATCH","data":null}`.
Non ritentare automaticamente una scrittura senza conoscerne l'esito: non è
documentata una garanzia generale di idempotenza. La normalizzazione degli errori
downstream e i limiti configurabili sono descritti in
[Limiti ed errori dell'API](api-esterna-limiti.md).

### HL7 e vincoli di sicurezza

Il REST HL7 richiede JWT oppure `X-API-Key` con permesso esplicito. Le chiavi sono
legate a tenant/profilo e possono essere revocate o ruotate senza riavvio.
Il listener TCP MLLP non autenticato è disabilitato e non può essere riattivato
con un flag. Il REST restituisce ACK AA/AE/AR in `data`, correlati al control ID.
Vedere [Integrazioni e HL7](api-esterna-integrazioni-hl7.md) per provisioning,
contratto dei messaggi e cambi di compatibilità.

**Il logging non è stato modificato per richiesta dell'utente** e può ancora
registrare credenziali, token e contenuti. Usare dati di collaudo; non considerare
questa documentazione un'approvazione dell'esposizione pubblica.

### Manutenzione del riferimento

La specifica servita è generata dai controller e dal customizer OpenAPI.
Rigenerare catalogo e copia JSON dal servizio aggiornato con:

```sh
python3 sinergia-wiki/genera-manuale-rest.py
## oppure specificare l'URL interno effettivo:
python3 sinergia-wiki/genera-manuale-rest.py http://HOST:PORT/sinergia-api/v3/api-docs
```

Il generatore usa soltanto la documentazione pubblica, senza credenziali e senza
invocare endpoint di business.

## API esterna: autenticazione locale

L'accesso applicativo a `/sinergia-api/v1/api/` richiede un JWT RSA locale valido,
oppure `X-API-Key` per le integrazioni provisionate e le sole operazioni concesse.
Il contratto completo per API key, revoca, rotazione e HL7 è in
[Integrazioni e HL7](api-esterna-integrazioni-hl7.md).
Keycloak non viene avviato né interrogato. La modalità attualmente supportata da
questo confine è `auth.mode=local`; altre modalità impediscono l'avvio invece di
aprire gli accessi.

### Login e richieste

`POST /sinergia-api/v1/api/authenticate/login/` è pubblico e richiede:

- `Content-Type: application/json`;
- `x-tenant-id`: tenant applicativo;
- corpo JSON con `username` e `password`.

La risposta mantiene il formato `{"message": ..., "data": "<JWT>"}`.
Il tenant deve contenere un utente attivo associato al subject e un profilo attivo
di sua proprietà, con ruolo e gruppo risolvibili. Un JWT non viene restituito
quando questa verifica fallisce.

**Cambio di contratto:** il login usa `x-tenant-id`, non il vecchio `domainUrl`.
Le richieste successive inviano `Authorization: Bearer <JWT>`.
`POST /authenticate/login/token/` convalida l'accesso e restituisce il token
corrente: non lo rinnova e non ne estende la scadenza.

L'header facoltativo `x-profile-id` sceglie un profilo dell'utente. In sua assenza
viene risolto il profilo predefinito, oppure un profilo attivo secondo le regole
dell'Engine. Il cambio di profilo tramite `PUT /users/profiles/currentlyUsed/`
verifica anche la proprietà del profilo destinazione indicato da `jcrUUID`.

Tenant, utente, profilo, ruolo e gruppo sono verificati e ricostruiti prima del
passaggio al Core. Eventuali header discordanti sono respinti. Gli header di
sessione legacy non sostituiscono l'identità JWT.

### Risposte e configurazione

- **401:** credenziali assenti o token non valido/scaduto.
- **403:** identità non ammessa, profilo non proprio, tenant o header discordanti.
- **400:** campi/header obbligatori mancanti o JSON non leggibile.
- **503:** risoluzione dell'identità non disponibile; nessuna autorizzazione di ripiego.

Il decoder usa `LOCAL_JWT_PUBLIC_KEY_PATH` e una lista esplicita di issuer locali
(`local.jwt.allowed-issuers`). Non scopre chiavi a URL indicati dal token.
`SINERGIA_ENGINE_API_URL` configura l'Engine; il suffisso `/ws-impl` viene rimosso
per raggiungere il suo endpoint interno di identità. Quest'ultimo controlla i
record correnti, non soltanto gli snapshot dei profili nel JWT.
La chiamata di verifica ha timeout di connessione/lettura di 3/10 secondi,
configurabili mediante `api.identity.*-timeout-ms`.

Health e documentazione OpenAPI/Swagger GET rimangono pubblici. Le altre richieste
richiedono autenticazione. OpenAPI dichiara HTTP Bearer JWT e il login pubblico.

### API key, HL7 e limiti

- `keyApi` e `KeySession` da soli **non autenticano**.
- `X-API-Key` è un canale distinto, con tenant e profilo fissi, permessi espliciti,
  scadenza, revoca e rotazione. Non esistono credenziali predefinite né fallback.
- HL7 via REST richiede JWT o API key abilitata; nessun login automatico tecnico.
- Il listener TCP MLLP non autenticato è stato disabilitato. Impostare
  `mllp.enabled=true` impedisce l'avvio; non riapre la porta.
- REST HL7 restituisce un ACK codificato in `data`: AA, AE o AR.
- Il logging è rimasto invariato per richiesta dell'utente; può ancora contenere
  credenziali e token. Questa fase non rende l'intero servizio pronto alla pubblicazione.
- La revoca anticipata dei JWT non è inclusa. Limiti e comportamento degli errori
  sono descritti in [Limiti ed errori dell'API](api-esterna-limiti.md).

### Verifiche

Test di firma, scadenza, issuer, tenant obbligatorio, identità canonica,
tentativi di alterazione degli header, indisponibilità dell'Engine e catena
Spring Security con MockMvc:

```sh
cd sinergia-api
mvn -s ../maven-settings.xml -Djacoco.skip=true test
```

Il flag disabilita l'agente di coverage legacy incompatibile con il JDK 19;
non disabilita l'esecuzione dei test.
## Credenziali di integrazione e HL7

### Contratto

Le integrazioni usano HTTPS e un solo header `X-API-Key: <id>.<segreto>`.
`keyApi` e `KeySession` legacy non sono credenziali. Non inviare contemporaneamente
Bearer JWT, API key o credenziali legacy: la richiesta ambigua viene negata.
Il login utente JWT rimane disponibile; non è richiesto un login tecnico per le API key.

Ogni chiave è legata a:

- identificativo integrazione e identificativo univoco chiave;
- tenant, ID utente, username e profilo correnti dell'Engine;
- scadenza UTC e flag enabled;
- lista esplicita di permessi `METODO /v1/api/percorso/`, senza wildcard.

Il percorso nel permesso **non comprende** il context path `/sinergia-api`.
Metodo, maiuscole e slash finale devono coincidere. Gli header di tenant,
username, profilo, ruolo e gruppo discordanti vengono respinti, non sovrascritti
silenziosamente. La verifica del profilo sull'Engine avviene a ogni richiesta.
Disabilitare l'utente o rimuovere l'appartenenza al profilo blocca anche l'integrazione.

Si possono concedere solo operazioni sotto `/v1/api/users/profiles/items/`
e `POST /v1/api/hl7/postMessageHL7/`. Le API key non possono ottenere token tramite
login/token né cambiare profilo. I permessi di rotta non sostituiscono le policy
applicative dell'Engine: utilizzare un utente/profilo dedicato con il minimo accesso
necessario. Concedere `/rules/` o `/actions/` autorizza il canale di esecuzione:
non è una restrizione al nome di una singola regola o azione.

### Provisioning e conservazione

La gestione è **offline, riservata agli operatori dell'installazione**, non una
API pubblica o un form Admin. Nessuna chiave viene creata automaticamente.

Configurare:

- `API_INTEGRATIONS_REGISTRY_PATH`: file JSON, leggibile dal servizio, scrivibile
  solo dagli operatori, esterno al repository e ai contenuti pubblicati;
- `API_INTEGRATIONS_PRIVATE_KEY_PATH`: chiave RSA PKCS#8 locale autorizzata alla
  delega interna, conservata nel secret store dell'installazione;
- `LOCAL_JWT_ISSUER`: issuer locale ammesso da API e servizi downstream.
  La chiave pubblica corrispondente deve essere quella configurata dai decoder.

Con configurazione assente le API key non funzionano; nessun fallback al JWT di un
account tecnico. In caso di registro illeggibile o incoerente si risponde 503.
La chiave privata consente deleghe applicative: il suo accesso deve essere limitato
al processo API e agli amministratori. Non copiarla nella wiki o nei ticket.

Esempio di provisioning (i valori anagrafici sono segnaposto da sostituire con
record reali dell'Engine):

```sh
python3 sinergia-api/scripts/integration-keys.py \
  --registry /percorso-protetto/integrations.json issue \
  --integration-id laboratorio \
  --tenant-id TENANT --user-id USER_ID --username USERNAME --profile-id PROFILE_ID \
  --expires-at 2027-01-01T00:00:00Z \
  --permission 'POST /v1/api/hl7/postMessageHL7/' \
  --key-file /percorso-protetto/laboratorio.key
```

Lo strumento genera un segreto casuale di 256 bit, salva **solo SHA-256** del segreto
nel registro e scrive la chiave completa nel file di consegna con permessi 0600,
senza stamparla. Il file di consegna deve essere nuovo; non viene sovrascritto.
Trasferirlo tramite il canale sicuro previsto dall'installazione e rimuoverlo dopo
l'importazione nel secret store del chiamante. Non inserirlo nella riga di comando,
in screenshot o nei log. Registro e lock devono trovarsi in una directory protetta.

Per ruotare, usare lo stesso comando con `rotate` al posto di `issue` e un **nuovo**
file di consegna. Tutte le precedenti chiavi dell'integrazione vengono disabilitate
nello stesso aggiornamento atomico che attiva la nuova. Non c'è un periodo di
sovrapposizione implicito: coordinare il cambio con il chiamante.

Per revocare tutte le chiavi di un'integrazione:

```sh
python3 sinergia-api/scripts/integration-keys.py \
  --registry /percorso-protetto/integrations.json revoke \
  --integration-id laboratorio
```

Il registro è riletto a ogni richiesta: non serve riavviare. Richieste già in corso
non vengono annullate. In un'installazione con più repliche occorre distribuire
l'aggiornamento a **tutte** prima di considerare completata la revoca.

Il servizio firma una delega interna valida al massimo 30 secondi (mai oltre la
scadenza della chiave), verifica la firma e risolve l'identità viva sull'Engine.
Questa delega non viene restituita nel contratto HTTP e non è riutilizzabile come
Bearer all'ingresso API. L'header della API key viene rimosso dalla richiesta
normalizzata prima dei controller. Non sono aggiunti account, ruoli o privilegi.

Risposte: 401 chiave errata/scaduta/revocata/ambigua; 403 permesso o identità non
ammessi; 503 registro, firma o servizio d'identità non disponibili. Non si prova
un'altra credenziale quando quella presentata fallisce.

### HL7 e ACK

Il vecchio listener MLLP TCP non autenticato **non viene avviato**. Non basta una
allowlist IP o MSH-3 per autenticare un mittente. `mllp.enabled=true` produce un
errore di avvio esplicito. Anche il metodo legacy `hl7mllp` nega l'invocazione:
non effettua più chiamate con tenant e chiavi tecniche hardcoded.

I mittenti devono inviare a
`POST /sinergia-api/v1/api/hl7/postMessageHL7/` su **HTTPS**:

- un solo messaggio ER7 HL7 v2.5, ADT^A01, ADT^A04 o ADT^A08;
- separatori standard `MSH|^~\&|`, segmenti separati da CR, senza framing MLLP;
- applicazione mittente/destinataria, MSH-10 (control ID), MSH-11 (P/T/D),
  PID-3 (identificativo paziente) e PID-5 (cognome) obbligatori;
- massimo 262144 byte UTF-8, configurabili con `api.hl7.max-message-bytes`.

Niente batch, più MSH, FHS/BHS, NUL o framing TCP. La validazione HAPI è attiva.
Questa è una whitelist iniziale coerente con il mapping anagrafico esistente:
nuovi eventi/versioni richiedono mapping e test espliciti.

**Cambio di risposta REST:** `data` contiene l'ACK HL7 codificato, non più il
risultato arbitrario della regola. `MSA-2` riporta sempre MSH-10 originale.

| Esito | HTTP | ACK |
|---|---|---|
| Regola HL7 restituisce booleano `true` | 200 | AA |
| Regola restituisce false/null/altro, o chiamata fallita | 200 | AE |
| Messaggio interpretabile ma evento/versione/campi non ammessi | 200 | AR |
| Messaggio non interpretabile o senza control ID | 400 | Nessun ACK inventato |
| Messaggio troppo grande | 413 | Nessun ACK |
| Autenticazione/autorizzazione negata | 401/403/503 | Nessuna esecuzione |

`EA` non è un codice ACK: usare `AE`. Non considerare HTTP 200 da solo come
successo applicativo. Non effettuare retry ciechi su AE: una chiamata interrotta
può aver prodotto effetti prima dell'errore. La deduplicazione persistente per
control ID non è inclusa.

Il logging resta invariato per richiesta esplicita e può ancora esporre credenziali
o dati clinici. **Non dichiarare il servizio pronto alla pubblicazione** sulla
sola base di queste modifiche. Usare dati sintetici nei test. TLS del gateway,
rete interna e custodia delle chiavi sono responsabilità dell'installazione.

### Verifiche ripetibili

```sh
cd sinergia-utils && mvn -s ../maven-settings.xml install -DskipTests
cd ../sinergia-api && mvn -s ../maven-settings.xml -Djacoco.skip=true test
python3 -m unittest discover -s scripts -p 'test_*.py'
```

I test coprono registro e firma reali con chiavi temporanee di test, revoca e
rotazione, catena Spring Security, isolamento del profilo, indisponibilità
dell'Engine, parsing e correlazione degli ACK. Le chiamate applicative sono simulate:
non inviano messaggi clinici a un sistema esterno.
## Limiti ed errori dell'API esterna

Il confine REST `/sinergia-api/v1/api/` applica i limiti anche al login,
prima della verifica dell'identità. Health e documentazione non consumano quota.
Le risposte normalizzate hanno `{"message":"CODICE_STABILE","data":null}`.
Non contengono corpi, stack trace o URL dei servizi interni.

| Caso | HTTP / codice |
|---|---|
| JSON, parametri, parti multipart o HL7 non validi | 400 / INVALID_REQUEST |
| Metodo o formato non supportato | 405 / METHOD_NOT_ALLOWED, 415 / UNSUPPORTED_MEDIA_TYPE |
| Corpo oltre il limite | 413 / REQUEST_TOO_LARGE |
| Singolo file oltre il limite | 413 / UPLOAD_TOO_LARGE |
| Quota esaurita | 429 / RATE_LIMIT_EXCEEDED, Retry-After: 60 |
| Troppe richieste simultanee | 503 / REQUEST_CAPACITY_EXCEEDED, Retry-After: 1 |
| Connessione downstream non disponibile | 503 / DOWNSTREAM_UNAVAILABLE |
| Timeout downstream | 504 / DOWNSTREAM_TIMEOUT |
| Risposta downstream illeggibile o redirect | 502 / DOWNSTREAM_INVALID_RESPONSE |
| Errore HTTP downstream | stesso status 4xx/5xx / DOWNSTREAM_HTTP_&lt;status&gt; |

La verifica dell'identità conserva le proprie regole fail-closed: 503
`IDENTITY_SERVICE_UNAVAILABLE`, oppure 504 `IDENTITY_SERVICE_TIMEOUT`.
Gli errori di dominio locali conservano il formato ResultResponse esistente.
La normalizzazione non modifica logging o autorizzazioni.

### Configurazione

Proprietà Spring (disponibili anche come variabili uppercase con underscore):

| Proprietà | Default |
|---|---|
| api.transport.connect-timeout-ms | 3000 |
| api.transport.read-timeout-ms | 30000 |
| api.identity.connect-timeout-ms | 3000 |
| api.identity.read-timeout-ms | 10000 |
| api.limits.request-bytes | 12582912 (12 MiB, inclusi metadati multipart) |
| api.limits.file-bytes | 10485760 (10 MiB per file) |
| api.limits.requests-per-minute | 120 |
| api.limits.tracked-clients | 10000 |
| api.limits.concurrent-requests | 16 |

Valori positivi obbligatori; il massimo configurabile del corpo è 64 MiB.
La dimensione è verificata sia con Content-Length sia durante la lettura:
omettere la lunghezza o usare chunked non aggira il limite. Il corpo viene
bufferizzato in memoria entro il limite; il numero di richieste simultanee
limita anche questa occupazione. Nessun retry applicativo e nessun redirect
automatico per le chiamate generali. I timeout sono di connessione e inattività
di lettura, non una deadline assoluta dell'operazione o una cancellazione remota.
Un timeout su una scrittura non prova che il servizio remoto non abbia salvato:
non ripetere automaticamente operazioni non idempotenti.

La quota usa l'indirizzo remoto del socket, una finestra fissa di 60 secondi
e memoria locale all'istanza. Non si fida di X-Forwarded-For. Dietro un proxy,
i chiamanti possono condividere la quota del proxy: configurare quote per
chiamante sul gateway fidato prima della pubblicazione. Un riavvio azzera le
quote; più repliche hanno quote indipendenti. Se la tabella degli IP è piena,
i nuovi IP ricevono 429 fino alla finestra successiva.

Tomcat limita gli header a 16 KiB e l'attesa di connessione a 20 secondi.
Errori rifiutati dal connettore prima dei filtri possono avere il formato nativo
del server. Per protezione da slowloris e durata totale del caricamento,
configurare anche deadline e limiti al reverse proxy.

### Verifiche ripetibili

Installare prima `sinergia-utils` nel repository Maven locale, poi:

```sh
cd sinergia-api
mvn -s ../maven-settings.xml -Djacoco.skip=true test
```

La suite avvia un servlet container e un server HTTP downstream temporanei,
con identità sintetiche e senza modificare dati applicativi. Copre upload
accettati/rifiutati, guasti e status downstream, timeout, JSON errato, JWT
obbligatorio, quota IP, saturazione della tabella IP e body senza Content-Length.
## Percorso operativo di integrazione esterna

### Ambiente del chiamante e dati dimostrativi

Questa edizione verifica sinergia-api **1.9.0**, contratto `/v1/api`, sui
sorgenti correnti del 4 ottobre 2026. Versione del servizio, versione del
contratto HTTP ed edizione del manuale sono concetti distinti. Non esiste un
nuovo contratto `/v2` implicito in questo manuale.

Prerequisiti: curl, jq, un ambiente isolato concordato con l'operatore, TLS
configurato dal gateway dell'installazione, tenant locale, utente attivo e
profilo posseduto, entità pubblicata e permessi applicativi. Non avviare
automaticamente servizi sui database esistenti per seguire questi esempi.
La validazione dei file di documentazione non prova la disponibilità della rete.

BASE_URL deve includere il context path effettivo, ma non `/v1/api` e non lo
slash finale. Il default applicativo è `/sinergia-api`; porta predefinita 8090.
Proxy e port mapping possono cambiare l'origine. I percorsi delle schede
mantengono gli slash finali. Non assumere redirect o equivalenza fra percorsi.
L'URL sottostante è un dominio riservato agli esempi, non un host di produzione.

```sh
BASE_URL='https://api.example.invalid/sinergia-api'
TENANT='tenant-demo'
TOKEN='JWT_FITTIZIO_NON_VALIDO'
PROFILE_ID='650000000000000000000010'
ITEM_ID='650000000000000000000001'
ASSET_ID='650000000000000000000020'
```

Queste variabili rendono gli esempi autosufficienti dal punto di vista sintattico;
non sono valori da utilizzare su un servizio reale. In esercizio acquisire
password/token/API key tramite il secret store del chiamante. curl con header
in riga di comando può esporli nei processi e nel tracciamento della shell:
disattivare trace e usare un file di configurazione curl protetto o il client
HTTP dell'applicazione. Non registrare i corpi clinici o le credenziali.

**Configurazione fittizia esplicita:** `documentoDemo`, collection determinata
dall'installazione, campi `titolo` stringa e `stato` stringa, azione `SALVA`,
proprietà di riferimento `documentoCollegato`, contenuto asset con struttura
`data.sinergiaFileAsset.asset.assetList`. Non è una configurazione presente nei
database né uno schema universale. Non aggiungere questi campi a entità reali
senza verificarne la configurazione. Tutti gli ObjectId, nomi e testi sono fittizi.

### Flusso login, profilo, catalogo, ricerca, item e azione

Questo è il percorso concettuale completo. **Non è collaudato end-to-end**:
la verifica statica ha rilevato divergenze di inoltro verso Core, riportate
nelle singole schede. Interrompere il flusso al primo errore; non aggirare il
confine chiamando direttamente i servizi interni.

1. Eseguire il login locale. Il campo `tenant` del corpo non sostituisce
   `x-tenant-id`. La risposta contiene il JWT direttamente in `data`.
   I valori del comando seguente sono fittizi.

```sh
curl --request POST \
  "$BASE_URL/v1/api/authenticate/login/" \
  --header "x-tenant-id: $TENANT" \
  --header 'Content-Type: application/json' \
  --data-binary '{"username":"integrazione.demo","password":"PASSWORD_FITTIZIA"}' \
  --output login-demo.json
## Solo dopo aver verificato HTTP 200 e data stringa non vuota:
TOKEN="$(jq -er '.data | select(type == "string" and length > 0)' login-demo.json)"
```

2. Elencare i profili e scegliere un ID restituito, non uno calcolato. La
   richiesta stessa richiede già un profilo attivo risolvibile dall'Engine.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/" \
  --header "Authorization: Bearer $TOKEN" \
  --output profili-demo.json
## Forma illustrativa, adattare al campo ID effettivamente restituito:
PROFILE_ID="$(jq -er '.data[0].itemId' profili-demo.json)"
```

3. Selezionare il contesto nelle chiamate con `x-profile-id`. Il filtro verifica
   l'appartenenza dell'ID all'utente e ricava tenant/username/ruolo/gruppo dai
   record correnti, non da header arbitrari. Per persistere la preferenza esiste
   PUT currentlyUsed con header `jcrUUID`, ma il Core corrente richiede
   `itemId`: non considerare riuscita tale scrittura senza verifica. L'header
   di contesto non è prova della persistenza della preferenza.

4. Leggere catalogo e configurazione per ottenere nomi tecnici, campi e azioni.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/entities/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --output catalogo-demo.json
curl --request GET "$BASE_URL/v1/api/users/profiles/entities/config/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'entityTypes: documentoDemo' \
  --output configurazione-demo.json
```

5. Cercare, conservare gli ID restituiti e distinguere i due modelli di pagina.

```sh
curl --request POST "$BASE_URL/v1/api/users/profiles/entities/search/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'limit: 10' \
  --header 'orderBy: data.titolo' \
  --header 'type: ASC' \
  --header 'Content-Type: application/json' \
  --data-binary '{"entityList":["documentoDemo"],"filters":[{"fieldName":"data.stato","operationType":"EQ","logicalCondition":"AND","value":"BOZZA"}],"pageNumber":0,"pageSize":10,"sortOrder":{"fieldName":"data.titolo","direction":"ASC"},"searchType":"NORMAL"}' \
  --output ricerca-demo.json
## Eseguire solo con risposta coerente:
ITEM_ID="$(jq -er '.data[0].itemId' ricerca-demo.json)"
```

Il controller Engine corrente restituisce **una lista ItemDTO**: `data` atteso
è un array. SearchResults con `totalElements`, `totalPages`, `pageSize` e
`pageNumber` è un modello della persistenza interna; il legacy SearchDTO usa
`items`, `lastPage`, `searchId`. Non confonderli con il risultato della catena
corrente. Non è garantito un cursore né il totale nell'array. Se un motore
compatibile restituisce effettivamente `searchId`,
conservarlo per GET/DELETE paged e GET count, senza trasformarlo in itemId.
Se manca, non inventarlo e non promettere che ometterlo selezioni una ricerca
corrente. Nel Core corrente GET/DELETE paged e GET count non sono dichiarati.
POST richiede `collectionName` non inoltrato dall'API; i tre header limit,
orderBy, type non vengono trasformati automaticamente nel criterio nuovo.
Gli esempi espongono l'intento di contratto, non nascondono questo limite.
Il conteggio raw interno può differire dal numero di item autorizzati dopo il filtro ACE.
AND e OR nei mapper legacy non hanno necessariamente la semantica intuitiva:
usare filtri semplici verificati, non inventare gruppi booleani complessi.

6. Leggere l'item per ottenere il DTO con permessi e azioni, quindi inviare
   il modello corrente all'azione ammessa. Il Core richiede `itemId` e
   `collectionName`, mentre la lettura API inoltra `itemJCRUUID`: fermarsi se
   la lettura fallisce, non assemblare un item reale a partire dal solo esempio.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/items/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header "itemJcrUUID: $ITEM_ID" \
  --output item-demo.json
## Solo dopo validazione HTTP, dati e azione disponibile:
jq -e '.data' item-demo.json > modello-demo.json
curl --request POST "$BASE_URL/v1/api/users/profiles/items/actions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'actionName: SALVA' \
  --header 'Content-Type: application/json' \
  --data-binary @modello-demo.json
```

L'ultima chiamata è una **scrittura**, ammessa soltanto nel collaudo isolato
autorizzato. Il contenuto esatto non è definito dall'esempio. Per un nuovo item
ottenere il modello tramite GET `{entityType}/new/` e l'azione consentita;
la GET non persiste. L'API esterna non espone il parametro parentId delle API
gerarchiche interne. containerJcrUUID non è un'alternativa a parentId.

### File, versioni e ripristino

Creare localmente un file sintetico è innocuo; gli upload e le azioni remote no.
L'upload combinato è l'unico dei quattro metodi di upload con multipart
esplicitamente dichiarato e parti nominate nel controller.

```sh
printf 'Contenuto sintetico Sinergia\n' > demo.txt
curl --request POST "$BASE_URL/v1/api/users/profiles/items/assets/actions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'actionName: SALVA' \
  --form 'file=@demo.txt;type=text/plain' \
  --form-string 'dataItem={"entityName":"documentoDemo","data":{"titolo":"Documento sintetico","sinergiaFileAsset":{"asset":{"assetList":[]}}}}'
```

`dataItem` è un **campo testuale** contenente JSON. Non impostare manualmente
il boundary né usare una parte `application/json`: il controller lo converte
da String e richiede la struttura assetList esistente. Aggiunge il descrittore
del file e invia al servizio azione una stringa JSON: la compatibilità di questo
tipo con il downstream non è provata. L'upload precedente all'azione può
riuscire lasciando un temporaneo se il resto fallisce.

Le rotte `attachs/`, `assets/upload/` e `assets/update/version/` dichiarano
`@RequestBody MultipartFile`, senza binding di parte standard. Non è dimostrato
che `-F file=@...` funzioni lì; né inviare FileDTO JSON al confine è un contratto
supportato. Gli esempi nelle schede sono diagnostici e possono produrre 400/415
o errore tecnico. Il test esistente di upload del confine usa un controller
Probe con `@RequestParam("file")`, non dimostra quelle tre firme.

Dopo un upload/azione riusciti leggere `assets/` dell'item, ottenere ASSET_ID,
poi `versions/` dell'asset. Non usare l'ID del padre per il download.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/items/assets/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header "itemJcrUUID: $ITEM_ID"
curl --request GET "$BASE_URL/v1/api/users/profiles/items/versions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header "itemJcrUUID: $ASSET_ID"
curl --request GET "$BASE_URL/v1/api/users/profiles/items/files/download/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header "itemJcrUUID: $ASSET_ID" \
  --header 'version: 1.0' \
  --dump-header download-demo.headers \
  --output download-demo.bin
```

Core oggi usa itemId anziché itemJCRUUID e richiede version; il flusso non è certificato.
Verificare HTTP e Content-Type prima di utilizzare il binario. Il file di errore
JSON può essere salvato nello stesso output. Non fidarsi del nome in
Content-Disposition per creare percorsi arbitrari. Per più file usare
`files/download/multi/` e itemJcrUUIDList, stringa-lista con formato da
confermare nella distribuzione, non array JSON. Per ripristinare usare
PUT `assets/restore/version/`, version, assetJcrUUID e increaseType ammesso:
è mutativo, non un download. Le versioni riguardano gli asset, non tutte le
modifiche dell'item. Nessuna garanzia di rollback atomico o retry idempotente.

### Notifiche e riferimenti

Prima leggere count unread e pagina del profilo. Per marcare una notifica
inviare l'ID effettivo della notifica, non itemId o searchId.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/notifications/unreads/count/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID"
curl --request GET "$BASE_URL/v1/api/users/profiles/notifications/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'limit: 10' \
  --header 'offset: 0' \
  --header 'orderBy: creationDate' \
  --header 'type: DESC'
curl --request PUT "$BASE_URL/v1/api/users/profiles/notifications/reads/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'idUserProfileNotification: NOTIFICA_DEMO'
```

L'ultima chiamata modifica lo stato; reads/all modifica tutte le notifiche del
profilo, non la sola pagina. Campo e direzione di ordinamento sono ipotesi
illustrative da verificare sul servizio notifiche.

Per un riferimento, leggere la proprietà nella configurazione, cercare con
POST `reference/search/` e propertyName, selezionare un ID restituito. Un weak
reference può includere itemId, collectionName e tenantId: riusare la forma
restituita dal provider, non copiare solo label né assumere jcrUUID come ID
universale. Il tenant deve restare quello autorizzato. Filtri e valori disponibili
sono governati dai provider; non esiste un formato universale garantito per
ogni entità. Se search/searchId sono omessi al confine, il Core corrente può
rifiutare perché li richiede.
Inoltre Entity invia POST a `/search/weakReference`, mentre Engine dichiara GET:
anche quel passaggio richiede riallineamento, non un aggiramento dal chiamante.

### HL7 autenticato, ACK e diagnosi

Preparare un file con CR e un solo messaggio, senza framing MLLP. I dati
anagrafici seguenti sono sintetici. Il timestamp è esemplificativo.

```sh
printf '%s\r' \
  'MSH|^~\&|DEMO|LAB|SINERGIA|CSA|20261004120000||ADT^A01|DEMO-001|T|2.5' \
  'PID|1||DEMO-PAZIENTE^^^DEMO^MR||SINTETICO^ESEMPIO||20000101|U' \
  'PV1|1|I' > messaggio-demo.hl7
## Solo con ambiente isolato e consenso per l'esecuzione della regola:
curl --request POST "$BASE_URL/v1/api/hl7/postMessageHL7/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Content-Type: text/plain; charset=UTF-8' \
  --data-binary @messaggio-demo.hl7 \
  --output ack-demo.json
```

Alternativa **esclusiva** con credenziale provisionata e permesso esatto
`POST /v1/api/hl7/postMessageHL7/`:

```sh
API_KEY='CHIAVE_FITTIZIA_NON_VALIDA'
curl --request POST "$BASE_URL/v1/api/hl7/postMessageHL7/" \
  --header "X-API-Key: $API_KEY" \
  --header 'Content-Type: text/plain; charset=UTF-8' \
  --data-binary @messaggio-demo.hl7 \
  --output ack-demo.json
```

Non aggiungere Bearer, keyApi o KeySession. L'API key non viene ottenuta con login,
né può leggere i profili o cambiare il proprio profilo vincolato.
Gli identificativi MSH-3/MSH-4 e l'IP non provano l'identità.

Con HTTP 200 estrarre `data` come stringa ACK ER7, interpretare MSA-1 e
correlare MSA-2 con `DEMO-001`. AA significa che la regola ha restituito
Boolean true; AE può rappresentare un errore dopo effetti già prodotti;
AR è rifiuto semantico del messaggio interpretabile. Non ritrasmettere
automaticamente AE, timeout o risposte perse: non c'è deduplicazione persistente
garantita per control ID. Parse non valido restituisce 400 senza ACK inventato.
Il trasporto REST è autenticato; il listener MLLP non autenticato è disabilitato
e non è un'alternativa utilizzabile.

### Lettura degli esiti ed errori

ResultResponse ha due campi Object, `message` e `data`, senza campo universale
success. message può essere null, testo o struttura multilingua; data può essere
stringa JWT/ACK/Base64, booleano, numero, lista, oggetto o null. Il tipo va
interpretato secondo la scheda. Gli esempi di risposta indicano **forme
illustrative**, non gli esatti campi di ogni entità/DTO installato.

```json
{"message":null,"data":true}
```

```json
{"message":"IDENTITY_HEADER_MISMATCH","data":null}
```

HTTP 200 prova solo l'esito HTTP: data=false, esito regola negativo o ACK AE/AR
richiedono gestione applicativa. Gli errori sanitizzati del trasporto mantengono
status 4xx/5xx con `DOWNSTREAM_HTTP_<status>`, senza corpo, URL o header interni.
Gli errori dominio locali sono gestiti da BaseException e libreria condivisa;
non è corretto promettere la stessa forma testuale o sanitizzazione per
qualsiasi eccezione tecnica locale. Non mostrare stack o payload sensibili al
destinatario finale.

400 indica binding/corpo/header invalidi; 401 credenziale assente/errata/scaduta;
403 identità/profilo/tenant/header discordanti o permesso negato; 405 metodo non
supportato; 408 lettura richiesta in timeout se intercettata; 413 corpo/file/HL7
troppo grande; 415 media type non supportato; 429 quota locale; 502 risposta
downstream illeggibile/redirect; 503 indisponibilità o capacità; 504 timeout
identità/trasporto. Un file nullo può produrre 404 e un errore tecnico locale
500. Sono casi pertinenti, non errori garantiti indistintamente da ogni funzione.
Le schede distinguono le risposte; un metodo sbagliato non è una normale
risposta di successo della funzione.

I limiti predefiniti sono 12 MiB corpo (incluso overhead multipart), 10 MiB file,
256 KiB messaggio HL7 UTF-8, 120 richieste/minuto per indirizzo socket e istanza,
10.000 indirizzi tracciati, 16 richieste concorrenti. Gli header Tomcat sono
limitati a 16 KiB: evitare liste enormi negli header. Connessione Tomcat 20 s;
trasporto applicativo 3 s connect/30 s read; identità 3 s connect/10 s read.
Le proprietà sono configurabili e vanno confermate sull'ambiente.

Retry-After è 60 secondi per 429 e 1 secondo per capacità locale 503; non è
garantito per ogni indisponibilità e non è una promessa di successo al tentativo
successivo. Il limite usa IP socket, ignora X-Forwarded-For arbitrario ed è
per istanza: **non è quota distribuita per cliente**. Un proxy può aggregare
client e repliche separano i contatori.

Il trasporto effettua un solo tentativo. Per consultazioni valutare retry
limitati con backoff e jitter, rispettando Retry-After. GET new può calcolare
regole: non assumere assenza assoluta di effetti dal solo verbo. Per azioni,
regole, upload, restore, cancellazioni e HL7 fermarsi e verificare lo stato
prima di riprovare; timeout o risposta persa non implicano mancata esecuzione.
Non esiste una garanzia generale di idempotenza né un header Idempotency-Key
supportato documentabile. Non ritentare 400/401/403/415 senza correggere la causa.

### Swagger e manutenzione documentale

Importare la specifica scaricabile in Swagger Editor/UI o in un client OpenAPI.
Per Bearer, Authorize richiede il solo token, non il prefisso Bearer; per
IntegrationKey la chiave completa. Scegliere una sola credenziale ed eliminare
l'altra dall'autorizzazione. Configurare baseUrl con l'origine/context path reali.
Non utilizzare Try it out per collaudi mutativi su dati esistenti.

Nel runtime il profilo dev abilita Swagger UI, prod la disabilita.
Le rotte documentali sono GET `/v3/api-docs`, `/v3/api-docs.yaml`,
`/swagger-ui/index.html` e `/swagger-ui.html`, relative al context path.
La security le consente senza Bearer; disabilitare la UI in prod non implica
disabilitare `/v3/api-docs`. Pubblicazione Internet, gateway, TLS e accessi alle
pagine documentali devono essere configurati dall'operatore, non sono stati
implementati o verificati da questo lavoro.

La specifica scaricabile corregge le alternative di sicurezza **per operazione**.
Il generatore runtime conserva una dichiarazione globale Bearer/API key e una
lista ampia di errori: può differire dal file editoriale. Non sono stati modificati
SwaggerConfig, servizi o filtri per eliminare le divergenze.

Il PDF è testo ricercabile con font incorporati, indice paginato e segnalibri;
Markdown e HTML contengono lo stesso contenuto. Il rapporto separato distingue
verifiche statiche, controlli eseguiti offline ed esempi mai inviati ai servizi.
Non è un manuale delle API interne, dell'Admin o del Client.

## Catalogo — Autenticazione


### userLogin_1 — Autenticare l'utente con credenziali locali

**Metodo e percorso:** `POST /v1/api/authenticate/login/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Restituisce in data la stringa JWT, non un oggetto accessToken. Richiede utente attivo, tenant corrispondente e almeno un profilo attivo posseduto. Il controllo passa dall'Engine, non dalle sessioni legacy del Core.

**Primo hop verificato:** Engine identità; nessuna chiamata applicativa Core.

**Prerequisiti e permessi:** credenziali locali e tenant, utente/profilo corrente attivi. Nessun JWT richiesto.

**Autenticazione:** login pubblico.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant del login; nel logout deve coincidere con il realm del JWT. Esempio: `tenant-demo` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "username": "integrazione.demo",
  "password": "PASSWORD_FITTIZIA"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/authenticate/login/" \
  --header 'Accept: application/json' \
  --header 'x-tenant-id: tenant-demo' \
  --header 'Content-Type: application/json' \
  --data-binary '{"username": "integrazione.demo", "password": "PASSWORD_FITTIZIA"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": "JWT_FITTIZIO_NON_VALIDO"
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### userLogin — Controllare il JWT presentato senza rinnovarlo

**Metodo e percorso:** `POST /v1/api/authenticate/login/token/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è lo stesso JWT ricevuto. Non cambia exp, non crea un refresh token e non prolunga la sessione. L'identità viene comunque risolta nuovamente.

**Primo hop verificato:** Engine identità; nessuna chiamata applicativa Core.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/authenticate/login/token/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": "JWT_FITTIZIO_NON_VALIDO"
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### userLogout — Richiedere il logout con credenziali

**Metodo e percorso:** `PUT /v1/api/authenticate/logout/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è un booleano del servizio legacy delle sessioni. Non è una revoca crittografica del JWT locale; se la sessione legacy non esiste può fallire. Eliminare il token dal chiamante, anche quando non è possibile chiudere la sessione. Non inviare credenziali di un altro utente.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant del login; nel logout deve coincidere con il realm del JWT. Esempio: `tenant-demo` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "username": "integrazione.demo",
  "password": "PASSWORD_FITTIZIA"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/authenticate/logout/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'x-tenant-id: tenant-demo' \
  --header 'Content-Type: application/json' \
  --data-binary '{"username": "integrazione.demo", "password": "PASSWORD_FITTIZIA"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### userLogoutByToken — Richiedere il logout della sessione tramite token

**Metodo e percorso:** `PUT /v1/api/authenticate/logout/token/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è un booleano atteso dal Core: la PUT esterna è delegata a POST nel Core e poi PUT nello user manager. Il servizio legacy cerca una sessione online e può fallire se non esiste. Il login locale diretto all'Engine non dimostra creazione di tale sessione. Anche un esito true non garantisce revoca del JWT.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/authenticate/logout/token/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### userPasswordChange — Cambiare la password dell'identità corrente

**Metodo e percorso:** `PUT /v1/api/authenticate/password/change/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è booleano. Lo user manager locale usa l'username autenticato propagato, non quello nel corpo. oldPassword e newPassword sono letti; passwordOld/passwordNew sono alias dei medesimi valori. confirmPassword non è confrontato dal ramo locale: verificare l'uguaglianza nel chiamante. Nessuna revoca JWT è garantita dal cambio password.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "oldPassword": "VECCHIA_PASSWORD_FITTIZIA",
  "newPassword": "NUOVA_PASSWORD_FITTIZIA",
  "confirmPassword": "NUOVA_PASSWORD_FITTIZIA"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/authenticate/password/change/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'Content-Type: application/json' \
  --data-binary '{"oldPassword": "VECCHIA_PASSWORD_FITTIZIA", "newPassword": "NUOVA_PASSWORD_FITTIZIA", "confirmPassword": "NUOVA_PASSWORD_FITTIZIA"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


## Catalogo — Profili e cataloghi


### getUserProfilesByIdUserAndActive — Elencare i profili dell'utente corrente

**Metodo e percorso:** `GET /v1/api/users/profiles/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è una lista dinamica di profili. Conservare gli ID restituiti, non assumere ID numerici SQL. L'utente deve già possedere un profilo risolvibile, anche per questa chiamata.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "itemId": "650000000000000000000010",
      "name": "Profilo demo"
    }
  ]
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getUserProfileByIdUserAndCurrentlyUsed — Leggere il profilo attualmente utilizzato

**Metodo e percorso:** `GET /v1/api/users/profiles/currentlyUsed/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data descrive il profilo corrente. Senza x-profile-id il confine risolve il predefinito sull'Engine; un header seleziona il contesto della richiesta, non dimostra che la preferenza persistita sia cambiata.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/currentlyUsed/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000010",
    "name": "Profilo demo"
  }
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveUserProfileCurrentlyUsedByIdUser — Memorizzare il profilo utilizzato

**Metodo e percorso:** `PUT /v1/api/users/profiles/currentlyUsed/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** jcrUUID è il profilo destinatario, diverso dal x-profile-id di contesto. Entrambi devono appartenere all'utente. data è riletto dopo la scrittura. Divergenza: il Core richiede itemId mentre l'API inoltra jcrUUID; non dare per riuscita la persistenza. Per il contesto usare x-profile-id.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000010` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/currentlyUsed/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'jcrUUID: 650000000000000000000010'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000010"
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getEntities — Consultare il catalogo delle entità del profilo

**Metodo e percorso:** `GET /v1/api/users/profiles/entities/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il catalogo configurato e autorizzato. Il nome tecnico entityType va ottenuto qui; etichette visibili e nomi di collection non sono sinonimi. Una lista vuota non autorizza a usare direttamente una rotta interna.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/entities/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "name": "documentoDemo",
      "label": "Documenti demo"
    }
  ]
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getUserProfileEntitiesConfig — Leggere configurazioni di entità

**Metodo e percorso:** `GET /v1/api/users/profiles/entities/config/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data descrive campi, tipi, contenuti, azioni e permessi correnti. entityTypes è una stringa-lista separata da virgole dal Core, non un array HTTP automatico. data è una lista di configurazioni arricchite. La configurazione governa i successivi corpi dinamici.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `entityTypes` | header | sì | string | Nomi tecnici separati da virgole nel Core; esempio con un solo nome. Esempio: `documentoDemo` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/entities/config/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'entityTypes: documentoDemo'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "name": "documentoDemo",
      "properties": []
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getWidgetsConfigs — Leggere configurazioni dei widget

**Metodo e percorso:** `GET /v1/api/users/profiles/entities/config/widgets/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data contiene definizioni dinamiche dei widget disponibili. Non è un elenco di item né una garanzia che tutte le risorse contenute siano leggibili dal profilo.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/entities/config/widgets/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": []
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### findPagedItemsByFilters — Avviare una ricerca di item

**Metodo e percorso:** `POST /v1/api/users/profiles/entities/search/paged/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Il corpo viene delegato senza conversione dall'API. Il criterio illustrato usa SearchCriteriaDTO del nuovo Engine: entityList, filters, pageNumber, pageSize e sortOrder. Il controller Engine corrente restituisce List<ItemDTO>: data atteso è un array, non un envelope paginato. SearchResults con totali è usato nella persistenza interna; SearchDTO legacy con items/lastPage/searchId è un altro modello, non una promessa di questa catena. Il Core corrente richiede collectionName, che questa API non inoltra: flusso da riallineare, non una query collaudata.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. Esempio: `10` |
| `orderBy` | header | sì | string | Nome tecnico del campo ordinabile supportato a valle. Esempio: `data.titolo` |
| `type` | header | sì | string | Direzione di ordinamento testuale (ASC nella configurazione demo); non è entityType. Esempio: `ASC` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "entityList": [
    "documentoDemo"
  ],
  "filters": [
    {
      "fieldName": "data.stato",
      "operationType": "EQ",
      "logicalCondition": "AND",
      "value": "BOZZA"
    }
  ],
  "pageNumber": 0,
  "pageSize": 10,
  "sortOrder": {
    "fieldName": "data.titolo",
    "direction": "ASC"
  },
  "searchType": "NORMAL"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/entities/search/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'limit: 10' \
  --header 'orderBy: data.titolo' \
  --header 'type: ASC' \
  --header 'Content-Type: application/json' \
  --data-binary '{"entityList": ["documentoDemo"], "filters": [{"fieldName": "data.stato", "operationType": "EQ", "logicalCondition": "AND", "value": "BOZZA"}], "pageNumber": 0, "pageSize": 10, "sortOrder": {"fieldName": "data.titolo", "direction": "ASC"}, "searchType": "NORMAL"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "itemId": "650000000000000000000001",
      "entityName": "documentoDemo",
      "data": {
        "titolo": "Documento sintetico",
        "stato": "BOZZA"
      }
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteQuery — Liberare una ricerca legacy

**Metodo e percorso:** `DELETE /v1/api/users/profiles/entities/search/paged/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è l'esito dinamico della liberazione della query, non elimina item. searchId obbligatorio identifica la ricerca già restituita. La rotta DELETE non è dichiarata dal Core corrente (solo POST su quel percorso): possibile 405 a valle.

**Primo hop verificato:** Metodo non dichiarato dal Core (dichiarato: POST).

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `searchId` | header | sì | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. Esempio: `RICERCA_FITTIZIA` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/entities/search/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'searchId: RICERCA_FITTIZIA'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `405` — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getPage — Richiedere la pagina successiva di una ricerca legacy

**Metodo e percorso:** `GET /v1/api/users/profiles/entities/search/paged/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** searchId è facoltativo al confine ma va conservato e inviato se il motore lo restituisce. Non inventarlo a partire dall'ID di un item. La rotta GET non è dichiarata dal Core corrente (solo POST): possibile 405 a valle. Il nuovo Engine usa pagina esplicita nel corpo, non un cursore garantito.

**Primo hop verificato:** Metodo non dichiarato dal Core (dichiarato: POST).

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. Esempio: `RICERCA_FITTIZIA` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/entities/search/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "items": [],
    "lastPage": true,
    "searchId": "RICERCA_FITTIZIA"
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `405` — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getCount — Contare i risultati della ricerca legacy

**Metodo e percorso:** `GET /v1/api/users/profiles/entities/search/count/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il conteggio atteso. searchId omesso non equivale a un conteggio globale garantito. La costante count delega allo stesso percorso paged con GET, ma Core vi dichiara solo POST: possibile 405. Il nuovo Engine restituisce una lista, non espone totalElements in questa catena. Un conteggio raw interno può precedere il post-filtro ACE sugli item.

**Primo hop verificato:** Metodo non dichiarato dal Core (dichiarato: POST).

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. Esempio: `RICERCA_FITTIZIA` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/entities/search/count/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": 1
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `405` — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getUserProfileNotificationsUnread — Contare le notifiche non lette

**Metodo e percorso:** `GET /v1/api/users/profiles/notifications/unreads/count/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è un intero del profilo corrente; non il totale di altri profili. L'identità valida non assicura che il mapping notifiche downstream sia stato configurato nell'installazione.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/notifications/unreads/count/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": 2
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getAllPagedUserProfileNotificationsItemsByUserProfile — Leggere una pagina di notifiche

**Metodo e percorso:** `GET /v1/api/users/profiles/notifications/paged/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data contiene la pagina dinamica. offset è l'offset richiesto dal servizio notifiche, non searchId. Ordinamento e nomi di campo devono essere supportati a valle. La lettura non marca automaticamente come lette.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. Esempio: `10` |
| `offset` | header | sì | string | Offset numerico testuale; non è un cursore searchId. Esempio: `0` |
| `orderBy` | header | sì | string | Nome tecnico del campo ordinabile supportato a valle. Esempio: `data.titolo` |
| `type` | header | sì | string | Direzione di ordinamento testuale (ASC nella configurazione demo); non è entityType. Esempio: `ASC` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/notifications/paged/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'limit: 10' \
  --header 'offset: 0' \
  --header 'orderBy: data.titolo' \
  --header 'type: ASC'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "items": [
      {
        "id": "NOTIFICA_DEMO",
        "text": "Notifica sintetica"
      }
    ]
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveReadUserProfileNotification — Marcare una notifica come letta

**Metodo e percorso:** `PUT /v1/api/users/profiles/notifications/reads/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. Usare idUserProfileNotification ottenuto dalla lista del profilo, mai un ID di item. Modifica lo stato della notifica selezionata.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `idUserProfileNotification` | header | sì | string | ID della notifica del profilo restituito dalla pagina notifiche. Esempio: `NOTIFICA_DEMO` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/notifications/reads/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'idUserProfileNotification: NOTIFICA_DEMO'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveReadAllUserProfileNotification — Marcare tutte le notifiche del profilo come lette

**Metodo e percorso:** `PUT /v1/api/users/profiles/notifications/reads/all/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. La scrittura interessa tutte le notifiche del profilo corrente, non soltanto la pagina appena letta.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT; X-API-Key non ammessa.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/notifications/reads/all/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


## Catalogo — Item e contenuti


### getItemByJcrUUID — Leggere un item con dati, azioni e permessi

**Metodo e percorso:** `GET /v1/api/users/profiles/items/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il DTO filtrato dell'item, non il documento Mongo grezzo. Usare l'ID restituito dalla ricerca. Il Core richiede itemId e collectionName, mentre API inoltra itemJCRUUID: integrazione non allineata.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000001",
    "entityName": "documentoDemo",
    "data": {
      "titolo": "Documento sintetico",
      "stato": "BOZZA"
    }
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getNewItemActionsPermissions — Ottenere un modello iniziale per un nuovo item

**Metodo e percorso:** `GET /v1/api/users/profiles/items/{entityType}/new/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il modello con valori iniziali e permessi: questa GET non salva l'item. containerJcrUUID è contesto workflow, non cartella padre. È obbligatorio al confine, ma a valle si chiama containerId ed è facoltativo. Non è esposto parentId dalla API esterna. Gli header di origine sono metadati opzionali e non autorizzano la creazione.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `entityType` | path | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. Esempio: `documentoDemo` |
| `containerJcrUUID` | header | sì | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. Esempio: `CONTAINER_DEMO` |
| `jcrUUIDOrigin` | header | no | string | ID di origine opzionale del modello nuovo; non autorizza accessi. Esempio: `650000000000000000000002` |
| `textOrigin` | header | no | string | Testo di origine opzionale; non è un riferimento autenticato. Esempio: `Origine demo` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/documentoDemo/new/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'containerJcrUUID: CONTAINER_DEMO'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "entityName": "documentoDemo",
    "data": {
      "titolo": "",
      "stato": "BOZZA"
    }
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getItemVersions — Elencare le versioni dell'asset

**Metodo e percorso:** `GET /v1/api/users/profiles/items/versions/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il catalogo delle versioni. Non promette il versionamento di ogni item applicativo. Usare gli identificatori versione restituiti, non numeri inventati; il parametro esterno itemJcrUUID indica qui l'asset.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/versions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "version": "1.0",
      "name": "demo.txt"
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### runActionOnItem — Eseguire un'azione ammessa sull'item

**Metodo e percorso:** `POST /v1/api/users/profiles/items/actions/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il risultato dinamico dell'azione. Il corpo deve derivare dal modello letto e conservare ID, metadati e campi richiesti. actionName deve essere presente fra le azioni autorizzate nella configurazione corrente; il nome SALVA è solo l'ipotesi della configurazione demo. Le regole possono sostituire il built-in, scrivere o avviare workflow. Nessuna idempotenza implicita.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: containerId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. Esempio: `CONTAINER_DEMO` |
| `actionName` | header | sì | string | Nome esatto dell'azione già configurata e ammessa per il profilo/item. Esempio: `SALVA` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "itemId": "650000000000000000000001",
  "entityName": "documentoDemo",
  "data": {
    "titolo": "Documento sintetico",
    "stato": "BOZZA"
  }
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/actions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'actionName: SALVA' \
  --header 'Content-Type: application/json' \
  --data-binary '{"itemId": "650000000000000000000001", "entityName": "documentoDemo", "data": {"titolo": "Documento sintetico", "stato": "BOZZA"}}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000001",
    "entityName": "documentoDemo",
    "data": {
      "titolo": "Documento sintetico",
      "stato": "BOZZA"
    }
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getAllItemHistories — Consultare lo storico dell'item

**Metodo e percorso:** `GET /v1/api/users/profiles/items/histories/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è lo storico dinamico. search è una stringa facoltativa inoltrata come filtro, non un oggetto query standard. Il Core corrente la richiede: facoltatività al confine non significa facoltatività end-to-end. La lettura non ripristina una versione né un workflow.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: search.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `search` | header | no | string | Filtro testuale facoltativo qui; sintassi definita dal servizio downstream. Esempio: `demo` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/histories/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": []
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getAllItemNotesAttachs — Leggere note e allegati associati

**Metodo e percorso:** `GET /v1/api/users/profiles/items/notesAttachs/all/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è la lista dinamica richiesta; note e attachment sono booleani obbligatori indipendenti. true/false devono essere valori HTTP convertibili in Boolean. Non restituisce automaticamente i file binari.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `note` | header | sì | boolean | Booleano: includere le note nella lettura. Esempio: `True` |
| `attachment` | header | sì | boolean | Booleano: includere gli allegati nella lettura. Esempio: `True` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/notesAttachs/all/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'note: true' \
  --header 'attachment: true'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "notes": [],
    "attachments": []
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### createItemNote — Creare e associare una nota

**Metodo e percorso:** `POST /v1/api/users/profiles/items/notes/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano dell'adapter API, non ID della nota. Il modello Engine della nota usa text; altri campi dipendono dalla configurazione. Rileggere le associazioni per ottenere l'ID della nota. Il Core richiede itemId e collectionName non inoltrati con quei nomi.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "text": "Nota sintetica di integrazione"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/notes/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'Content-Type: application/json' \
  --data-binary '{"text": "Nota sintetica di integrazione"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### updateItemNote — Aggiornare una nota associata

**Metodo e percorso:** `PUT /v1/api/users/profiles/items/notes/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. jcrUUID identifica la nota, itemJcrUUID l'item padre. Non scambiare i due. Riutilizzare il modello della nota corrente. A valle i nomi sono noteId e itemId con collectionName: disallineamento.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000040` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "text": "Nota sintetica aggiornata"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/items/notes/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'jcrUUID: 650000000000000000000040' \
  --header 'Content-Type: application/json' \
  --data-binary '{"text": "Nota sintetica aggiornata"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemNote — Rimuovere l'associazione della nota

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/notes/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. La semantica richiesta è rimozione della relazione; non presumere cancellazione globale della nota se condivisa. A valle gli header noteId/itemId/collectionName non coincidono.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000040` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/notes/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'jcrUUID: 650000000000000000000040'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveItemAttach — Caricare un allegato associato all'item

**Metodo e percorso:** `POST /v1/api/users/profiles/items/attachs/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano, non contenuto binario. Divergenza: il controller dichiara @RequestBody MultipartFile, non @RequestPart. Non esiste un binding multipart standard dimostrato per questa rotta. L'esempio -F è solo diagnostico, non una ricetta di upload funzionante. Il servizio converte il file in FileDTO per il Core se il binding riesce.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `multipart/form-data`. Contratto upload ambiguo: @RequestBody MultipartFile. Il media type descrive l'intento, non un binding standard funzionante. Il cURL è diagnostico. Non sostituire implicitamente con @RequestPart.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/attachs/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --form 'file=@demo.txt;type=text/plain'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemAttach — Rimuovere un allegato dall'item

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/attachs/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. jcrUUID è l'allegato ottenuto dalle associazioni, non il nome del file. Il Core usa attachmentId/itemId/collectionName: l'inoltro API corrente non è allineato.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/attachs/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'jcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getAllItemTags — Elencare i tag associati

**Metodo e percorso:** `GET /v1/api/users/profiles/items/tags/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è lista di tag con ID utilizzabili nelle associazioni. Un tag è una risorsa tecnica, non necessariamente un'entità configurabile autonoma. Il Core richiede itemId.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/tags/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "itemId": "650000000000000000000030",
      "name": "DEMO"
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### associateItemTag — Associare un tag esistente

**Metodo e percorso:** `PUT /v1/api/users/profiles/items/tags/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. tagJcrUUID identifica un tag esistente; non è testo libero. Richiede autorizzazioni di scrittura e campo tag. A valle tagId/itemId non coincidono con gli header API.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `tagJcrUUID` | header | sì | string | ID del tag esistente restituito dalla lista tag. Esempio: `650000000000000000000030` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/items/tags/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'tagJcrUUID: 650000000000000000000030'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveItemTag — Creare un tag e associarlo

**Metodo e percorso:** `POST /v1/api/users/profiles/items/tags/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano: il testo è nell'header tag, non in JSON. Rileggere la lista per l'ID. Retry non controllati possono creare risorse duplicate. Il Core richiede itemId; collectionName è facoltativo a valle.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `tag` | header | sì | string | Testo del tag da creare; non ID di un tag esistente. Esempio: `DEMO` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/tags/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'tag: DEMO'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemTag — Rimuovere l'associazione con un tag

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/tags/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è l'esito dinamico della rimozione. Non promette cancellazione globale del tag. Il Core richiede tagId/itemId.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `tagJcrUUID` | header | sì | string | ID del tag esistente restituito dalla lista tag. Esempio: `650000000000000000000030` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/tags/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'tagJcrUUID: 650000000000000000000030'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getItemWorkflowImage — Leggere l'immagine del workflow

**Metodo e percorso:** `GET /v1/api/users/profiles/items/workflow/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data contiene byte[] serializzato in JSON, tipicamente stringa Base64 con Jackson. Questa rotta non restituisce direttamente image/png né un download octet-stream. Richiede workflow associato all'item; il Core richiede itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/workflow/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": "SU1NQUdJTkVfREVNTw=="
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### findItemsReferenceByFilters — Cercare item utilizzabili in un riferimento

**Metodo e percorso:** `POST /v1/api/users/profiles/items/reference/search/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dipende dalla proprietà di riferimento e dai filtri. entityType e propertyName identificano l'entità/proprietà configurate, non la collection arbitraria. filters è il corpo dinamico. search e searchId sono opzionali qui ma obbligatori nel Core; limit è inoltrato dall'API ma non consumato dal controller Core corrente. Secondo hop: Entity invia POST /search/weakReference mentre Engine dichiara GET; filters e searchKey non sono parametri del controller Engine corrente.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Parametri facoltativi al confine ma richiesti dal Core: searchId, search.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. Esempio: `10` |
| `entityType` | header | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. Esempio: `documentoDemo` |
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. Esempio: `RICERCA_FITTIZIA` |
| `search` | header | no | string | Filtro testuale facoltativo qui; sintassi definita dal servizio downstream. Esempio: `demo` |
| `propertyName` | header | sì | string | Nome tecnico della proprietà di riferimento nella configurazione dell'entità. Esempio: `documentoCollegato` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "entityList": [
    "documentoDemo"
  ],
  "filters": [
    {
      "fieldName": "data.stato",
      "operationType": "EQ",
      "logicalCondition": "AND",
      "value": "BOZZA"
    }
  ],
  "pageNumber": 0,
  "pageSize": 10,
  "sortOrder": {
    "fieldName": "data.titolo",
    "direction": "ASC"
  },
  "searchType": "NORMAL"
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/reference/search/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'limit: 10' \
  --header 'entityType: documentoDemo' \
  --header 'propertyName: documentoCollegato' \
  --header 'Content-Type: application/json' \
  --data-binary '{"entityList": ["documentoDemo"], "filters": [{"fieldName": "data.stato", "operationType": "EQ", "logicalCondition": "AND", "value": "BOZZA"}], "pageNumber": 0, "pageSize": 10, "sortOrder": {"fieldName": "data.titolo", "direction": "ASC"}, "searchType": "NORMAL"}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "itemId": "650000000000000000000002",
      "label": "Riferimento demo"
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### findAvailableValuesByFilters — Leggere valori disponibili per proprietà

**Metodo e percorso:** `GET /v1/api/users/profiles/items/properties/available/values/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dipende dai provider configurati per le proprietà. propertyNameList è separata da virgole dal controller Engine. itemJcrUUID omesso indica contesto nuovo solo se supportato a valle. Non sono valori universalmente enumerabili. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | no | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `entityType` | header | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. Esempio: `documentoDemo` |
| `propertyNameList` | header | sì | string | Nomi tecnici separati da virgole nel controller Engine; esempio con un solo nome. Esempio: `stato` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/properties/available/values/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'entityType: documentoDemo' \
  --header 'propertyNameList: stato'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "stato": [
      "BOZZA",
      "APPROVATO"
    ]
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### lockAsset — Bloccare un asset per la lavorazione

**Metodo e percorso:** `PUT /v1/api/users/profiles/items/assets/lock/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è l'esito dinamico del lock. jcrUUID è ID asset, non ID item padre. Il lock non estende JWT e non equivale a una transazione. Core richiede itemId e collectionName anziché jcrUUID.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/items/assets/lock/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'jcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### unlockAsset — Rilasciare il blocco dell'asset

**Metodo e percorso:** `PUT /v1/api/users/profiles/items/assets/unlock/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è esito dinamico. Richiede identità autorizzata al rilascio; non forza il lock di un altro utente. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/items/assets/unlock/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'jcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### uploadFile — Caricare un file temporaneo

**Metodo e percorso:** `POST /v1/api/users/profiles/items/assets/upload/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il descrittore dinamico del file temporaneo, da riusare nell'azione di salvataggio, non il file binario. @RequestBody MultipartFile non dimostra binding multipart standard: esempio diagnostico non garantito, come per gli allegati.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `multipart/form-data`. Contratto upload ambiguo: @RequestBody MultipartFile. Il media type descrive l'intento, non un binding standard funzionante. Il cURL è diagnostico. Non sostituire implicitamente con @RequestPart.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/assets/upload/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --form 'file=@demo.txt;type=text/plain'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000020",
    "name": "demo",
    "extension": "txt"
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### uploadFileAndRunAction — Caricare un file ed eseguire un'azione

**Metodo e percorso:** `POST /v1/api/users/profiles/items/assets/actions/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Multipart esplicito: file è la parte binaria; dataItem è un campo testuale contenente JSON, non una parte application/json. Deve contenere data.sinergiaFileAsset.asset.assetList come array: il controller aggiunge il descrittore del file e delega l'azione. data è il risultato dinamico dell'azione. Upload e azione non sono una transazione atomica; un errore può lasciare un file temporaneo.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. Esempio: `CONTAINER_DEMO` |
| `actionName` | header | sì | string | Nome esatto dell'azione già configurata e ammessa per il profilo/item. Esempio: `SALVA` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `multipart/form-data`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "itemId": "650000000000000000000001",
  "entityName": "documentoDemo",
  "data": {
    "titolo": "Documento sintetico",
    "sinergiaFileAsset": {
      "asset": {
        "assetList": []
      }
    }
  }
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/assets/actions/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'actionName: SALVA' \
  --form 'file=@demo.txt;type=text/plain' \
  --form-string 'dataItem={"itemId": "650000000000000000000001", "entityName": "documentoDemo", "data": {"titolo": "Documento sintetico", "sinergiaFileAsset": {"asset": {"assetList": []}}}}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "itemId": "650000000000000000000001",
    "entityName": "documentoDemo",
    "data": {
      "titolo": "Documento sintetico",
      "stato": "BOZZA"
    }
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### downloadFile — Scaricare un file o una sua versione

**Metodo e percorso:** `GET /v1/api/users/profiles/items/files/download/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Il corpo di successo è binario, non ResultResponse. itemJcrUUID identifica l'asset; version omesso richiede la versione di default downstream. Content-Disposition propone nome ed estensione; il chiamante deve sanificare il nome prima di scriverlo su disco. Core richiede itemId invece di itemJCRUUID e version obbligatoria.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: version.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000020` |
| `version` | header | no | string | Identificatore testuale di versione restituito dall'elenco versioni. Esempio: `1.0` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/files/download/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/octet-stream' \
  --header 'itemJcrUUID: 650000000000000000000020' \
  --header 'version: 1.0' \
  --dump-header risposta-file.headers \
  --output demo.bin
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```http
HTTP/1.1 200 OK
Content-Type: application/octet-stream
Content-Disposition: attachment; filename=demo.bin
Content-Length: 4

<4 byte binari, non JSON>
```

Non passare il file a jq. Conservare separatamente status/header e binario. Un errore può invece avere corpo JSON; non usare ciecamente il file salvato.

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `404` — File non disponibile: il controller solleva NotFoundException se il FileDTO è nullo/non utilizzabile.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### downloadMultiFile — Scaricare più file in un archivio

**Metodo e percorso:** `GET /v1/api/users/profiles/items/files/download/multi/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Il successo è binario con Content-Disposition, non lista JSON. Il tipo octet-stream non garantisce MIME ZIP anche se l'implementazione può produrre un archivio. itemJcrUUIDList è una stringa-lista; Nel primo hop il nome itemJCRUUIDList coincide ignorando maiuscole. Entity inoltra query entityId mentre Engine richiede entityIds come List<String>: disallineamento nel secondo hop. Il contratto di lista esterno non è collaudato, esempio con un solo ID.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUIDList` | header | sì | string | Stringa-lista degli ID asset; esempio con un solo ID. Separatore da verificare. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/files/download/multi/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/octet-stream' \
  --header 'itemJcrUUIDList: 650000000000000000000020' \
  --dump-header risposta-file.headers \
  --output archivio-demo.bin
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```http
HTTP/1.1 200 OK
Content-Type: application/octet-stream
Content-Disposition: attachment; filename=demo.bin
Content-Length: 4

<4 byte binari, non JSON>
```

Non passare il file a jq. Conservare separatamente status/header e binario. Un errore può invece avere corpo JSON; non usare ciecamente il file salvato.

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `404` — File non disponibile: il controller solleva NotFoundException se il FileDTO è nullo/non utilizzabile.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemAsset — Rimuovere un asset associato

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/assets/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. itemJcrUUID è padre e assetJcrUUID è asset. La cancellazione è distruttiva e può eliminare il file associato: non confonderla con unlock. Core usa itemId/assetId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/assets/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'assetJcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemAssetsMulti — Rimuovere più asset associati

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/assets/multi/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data booleano. assetJcrUUIDList è stringa-lista, non array JSON. Nessuna atomicità o rollback multi-file dichiarati. Core usa itemId/assetIdList/collectionName; esempio con un solo ID.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetIdList, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `assetJcrUUIDList` | header | sì | string | Stringa-lista di asset associati; esempio con un solo ID. Separatore da verificare. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/assets/multi/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'assetJcrUUIDList: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemAssetVersion — Eliminare una versione di asset

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/assets/version/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico. version deve provenire dal catalogo dell'asset. Operazione distruttiva: non eseguire in Swagger su dati reali. Core richiede assetId invece di assetJcrUUID.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `version` | header | sì | string | Identificatore testuale di versione restituito dall'elenco versioni. Esempio: `1.0` |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/assets/version/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'version: 1.0' \
  --header 'assetJcrUUID: 650000000000000000000020'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### restoreItemAssetVersion — Ripristinare una versione di asset

**Metodo e percorso:** `PUT /v1/api/users/profiles/items/assets/restore/version/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è il risultato del ripristino. increaseType è stringa di strategia versione delegata, non enum imposto dall'API. L'AssetService Engine riconosce major/minor senza distinguere maiuscole. Crea una nuova versione del contenuto recuperato, con metadato restoredFrom, anziché cancellare il passato. Core usa assetId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `version` | header | sì | string | Identificatore testuale di versione restituito dall'elenco versioni. Esempio: `1.0` |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. Esempio: `650000000000000000000020` |
| `increaseType` | header | sì | string | Strategia di incremento delegata; nessun enum garantito al confine. Esempio: `MAJOR` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request PUT \
  "$BASE_URL/v1/api/users/profiles/items/assets/restore/version/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'version: 1.0' \
  --header 'assetJcrUUID: 650000000000000000000020' \
  --header 'increaseType: MAJOR'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### updateItemAssetVersion — Caricare il contenuto di una nuova versione

**Metodo e percorso:** `POST /v1/api/users/profiles/items/assets/update/version/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico. assetJcrUUID è l'asset da aggiornare. Il binding @RequestBody MultipartFile non è un multipart standard verificato; l'esempio -F è diagnostico. Core richiede assetId, increaseType e collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: assetId, increaseType, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. Esempio: `650000000000000000000020` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `multipart/form-data`. Contratto upload ambiguo: @RequestBody MultipartFile. Il media type descrive l'intento, non un binding standard funzionante. Il cURL è diagnostico. Non sostituire implicitamente con @RequestPart.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/assets/update/version/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'assetJcrUUID: 650000000000000000000020' \
  --form 'file=@demo.txt;type=text/plain'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "version": "1.1"
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getAllItemAssets — Elencare gli asset dell'item

**Metodo e percorso:** `GET /v1/api/users/profiles/items/assets/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data descrive asset associati, ID e metadati; non contiene necessariamente il binario. Permessi sui contenuti/asset possono differire da quelli sull'item padre. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/assets/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": [
    {
      "itemId": "650000000000000000000020",
      "name": "demo.txt"
    }
  ]
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### relatedItems — Leggere item correlati

**Metodo e percorso:** `GET /v1/api/users/profiles/items/relatedItems/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data è la lista dinamica dei riferimenti all'item. Non è l'albero delle cartelle e non espone automaticamente parentId. Rispetta i permessi del profilo. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/relatedItems/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": []
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### saveItemUserProfileFavorite — Aggiungere l'item ai preferiti del profilo

**Metodo e percorso:** `POST /v1/api/users/profiles/items/favorites/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico. La preferenza è per-profilo: non sovrascrive i preferiti altrui e non rende pubblico l'item. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/favorites/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### deleteItemUserProfileFavorite — Rimuovere l'item dai preferiti del profilo

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/favorites/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico; non cancella l'item né preferenze di altri profili. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/favorites/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### getItemCollaborators — Elencare collaboratori dell'item

**Metodo e percorso:** `GET /v1/api/users/profiles/items/collaborators/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico descrive profili/strutture e permessi concessi. Non è l'elenco globale degli utenti. Core usa itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request GET \
  "$BASE_URL/v1/api/users/profiles/items/collaborators/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": []
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### addItemCollaborators — Aggiungere collaboratori all'item

**Metodo e percorso:** `POST /v1/api/users/profiles/items/collaborators/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico. profileJcrUUIDList identifica profili destinatari; permission è stringa configurata, non ruolo arbitrario. notify obbligatorio controlla la notifica, text è il testo opzionale. Modifica autorizzazioni e può inviare notifiche. Core usa itemId/profileIdList/collectionName: inoltro non allineato.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, profileIdList, collectionName. Parametri facoltativi al confine ma richiesti dal Core: text.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `profileJcrUUIDList` | header | sì | string | Stringa-lista di profili destinatari; separatore da verificare. Esempio: `650000000000000000000010` |
| `permission` | header | sì | string | Permesso di collaborazione ammesso dalla configurazione; non privilegio libero. Esempio: `PERMESSO_DEMO` |
| `notify` | header | sì | boolean | Booleano: inviare la notifica ai collaboratori, se supportato a valle. Esempio: `False` |
| `text` | header | no | string | Testo opzionale di notifica, non identità del collaboratore. Esempio: `Invito sintetico` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/collaborators/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'profileJcrUUIDList: 650000000000000000000010' \
  --header 'permission: PERMESSO_DEMO' \
  --header 'notify: false'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### removeItemCollaborators — Rimuovere un collaboratore

**Metodo e percorso:** `DELETE /v1/api/users/profiles/items/collaborators/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** data dinamico. structuredJcrUUID è l'identità strutturata restituita dall'elenco, non necessariamente userId. Riduce accessi; Core usa structuredId/itemId/collectionName.

**Primo hop verificato:** Header richiesti dal Core ma non inoltrati con quel nome: itemId, structuredId, collectionName.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. Esempio: `650000000000000000000001` |
| `structuredJcrUUID` | header | sì | string | Identificatore strutturato del collaboratore ottenuto dall'elenco. Esempio: `650000000000000000000010` |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto per aggiungere parametri non previsti.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request DELETE \
  "$BASE_URL/v1/api/users/profiles/items/collaborators/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'itemJcrUUID: 650000000000000000000001' \
  --header 'structuredJcrUUID: 650000000000000000000010'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": true
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


### executeRule — Eseguire una regola applicativa

**Metodo e percorso:** `POST /v1/api/users/profiles/items/rules/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Il corpo è un DTO di invocazione con name, parameters ed entityIdList, non il DTO Admin contenente code/language. data è arbitrario secondo la regola già configurata. Non inviare codice Java. Il permesso di rotta non restringe il nome regola; l'affidabilità dei permessi calcolati resta un tema distinto. Una regola può scrivere dati anche quando il suo nome sembra descrivere una consultazione.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `application/json`. Forma illustrativa dipendente dal contratto sopra.

```json
{
  "name": "RegolaDemo",
  "parameters": {
    "itemId": "650000000000000000000001"
  },
  "entityIdList": []
}
```

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/users/profiles/items/rules/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'Content-Type: application/json' \
  --data-binary '{"name": "RegolaDemo", "parameters": {"itemId": "650000000000000000000001"}, "entityIdList": []}'
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": {
    "esito": "DEMO"
  }
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `502` — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


## Catalogo — HL7 REST


### hl7 — Inviare un messaggio HL7 v2.5 tramite REST

**Metodo e percorso:** `POST /v1/api/hl7/postMessageHL7/`. Percorso relativo a BASE_URL; slash finale significativo.

**Scopo, risultato ed effetti:** Inviare ER7 come text/plain UTF-8, segmenti CR, non JSON né framing MLLP. Sono ammessi ADT A01/A04/A08, MSH-11 P/T/D, MSH-3, MSH-5, MSH-10, PID-3 e PID-5 richiesti. data è ACK ER7: AA solo se la regola HL7 restituisce Boolean true; AE per false/null/altro o errore downstream; AR per messaggio interpretabile ma non ammesso. MSA-2 conserva MSH-10. HTTP 200 non è accettazione. Il timeout durante l'esecuzione regola viene convertito in AE, non necessariamente in HTTP 504. Nessuna deduplicazione garantita.

**Primo hop verificato:** Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi.

**Prerequisiti e permessi:** JWT Bearer valido e identità/profilo attivi; visibilità e scrittura soggette alle policy/ACE, permessi campi/contenuti e regole correnti. Un esito autorizzato al confine non prova accesso applicativo downstream.

**Autenticazione:** Bearer JWT oppure X-API-Key provisionata per metodo/percorso esatti, mai entrambe.

| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. Esempio: `650000000000000000000010` |

**Query string:** nessun parametro query dichiarato da questa operazione. Non trasferire in query gli header della tabella.

**Corpo obbligatorio e Content-Type:** `text/plain`. Forma illustrativa dipendente dal contratto sopra.

```text
MSH|^~\&|DEMO|LAB|SINERGIA|CSA|20261004120000||ADT^A01|DEMO-001|T|2.5
PID|1||DEMO-PAZIENTE^^^DEMO^MR||SINTETICO^ESEMPIO||20000101|U
PV1|1|I

```

La visualizzazione usa righe leggibili; il file effettivo usa CR, come mostrato nel flusso HL7. Non copiare i newline LF del riquadro.

**Esempio cURL completo — illustrativo, non eseguito:** usare le variabili definite nel percorso operativo. I segnaposto non sono credenziali né identificatori reali.

```sh
curl --request POST \
  "$BASE_URL/v1/api/hl7/postMessageHL7/" \
  --header "Authorization: Bearer $TOKEN" \
  --header "x-profile-id: $PROFILE_ID" \
  --header 'Accept: application/json' \
  --header 'Content-Type: text/plain; charset=UTF-8' \
  --data-binary @messaggio-demo.hl7
```

**Risposta illustrativa dopo esecuzione riuscita (non attesta che il primo hop attuale sia compatibile):**

```json
{
  "message": null,
  "data": "MSH|^~\\&|SINERGIA|CSA|DEMO|LAB|20261004120000||ACK|ACK-DEMO|T|2.5\rMSA|AA|DEMO-001\r"
}
```

**Errori pertinenti:**

- `400` — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.
- `401` — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.
- `403` — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.
- `408` — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.
- `413` — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.
- `415` — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.
- `429` — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.
- `500` — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.
- `503` — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).
- `504` — Timeout del servizio d'identità o del trasporto downstream.
- `default` — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.

Gli errori 405 riguardano un metodo diverso da quello indicato; 415 è pertinente quando si invia un corpo con media type non supportato. Nessun retry automatico delle scritture. Una risposta HTTP 200 con data=false/null o ACK AE/AR non garantisce successo applicativo.


## Riferimenti di verifica e manutenzione

Il rapporto separato documenta controlli, limiti e matrice per operazione. Il manuale include integralmente le guide di autenticazione, integrazioni e limiti. La specifica deriva dai controller con arricchimenti mantenuti separatamente; non viene sovrascritta da un export Swagger runtime.

Per rigenerare: eseguire `python3 docs/manuale-api/genera.py`, `python3 docs/manuale-api/genera-pdf.py`, `python3 docs/wiki-riscrittura/verifica-wiki.py --package`, `python3 docs/manuale-api/verifica.py`. Usare le dipendenze e i font indicati nel documento di manutenzione. Nessun comando avvia lo stack.
