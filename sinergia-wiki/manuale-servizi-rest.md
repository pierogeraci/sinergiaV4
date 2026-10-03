# Manuale dei servizi REST Sinergia

## Ambito e indirizzi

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

## Autenticazione e primo utilizzo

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

## Tenant, profilo e parametri

Il JWT determina utente e tenant. `x-profile-id` è facoltativo ma, se fornito,
deve indicare un profilo attivo proprio. Altrimenti l'Engine risolve il profilo
predefinito secondo le proprie regole.

Non inventare `x-role-id`, `x-group-id` o `x-username`: sono derivati dai dati
verificati; valori discordanti causano 403. `KeySession` e `keyApi` non autenticano.

Molti parametri legacy, compresi identificativi, filtri e paginazione, sono
**header**, non query string. La posizione esatta è indicata nel catalogo.
I nomi `jcrUUID`/`itemJCRUUID` sono mantenuti nel contratto: usare gli identificativi
restituiti dai servizi, senza dedurne il formato dal nome.

## Flussi applicativi

1. Login → elenco profili → eventuale selezione di un profilo proprio.
2. Catalogo entità → configurazione dell'entità → ricerca paginata.
3. Lettura item → azioni consentite → eventuale esecuzione dell'azione.
4. Upload/versioni/download: rispettare il tipo di corpo dichiarato per ciascun
   endpoint. Non presumere che ogni download restituisca un URL o un JSON uniforme.

I corpi di item, regole, azioni e filtri dipendono dalla configurazione
dell'entità. La specifica usa schemi generici dove il codice espone `Object`:
non esiste un JSON universale di creazione valido per tutte le entità.
Anche una risposta 200 va interpretata secondo il risultato applicativo.

## Errori e uso affidabile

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

## HL7 e vincoli di sicurezza

Il REST HL7 richiede JWT oppure `X-API-Key` con permesso esplicito. Le chiavi sono
legate a tenant/profilo e possono essere revocate o ruotate senza riavvio.
Il listener TCP MLLP non autenticato è disabilitato e non può essere riattivato
con un flag. Il REST restituisce ACK AA/AE/AR in `data`, correlati al control ID.
Vedere [Integrazioni e HL7](api-esterna-integrazioni-hl7.md) per provisioning,
contratto dei messaggi e cambi di compatibilità.

**Il logging non è stato modificato per richiesta dell'utente** e può ancora
registrare credenziali, token e contenuti. Usare dati di collaudo; non considerare
questa documentazione un'approvazione dell'esposizione pubblica.

## Manutenzione del riferimento

La specifica servita è generata dai controller e dal customizer OpenAPI.
Rigenerare catalogo e copia JSON dal servizio aggiornato con:

```sh
python3 sinergia-wiki/genera-manuale-rest.py
# oppure specificare l'URL interno effettivo:
python3 sinergia-wiki/genera-manuale-rest.py http://HOST:PORT/sinergia-api/v3/api-docs
```

Il generatore usa soltanto la documentazione pubblica, senza credenziali e senza
invocare endpoint di business.

## Catalogo completo delle operazioni

Riferimento generato dalla specifica del servizio. I percorsi sotto sono relativi a `/sinergia-api`.

Gli errori HTTP downstream mantengono lo status con un codice stabile, senza esporre il corpo interno. Timeout e limiti sono descritti in [Limiti ed errori](api-esterna-limiti.md). `Object` o schema generico non implica accettazione di qualsiasi payload.


### Application Access Management


#### `POST /v1/api/authenticate/login/`

Login a user through their credentials

**Identificativo OpenAPI:** `userLogin_1`. **Autenticazione:** pubblico (credenziali nel corpo).

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant applicativo richiesto |

**Corpo:** obbligatorio.
- `application/json`: UserAuthDTO.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/authenticate/login/token/`

Login a user through their token

**Identificativo OpenAPI:** `userLogin`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/authenticate/logout/`

Logout a user through their credentials

**Identificativo OpenAPI:** `userLogout`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant autenticato |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: UserAuthDTO.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/authenticate/logout/token/`

Logout a user through their token

**Identificativo OpenAPI:** `userLogoutByToken`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/authenticate/password/change/`

Change your password

**Identificativo OpenAPI:** `userPasswordChange`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: UserChangePasswordDTO.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

### HL7 Management


#### `POST /v1/api/hl7/postMessageHL7/`

HL7 v2.5 ADT A01/A04/A08, un messaggio ER7 con segmenti separati da CR. data contiene ACK HL7: AA solo su true, AE su errore applicativo, AR su rifiuto. MSA-2 conserva MSH-10. HTTP 400 se non interpretabile, 413 oltre 256 KiB. Autenticazione JWT oppure X-API-Key con permesso POST /v1/api/hl7/postMessageHL7/.

**Identificativo OpenAPI:** `hl7`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: string.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

### Item Management


#### `GET /v1/api/users/profiles/items/`

Retrieve the identified Item

**Identificativo OpenAPI:** `getItemByJcrUUID`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/actions/`

Perform action on Item

**Identificativo OpenAPI:** `runActionOnItem`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Attribute indicating the jcrUUID of the container |
| `actionName` | header | sì | string | Attribute indicating the name of the action |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/assets/`

Delete the identified asset

**Identificativo OpenAPI:** `deleteItemAsset`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `assetJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/assets/`

Retrieve the list of assets associated with the identified Item

**Identificativo OpenAPI:** `getAllItemAssets`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/assets/actions/`

Method that load files and performs the Action with updated Item data

**Identificativo OpenAPI:** `uploadFileAndRunAction`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Attribute indicating the jcrUUID of the container |
| `actionName` | header | sì | string | Attribute indicating the name of the action |
| `dataItem` | query | sì | object | Generic object, ask for more information |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** facoltativo.
- `multipart/form-data`: object.
  - `file`: string/binary.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/items/assets/lock/`

Lock the identified asset

**Identificativo OpenAPI:** `lockAsset`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/assets/multi/`

Delete all identified assets

**Identificativo OpenAPI:** `deleteItemAssetsMulti`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `assetJcrUUIDList` | header | sì | string | Attribute indicating the jcrUUID list of the assets |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/items/assets/restore/version/`

Restore the identified asset version

**Identificativo OpenAPI:** `restoreItemAssetVersion`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `version` | header | sì | string | Attribute indicating the asset version |
| `assetJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `increaseType` | header | sì | string | Attribute indicating the type of increment that the asset version must have (major / minor) |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/items/assets/unlock/`

Unlock the identified asset

**Identificativo OpenAPI:** `unlockAsset`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/assets/update/version/`

Update the version of the identified asset

**Identificativo OpenAPI:** `updateItemAssetVersion`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `assetJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.
  - `file`: string/binary.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/assets/upload/`

Load a temporary document into the framework

**Identificativo OpenAPI:** `uploadFile`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.
  - `file`: string/binary.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/assets/version/`

Delete the identified asset version

**Identificativo OpenAPI:** `deleteItemAssetVersion`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `version` | header | sì | string | Attribute indicating the asset version |
| `assetJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/attachs/`

Delete the identified attachment

**Identificativo OpenAPI:** `deleteItemAttach`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the attachment |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/attachs/`

Create an attachment

**Identificativo OpenAPI:** `saveItemAttach`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.
  - `file`: string/binary.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/collaborators/`

Delete collaborator to the identified Item

**Identificativo OpenAPI:** `removeItemCollaborators`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `structuredJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of record of structured property |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/collaborators/`

Retrieve the list of collaborators for the identified Item

**Identificativo OpenAPI:** `getItemCollaborators`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/collaborators/`

Add collaborators to the identified Item

**Identificativo OpenAPI:** `addItemCollaborators`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `profileJcrUUIDList` | header | sì | string | Attribute indicating the list of profiles |
| `permission` | header | sì | string | Attribute indicating the permissions given to the new collaborator of the Item |
| `notify` | header | sì | boolean | Attribute indicating whether to send an email to the new collaborator |
| `text` | header | no | string | Attribute indicating the text to be sent in the email to the new collaborator |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/favorites/`

Remove the identified Item from favorites for the authenticated user

**Identificativo OpenAPI:** `deleteItemUserProfileFavorite`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/favorites/`

Add the identified Item for the authenticated user

**Identificativo OpenAPI:** `saveItemUserProfileFavorite`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/files/download/`

Download the identified asset

**Identificativo OpenAPI:** `downloadFile`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `version` | header | no | string | Attribute indicating the asset version |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: array di string/byte)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/files/download/multi/`

Download all identified assets

**Identificativo OpenAPI:** `downloadMultiFile`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUIDList` | header | sì | string | Attribute indicating the jcrUUID list of the items |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: array di string/byte)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/histories/`

Retrieve the history of actions performed for the identified Item

**Identificativo OpenAPI:** `getAllItemHistories`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `search` | header | no | string | Attribute containing parameters to be used in searching for data |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/notes/`

Remove the association between the identified note and the identified Item

**Identificativo OpenAPI:** `deleteItemNote`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the note |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/notes/`

Create a note and associate with the identified Item

**Identificativo OpenAPI:** `createItemNote`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/items/notes/`

Update the identified note

**Identificativo OpenAPI:** `updateItemNote`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the note |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/notesAttachs/all/`

Retrieve the list of notes and attachments for the identified Item

**Identificativo OpenAPI:** `getAllItemNotesAttachs`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `note` | header | sì | boolean | Attribute that indicates whether the Notes are displayed |
| `attachment` | header | sì | boolean | Attribute that indicates whether the Attachments are displayed |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/properties/available/values/`

Retrieves the list of values that can be associated with the identified property

**Identificativo OpenAPI:** `findAvailableValuesByFilters`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | no | string | Attribute indicating the jcrUUID of the item |
| `entityType` | header | sì | string | Attribute indicating the type of entity |
| `propertyNameList` | header | sì | string | Attribute indicating the list of property names |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/reference/search/`

Retrieves the paginated list of the Items that can be associated, such as weakreference, to the identified property

**Identificativo OpenAPI:** `findItemsReferenceByFilters`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Attribute of the maximum amount of data to locate |
| `entityType` | header | sì | string | Attribute indicating the type of entity |
| `searchId` | header | no | string | Identification attribute of searches |
| `search` | header | no | string | Attribute containing parameters to be used in searching for data |
| `propertyName` | header | sì | string | Attribute indicating the name of the property |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/relatedItems/`

Retrieve the list of items related to the identified Item

**Identificativo OpenAPI:** `relatedItems`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/rules/`

Execute the identified rule

**Identificativo OpenAPI:** `executeRule`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/items/tags/`

Remove association between tag and Item

**Identificativo OpenAPI:** `deleteItemTag`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `tagJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the tag |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/tags/`

Retrieve the tag list of an Item

**Identificativo OpenAPI:** `getAllItemTags`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/items/tags/`

Create a tag and associate it with an Item

**Identificativo OpenAPI:** `saveItemTag`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `tag` | header | sì | string | Attribute indicating the tag |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/items/tags/`

Associate a tag with an Item

**Identificativo OpenAPI:** `associateItemTag`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `tagJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the tag |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/versions/`

Retrieve the list of versions of an asset

**Identificativo OpenAPI:** `getItemVersions`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: object)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/workflow/`

Retrieve the workflow image of the identified Item

**Identificativo OpenAPI:** `getItemWorkflowImage`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the item |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/items/{entityType}/new/`

Retrieve the structure of a new Item

**Identificativo OpenAPI:** `getNewItemActionsPermissions`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `entityType` | path | sì | string | Attribute indicating the type of entity |
| `containerJcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the container |
| `jcrUUIDOrigin` | header | no | string | Attribute that indicates the jcrUUID of the starting Item in case of creation from lookup |
| `textOrigin` | header | no | string | Attribute that indicates the text typed by the user in the field in case of creation from lookup |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

### User Management


#### `GET /v1/api/users/profiles/`

Retrieve the list of Active Profiles of the Authenticated User

**Identificativo OpenAPI:** `getUserProfilesByIdUserAndActive`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/currentlyUsed/`

Retrieve the profile Currently in Use by the Authenticated User

**Identificativo OpenAPI:** `getUserProfileByIdUserAndCurrentlyUsed`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/currentlyUsed/`

Set the Profile Currently in Use by the Authenticated User

**Identificativo OpenAPI:** `saveUserProfileCurrentlyUsedByIdUser`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | Attribute indicating the jcrUUID of the profile |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/entities/`

Retrieve the list of entities visible to the authenticated user profile

**Identificativo OpenAPI:** `getEntities`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/entities/config/`

Retrieve the configurations of the identified entities

**Identificativo OpenAPI:** `getUserProfileEntitiesConfig`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `entityTypes` | header | sì | string | Attribute indicating the list of entity types |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: object)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/entities/config/widgets/`

Retrieve the Workplace Widgets Configuration

**Identificativo OpenAPI:** `getWidgetsConfigs`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/entities/search/count/`

Retrieve the number of total items of the search previously performed through its identifying attribute

**Identificativo OpenAPI:** `getCount`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | no | string | Identification attribute of searches |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `DELETE /v1/api/users/profiles/entities/search/paged/`

Delete the search previously performed through its identifying attribute

**Identificativo OpenAPI:** `deleteQuery`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | sì | string | Identification attribute of searches |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/entities/search/paged/`

Retrieve the next page of the previously performed search through its identifying attribute

**Identificativo OpenAPI:** `getPage`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | no | string | Identification attribute of searches |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `POST /v1/api/users/profiles/entities/search/paged/`

Perform a search on the items of the documentary

**Identificativo OpenAPI:** `findPagedItemsByFilters`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Attribute of the maximum amount of data to locate |
| `orderBy` | header | sì | string | Attribute to be used to sort the data |
| `type` | header | sì | string | Attribute indicating the type of data sorting (ASC / DESC) |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Corpo:** obbligatorio.
- `application/json`: object.

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/notifications/paged/`

Retrieve the notification page list for the authenticated user profile

**Identificativo OpenAPI:** `getAllPagedUserProfileNotificationsItemsByUserProfile`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Attribute of the maximum amount of data to locate |
| `offset` | header | sì | string | Attribute of the page number of the data to be displayed |
| `orderBy` | header | sì | string | Attribute to be used to sort the data |
| `type` | header | sì | string | Attribute indicating the type of data sorting (ASC / DESC) |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/notifications/reads/`

Mark the identified notification as read

**Identificativo OpenAPI:** `saveReadUserProfileNotification`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `idUserProfileNotification` | header | sì | string | Identification attribute of notification |
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `PUT /v1/api/users/profiles/notifications/reads/all/`

Mark all notifications of the authenticated user profile as read

**Identificativo OpenAPI:** `saveReadAllUserProfileNotification`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

#### `GET /v1/api/users/profiles/notifications/unreads/count/`

Counts all unread notifications of the authenticated user profile

**Identificativo OpenAPI:** `getUserProfileNotificationsUnread`. **Autenticazione:** Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine. |

**Risposte dichiarate:**
- **200** — OK (*/*: ResultResponse)
- **504** — DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo. (application/json: object)
- **429** — RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi. (application/json: object)
- **400** — Richiesta non valida: header obbligatori mancanti o JSON non leggibile. (application/json: object)
- **401** — Credenziali assenti, token non valido/scaduto o autenticazione rifiutata. (application/json: object)
- **413** — REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato. (application/json: object)
- **403** — Tenant/identità discordante, utente disabilitato o profilo non ammesso. (application/json: object)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect. (application/json: object)
- **503** — DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED. (application/json: object)
- **default** — Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_ e data=null; corpo e header interni non sono esposti.

## Modelli dichiarati


### ResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `message` | object | non dichiarato |
| `data` | object | non dichiarato |

### UserChangePasswordDTO

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `oldPassword` | string | non dichiarato |
| `newPassword` | string | non dichiarato |
| `confirmPassword` | string | non dichiarato |
| `username` | string | non dichiarato |
| `passwordOld` | string | non dichiarato |
| `passwordNew` | string | non dichiarato |

### UserAuthDTO

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `username` | string | non dichiarato |
| `password` | string | non dichiarato |
| `language` | string | non dichiarato |
| `tenant` | string | non dichiarato |

Totale: **57 operazioni** su **44 percorsi**.
