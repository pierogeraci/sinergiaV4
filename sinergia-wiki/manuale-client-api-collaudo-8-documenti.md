# Manuale e collaudo: caricamento documenti via REST (sinergia-client-api)

Questo documento è insieme un **manuale d'uso** delle API di acquisizione documenti e il **verbale di un collaudo** reale: otto istanze `document`, ciascuna con il proprio PDF, create da un sistema esterno e poi consultate nel Documentale. Il riferimento completo di tutti i codici di errore è in `api-acquisizione-documenti.md`.

## 1. Cosa fa il servizio

Due operazioni, da eseguire in quest'ordine per ogni documento:

1. `POST /v1/documents/` crea l'istanza `document` dal JSON, la salva con l'azione Salva dell'entità e avvia il workflow predefinito.
2. `POST /v1/documents/file/` aggiunge il PDF al contenuto `AssetDocument` del documento indicato da `id_documento`.

Regole:

* le chiavi del JSON devono coincidere **esattamente** con i nomi delle proprietà dell'entità `document`; le altre sono scartate e restituite in `discardedKeys`;
* `id_documento` è obbligatorio e univoco: se esiste già la richiesta è respinta con 409 e nulla viene modificato;
* il file è accettato solo se dimensione e impronta coincidono con `dimensione_byte`, `hash` e `hash_algoritmo` indicati nel JSON (altrimenti 422);
* se il workflow non parte, il documento resta e l'esito è `CREATED_WITHOUT_WORKFLOW`.

## 2. Autenticazione, utente e password

Il servizio **non usa utente e password nella chiamata**: ogni richiesta porta una chiave di integrazione nell'header `X-API-Key`. La chiave è legata a un utente di servizio con permessi minimi (solo Salva, scrittura dei campi del Documento, aggiunta di `AssetDocument`); l'identità non arriva mai dal chiamante.

| Voce | Valore (ambiente Replit di collaudo) |
|---|---|
| URL base | `http://127.0.0.1:8091/sinergia-client-api` (solo rete locale) |
| Header | `X-API-Key: <chiave>` |
| Integrazione | `collaudo-replit`, scade il 31/12/2026 |
| Utente di servizio | `integrazione.documenti` (tenant `master`, profilo `integrazioneDocumenti`) |
| Password dell'utente di servizio | nessuna: la password è casuale e non conservata, l'accesso avviene solo con la chiave |
| File della chiave | `sinergia-infra/linux/cache/client-api/collaudo-replit.key` (permessi 600, fuori da git) |

La chiave è un segreto e per questo non è scritta qui. Per usarla:

```sh
BASE_URL=http://127.0.0.1:8091/sinergia-client-api
API_KEY="$(cat sinergia-infra/linux/cache/client-api/collaudo-replit.key)"
```

Rigenerarla (la precedente viene disattivata) con lo script dell'operatore, che non stampa mai la chiave:

```sh
python3 sinergia-client-api/scripts/integration-keys.py \
  --registry sinergia-infra/linux/cache/client-api/integrations.json \
  rotate --integration-id collaudo-replit --tenant-id master \
  --user-id 01c1e3de-e1fd-42cc-9d79-5ea8a90f7617 --username integrazione.documenti \
  --profile-id 6b00e688dd5a313a0450bf17 --expires-at 2026-12-31T23:59:59Z \
  --permission 'POST /v1/documents/' --permission 'POST /v1/documents/file/' \
  --key-file sinergia-infra/linux/cache/client-api/collaudo-replit.key
```

Per **consultare** i documenti nel Documentale si usa invece un normale utente applicativo: nell'ambiente di collaudo `admin` con password `Test1234!` (login dell'interfaccia Documentale, porta 5000).

## 3. Passo 1: creare il documento

Corpo JSON (esempio reale, documento 01 del collaudo):

```json
{
  "id_documento": "576d161d-a5db-522f-8bed-39ec1b5bff47",
  "urn_documento": "urn:flexagon:documents:576d161d-a5db-522f-8bed-39ec1b5bff47:OT_ICS4_Verdi.pdf",
  "nome_file": "OT_ICS4_Verdi.pdf",
  "mime_type": "application/pdf",
  "dimensione_byte": "634933",
  "hash": "4c6d7a10e18b5877806f634b84a028bd0bf6f7e5d2800bfb22cc358947739576",
  "hash_algoritmo": "SHA-256",
  "data_acquisizione": "2026-11-21T08:00:01+01:00",
  "tipo_documento": "Autorizzazione permesso L. 53",
  "origine": "generato",
  "firmato": "si",
  "procedura": "Gestione del personale MIMIT",
  "codice_processo": "Process_permesso_53",
  "nome_processo": "Permessi per grave infermità (L. 53/2000)",
  "id_istanza_processo": "0747ae0f-fe2f-5866-b33b-4d5b8ba6a3be",
  "intestatario_id": "781b7a9f-6970-57ad-a06a-5bbe30465c3d",
  "intestatario_codice_fiscale": "VRDGRG61A01H501N",
  "intestatario_nome": "Giorgio",
  "intestatario_cognome": "Verdi",
  "intestatario_email": "giorgio.verdi@locale.test",
  "autore_ruolo": "firmatario",
  "id_pratica": "1c8e62c6-a66c-581f-ab0e-8ae6763608fb",
  "protocollo_tipo": "R",
  "protocollo_oggetto": "Documento di collaudo 01 - Giorgio Verdi",
  "protocollo_data_documento": "2026-11-21T08:00:01+01:00",
  "protocollo_timbro": "no",
  "protocollo_nome_file": "OT_ICS4_Verdi.pdf",
  "protocollo_corrispondente_tipo": "F",
  "protocollo_corrispondente_nome": "Giorgio",
  "protocollo_corrispondente_cognome": "Verdi",
  "protocollo_corrispondente_email": "giorgio.verdi@locale.test",
  "protocollo_corrispondente_indirizzo": "Via delle Lanterne, 13",
  "protocollo_corrispondente_citta": "Roma"
}
```

```sh
curl --request POST "$BASE_URL/v1/documents/" \
  --header "X-API-Key: $API_KEY" \
  --header 'Content-Type: application/json' \
  --data-binary @sinergia-client-api/collaudo/json/01-documento.json
```

Risposta (HTTP 201):

```json
{"message":"CREATED","data":{"outcome":"CREATED","itemId":"…","entityName":"document",
 "keyProperty":"id_documento","keyValue":"576d161d-…","discardedKeys":[],
 "workflow":{"started":true,"processInstanceId":15,"status":"Completed","node":"Process End"}}}
```

`dimensione_byte`, `hash` e `hash_algoritmo` vanno calcolati sul file reale prima della chiamata:

```sh
stat -c%s file.pdf        # dimensione_byte
sha256sum file.pdf        # hash (esadecimale), con hash_algoritmo = SHA-256
```

## 4. Passo 2: caricare il PDF

```sh
curl --request POST "$BASE_URL/v1/documents/file/" \
  --header "X-API-Key: $API_KEY" \
  --form 'id_documento=576d161d-a5db-522f-8bed-39ec1b5bff47' \
  --form 'file=@sinergia-client-api/collaudo/pdf/01-OT_ICS4.pdf'
```

Risposta (HTTP 201): `{"message":"FILE_ATTACHED","data":{"outcome":"FILE_ATTACHED","itemId":"…","assetId":"…","contentName":"AssetDocument","fileName":"…","size":634933,"hashAlgorithm":"SHA-256"}}`.
Lo stesso file inviato di nuovo risponde 409 `FILE_ALREADY_ATTACHED`.

## 5. Esiti principali

| HTTP | `message` | Significato |
|---|---|---|
| 201 | `CREATED` / `CREATED_WITHOUT_WORKFLOW` | Documento creato (con o senza avvio del workflow) |
| 201 | `FILE_ATTACHED` | File aggiunto |
| 401 | `INVALID_INTEGRATION_KEY` | Chiave errata, scaduta o revocata |
| 404 | `ITEM_NOT_FOUND` | `id_documento` sconosciuto nel passo 2 |
| 409 | `ITEM_ALREADY_EXISTS` | `id_documento` già presente |
| 422 | `FILE_SIZE_MISMATCH`, `FILE_HASH_MISMATCH` | Il file non corrisponde al JSON |

## 6. Collaudo: gli otto documenti

I PDF sono quelli forniti (`sinergia-client-api/collaudo/pdf/`); i JSON seguono la struttura indicata e sono generati in `sinergia-client-api/collaudo/json/`. Quattro PDF compaiono due volte nella fornitura (stesso contenuto): sono comunque otto documenti distinti, ciascuno con il proprio `id_documento`.

| N. | id_documento | nome_file | dimensione_byte | Intestatario |
|---|---|---|---|---|
| 01 | `576d161d-a5db-522f-8bed-39ec1b5bff47` | OT_ICS4_Verdi.pdf | 634933 | Giorgio Verdi |
| 02 | `08bc23fc-367b-5a3a-b0e8-0c3a2897384a` | OT_ICS4_copia_Rossi.pdf | 634933 | Maria Rossi |
| 03 | `de3d7c88-fab3-5671-8a69-25b71946a7f1` | Offerta_Adapter_HL7_Bianchi.pdf | 104584 | Luca Bianchi |
| 04 | `1b7d0c28-e07e-5ffe-8536-0c9e7ae67299` | Offerta_Adapter_HL7_copia_Ferrari.pdf | 104584 | Anna Ferrari |
| 05 | `00f82808-e57e-55b4-ac25-689bd1b367da` | Offerta_Adapter_SFTP-Filesystem_Esposito.pdf | 107095 | Paolo Esposito |
| 06 | `31a69350-463a-5def-aaf4-5c2ede979c84` | Offerta_Adapter_SFTP-Filesystem_copia_Romano.pdf | 107095 | Chiara Romano |
| 07 | `6ed191b1-e02e-51b5-a01c-38e3b4d4037b` | Offerta_Esportazioni_dati_Colombo.pdf | 328768 | Marco Colombo |
| 08 | `0d95fea7-ab95-5ec5-a413-cf9ef9802863` | Offerta_EUTALIA_SRP_v5_Ricci.pdf | 488854 | Elena Ricci |

Esecuzione (crea, poi allega, per tutti e otto; mostra solo gli esiti):

```sh
API_KEY_FILE=sinergia-infra/linux/cache/client-api/collaudo-replit.key \
  python3 sinergia-client-api/scripts/collaudo-8-documenti.py --upload
```

Esito del 21/11/2026: per tutti e otto `CREATED` con workflow avviato e `FILE_ATTACHED` (201/201). Ripetere lo script produce 409 sulla creazione perché gli `id_documento` sono fissi.

## 7. Verifica nel Documentale

Accedere al Documentale (porta 5000) come `admin` / `Test1234!`, aprire l'entità **Documento**: i record compaiono con titolo uguale al nome del file e il PDF nel pannello Asset. Lo stesso controllo via API: login `POST /sinergia-client-doc/authenticate/login/` e ricerca `POST /sinergia-client-doc/clients/users/profiles/entities/search/paged/` con header `collectionName: document`. Nel collaudo la ricerca ha restituito i documenti con `AssetDocument` valorizzato.

## 8. Problemi frequenti

* `CREATED_WITHOUT_WORKFLOW`: dopo un riavvio il container KIE non è stato ricaricato; ripubblicare la versione BPMN dall'Admin e riprovare con un nuovo `id_documento`.
* 403 `FIELDS_NOT_WRITABLE`: il JSON contiene un campo non scrivibile dal profilo di servizio.
* 422 sul file: ricalcolare dimensione e SHA-256 dal file effettivamente inviato.
