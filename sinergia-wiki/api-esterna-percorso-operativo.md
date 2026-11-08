# Percorso operativo di integrazione esterna

## Ambiente del chiamante e dati dimostrativi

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

## Flusso login, profilo, catalogo, ricerca, item e azione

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
# Solo dopo aver verificato HTTP 200 e data stringa non vuota:
TOKEN="$(jq -er '.data | select(type == "string" and length > 0)' login-demo.json)"
```

2. Elencare i profili e scegliere un ID restituito, non uno calcolato. La
   richiesta stessa richiede già un profilo attivo risolvibile dall'Engine.

```sh
curl --request GET "$BASE_URL/v1/api/users/profiles/" \
  --header "Authorization: Bearer $TOKEN" \
  --output profili-demo.json
# Forma illustrativa, adattare al campo ID effettivamente restituito:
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
# Eseguire solo con risposta coerente:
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
# Solo dopo validazione HTTP, dati e azione disponibile:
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

## File, versioni e ripristino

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

## Notifiche e riferimenti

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

## HL7 autenticato, ACK e diagnosi

Preparare un file con CR e un solo messaggio, senza framing MLLP. I dati
anagrafici seguenti sono sintetici. Il timestamp è esemplificativo.

```sh
printf '%s\r' \
  'MSH|^~\&|DEMO|LAB|SINERGIA|CSA|20261004120000||ADT^A01|DEMO-001|T|2.5' \
  'PID|1||DEMO-PAZIENTE^^^DEMO^MR||SINTETICO^ESEMPIO||20000101|U' \
  'PV1|1|I' > messaggio-demo.hl7
# Solo con ambiente isolato e consenso per l'esecuzione della regola:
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

## Lettura degli esiti ed errori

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

## Swagger e manutenzione documentale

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