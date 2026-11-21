# Manuale e test replicabile: caricamento documenti via REST (sinergia-client-api)

Guida passo per passo, utilizzabile da un utente esterno per ripetere da zero il test: dalla chiave di integrazione fino alla creazione di otto istanze `document` con il rispettivo PDF, visibili poi nel Documentale. Le chiamate sono tutte `curl` da shell Linux (bash); non servono script Python. Il solo passo che richiede un comando amministrativo è l'emissione della chiave (passo 2), eseguito una volta dall'operatore del server.

Riferimento completo dei codici di errore: `api-acquisizione-documenti.md`.

## 1. Cosa succede

Per ogni documento si fanno due chiamate, in quest'ordine:

1. `POST /v1/documents/` con un JSON: crea l'istanza `document`, la salva e avvia il workflow predefinito.
2. `POST /v1/documents/file/` con `id_documento` e il PDF: aggiunge il file al contenuto `AssetDocument`.

Regole da conoscere:

* le chiavi del JSON devono coincidere **esattamente** con i nomi delle proprietà dell'entità `document`; le altre sono scartate e restituite in `discardedKeys` (nel test `protocollo_corrispondente_indirizzo` e `protocollo_corrispondente_citta` risultano scartate: l'entità non le ha);
* `id_documento` è obbligatorio e unico: se esiste già, risposta 409 e nulla cambia;
* il file è accettato solo se dimensione e impronta coincidono con `dimensione_byte`, `hash` e `hash_algoritmo` del JSON, altrimenti 422;
* se il workflow non parte, il documento resta e l'esito è `CREATED_WITHOUT_WORKFLOW`.

## 2. Autenticazione: la chiave di integrazione

Le chiamate non usano utente e password: ogni richiesta porta l'header `X-API-Key` con una chiave legata a un **utente di servizio** con permessi minimi (solo Salva, scrittura dei campi del Documento e aggiunta di `AssetDocument`). L'utente di servizio non ha una password utilizzabile: l'unica credenziale è la chiave.

### 2.1 Prerequisito: profilo di servizio

Deve esistere un profilo dedicato (ruolo applicativo, ruolo organizzativo, utente, profilo, permesso, job con la sola azione Salva, regola nella policy del Documento). I passi, in ordine, sono nella sezione 4.1 di `api-acquisizione-documenti.md`. Nell'ambiente Replit di collaudo esiste già:

| Voce | Valore |
|---|---|
| Tenant | `master` |
| Utente di servizio | `integrazione.documenti` (password: nessuna) |
| Identificativo di autenticazione dell'utente (`--user-id`) | `01c1e3de-e1fd-42cc-9d79-5ea8a90f7617` |
| Profilo (`--profile-id`) | `6b00e688dd5a313a0450bf17` (`integrazioneDocumenti`) |

### 2.2 Emissione della chiave (operatore del server)

Comando da eseguire sul server, una volta; non stampa la chiave: la scrive nel file indicato (permessi 600, mai sovrascritto, per cui il file non deve già esistere; per sostituire una chiave usare `rotate` al posto di `issue`).

```sh
python3 sinergia-client-api/scripts/integration-keys.py \
  --registry sinergia-infra/linux/cache/client-api/integrations.json \
  issue --integration-id sistema-origine --tenant-id master \
  --user-id 01c1e3de-e1fd-42cc-9d79-5ea8a90f7617 \
  --username integrazione.documenti \
  --profile-id 6b00e688dd5a313a0450bf17 \
  --expires-at 2027-12-31T23:59:59Z \
  --permission 'POST /v1/documents/' --permission 'POST /v1/documents/file/' \
  --permission 'GET /v1/documents/' --permission 'GET /v1/documents/file/' \
  --key-file /percorso/protetto/chiave-integrazione.txt
```

La chiave va consegnata all'utente esterno con un canale sicuro. Il registro è riletto a ogni richiesta: non serve riavviare nulla. Per disattivarla: stesso comando con `revoke --integration-id sistema-origine`.

Nell'ambiente Replit di collaudo è già emessa l'integrazione `collaudo-replit` (scade il 31/12/2026), con la chiave in `sinergia-infra/linux/cache/client-api/collaudo-replit.key`.

## 3. Preparazione del test

Servono: `bash`, `curl`, `sha256sum`, `stat` (Linux) e otto PDF. Nel test si usano i file forniti: i PDF possono avere qualsiasi nome, **il nome del documento in Sinergia è inventato** a partire da nome e cognome dell'intestatario: `Autorizzazione_<Nome>_<Cognome>.pdf`.

Definire la funzione `carica` (incollarla nella shell). Per ogni documento calcola da sola dimensione e SHA-256 del PDF, genera gli identificativi univoci, compone il JSON con i dati dell'intestatario ed esegue le due chiamate.

```sh
BASE_URL=http://127.0.0.1:8091/sinergia-client-api   # in produzione: https://HOST/sinergia-client-api
API_KEY="$(cat /percorso/protetto/chiave-integrazione.txt)"
uuid() { cat /proc/sys/kernel/random/uuid; }

carica() {
  PDF="$1"; NOME="$2"; COGNOME="$3"; CF="$4"; CITTA="$5"; INDIRIZZO="$6"
  ID="$(uuid)"
  NOME_FILE="Autorizzazione_${NOME}_${COGNOME}.pdf"
  EMAIL="$(echo "${NOME}.${COGNOME}" | tr 'A-Z' 'a-z')@locale.test"
  ORA="$(date +%Y-%m-%dT%H:%M:%S%:z)"
  DIM="$(stat -c%s "$PDF")"
  HASH="$(sha256sum "$PDF" | cut -d' ' -f1)"

  echo "== $NOME $COGNOME ($ID)"
  curl -s -w '\n[HTTP %{http_code}]\n' -X POST "$BASE_URL/v1/documents/" \
    -H "X-API-Key: $API_KEY" -H 'Content-Type: application/json' \
    --data-binary @- <<JSON
{
  "id_documento": "$ID",
  "urn_documento": "urn:flexagon:documents:$ID:$NOME_FILE",
  "nome_file": "$NOME_FILE",
  "mime_type": "application/pdf",
  "dimensione_byte": "$DIM",
  "hash": "$HASH",
  "hash_algoritmo": "SHA-256",
  "data_acquisizione": "$ORA",
  "tipo_documento": "Autorizzazione permesso L. 53",
  "origine": "generato",
  "firmato": "si",
  "procedura": "Gestione del personale MIMIT",
  "codice_processo": "Process_permesso_53",
  "nome_processo": "Permessi per grave infermità (L. 53/2000)",
  "id_istanza_processo": "$(uuid)",
  "intestatario_id": "$(uuid)",
  "intestatario_codice_fiscale": "$CF",
  "intestatario_nome": "$NOME",
  "intestatario_cognome": "$COGNOME",
  "intestatario_email": "$EMAIL",
  "autore_ruolo": "firmatario",
  "id_pratica": "$(uuid)",
  "protocollo_tipo": "R",
  "protocollo_oggetto": "Permessi per grave infermità (L. 53/2000) - Autorizzazione permesso L. 53 - $NOME $COGNOME",
  "protocollo_data_documento": "$ORA",
  "protocollo_timbro": "no",
  "protocollo_nome_file": "$NOME_FILE",
  "protocollo_corrispondente_tipo": "F",
  "protocollo_corrispondente_nome": "$NOME",
  "protocollo_corrispondente_cognome": "$COGNOME",
  "protocollo_corrispondente_email": "$EMAIL",
  "protocollo_corrispondente_indirizzo": "$INDIRIZZO",
  "protocollo_corrispondente_citta": "$CITTA"
}
JSON

  curl -s -w '\n[HTTP %{http_code}]\n' -X POST "$BASE_URL/v1/documents/file/" \
    -H "X-API-Key: $API_KEY" \
    --form "id_documento=$ID" \
    --form "file=@$PDF;filename=$NOME_FILE;type=application/pdf"
}
```

## 4. Le due chiamate, una per una

La funzione esegue esattamente queste richieste. Esempio per Giorgio Verdi (`$PDF` è il percorso del PDF, `$ID` un UUID nuovo):

**Calcolo dei valori di controllo**

```sh
stat -c%s "$PDF"                 # dimensione_byte
sha256sum "$PDF" | cut -d' ' -f1 # hash (esadecimale) con hash_algoritmo = SHA-256
```

**Creazione dell'istanza**

```sh
curl -X POST "$BASE_URL/v1/documents/" \
  -H "X-API-Key: $API_KEY" \
  -H 'Content-Type: application/json' \
  --data-binary '{
    "id_documento": "031b7487-f6ba-412b-88a9-f89e35cf4b59",
    "urn_documento": "urn:flexagon:documents:031b7487-f6ba-412b-88a9-f89e35cf4b59:Autorizzazione_Giorgio_Verdi.pdf",
    "nome_file": "Autorizzazione_Giorgio_Verdi.pdf",
    "mime_type": "application/pdf",
    "dimensione_byte": "23221",
    "hash": "23d20b7fc72e13918c29761b138c4a61ab5d46bce9879595ba61bec8c3f29",
    "hash_algoritmo": "SHA-256",
    "data_acquisizione": "2026-11-21T09:00:00+01:00",
    "tipo_documento": "Autorizzazione permesso L. 53",
    "origine": "generato",
    "firmato": "si",
    "procedura": "Gestione del personale MIMIT",
    "codice_processo": "Process_permesso_53",
    "nome_processo": "Permessi per grave infermità (L. 53/2000)",
    "id_istanza_processo": "1a111b77-df81-11f1-9c84-aa083822ec7d",
    "intestatario_id": "19686761-04d0-5d87-a7cd-79730e78b8e5",
    "intestatario_codice_fiscale": "VRDGRG61A01H501N",
    "intestatario_nome": "Giorgio",
    "intestatario_cognome": "Verdi",
    "intestatario_email": "giorgio.verdi@locale.test",
    "autore_ruolo": "firmatario",
    "id_pratica": "7f20c5da-79f2-40d6-a21f-3ec59a4bc288",
    "protocollo_tipo": "R",
    "protocollo_oggetto": "Permessi per grave infermità (L. 53/2000) - Autorizzazione permesso L. 53 - Giorgio Verdi",
    "protocollo_data_documento": "2026-11-21T09:00:00+01:00",
    "protocollo_timbro": "no",
    "protocollo_nome_file": "Autorizzazione_Giorgio_Verdi.pdf",
    "protocollo_corrispondente_tipo": "F",
    "protocollo_corrispondente_nome": "Giorgio",
    "protocollo_corrispondente_cognome": "Verdi",
    "protocollo_corrispondente_email": "giorgio.verdi@locale.test"
  }'
```

Risposta attesa, HTTP 201:

```json
{"message":"CREATED","data":{"outcome":"CREATED","itemId":"…","entityName":"document",
 "keyProperty":"id_documento","keyValue":"031b7487-…","discardedKeys":[],
 "workflow":{"started":true,"processInstanceId":24,"status":"Completed","node":"Process End"}}}
```

**Caricamento del PDF** (multipart; il `filename` deve essere uguale a `nome_file`, perché diventa il titolo del documento):

```sh
curl -X POST "$BASE_URL/v1/documents/file/" \
  -H "X-API-Key: $API_KEY" \
  --form "id_documento=031b7487-f6ba-412b-88a9-f89e35cf4b59" \
  --form "file=@$PDF;filename=Autorizzazione_Giorgio_Verdi.pdf;type=application/pdf"
```

Risposta attesa, HTTP 201: `{"message":"FILE_ATTACHED","data":{"outcome":"FILE_ATTACHED","itemId":"…","assetId":"…","contentName":"AssetDocument","fileName":"Autorizzazione_Giorgio_Verdi.pdf","size":23221,"hashAlgorithm":"SHA-256"}}`. Se si invia di nuovo lo stesso file: 409 `FILE_ALREADY_ATTACHED`.

### 4.3 Lettura e download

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

## 5. Gli otto documenti

Eseguire, con `P` = cartella che contiene gli otto PDF (qualsiasi nome):

```sh
P=/percorso/dei/pdf
carica "$P/documento1.pdf" Giorgio  Verdi    VRDGRG61A01H501N Roma     "Via delle Lanterne, 13"
carica "$P/documento2.pdf" Maria    Rossi    RSSMRA70B41F205X Milano   "Via Torino, 21"
carica "$P/documento3.pdf" Luca     Bianchi  BNCLCU82C15L219K Torino   "Corso Francia, 8"
carica "$P/documento4.pdf" Anna     Ferrari  FRRNNA75D50D612Z Firenze  "Via dei Servi, 4"
carica "$P/documento5.pdf" Paolo    Esposito SPSPLA68E10F839T Napoli   "Via Toledo, 120"
carica "$P/documento6.pdf" Chiara   Romano   RMNCHR90F55A662Q Bari     "Via Sparano, 17"
carica "$P/documento7.pdf" Marco    Colombo  CLMMRC85G20A794P Bergamo  "Via Pignolo, 2"
carica "$P/documento8.pdf" Elena    Ricci    RCCLNE79H60G273W Palermo  "Via Maqueda, 55"
```

I documenti creati si chiameranno `Autorizzazione_Giorgio_Verdi.pdf`, `Autorizzazione_Maria_Rossi.pdf`, … `Autorizzazione_Elena_Ricci.pdf`. Ogni esecuzione genera `id_documento` nuovi (UUID), quindi il test si può ripetere senza 409; per riprovare lo stesso documento riusare lo stesso `ID`.

Esito atteso per ciascuno: due risposte `[HTTP 201]`, `CREATED` con `workflow.started: true` e `FILE_ATTACHED`.

## 6. Verifica nel Documentale

Accedere al Documentale con un utente applicativo che abbia accesso all'entità Documento (nell'ambiente Replit di collaudo: `admin` con password `Test1234!`) e aprire l'elenco **Documento**: ogni record ha come titolo il nome del file inventato e il PDF nel pannello Asset.

## 7. Esiti di errore più comuni

| HTTP | `message` | Cosa fare |
|---|---|---|
| 401 | `INVALID_INTEGRATION_KEY`, `INTEGRATION_KEY_REQUIRED` | Chiave errata, scaduta, revocata o mancante |
| 403 | `FIELDS_NOT_WRITABLE`, `ACCESS_DENIED`, `ACTION_NOT_PERMITTED` | Il profilo di servizio non ha i permessi: correggere la policy |
| 404 | `ITEM_NOT_FOUND` | `id_documento` sconosciuto nella seconda chiamata |
| 409 | `ITEM_ALREADY_EXISTS` | `id_documento` già usato |
| 422 | `FILE_SIZE_MISMATCH`, `FILE_HASH_MISMATCH` | Il PDF inviato non è quello descritto dal JSON |
| 201 | `CREATED_WITHOUT_WORKFLOW` | Documento creato ma workflow non avviato (nei log di KIE: container non istanziato). Ripubblicare la versione BPMN dall'Admin; il documento non va ricreato |
