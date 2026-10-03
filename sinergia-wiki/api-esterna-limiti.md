# Limiti ed errori dell'API esterna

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

## Configurazione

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

## Verifiche ripetibili

Installare prima `sinergia-utils` nel repository Maven locale, poi:

```sh
cd sinergia-api
mvn -s ../maven-settings.xml -Djacoco.skip=true test
```

La suite avvia un servlet container e un server HTTP downstream temporanei,
con identità sintetiche e senza modificare dati applicativi. Copre upload
accettati/rifiutati, guasti e status downstream, timeout, JSON errato, JWT
obbligatorio, quota IP, saturazione della tabella IP e body senza Content-Length.