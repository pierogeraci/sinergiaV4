# API esterna: autenticazione locale

L'accesso applicativo a `/sinergia-api/v1/api/` richiede un JWT RSA locale valido,
oppure `X-API-Key` per le integrazioni provisionate e le sole operazioni concesse.
Il contratto completo per API key, revoca, rotazione e HL7 è in
[Integrazioni e HL7](api-esterna-integrazioni-hl7.md).
Keycloak non viene avviato né interrogato. La modalità attualmente supportata da
questo confine è `auth.mode=local`; altre modalità impediscono l'avvio invece di
aprire gli accessi.

## Login e richieste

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

## Risposte e configurazione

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

## API key, HL7 e limiti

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

## Verifiche

Test di firma, scadenza, issuer, tenant obbligatorio, identità canonica,
tentativi di alterazione degli header, indisponibilità dell'Engine e catena
Spring Security con MockMvc:

```sh
cd sinergia-api
mvn -s ../maven-settings.xml -Djacoco.skip=true test
```

Il flag disabilita l'agente di coverage legacy incompatibile con il JDK 19;
non disabilita l'esecuzione dei test.