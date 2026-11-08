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


### Autenticazione


#### `POST /v1/api/authenticate/login/`

Restituisce in data la stringa JWT, non un oggetto accessToken. Richiede utente attivo, tenant corrispondente e almeno un profilo attivo posseduto. Il controllo passa dall'Engine, non dalle sessioni legacy del Core. Verifica primo hop: Engine identità; nessuna chiamata applicativa Core. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `userLogin_1`. **Autenticazione:** pubblico (credenziali nel corpo).

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant del login; nel logout deve coincidere con il realm del JWT. |

**Corpo:** obbligatorio.
- `application/json`: UserAuthDTO.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Restituisce in data la stringa JWT, non un oggetto accessToken. Richiede utente attivo, tenant corrispondente e almeno un profilo attivo posseduto. Il controllo passa dall'Engine, non dalle sessioni legacy del Core. (application/json: TokenResultResponse)

#### `POST /v1/api/authenticate/login/token/`

data è lo stesso JWT ricevuto. Non cambia exp, non crea un refresh token e non prolunga la sessione. L'identità viene comunque risolta nuovamente. Verifica primo hop: Engine identità; nessuna chiamata applicativa Core. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `userLogin`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è lo stesso JWT ricevuto. Non cambia exp, non crea un refresh token e non prolunga la sessione. L'identità viene comunque risolta nuovamente. (application/json: TokenResultResponse)

#### `PUT /v1/api/authenticate/logout/`

data è un booleano del servizio legacy delle sessioni. Non è una revoca crittografica del JWT locale; se la sessione legacy non esiste può fallire. Eliminare il token dal chiamante, anche quando non è possibile chiudere la sessione. Non inviare credenziali di un altro utente. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `userLogout`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-tenant-id` | header | sì | string | Tenant del login; nel logout deve coincidere con il realm del JWT. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: UserAuthDTO.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è un booleano del servizio legacy delle sessioni. Non è una revoca crittografica del JWT locale; se la sessione legacy non esiste può fallire. Eliminare il token dal chiamante, anche quando non è possibile chiudere la sessione. Non inviare credenziali di un altro utente. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/authenticate/logout/token/`

data è un booleano atteso dal Core: la PUT esterna è delegata a POST nel Core e poi PUT nello user manager. Il servizio legacy cerca una sessione online e può fallire se non esiste. Il login locale diretto all'Engine non dimostra creazione di tale sessione. Anche un esito true non garantisce revoca del JWT. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `userLogoutByToken`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è un booleano atteso dal Core: la PUT esterna è delegata a POST nel Core e poi PUT nello user manager. Il servizio legacy cerca una sessione online e può fallire se non esiste. Il login locale diretto all'Engine non dimostra creazione di tale sessione. Anche un esito true non garantisce revoca del JWT. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/authenticate/password/change/`

data è booleano. Lo user manager locale usa l'username autenticato propagato, non quello nel corpo. oldPassword e newPassword sono letti; passwordOld/passwordNew sono alias dei medesimi valori. confirmPassword non è confrontato dal ramo locale: verificare l'uguaglianza nel chiamante. Nessuna revoca JWT è garantita dal cambio password. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `userPasswordChange`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: UserChangePasswordDTO.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è booleano. Lo user manager locale usa l'username autenticato propagato, non quello nel corpo. oldPassword e newPassword sono letti; passwordOld/passwordNew sono alias dei medesimi valori. confirmPassword non è confrontato dal ramo locale: verificare l'uguaglianza nel chiamante. Nessuna revoca JWT è garantita dal cambio password. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

### HL7 REST


#### `POST /v1/api/hl7/postMessageHL7/`

Inviare ER7 come text/plain UTF-8, segmenti CR, non JSON né framing MLLP. Sono ammessi ADT A01/A04/A08, MSH-11 P/T/D, MSH-3, MSH-5, MSH-10, PID-3 e PID-5 richiesti. data è ACK ER7: AA solo se la regola HL7 restituisce Boolean true; AE per false/null/altro o errore downstream; AR per messaggio interpretabile ma non ammesso. MSA-2 conserva MSH-10. HTTP 200 non è accettazione. Il timeout durante l'esecuzione regola viene convertito in AE, non necessariamente in HTTP 504. Nessuna deduplicazione garantita. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `hl7`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `text/plain`: string.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Inviare ER7 come text/plain UTF-8, segmenti CR, non JSON né framing MLLP. Sono ammessi ADT A01/A04/A08, MSH-11 P/T/D, MSH-3, MSH-5, MSH-10, PID-3 e PID-5 richiesti. data è ACK ER7: AA solo se la regola HL7 restituisce Boolean true; AE per false/null/altro o errore downstream; AR per messaggio interpretabile ma non ammesso. MSA-2 conserva MSH-10. HTTP 200 non è accettazione. Il timeout durante l'esecuzione regola viene convertito in AE, non necessariamente in HTTP 504. Nessuna deduplicazione garantita. (application/json: HL7ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

### Item e contenuti


#### `GET /v1/api/users/profiles/items/`

data è il DTO filtrato dell'item, non il documento Mongo grezzo. Usare l'ID restituito dalla ricerca. Il Core richiede itemId e collectionName, mentre API inoltra itemJCRUUID: integrazione non allineata. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getItemByJcrUUID`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il DTO filtrato dell'item, non il documento Mongo grezzo. Usare l'ID restituito dalla ricerca. Il Core richiede itemId e collectionName, mentre API inoltra itemJCRUUID: integrazione non allineata. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/actions/`

data è il risultato dinamico dell'azione. Il corpo deve derivare dal modello letto e conservare ID, metadati e campi richiesti. actionName deve essere presente fra le azioni autorizzate nella configurazione corrente; il nome SALVA è solo l'ipotesi della configurazione demo. Le regole possono sostituire il built-in, scrivere o avviare workflow. Nessuna idempotenza implicita. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: containerId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `runActionOnItem`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. |
| `actionName` | header | sì | string | Nome esatto dell'azione già configurata e ammessa per il profilo/item. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il risultato dinamico dell'azione. Il corpo deve derivare dal modello letto e conservare ID, metadati e campi richiesti. actionName deve essere presente fra le azioni autorizzate nella configurazione corrente; il nome SALVA è solo l'ipotesi della configurazione demo. Le regole possono sostituire il built-in, scrivere o avviare workflow. Nessuna idempotenza implicita. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/assets/`

data booleano. itemJcrUUID è padre e assetJcrUUID è asset. La cancellazione è distruttiva e può eliminare il file associato: non confonderla con unlock. Core usa itemId/assetId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemAsset`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. itemJcrUUID è padre e assetJcrUUID è asset. La cancellazione è distruttiva e può eliminare il file associato: non confonderla con unlock. Core usa itemId/assetId/collectionName. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/assets/`

data descrive asset associati, ID e metadati; non contiene necessariamente il binario. Permessi sui contenuti/asset possono differire da quelli sull'item padre. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getAllItemAssets`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data descrive asset associati, ID e metadati; non contiene necessariamente il binario. Permessi sui contenuti/asset possono differire da quelli sull'item padre. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/assets/actions/`

Multipart esplicito: file è la parte binaria; dataItem è un campo testuale contenente JSON, non una parte application/json. Deve contenere data.sinergiaFileAsset.asset.assetList come array: il controller aggiunge il descrittore del file e delega l'azione. data è il risultato dinamico dell'azione. Upload e azione non sono una transazione atomica; un errore può lasciare un file temporaneo. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `uploadFileAndRunAction`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `containerJcrUUID` | header | no | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. |
| `actionName` | header | sì | string | Nome esatto dell'azione già configurata e ammessa per il profilo/item. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `multipart/form-data`: object.
  - `file`: string/binary.
  - `dataItem`: string.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Multipart esplicito: file è la parte binaria; dataItem è un campo testuale contenente JSON, non una parte application/json. Deve contenere data.sinergiaFileAsset.asset.assetList come array: il controller aggiunge il descrittore del file e delega l'azione. data è il risultato dinamico dell'azione. Upload e azione non sono una transazione atomica; un errore può lasciare un file temporaneo. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/items/assets/lock/`

data è l'esito dinamico del lock. jcrUUID è ID asset, non ID item padre. Il lock non estende JWT e non equivale a una transazione. Core richiede itemId e collectionName anziché jcrUUID. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `lockAsset`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è l'esito dinamico del lock. jcrUUID è ID asset, non ID item padre. Il lock non estende JWT e non equivale a una transazione. Core richiede itemId e collectionName anziché jcrUUID. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/assets/multi/`

data booleano. assetJcrUUIDList è stringa-lista, non array JSON. Nessuna atomicità o rollback multi-file dichiarati. Core usa itemId/assetIdList/collectionName; esempio con un solo ID. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetIdList, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemAssetsMulti`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `assetJcrUUIDList` | header | sì | string | Stringa-lista di asset associati; esempio con un solo ID. Separatore da verificare. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. assetJcrUUIDList è stringa-lista, non array JSON. Nessuna atomicità o rollback multi-file dichiarati. Core usa itemId/assetIdList/collectionName; esempio con un solo ID. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/items/assets/restore/version/`

data è il risultato del ripristino. increaseType è stringa di strategia versione delegata, non enum imposto dall'API. L'AssetService Engine riconosce major/minor senza distinguere maiuscole. Crea una nuova versione del contenuto recuperato, con metadato restoredFrom, anziché cancellare il passato. Core usa assetId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `restoreItemAssetVersion`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `version` | header | sì | string | Identificatore testuale di versione restituito dall'elenco versioni. |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. |
| `increaseType` | header | sì | string | Strategia di incremento delegata; nessun enum garantito al confine. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il risultato del ripristino. increaseType è stringa di strategia versione delegata, non enum imposto dall'API. L'AssetService Engine riconosce major/minor senza distinguere maiuscole. Crea una nuova versione del contenuto recuperato, con metadato restoredFrom, anziché cancellare il passato. Core usa assetId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/items/assets/unlock/`

data è esito dinamico. Richiede identità autorizzata al rilascio; non forza il lock di un altro utente. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `unlockAsset`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è esito dinamico. Richiede identità autorizzata al rilascio; non forza il lock di un altro utente. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/assets/update/version/`

data dinamico. assetJcrUUID è l'asset da aggiornare. Il binding @RequestBody MultipartFile non è un multipart standard verificato; l'esempio -F è diagnostico. Core richiede assetId, increaseType e collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: assetId, increaseType, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `updateItemAssetVersion`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `multipart/form-data`: object.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico. assetJcrUUID è l'asset da aggiornare. Il binding @RequestBody MultipartFile non è un multipart standard verificato; l'esempio -F è diagnostico. Core richiede assetId, increaseType e collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/assets/upload/`

data è il descrittore dinamico del file temporaneo, da riusare nell'azione di salvataggio, non il file binario. @RequestBody MultipartFile non dimostra binding multipart standard: esempio diagnostico non garantito, come per gli allegati. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `uploadFile`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `multipart/form-data`: object.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il descrittore dinamico del file temporaneo, da riusare nell'azione di salvataggio, non il file binario. @RequestBody MultipartFile non dimostra binding multipart standard: esempio diagnostico non garantito, come per gli allegati. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/assets/version/`

data dinamico. version deve provenire dal catalogo dell'asset. Operazione distruttiva: non eseguire in Swagger su dati reali. Core richiede assetId invece di assetJcrUUID. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemAssetVersion`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `version` | header | sì | string | Identificatore testuale di versione restituito dall'elenco versioni. |
| `assetJcrUUID` | header | sì | string | ID asset restituito dall'elenco asset, non ID dell'item padre. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico. version deve provenire dal catalogo dell'asset. Operazione distruttiva: non eseguire in Swagger su dati reali. Core richiede assetId invece di assetJcrUUID. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/attachs/`

data booleano. jcrUUID è l'allegato ottenuto dalle associazioni, non il nome del file. Il Core usa attachmentId/itemId/collectionName: l'inoltro API corrente non è allineato. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemAttach`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. jcrUUID è l'allegato ottenuto dalle associazioni, non il nome del file. Il Core usa attachmentId/itemId/collectionName: l'inoltro API corrente non è allineato. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/attachs/`

data booleano, non contenuto binario. Divergenza: il controller dichiara @RequestBody MultipartFile, non @RequestPart. Non esiste un binding multipart standard dimostrato per questa rotta. L'esempio -F è solo diagnostico, non una ricetta di upload funzionante. Il servizio converte il file in FileDTO per il Core se il binding riesce. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveItemAttach`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `multipart/form-data`: object.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano, non contenuto binario. Divergenza: il controller dichiara @RequestBody MultipartFile, non @RequestPart. Non esiste un binding multipart standard dimostrato per questa rotta. L'esempio -F è solo diagnostico, non una ricetta di upload funzionante. Il servizio converte il file in FileDTO per il Core se il binding riesce. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/collaborators/`

data dinamico. structuredJcrUUID è l'identità strutturata restituita dall'elenco, non necessariamente userId. Riduce accessi; Core usa structuredId/itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, structuredId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `removeItemCollaborators`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `structuredJcrUUID` | header | sì | string | Identificatore strutturato del collaboratore ottenuto dall'elenco. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico. structuredJcrUUID è l'identità strutturata restituita dall'elenco, non necessariamente userId. Riduce accessi; Core usa structuredId/itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/collaborators/`

data dinamico descrive profili/strutture e permessi concessi. Non è l'elenco globale degli utenti. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getItemCollaborators`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico descrive profili/strutture e permessi concessi. Non è l'elenco globale degli utenti. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/collaborators/`

data dinamico. profileJcrUUIDList identifica profili destinatari; permission è stringa configurata, non ruolo arbitrario. notify obbligatorio controlla la notifica, text è il testo opzionale. Modifica autorizzazioni e può inviare notifiche. Core usa itemId/profileIdList/collectionName: inoltro non allineato. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, profileIdList, collectionName. Parametri facoltativi al confine ma richiesti dal Core: text. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `addItemCollaborators`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `profileJcrUUIDList` | header | sì | string | Stringa-lista di profili destinatari; separatore da verificare. |
| `permission` | header | sì | string | Permesso di collaborazione ammesso dalla configurazione; non privilegio libero. |
| `notify` | header | sì | boolean | Booleano: inviare la notifica ai collaboratori, se supportato a valle. |
| `text` | header | no | string | Testo opzionale di notifica, non identità del collaboratore. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico. profileJcrUUIDList identifica profili destinatari; permission è stringa configurata, non ruolo arbitrario. notify obbligatorio controlla la notifica, text è il testo opzionale. Modifica autorizzazioni e può inviare notifiche. Core usa itemId/profileIdList/collectionName: inoltro non allineato. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/favorites/`

data dinamico; non cancella l'item né preferenze di altri profili. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemUserProfileFavorite`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico; non cancella l'item né preferenze di altri profili. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/favorites/`

data dinamico. La preferenza è per-profilo: non sovrascrive i preferiti altrui e non rende pubblico l'item. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveItemUserProfileFavorite`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dinamico. La preferenza è per-profilo: non sovrascrive i preferiti altrui e non rende pubblico l'item. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/files/download/`

Il corpo di successo è binario, non ResultResponse. itemJcrUUID identifica l'asset; version omesso richiede la versione di default downstream. Content-Disposition propone nome ed estensione; il chiamante deve sanificare il nome prima di scriverlo su disco. Core richiede itemId invece di itemJCRUUID e version obbligatoria. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: version. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `downloadFile`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `version` | header | no | string | Identificatore testuale di versione restituito dall'elenco versioni. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **404** — File non disponibile: il controller solleva NotFoundException se il FileDTO è nullo/non utilizzabile. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Il corpo di successo è binario, non ResultResponse. itemJcrUUID identifica l'asset; version omesso richiede la versione di default downstream. Content-Disposition propone nome ed estensione; il chiamante deve sanificare il nome prima di scriverlo su disco. Core richiede itemId invece di itemJCRUUID e version obbligatoria. (application/octet-stream: string/binary)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/files/download/multi/`

Il successo è binario con Content-Disposition, non lista JSON. Il tipo octet-stream non garantisce MIME ZIP anche se l'implementazione può produrre un archivio. itemJcrUUIDList è una stringa-lista; Nel primo hop il nome itemJCRUUIDList coincide ignorando maiuscole. Entity inoltra query entityId mentre Engine richiede entityIds come List: disallineamento nel secondo hop. Il contratto di lista esterno non è collaudato, esempio con un solo ID. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `downloadMultiFile`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUIDList` | header | sì | string | Stringa-lista degli ID asset; esempio con un solo ID. Separatore da verificare. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **404** — File non disponibile: il controller solleva NotFoundException se il FileDTO è nullo/non utilizzabile. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Il successo è binario con Content-Disposition, non lista JSON. Il tipo octet-stream non garantisce MIME ZIP anche se l'implementazione può produrre un archivio. itemJcrUUIDList è una stringa-lista; Nel primo hop il nome itemJCRUUIDList coincide ignorando maiuscole. Entity inoltra query entityId mentre Engine richiede entityIds come List: disallineamento nel secondo hop. Il contratto di lista esterno non è collaudato, esempio con un solo ID. (application/octet-stream: string/binary)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/histories/`

data è lo storico dinamico. search è una stringa facoltativa inoltrata come filtro, non un oggetto query standard. Il Core corrente la richiede: facoltatività al confine non significa facoltatività end-to-end. La lettura non ripristina una versione né un workflow. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: search. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getAllItemHistories`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `search` | header | no | string | Filtro testuale facoltativo qui; sintassi definita dal servizio downstream. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è lo storico dinamico. search è una stringa facoltativa inoltrata come filtro, non un oggetto query standard. Il Core corrente la richiede: facoltatività al confine non significa facoltatività end-to-end. La lettura non ripristina una versione né un workflow. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/notes/`

data booleano. La semantica richiesta è rimozione della relazione; non presumere cancellazione globale della nota se condivisa. A valle gli header noteId/itemId/collectionName non coincidono. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemNote`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. La semantica richiesta è rimozione della relazione; non presumere cancellazione globale della nota se condivisa. A valle gli header noteId/itemId/collectionName non coincidono. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/notes/`

data booleano dell'adapter API, non ID della nota. Il modello Engine della nota usa text; altri campi dipendono dalla configurazione. Rileggere le associazioni per ottenere l'ID della nota. Il Core richiede itemId e collectionName non inoltrati con quei nomi. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `createItemNote`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano dell'adapter API, non ID della nota. Il modello Engine della nota usa text; altri campi dipendono dalla configurazione. Rileggere le associazioni per ottenere l'ID della nota. Il Core richiede itemId e collectionName non inoltrati con quei nomi. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/items/notes/`

data booleano. jcrUUID identifica la nota, itemJcrUUID l'item padre. Non scambiare i due. Riutilizzare il modello della nota corrente. A valle i nomi sono noteId e itemId con collectionName: disallineamento. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `updateItemNote`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. jcrUUID identifica la nota, itemJcrUUID l'item padre. Non scambiare i due. Riutilizzare il modello della nota corrente. A valle i nomi sono noteId e itemId con collectionName: disallineamento. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/notesAttachs/all/`

data è la lista dinamica richiesta; note e attachment sono booleani obbligatori indipendenti. true/false devono essere valori HTTP convertibili in Boolean. Non restituisce automaticamente i file binari. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getAllItemNotesAttachs`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `note` | header | sì | boolean | Booleano: includere le note nella lettura. |
| `attachment` | header | sì | boolean | Booleano: includere gli allegati nella lettura. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è la lista dinamica richiesta; note e attachment sono booleani obbligatori indipendenti. true/false devono essere valori HTTP convertibili in Boolean. Non restituisce automaticamente i file binari. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/properties/available/values/`

data dipende dai provider configurati per le proprietà. propertyNameList è separata da virgole dal controller Engine. itemJcrUUID omesso indica contesto nuovo solo se supportato a valle. Non sono valori universalmente enumerabili. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `findAvailableValuesByFilters`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | no | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `entityType` | header | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. |
| `propertyNameList` | header | sì | string | Nomi tecnici separati da virgole nel controller Engine; esempio con un solo nome. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dipende dai provider configurati per le proprietà. propertyNameList è separata da virgole dal controller Engine. itemJcrUUID omesso indica contesto nuovo solo se supportato a valle. Non sono valori universalmente enumerabili. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/reference/search/`

data dipende dalla proprietà di riferimento e dai filtri. entityType e propertyName identificano l'entità/proprietà configurate, non la collection arbitraria. filters è il corpo dinamico. search e searchId sono opzionali qui ma obbligatori nel Core; limit è inoltrato dall'API ma non consumato dal controller Core corrente. Secondo hop: Entity invia POST /search/weakReference mentre Engine dichiara GET; filters e searchKey non sono parametri del controller Engine corrente. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Parametri facoltativi al confine ma richiesti dal Core: searchId, search. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `findItemsReferenceByFilters`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. |
| `entityType` | header | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. |
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. |
| `search` | header | no | string | Filtro testuale facoltativo qui; sintassi definita dal servizio downstream. |
| `propertyName` | header | sì | string | Nome tecnico della proprietà di riferimento nella configurazione dell'entità. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data dipende dalla proprietà di riferimento e dai filtri. entityType e propertyName identificano l'entità/proprietà configurate, non la collection arbitraria. filters è il corpo dinamico. search e searchId sono opzionali qui ma obbligatori nel Core; limit è inoltrato dall'API ma non consumato dal controller Core corrente. Secondo hop: Entity invia POST /search/weakReference mentre Engine dichiara GET; filters e searchKey non sono parametri del controller Engine corrente. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/relatedItems/`

data è la lista dinamica dei riferimenti all'item. Non è l'albero delle cartelle e non espone automaticamente parentId. Rispetta i permessi del profilo. Core usa itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `relatedItems`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è la lista dinamica dei riferimenti all'item. Non è l'albero delle cartelle e non espone automaticamente parentId. Rispetta i permessi del profilo. Core usa itemId/collectionName. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/rules/`

Il corpo è un DTO di invocazione con name, parameters ed entityIdList, non il DTO Admin contenente code/language. data è arbitrario secondo la regola già configurata. Non inviare codice Java. Il permesso di rotta non restringe il nome regola; l'affidabilità dei permessi calcolati resta un tema distinto. Una regola può scrivere dati anche quando il suo nome sembra descrivere una consultazione. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `executeRule`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Il corpo è un DTO di invocazione con name, parameters ed entityIdList, non il DTO Admin contenente code/language. data è arbitrario secondo la regola già configurata. Non inviare codice Java. Il permesso di rotta non restringe il nome regola; l'affidabilità dei permessi calcolati resta un tema distinto. Una regola può scrivere dati anche quando il suo nome sembra descrivere una consultazione. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/items/tags/`

data è l'esito dinamico della rimozione. Non promette cancellazione globale del tag. Il Core richiede tagId/itemId. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteItemTag`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `tagJcrUUID` | header | sì | string | ID del tag esistente restituito dalla lista tag. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è l'esito dinamico della rimozione. Non promette cancellazione globale del tag. Il Core richiede tagId/itemId. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/tags/`

data è lista di tag con ID utilizzabili nelle associazioni. Un tag è una risorsa tecnica, non necessariamente un'entità configurabile autonoma. Il Core richiede itemId. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getAllItemTags`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è lista di tag con ID utilizzabili nelle associazioni. Un tag è una risorsa tecnica, non necessariamente un'entità configurabile autonoma. Il Core richiede itemId. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/items/tags/`

data booleano: il testo è nell'header tag, non in JSON. Rileggere la lista per l'ID. Retry non controllati possono creare risorse duplicate. Il Core richiede itemId; collectionName è facoltativo a valle. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveItemTag`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `tag` | header | sì | string | Testo del tag da creare; non ID di un tag esistente. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano: il testo è nell'header tag, non in JSON. Rileggere la lista per l'ID. Retry non controllati possono creare risorse duplicate. Il Core richiede itemId; collectionName è facoltativo a valle. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/items/tags/`

data booleano. tagJcrUUID identifica un tag esistente; non è testo libero. Richiede autorizzazioni di scrittura e campo tag. A valle tagId/itemId non coincidono con gli header API. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `associateItemTag`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `tagJcrUUID` | header | sì | string | ID del tag esistente restituito dalla lista tag. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. tagJcrUUID identifica un tag esistente; non è testo libero. Richiede autorizzazioni di scrittura e campo tag. A valle tagId/itemId non coincidono con gli header API. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/versions/`

data è il catalogo delle versioni. Non promette il versionamento di ogni item applicativo. Usare gli identificatori versione restituiti, non numeri inventati; il parametro esterno itemJcrUUID indica qui l'asset. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getItemVersions`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il catalogo delle versioni. Non promette il versionamento di ogni item applicativo. Usare gli identificatori versione restituiti, non numeri inventati; il parametro esterno itemJcrUUID indica qui l'asset. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/workflow/`

data contiene byte[] serializzato in JSON, tipicamente stringa Base64 con Jackson. Questa rotta non restituisce direttamente image/png né un download octet-stream. Richiede workflow associato all'item; il Core richiede itemId/collectionName. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getItemWorkflowImage`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `itemJcrUUID` | header | sì | string | ID restituito dell'item; per versions/download indica l'asset. Nome legacy, String; formato non imposto dal controller. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data contiene byte[] serializzato in JSON, tipicamente stringa Base64 con Jackson. Questa rotta non restituisce direttamente image/png né un download octet-stream. Richiede workflow associato all'item; il Core richiede itemId/collectionName. (application/json: WorkflowImageResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/items/{entityType}/new/`

data è il modello con valori iniziali e permessi: questa GET non salva l'item. containerJcrUUID è contesto workflow, non cartella padre. È obbligatorio al confine, ma a valle si chiama containerId ed è facoltativo. Non è esposto parentId dalla API esterna. Gli header di origine sono metadati opzionali e non autorizzano la creazione. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getNewItemActionsPermissions`. **Autenticazione:** Bearer JWT oppure X-API-Key provisionata.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `entityType` | path | sì | string | Nome tecnico di entità restituito dal catalogo, non etichetta né tenant. |
| `containerJcrUUID` | header | sì | string | Contesto workflow; non è il padre gerarchico. Non inventare un container operativo. |
| `jcrUUIDOrigin` | header | no | string | ID di origine opzionale del modello nuovo; non autorizza accessi. |
| `textOrigin` | header | no | string | Testo di origine opzionale; non è un riferimento autenticato. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il modello con valori iniziali e permessi: questa GET non salva l'item. containerJcrUUID è contesto workflow, non cartella padre. È obbligatorio al confine, ma a valle si chiama containerId ed è facoltativo. Non è esposto parentId dalla API esterna. Gli header di origine sono metadati opzionali e non autorizzano la creazione. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

### Profili e cataloghi


#### `GET /v1/api/users/profiles/`

data è una lista dinamica di profili. Conservare gli ID restituiti, non assumere ID numerici SQL. L'utente deve già possedere un profilo risolvibile, anche per questa chiamata. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getUserProfilesByIdUserAndActive`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è una lista dinamica di profili. Conservare gli ID restituiti, non assumere ID numerici SQL. L'utente deve già possedere un profilo risolvibile, anche per questa chiamata. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/currentlyUsed/`

data descrive il profilo corrente. Senza x-profile-id il confine risolve il predefinito sull'Engine; un header seleziona il contesto della richiesta, non dimostra che la preferenza persistita sia cambiata. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getUserProfileByIdUserAndCurrentlyUsed`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data descrive il profilo corrente. Senza x-profile-id il confine risolve il predefinito sull'Engine; un header seleziona il contesto della richiesta, non dimostra che la preferenza persistita sia cambiata. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/currentlyUsed/`

jcrUUID è il profilo destinatario, diverso dal x-profile-id di contesto. Entrambi devono appartenere all'utente. data è riletto dopo la scrittura. Divergenza: il Core richiede itemId mentre l'API inoltra jcrUUID; non dare per riuscita la persistenza. Per il contesto usare x-profile-id. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: itemId. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveUserProfileCurrentlyUsedByIdUser`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `jcrUUID` | header | sì | string | ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. jcrUUID è il profilo destinatario, diverso dal x-profile-id di contesto. Entrambi devono appartenere all'utente. data è riletto dopo la scrittura. Divergenza: il Core richiede itemId mentre l'API inoltra jcrUUID; non dare per riuscita la persistenza. Per il contesto usare x-profile-id. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/entities/`

data è il catalogo configurato e autorizzato. Il nome tecnico entityType va ottenuto qui; etichette visibili e nomi di collection non sono sinonimi. Una lista vuota non autorizza a usare direttamente una rotta interna. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getEntities`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il catalogo configurato e autorizzato. Il nome tecnico entityType va ottenuto qui; etichette visibili e nomi di collection non sono sinonimi. Una lista vuota non autorizza a usare direttamente una rotta interna. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/entities/config/`

data descrive campi, tipi, contenuti, azioni e permessi correnti. entityTypes è una stringa-lista separata da virgole dal Core, non un array HTTP automatico. data è una lista di configurazioni arricchite. La configurazione governa i successivi corpi dinamici. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getUserProfileEntitiesConfig`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `entityTypes` | header | sì | string | Nomi tecnici separati da virgole nel Core; esempio con un solo nome. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data descrive campi, tipi, contenuti, azioni e permessi correnti. entityTypes è una stringa-lista separata da virgole dal Core, non un array HTTP automatico. data è una lista di configurazioni arricchite. La configurazione governa i successivi corpi dinamici. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/entities/config/widgets/`

data contiene definizioni dinamiche dei widget disponibili. Non è un elenco di item né una garanzia che tutte le risorse contenute siano leggibili dal profilo. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getWidgetsConfigs`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data contiene definizioni dinamiche dei widget disponibili. Non è un elenco di item né una garanzia che tutte le risorse contenute siano leggibili dal profilo. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/entities/search/count/`

data è il conteggio atteso. searchId omesso non equivale a un conteggio globale garantito. La costante count delega allo stesso percorso paged con GET, ma Core vi dichiara solo POST: possibile 405. Il nuovo Engine restituisce una lista, non espone totalElements in questa catena. Un conteggio raw interno può precedere il post-filtro ACE sugli item. Verifica primo hop: Metodo non dichiarato dal Core (dichiarato: POST). Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getCount`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **405** — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è il conteggio atteso. searchId omesso non equivale a un conteggio globale garantito. La costante count delega allo stesso percorso paged con GET, ma Core vi dichiara solo POST: possibile 405. Il nuovo Engine restituisce una lista, non espone totalElements in questa catena. Un conteggio raw interno può precedere il post-filtro ACE sugli item. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `DELETE /v1/api/users/profiles/entities/search/paged/`

data è l'esito dinamico della liberazione della query, non elimina item. searchId obbligatorio identifica la ricerca già restituita. La rotta DELETE non è dichiarata dal Core corrente (solo POST su quel percorso): possibile 405 a valle. Verifica primo hop: Metodo non dichiarato dal Core (dichiarato: POST). Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `deleteQuery`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | sì | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **405** — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è l'esito dinamico della liberazione della query, non elimina item. searchId obbligatorio identifica la ricerca già restituita. La rotta DELETE non è dichiarata dal Core corrente (solo POST su quel percorso): possibile 405 a valle. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/entities/search/paged/`

searchId è facoltativo al confine ma va conservato e inviato se il motore lo restituisce. Non inventarlo a partire dall'ID di un item. La rotta GET non è dichiarata dal Core corrente (solo POST): possibile 405 a valle. Il nuovo Engine usa pagina esplicita nel corpo, non un cursore garantito. Verifica primo hop: Metodo non dichiarato dal Core (dichiarato: POST). Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getPage`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `searchId` | header | no | string | ID di ricerca restituito dal motore legacy; non generarlo nel chiamante. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **405** — METHOD_NOT_ALLOWED: metodo non supportato su questo percorso. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. searchId è facoltativo al confine ma va conservato e inviato se il motore lo restituisce. Non inventarlo a partire dall'ID di un item. La rotta GET non è dichiarata dal Core corrente (solo POST): possibile 405 a valle. Il nuovo Engine usa pagina esplicita nel corpo, non un cursore garantito. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `POST /v1/api/users/profiles/entities/search/paged/`

Il corpo viene delegato senza conversione dall'API. Il criterio illustrato usa SearchCriteriaDTO del nuovo Engine: entityList, filters, pageNumber, pageSize e sortOrder. Il controller Engine corrente restituisce List: data atteso è un array, non un envelope paginato. SearchResults con totali è usato nella persistenza interna; SearchDTO legacy con items/lastPage/searchId è un altro modello, non una promessa di questa catena. Il Core corrente richiede collectionName, che questa API non inoltra: flusso da riallineare, non una query collaudata. Verifica primo hop: Header richiesti dal Core ma non inoltrati con quel nome: collectionName. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `findPagedItemsByFilters`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. |
| `orderBy` | header | sì | string | Nome tecnico del campo ordinabile supportato a valle. |
| `type` | header | sì | string | Direzione di ordinamento testuale (ASC nella configurazione demo); non è entityType. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Corpo:** obbligatorio.
- `application/json`: DynamicPayload.

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **408** — REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **415** — UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. Il corpo viene delegato senza conversione dall'API. Il criterio illustrato usa SearchCriteriaDTO del nuovo Engine: entityList, filters, pageNumber, pageSize e sortOrder. Il controller Engine corrente restituisce List: data atteso è un array, non un envelope paginato. SearchResults con totali è usato nella persistenza interna; SearchDTO legacy con items/lastPage/searchId è un altro modello, non una promessa di questa catena. Il Core corrente richiede collectionName, che questa API non inoltra: flusso da riallineare, non una query collaudata. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/notifications/paged/`

data contiene la pagina dinamica. offset è l'offset richiesto dal servizio notifiche, non searchId. Ordinamento e nomi di campo devono essere supportati a valle. La lettura non marca automaticamente come lette. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getAllPagedUserProfileNotificationsItemsByUserProfile`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `limit` | header | sì | string | Numero richiesto di elementi; String nel controller, valore numerico testuale a valle. |
| `offset` | header | sì | string | Offset numerico testuale; non è un cursore searchId. |
| `orderBy` | header | sì | string | Nome tecnico del campo ordinabile supportato a valle. |
| `type` | header | sì | string | Direzione di ordinamento testuale (ASC nella configurazione demo); non è entityType. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data contiene la pagina dinamica. offset è l'offset richiesto dal servizio notifiche, non searchId. Ordinamento e nomi di campo devono essere supportati a valle. La lettura non marca automaticamente come lette. (application/json: ResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/notifications/reads/`

data booleano. Usare idUserProfileNotification ottenuto dalla lista del profilo, mai un ID di item. Modifica lo stato della notifica selezionata. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveReadUserProfileNotification`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `idUserProfileNotification` | header | sì | string | ID della notifica del profilo restituito dalla pagina notifiche. |
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **400** — INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile. (application/json: ErrorResponse)
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. Usare idUserProfileNotification ottenuto dalla lista del profilo, mai un ID di item. Modifica lo stato della notifica selezionata. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `PUT /v1/api/users/profiles/notifications/reads/all/`

data booleano. La scrittura interessa tutte le notifiche del profilo corrente, non soltanto la pagina appena letta. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `saveReadAllUserProfileNotification`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data booleano. La scrittura interessa tutte le notifiche del profilo corrente, non soltanto la pagina appena letta. (application/json: BooleanResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

#### `GET /v1/api/users/profiles/notifications/unreads/count/`

data è un intero del profilo corrente; non il totale di altri profili. L'identità valida non assicura che il mapping notifiche downstream sia stato configurato nell'installazione. Verifica primo hop: Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Esempi sintetici illustrativi, non collaudati end-to-end. Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti correnti; credenziale di rotta non li sostituisce.

**Identificativo OpenAPI:** `getUserProfileNotificationsUnread`. **Autenticazione:** solo Bearer JWT.

| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |
|---|---|---|---|---|
| `x-profile-id` | header | no | string | Profilo attivo posseduto; omesso = risoluzione del predefinito Engine. Per API key deve coincidere con il profilo vincolato. |

**Risposte dichiarate:**
- **401** — Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata. (application/json: ErrorResponse)
- **403** — Identità, tenant, appartenenza al profilo o header discordanti; accesso negato. (application/json: ErrorResponse)
- **413** — REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7. (application/json: ErrorResponse)
- **429** — RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60. (application/json: ErrorResponse)
- **500** — Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale. (application/json: ErrorResponse)
- **502** — DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo. (application/json: ErrorResponse)
- **503** — Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1). (application/json: ErrorResponse)
- **504** — Timeout del servizio d'identità o del trasporto downstream. (application/json: ErrorResponse)
- **200** — Successo HTTP. data è un intero del profilo corrente; non il totale di altri profili. L'identità valida non assicura che il mapping notifiche downstream sia stato configurato nell'installazione. (application/json: CountResultResponse)
- **default** — Errori dominio/downstream 4xx/5xx mantengono lo status; trasporto Core: message=DOWNSTREAM_HTTP_, data=null. Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200. (application/json: ResultResponse)

## Modelli dichiarati


### ResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `message` | oggetto dinamico | non dichiarato |
| `data` | oggetto dinamico | non dichiarato |

### ErrorResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `message` | string | non dichiarato |
| `data` | oggetto dinamico | non dichiarato |

### DynamicPayload

| Campo | Tipo | Obbligatorio |
|---|---|---|

### UserAuthDTO

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `username` | string | sì |
| `password` | string/password | sì |
| `language` | string | non dichiarato |
| `tenant` | string | non dichiarato |

### UserChangePasswordDTO

| Campo | Tipo | Obbligatorio |
|---|---|---|
| `oldPassword` | string/password | non dichiarato |
| `newPassword` | string/password | non dichiarato |
| `confirmPassword` | string/password | non dichiarato |
| `username` | string | non dichiarato |
| `passwordOld` | string/password | non dichiarato |
| `passwordNew` | string/password | non dichiarato |

### TokenResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|

### CountResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|

### BooleanResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|

### HL7ResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|

### WorkflowImageResultResponse

| Campo | Tipo | Obbligatorio |
|---|---|---|

Totale: **57 operazioni** su **44 percorsi**.
