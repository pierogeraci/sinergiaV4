# Servizi API definiti da regole (sinergia-api)

Un amministratore può pubblicare un nuovo servizio REST per i sistemi esterni
senza ricompilare nulla: scrive in Admin una regola Java con uso **API** e la
concede a una chiave di integrazione. Il sistema esterno la invoca per nome su
sinergia-api. Il servizio è identificato solo dal nome della regola: non si
configurano percorsi.

sinergia-client-api resta attivo e invariato. Le quattro regole di esempio di
questa pagina ne replicano le funzioni sul nuovo canale.

## 1. Come funziona

```
sistema esterno ──X-API-Key──▶ sinergia-api ──identità della chiave──▶ engine
                               POST /v1/api/rules/{nome}               esegue la regola
                                                                        con un SDK legato
                                                                        al profilo di servizio
```

- La chiave determina tenant, utente e profilo di servizio. Tutto ciò che il
  chiamante invia è un dato non fidato: l'identità non si può scegliere dal corpo
  o dagli header.
- Una chiave esegue solo le regole che le sono state concesse. Una regola non
  concessa, inesistente o con uso diverso da API risponde allo stesso modo
  (403 `RULE_NOT_GRANTED`), così il chiamante non scopre quali regole esistono.
- Le operazioni dell'SDK applicano Policy, ACE, campi scrivibili e contenuti
  aggiungibili del profilo di servizio. Una regola scritta male non può superare
  i permessi del profilo: la sicurezza è nel codice Java dell'engine, non nel
  testo della regola.
- Il file caricato non viaggia nei parametri della regola: la regola riceve solo
  l'identificativo `fileId`. Limite 100 MiB per file, senza suddivisione in parti.
- Gli utenti di Admin e Client con login (Bearer) non possono chiamare questo
  endpoint: serve sempre una chiave di integrazione (403 `INTEGRATION_KEY_REQUIRED`).
- Il canale interno dell'engine (`/ws-impl/api-rules/…`) non si fida dell'indirizzo
  né degli header di identità, perché i proxy delle UI rendono `/ws-impl`
  raggiungibile dall'esterno. sinergia-api invia un token di delega firmato e di
  breve durata, legato alla chiave; l'engine rilegge la chiave dall'archivio e
  verifica che sia attiva, che abbia la regola concessa e che tenant, utente e
  profilo coincidano. Senza delega valida la risposta è 401/403
  `INTEGRATION_DELEGATION_REQUIRED` e la regola non viene eseguita.

## 2. Guida per l'amministratore

### 2.1 Creare la regola

1. Admin → **Regole** → **Nuova regola**.
2. Linguaggio **Java**, Uso **API**.
3. Nome: quello con cui il sistema esterno chiamerà il servizio
   (es. `ApiCreaDocumento`). La classe Java deve avere **lo stesso nome**.
4. Codice: partire dal modello che l'editor propone per l'uso API, oppure da
   uno degli esempi della sezione 4.
5. Salvare. La regola è subito invocabile dalle chiavi a cui viene concessa.

Il contratto della regola:

| Parametro ricevuto | Contenuto |
| --- | --- |
| `input` | Oggetto JSON inviato dal chiamante (`Map`). Dati non fidati: validarli. |
| `fileId` | Identificativo del file caricato in multipart; assente nelle chiamate JSON. |
| `sinergiaSDK` | `SinergiaSDK` (`it.csa.sinergia.engine.application.outputport.SinergiaSDK`) legato all'identità della chiave: sono attivi solo i metodi della sezione 2.2. |
| `logger` | Logger dell'engine. |

La regola restituisce una mappa `{status, code, data}`:

- `status`: stato HTTP fra 200 e 599;
- `code`: codice stabile maiuscolo (lettere, cifre, `_`), es. `CREATED`;
- `data`: mappa facoltativa restituita al chiamante.

Un esito vuoto o non conforme è un errore (500 `RULE_RESULT_INVALID`), mai una
risposta 200 vuota. Un'eccezione `IntakeRejectedException(stato, codice)` non
catturata diventa direttamente lo stato e il codice della risposta.

### 2.2 Metodi di SinergiaSDK attivi nell'uso API

| Metodo | Effetto |
| --- | --- |
| `getCaller()` | Tenant, utente e profilo della chiave (sola lettura). |
| `createItem(entità, proprietàChiave, campi)` | Crea l'item con il Salva standard; chiave duplicata = 409. Le chiavi non scrivibili dal profilo sono scartate e restituite in `discardedKeys`. |
| `attachFile(fileId, entità, proprietàChiave, valoreChiave, contenuto, proprietàDimensione, proprietàHash, proprietàAlgoritmo, proprietàTitolo)` | Verifica dimensione e impronta dichiarate sull'item e aggiunge il file al contenuto. |
| `readItem(entità, proprietàChiave, valoreChiave, contenuto)` | Campi visibili e allegati del contenuto indicato. |
| `downloadFile(entità, proprietàChiave, valoreChiave, contenuto, assetId)` | Sceglie come risposta l'ultima versione dell'allegato (file binario). |
| `getUploadedFileName(fileId)`, `getUploadedFileSize(fileId)` | Nome e dimensione del file caricato. |

Tutti gli altri metodi di `SinergiaSDK` (`search`, `getItemById`, `getItemByField`,
`save`, `saveItem`, `updateItem`, `deleteItem…`, `signal`, `sendSignal`, `executeRule`,
`executeAction`, mail e notifiche, `uploadFile`, gli allegati tecnici, `getEntityDefinition`,
`getCurrent…`/`setCurrentProfile`) **sono disattivati nell'uso API**, perché non applicano
le ACE o i campi scrivibili del profilo della chiave: la chiamata non esegue nulla e la
risposta è 500 `SDK_METHOD_NOT_AVAILABLE_IN_API`. Un metodo aggiunto in futuro all'SDK è
disattivato finché non viene verificato e abilitato nell'engine. La regola deve fare il cast
all'interfaccia `SinergiaSDK`, non a `SinergiaSDKImpl`.

Un item che il profilo non vede — per ACE, oppure perché le policy non gli
rendono visibile alcun campo né il contenuto — risponde 404 `ITEM_NOT_FOUND`
come un item inesistente.

Riferimento completo con firme, errori ed esempi: [sinergia-api-sdk.md](sinergia-api-sdk.md).
Analisi delle regole `…Api` già salvate: [analisi-regole-api-esistenti.md](analisi-regole-api-esistenti.md).

### 2.3 Emettere la chiave

Admin → menu **Chiavi di integrazione** → **Nuova chiave**.

| Campo | Indicazioni |
| --- | --- |
| Nome | Per riconoscere il sistema esterno, es. «Protocollo regionale». |
| Utente di servizio | Utente dedicato all'integrazione, non una persona. Non si cambia dopo l'emissione. |
| Profilo di servizio | Profilo di quell'utente: le sue Policy/ACE limitano ciò che le regole possono fare. |
| Regole API concesse | Solo regole con uso API. Almeno una. |
| Scadenza | Fino alla fine del giorno scelto, al massimo 5 anni. |

Con **Emetti chiave** la chiave in chiaro compare **una sola volta**, con il
pulsante Copia. Consegnarla al sistema esterno in modo sicuro: non viene
salvata e non sarà più visibile. In elenco resta solo l'identificativo pubblico
(es. `k483d5139462e1fd9348b`).

Dalla scheda della chiave:

- **Salva**: cambia nome, regole concesse e scadenza; l'effetto è immediato.
- **Ruota**: emette una nuova chiave e invalida subito la precedente.
- **Revoca**: definitiva; la scheda diventa di sola lettura.

Il profilo di servizio per i documenti (ruolo, utente, permesso, job con la sola
azione Salva, policy) si prepara come in
[API acquisizione documenti, sezione 4.1](api-acquisizione-documenti.md).

### 2.4 Utenti contemporanei

Ogni chiamata con chiave usa l'utente di servizio, che occupa un posto nel
limite di utenti contemporanei del tenant come un utente con login. Se il
limite è raggiunto la chiamata risponde 429 `MAX_CONCURRENT_USERS_REACHED`.
Dimensionare il limite tenendo conto degli utenti di servizio.

## 3. Guida per il sistema esterno

Indirizzo: `<origine>/sinergia-api/v1/api/rules/{nome-regola}`, metodo `POST`,
header `X-API-Key: <chiave>`.

**Chiamata JSON**

```bash
curl -sS -X POST "$BASE/v1/api/rules/ApiLeggiDocumento" \
  -H "X-API-Key: $API_KEY" -H "Content-Type: application/json" \
  -d '{"id_documento": "9b1c…"}'
```

**Chiamata con file (multipart)**: parte `file` con il file, campo facoltativo
`parameters` con l'oggetto JSON che la regola riceve come `input`.

```bash
curl -sS -X POST "$BASE/v1/api/rules/ApiAllegaFileDocumento" \
  -H "X-API-Key: $API_KEY" \
  -F "file=@offerta.pdf" \
  -F 'parameters={"id_documento": "9b1c…"}'
```

**Risposta JSON**: lo stato HTTP è quello deciso dalla regola, il corpo è
`{"message": <code>, "data": {…}}`.

**Risposta binaria**: se la regola sceglie un file (download) e termina con
2xx, il corpo è il file, con `Content-Type: application/octet-stream` e
`Content-Disposition: attachment; filename="…"`.

### 3.1 Codici di errore del canale

| Stato | Codice | Significato |
| --- | --- | --- |
| 400 | `INVALID_PARAMETERS` | `parameters` non è un oggetto JSON. |
| 400 | `EMPTY_FILE`, `INVALID_FILE_NAME` | File vuoto o nome non valido. |
| 401 | `INVALID_INTEGRATION_KEY` | Chiave assente, errata, scaduta, ruotata o revocata. |
| 401 | `AMBIGUOUS_CREDENTIALS` | Chiave e Bearer insieme. |
| 403 | `INTEGRATION_KEY_REQUIRED` | Chiamata con login Bearer invece della chiave. |
| 403 | `RULE_NOT_GRANTED` | Regola non concessa alla chiave, inesistente o non di uso API. |
| 413 | `UPLOAD_TOO_LARGE`, `PARAMETERS_TOO_LARGE` | File oltre 100 MiB o parametri troppo grandi. |
| 429 | `MAX_CONCURRENT_USERS_REACHED` | Limite di utenti contemporanei del tenant (sezione 2.4). |
| 429 | quote del canale | Limiti di frequenza descritti in [Limiti](api-esterna-limiti.md). |
| 500 | `RULE_NOT_EXECUTABLE`, `RULE_EXECUTION_FAILED`, `RULE_RESULT_INVALID` | Regola non compilabile, errore non gestito o esito non conforme: va corretta in Admin. |
| 503 | `INSUFFICIENT_MEMORY` | Memoria dell'engine esaurita da troppi file grandi insieme: riprovare. |
| 503 / 504 | `RULE_SERVICE_UNAVAILABLE` / `RULE_SERVICE_TIMEOUT` | Engine non raggiungibile o lento. |

Gli altri codici (es. `ITEM_NOT_FOUND`, `ITEM_ALREADY_EXISTS`,
`FILE_HASH_MISMATCH`) li decide la regola o l'SDK; per le regole di esempio
sono gli stessi di [API acquisizione documenti](api-acquisizione-documenti.md#3-codici-di-errore).

## 4. Regole di esempio: i servizi di sinergia-client-api

Sorgenti in [`esempi-regole/api`](esempi-regole/api). Riferiti all'entità
`document` con chiave `id_documento`, contenuto `AssetDocument`, titolo
`titolo` e verifica su `dimensione_byte`, `hash`, `hash_algoritmo`.

| Regola | Equivalente client-api | Input | Esito |
| --- | --- | --- | --- |
| `ApiCreaDocumento` | `POST /v1/documents/` | JSON dei metadati con `id_documento` | 201 `CREATED` / `CREATED_WITHOUT_WORKFLOW`; 409 `ITEM_ALREADY_EXISTS` |
| `ApiAllegaFileDocumento` | `POST /v1/documents/file/` | multipart, `parameters={"id_documento"}` | 201 `FILE_ATTACHED` con `assetId`; 422 `FILE_SIZE_MISMATCH` / `FILE_HASH_MISMATCH`; 409 `FILE_ALREADY_ATTACHED` |
| `ApiLeggiDocumento` | `GET /v1/documents/` | `{"id_documento"}` | 200 `DOCUMENT` con campi visibili e `assets` |
| `ApiScaricaFileDocumento` | `GET /v1/documents/file/` | `{"id_documento", "id_file"}` | 200 file binario (ultima versione); 404 `ASSET_NOT_FOUND` |

Per installarle: creare in Admin quattro regole Java con uso API, con nome e
codice dei file di esempio, poi concederle alla chiave.

## 5. Collaudo

Script: `sinergia-api/scripts/collaudo-regole-api.py` (la chiave da
`API_KEY_FILE`, mai stampata). Per gli 8 PDF di
`sinergia-client-api/collaudo/pdf` esegue crea → allega → leggi → scarica e
confronta lo SHA-256 del file scaricato.

Esito su Replit, 21/11/2026, regole e chiavi create dall'Admin:

- 8 documenti: creazione 201, allegato 201, lettura 200 con 1 allegato,
  download identico all'originale (SHA-256).
- File da 76 MB: 3 caricamenti in parallelo ripetuti 8 volte (24 file) tutti 201;
  3 download paralleli identici all'originale.
- Casi negativi verificati: regola non concessa, regola inesistente, chiave
  assente o falsa, utente Bearer, documento inesistente, item senza campi
  visibili per il profilo (404), allegato di un altro documento, duplicato,
  impronta e dimensione diverse, file vuoto, file oltre 100 MiB, rotazione
  (vecchia chiave 401, nuova 200), regola tolta alla chiave, revoca.
- Canale interno: chiamate anonime, con header di identità falsificati o con il
  login di un utente Admin respinte direttamente sull'engine, tramite il proxy
  dell'Admin e tramite il proxy del Client (anche sotto `/admin/`).
- Admin: la chiave compare solo nella finestra di emissione o rotazione; la
  scheda e l'elenco mostrano solo l'identificativo pubblico.

## Limiti noti

- Il file è tenuto in memoria nell'engine durante il caricamento e il
  download. Con heap ridotto (Replit: 768 MB) tre file da 76 MB insieme sono il
  carico collaudato; oltre, l'engine risponde 503 `INSUFFICIENT_MEMORY`.
- Le chiavi importate dal vecchio registro conservano i permessi per percorso
  storici; le nuove usano solo le regole concesse.
