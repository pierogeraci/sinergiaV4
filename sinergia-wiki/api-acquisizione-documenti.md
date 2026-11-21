# API acquisizione documenti (sinergia-client-api)

Servizio REST dedicato ai sistemi esterni che depositano documenti in Sinergia.
È un microservizio distinto da sinergia-api: chiavi, registro e permessi sono
separati, e una chiave di uno dei due servizi non apre l'altro.

| Voce | Valore |
|---|---|
| Servizio | `sinergia-client-api` 1.0.0 |
| Porta predefinita | 8091, solo `127.0.0.1` |
| Context path | `/sinergia-client-api` |
| Operazioni | `POST /v1/documents/` (crea), `POST /v1/documents/file/` (aggiunge il file) |
| Autenticazione | header `X-API-Key`, una sola chiave per richiesta |
| Formato risposte | `{"message": CODICE, "data": {...}}` con `Cache-Control: no-store` |

Gli esempi usano valori fittizi. `BASE_URL` comprende il context path ma non lo
slash finale. L'esposizione verso la rete (TLS, proxy, firewall) è a carico
dell'installazione: il servizio ascolta solo sull'interfaccia locale.

```sh
BASE_URL='https://documenti.example.invalid/sinergia-client-api'
API_KEY="$(cat /percorso/protetto/chiave.txt)"
```

## 1. Creare un documento

`POST /v1/documents/` con corpo JSON (`Content-Type: application/json`, massimo 256 KiB).

* Le chiavi devono coincidere **esattamente** con i nomi delle proprietà
  dell'entità `document` (maiuscole comprese). Ogni altra chiave è scartata ed
  elencata in `discardedKeys`; anche i campi di sistema (`_id`, `itemId`,
  `creationUser`, …) sono scartati.
* `id_documento` è obbligatorio ed è l'identificativo del sistema di origine.
  Se esiste già un documento con lo stesso valore la richiesta è respinta con
  409 `ITEM_ALREADY_EXISTS` e `data.itemIds`; nulla viene modificato.
* I valori devono essere scalari (testo, numero, booleano o null). Oggetti e
  liste producono 400 `INVALID_FIELD_VALUES`.
* Il salvataggio passa dall'azione Salva dell'entità con i permessi del
  profilo di servizio, come se l'operatore usasse il Client: validazioni,
  campi scrivibili, creabilità e regola di salvataggio restano in vigore.
* Dopo il salvataggio viene avviato il workflow predefinito dell'entità.

```sh
curl --request POST "$BASE_URL/v1/documents/" \
  --header "X-API-Key: $API_KEY" \
  --header 'Content-Type: application/json' \
  --data-binary '{
    "id_documento": "ORIG-2026-000123",
    "nome_file": "referto.pdf",
    "mime_type": "application/pdf",
    "dimensione_byte": "48213",
    "hash": "9f2c…64 caratteri esadecimali…",
    "hash_algoritmo": "SHA-256"
  }'
```

Esiti di successo (HTTP 201):

| `message` | Significato |
|---|---|
| `CREATED` | Documento salvato e workflow avviato (`data.workflow.started = true`, con `processInstanceId`, stato e nodo) |
| `CREATED_WITHOUT_WORKFLOW` | Documento salvato ma workflow **non** avviato: `data.workflow.started = false` e `data.workflow.error`. Il documento resta e non va ricreato |

`data` contiene anche `itemId` (identificativo Sinergia), `keyValue` e `discardedKeys`.

Se la risposta va persa (timeout 504 `ENGINE_TIMEOUT`), ripetere la stessa
richiesta: un documento già creato risponde 409 `ITEM_ALREADY_EXISTS` con il
suo `itemId`, quindi la ripetizione non genera duplicati.

## 2. Aggiungere il file al documento

`POST /v1/documents/file/` in `multipart/form-data` con due parti:

* `id_documento` (testo): identificativo usato alla creazione;
* `file`: un solo file, non vuoto, al massimo 100 MiB.

Il file viene accettato solo se corrisponde ai valori registrati sul documento:

* lunghezza in byte uguale a `dimensione_byte`;
* impronta uguale a `hash`, calcolata con `hash_algoritmo`. Algoritmi ammessi:
  MD5, SHA-1, SHA-256, SHA-384, SHA-512 (sono accettate grafie come `sha256`).
  L'impronta può essere esadecimale o Base64.

Se uno dei tre valori manca o non è valido il file è respinto (422): la verifica
non viene mai saltata. Il file è aggiunto al contenuto `AssetDocument` del
documento; il nome del file diventa il titolo della riga.

```sh
curl --request POST "$BASE_URL/v1/documents/file/" \
  --header "X-API-Key: $API_KEY" \
  --form 'id_documento=ORIG-2026-000123' \
  --form 'file=@referto.pdf'
```

Successo: 201 `FILE_ATTACHED` con `itemId`, `assetId`, `contentName`,
`fileName`, `size` e `hashAlgorithm`. Lo stesso file inviato una seconda volta
risponde 409 `FILE_ALREADY_ATTACHED` con l'`assetId` già presente.

## 3b. Lettura e download

Servono i permessi `GET /v1/documents/` e `GET /v1/documents/file/` sulla chiave. L'accesso segue Policy/ACE e campi visibili del profilo di servizio: un documento non visibile risponde 404 come uno inesistente.

```sh
# Metadati + elenco allegati AssetDocument
curl -H "X-API-Key: $API_KEY" "$BASE_URL/v1/documents/?id_documento=$ID"
```
HTTP 200, `{"message":"DOCUMENT","data":{"itemId":"…","entityName":"document","data":{<campi visibili>},"assets":[{"assetId":"…","fileName":"…","size":634933,"extension":".pdf"}]}}`.

```sh
# Download: id_documento + assetId (id interno dell'allegato, dal passo precedente)
curl -f -J -O -H "X-API-Key: $API_KEY" "$BASE_URL/v1/documents/file/?id_documento=$ID&id_file=$ASSET_ID"
```
HTTP 200, corpo binario con `Content-Disposition: attachment`; viene servita l'ultima versione dell'allegato (come nel Client) e `assets` riporta nome, dimensione e versione di quella. Il file passa intero in memoria: oltre 100 MiB (`sinergia.engine.config.intake.max-download-bytes`) la risposta è 413 `FILE_TOO_LARGE`. Errori: 404 `ITEM_NOT_FOUND`, 404 `ASSET_NOT_FOUND` (anche se l'allegato esiste ma appartiene a un altro documento), 400 `DOCUMENT_ID_REQUIRED`, 401/403 per chiave assente o priva del permesso.

## 3. Codici di errore

| HTTP | `message` | Causa e azione |
|---|---|---|
| 400 | `JSON_OBJECT_REQUIRED`, `INVALID_JSON`, `KEY_VALUE_REQUIRED`, `INVALID_FIELD_VALUES` | Corpo non valido o `id_documento` assente |
| 400 | `DOCUMENT_ID_REQUIRED`, `SINGLE_FILE_REQUIRED`, `UNEXPECTED_FILE_PART`, `EMPTY_FILE`, `FILE_NAME_REQUIRED`, `INVALID_FILE_NAME`, `INVALID_MULTIPART` | Richiesta multipart non conforme |
| 401 | `INTEGRATION_KEY_REQUIRED`, `INVALID_INTEGRATION_KEY`, `AMBIGUOUS_CREDENTIALS` | Chiave assente, errata, scaduta o revocata; oppure inviata insieme a `Authorization` |
| 403 | `INTEGRATION_PERMISSION_DENIED` | La chiave non comprende l'operazione |
| 403 | `ENTITY_NOT_CREATABLE`, `CREATE_NOT_PERMITTED`, `FIELDS_NOT_WRITABLE` (`data.fields`), `CONTENT_NOT_ADDABLE`, `ACCESS_DENIED`, `ACTION_NOT_PERMITTED` | Il profilo di servizio non ha i permessi necessari: correggere la policy, non la richiesta |
| 403 | `IDENTITY_NOT_ALLOWED`, `IDENTITY_INCOMPLETE`, `IDENTITY_MISMATCH` | Utente o profilo della chiave disattivati o non coerenti |
| 404 | `ITEM_NOT_FOUND` | Nessun documento con quell'`id_documento` |
| 409 | `ITEM_ALREADY_EXISTS` | `id_documento` già presente (`data.itemIds`) |
| 409 | `FILE_ALREADY_ATTACHED`, `CONTENT_ALREADY_PRESENT` | File identico già presente / contenuto a file singolo già occupato |
| 409 | `AMBIGUOUS_ITEM` | Più documenti con lo stesso `id_documento` (dato da bonificare) |
| 409 | `ENTITY_NOT_CONFIGURED`, `CONTENT_NOT_CONFIGURED`, `CONTENT_ENTITY_NOT_CONFIGURED`, `SAVE_ACTION_NOT_CONFIGURED`, `AMBIGUOUS_SAVE_ACTION`, `KEY_PROPERTY_NOT_CONFIGURED`, `CONFIGURATION_NOT_FOUND`, `BUSINESS_RULE_VIOLATION` | Configurazione dell'entità incompleta o regola che rifiuta |
| 413 | `FILE_TOO_LARGE`, `REQUEST_TOO_LARGE` | Oltre i limiti di dimensione |
| 422 | `FILE_SIZE_MISMATCH`, `FILE_HASH_MISMATCH` | Il file non corrisponde a quanto dichiarato |
| 422 | `ITEM_FILE_SIZE_MISSING`, `ITEM_FILE_SIZE_INVALID`, `ITEM_FILE_HASH_MISSING`, `ITEM_FILE_HASH_INVALID`, `ITEM_HASH_ALGORITHM_MISSING`, `UNSUPPORTED_HASH_ALGORITHM` | Valori di controllo mancanti o non validi sul documento |
| 422 | `VALIDATION_FAILED` | Validazioni dell'entità non superate (`data.messages`) |
| 429 | `RATE_LIMIT_EXCEEDED` | Oltre 120 richieste al minuto dallo stesso indirizzo di rete |
| 502/503/504 | `ENGINE_ERROR`, `ENGINE_UNAVAILABLE`, `ENGINE_TIMEOUT`, `INTEGRATION_REGISTRY_UNAVAILABLE`, `IDENTITY_SERVICE_UNAVAILABLE`, `REQUEST_CAPACITY_EXCEEDED` | Problema del servizio: ripetere più tardi, segnalare se persiste |

## 4. Chiavi di integrazione (operatore)

Ogni chiave è legata a un utente e a un profilo di servizio Sinergia attivi:
l'identità non arriva mai dal chiamante. Il profilo deve avere, sull'entità
`document`, l'azione Salva, la scrittura dei campi inviati e l'aggiunta di
`AssetDocument`. Usare un profilo dedicato all'integrazione, non quello di un
operatore o dell'amministratore.

Lo script scrive la chiave solo nel file indicato (permessi 600, mai
sovrascritto) e non la stampa. Operazioni concedibili:
`POST /v1/documents/`, `POST /v1/documents/file/`, `GET /v1/documents/` e `GET /v1/documents/file/`.

```sh
python3 bin/client-api-integration-keys.py \
  --registry /opt/sinergia-ISTANZA/data/client-api-integrations.json \
  issue --integration-id sistema-origine \
  --tenant-id TENANT --user-id ID_UTENTE --username UTENTE_SERVIZIO \
  --profile-id ID_PROFILO --expires-at 2027-12-31T23:59:59Z \
  --permission 'POST /v1/documents/' --permission 'POST /v1/documents/file/' \
  --key-file /root/chiave-sistema-origine.txt
```

`rotate` emette una nuova chiave e disattiva la precedente; `revoke
--integration-id …` la disattiva senza sostituirla. Il registro viene riletto a
ogni richiesta: non serve riavviare il servizio. Su Replit lo script si trova
in `sinergia-client-api/scripts/integration-keys.py` e il registro in
`sinergia-infra/linux/cache/client-api/integrations.json` (fuori da git).

### 4.1 Profilo di servizio con permessi minimi

Creare l'identità con le API di amministrazione (o con le schermate Admin
equivalenti), in quest'ordine. Ogni scrittura di configurazione crea una nuova
versione del Documento: rileggere sempre la versione corrente prima del passo
successivo.

1. Ruolo applicativo dedicato (es. `integrazioneDocumenti`).
2. Ruolo dell'organigramma omonimo, nel gruppo dell'organizzazione.
3. Utente di servizio (es. `integrazione.documenti`) con password casuale non
   conservata: la chiave API sostituisce il login.
4. Profilo che lega utente, ruolo organizzativo e ruolo applicativo.
5. Permesso sull'entità `document` (es. `prDocIntegrazione`): lettura e scrittura
   dei campi del Documento e di `AssetDocument`; `addable` solo `AssetDocument`;
   nessun `removable`, nessun tag.
6. Job (es. `jbDocIntegrazione`) con quel permesso e la sola azione Salva.
7. Nella policy del Documento, una ACE di tipo ruolo applicativo per
   `integrazioneDocumenti` con quel job.

Nella chiave: `--user-id` è l'identificativo di autenticazione dell'utente
(`keycloakId`), non l'id Mongo; `--profile-id` è l'id del profilo del passo 4.

Collaudo su Replit (21/11/2026): creazione con avvio del workflow, allegato
(201, poi 409 sul reinvio) e campo sconosciuto scartato, con l'utente di
servizio registrato come autore.

Se la creazione restituisce `CREATED_WITHOUT_WORKFLOW` con «Container … is not
instantiated» nei log di KIE, il container del processo non è stato ricaricato
dopo un riavvio: ripubblicare la versione BPMN dall'Admin (stesso numero e
stesso container) e riprovare con un nuovo documento.

## 5. Installazione

* **Replit:** il servizio è avviato insieme a sinergia-api (stesso workflow),
  dallo script `sinergia-infra/scripts/start-client-api.sh`.
* **Rocky, nuova installazione:** `install.py` crea unità e ambiente come per
  gli altri servizi.
* **Rocky, istanza esistente:** dopo l'aggiornamento del codice eseguire una
  sola volta
  `sudo python3 bin/install-client-api.py --instance NOME --apply --confirm NOME`
  (`--preflight` per la sola verifica). Non tocca database né altri servizi.

Variabili utili: `CLIENT_API_INTEGRATIONS_REGISTRY_PATH` (registro),
`SINERGIA_ENGINE_API_URL` (URL dell'engine), `CLIENT_API_FILE_BYTES` (limite
file, predefinito 100 MiB), `CLIENT_API_DOCUMENT_*` (nomi di entità, chiave,
contenuto e campi di controllo, con i valori predefiniti descritti sopra).

## Limiti noti

* Il controllo dei duplicati su `id_documento` è serializzato all'interno di
  un singolo engine; con più istanze dell'engine in parallelo servirebbe un
  indice univoco sul database.
* Il workflow parte con la configurazione corrente dell'entità: se non può
  partire il documento resta (`CREATED_WITHOUT_WORKFLOW`) e va avviato a mano.
* Le quote (richieste al minuto per indirizzo di rete, al massimo 4 richieste
  in parallelo) sono per singola istanza del servizio. Dietro un proxy tutte le
  richieste appaiono dallo stesso indirizzo e condividono la quota.
