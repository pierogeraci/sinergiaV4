# Error Handling e Domain Exceptions

## Contesto Architetturale
ZoonEngine adotta architettura esagonale con separazione dei layer. La gestione errori segue le seguenti regole:
- le **eccezioni di business** sono definite nel **Domain Layer**;
- lo strato REST (Infrastructure) gestisce in modo centralizzato la traduzione eccezioni → risposta HTTP;
- l’errore restituito al client è un **error code** (stringa) riutilizzato dal Frontend per la localizzazione dei messaggi.

---

## Responsabilità

### Domain Layer
- Definisce le eccezioni di business nel package `it.hndigee.zoonengine.domain.exception`.
- Lancia eccezioni di business quando una regola di dominio viene violata o una risorsa richiesta non è disponibile secondo le regole applicative.

### Infrastructure Layer (REST)
- Implementa la gestione centralizzata delle eccezioni tramite `@ControllerAdvice`.
- Traduce eccezioni e condizioni di errore in:
  - `HttpStatus`
  - payload di risposta (error code string o mappa errori di validazione).

---

## Tipologie di eccezioni

### Eccezioni di Business (Domain)
Le eccezioni di business sono definite nel package:
- `it.hndigee.zoonengine.domain.exception`

Esempi gestiti dal layer REST:
- `ResourceNotFoundBusinessException`
- `BusinessRuleViolationException`

### Eccezioni Tecniche (Domain)
Le eccezioni tecniche sono rappresentate tramite:
- `TechnicalException`

`TechnicalException` trasporta un **error code** e viene gestita come errore interno (HTTP 500).

### Eccezioni di Sicurezza (Infrastructure)
Le eccezioni di autorizzazione sono gestite tramite:
- `AuthorizationDeniedException`

### Errori di Validazione (Infrastructure)
La validazione degli oggetti di input, quando basata su validazione Spring (`MethodArgumentNotValidException`), è gestita centralmente e restituisce:
- HTTP 400 (Bad Request)
- payload: `Map<String, String>` con errori per campo.

---

## Error Code e i18n
Gli errori di business e tecnici sono rappresentati tramite **error code** definiti in:
- `it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode`

Gli error code sono stringhe (es. `RESOURCE_NOT_FOUND`, `BUSINESS_RULE_VIOLATION`, `FORBIDDEN`, `INTERNAL_SERVER_ERROR`) riutilizzate dal Frontend per:
- lookup dei messaggi localizzati (i18n),
- gestione uniforme degli errori lato UI.

---

## Gestione centralizzata nel layer REST

### CommonExceptionHandler
Nel package:
- `it.hndigee.zoonengine.infrastructure.exception`

è definito un handler centralizzato:

- `CommonExceptionHandler` (annotato con `@ControllerAdvice`)

Questo componente gestisce la traduzione delle eccezioni in risposte HTTP secondo le regole seguenti.

---

## Mapping eccezioni → risposta HTTP

### ResourceNotFoundBusinessException
- **HTTP Status**: `404 NOT_FOUND`
- **Response body**: `errorCode` (stringa)

### BusinessRuleViolationException
- **HTTP Status**: `409 CONFLICT`
- **Response body**: `errorCode` (stringa)

### AuthorizationDeniedException
- **HTTP Status**: `403 FORBIDDEN`
- **Response body**: `FORBIDDEN_ERROR_CODE`

### TechnicalException
- **HTTP Status**: `500 INTERNAL_SERVER_ERROR`
- **Response body**: `errorCode` (stringa)

### IllegalArgumentException
- **HTTP Status**: `400 BAD_REQUEST`
- **Response body**: `message` dell’eccezione

### MethodArgumentNotValidException
- **HTTP Status**: `400 BAD_REQUEST`
- **Response body**: mappa `{ fieldName: errorMessage }`

### Exception (catch-all)
- **HTTP Status**: `500 INTERNAL_SERVER_ERROR`
- **Response body**: `INTERNAL_SERVER_ERROR_CODE`

---

## Contratto di risposta verso il client
Le risposte di errore esposte dal layer REST seguono due formati:

1. **Error code string**
   - usata per errori di business, tecnici e sicurezza;
   - il client usa l’error code per risolvere il messaggio utente tramite i18n.

2. **Mappa errori di validazione**
   - usata per errori di validazione su request DTO;
   - struttura: `Map<String, String>` con errori per campo.
