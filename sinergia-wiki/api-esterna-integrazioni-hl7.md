# Credenziali di integrazione e HL7

## Contratto

Le integrazioni usano HTTPS e un solo header `X-API-Key: <id>.<segreto>`.
`keyApi` e `KeySession` legacy non sono credenziali. Non inviare contemporaneamente
Bearer JWT, API key o credenziali legacy: la richiesta ambigua viene negata.
Il login utente JWT rimane disponibile; non è richiesto un login tecnico per le API key.

Ogni chiave è legata a:

- identificativo integrazione e identificativo univoco chiave;
- tenant, ID utente, username e profilo correnti dell'Engine;
- scadenza UTC e flag enabled;
- lista esplicita di permessi `METODO /v1/api/percorso/`, senza wildcard.

Il percorso nel permesso **non comprende** il context path `/sinergia-api`.
Metodo, maiuscole e slash finale devono coincidere. Gli header di tenant,
username, profilo, ruolo e gruppo discordanti vengono respinti, non sovrascritti
silenziosamente. La verifica del profilo sull'Engine avviene a ogni richiesta.
Disabilitare l'utente o rimuovere l'appartenenza al profilo blocca anche l'integrazione.

Si possono concedere solo operazioni sotto `/v1/api/users/profiles/items/`
e `POST /v1/api/hl7/postMessageHL7/`. Le API key non possono ottenere token tramite
login/token né cambiare profilo. I permessi di rotta non sostituiscono le policy
applicative dell'Engine: utilizzare un utente/profilo dedicato con il minimo accesso
necessario. Concedere `/rules/` o `/actions/` autorizza il canale di esecuzione:
non è una restrizione al nome di una singola regola o azione.

## Provisioning e conservazione

La gestione è **offline, riservata agli operatori dell'installazione**, non una
API pubblica o un form Admin. Nessuna chiave viene creata automaticamente.

Configurare:

- `API_INTEGRATIONS_REGISTRY_PATH`: file JSON, leggibile dal servizio, scrivibile
  solo dagli operatori, esterno al repository e ai contenuti pubblicati;
- `API_INTEGRATIONS_PRIVATE_KEY_PATH`: chiave RSA PKCS#8 locale autorizzata alla
  delega interna, conservata nel secret store dell'installazione;
- `LOCAL_JWT_ISSUER`: issuer locale ammesso da API e servizi downstream.
  La chiave pubblica corrispondente deve essere quella configurata dai decoder.

Con configurazione assente le API key non funzionano; nessun fallback al JWT di un
account tecnico. In caso di registro illeggibile o incoerente si risponde 503.
La chiave privata consente deleghe applicative: il suo accesso deve essere limitato
al processo API e agli amministratori. Non copiarla nella wiki o nei ticket.

Esempio di provisioning (i valori anagrafici sono segnaposto da sostituire con
record reali dell'Engine):

```sh
python3 sinergia-api/scripts/integration-keys.py \
  --registry /percorso-protetto/integrations.json issue \
  --integration-id laboratorio \
  --tenant-id TENANT --user-id USER_ID --username USERNAME --profile-id PROFILE_ID \
  --expires-at 2027-01-01T00:00:00Z \
  --permission 'POST /v1/api/hl7/postMessageHL7/' \
  --key-file /percorso-protetto/laboratorio.key
```

Lo strumento genera un segreto casuale di 256 bit, salva **solo SHA-256** del segreto
nel registro e scrive la chiave completa nel file di consegna con permessi 0600,
senza stamparla. Il file di consegna deve essere nuovo; non viene sovrascritto.
Trasferirlo tramite il canale sicuro previsto dall'installazione e rimuoverlo dopo
l'importazione nel secret store del chiamante. Non inserirlo nella riga di comando,
in screenshot o nei log. Registro e lock devono trovarsi in una directory protetta.

Per ruotare, usare lo stesso comando con `rotate` al posto di `issue` e un **nuovo**
file di consegna. Tutte le precedenti chiavi dell'integrazione vengono disabilitate
nello stesso aggiornamento atomico che attiva la nuova. Non c'è un periodo di
sovrapposizione implicito: coordinare il cambio con il chiamante.

Per revocare tutte le chiavi di un'integrazione:

```sh
python3 sinergia-api/scripts/integration-keys.py \
  --registry /percorso-protetto/integrations.json revoke \
  --integration-id laboratorio
```

Il registro è riletto a ogni richiesta: non serve riavviare. Richieste già in corso
non vengono annullate. In un'installazione con più repliche occorre distribuire
l'aggiornamento a **tutte** prima di considerare completata la revoca.

Il servizio firma una delega interna valida al massimo 30 secondi (mai oltre la
scadenza della chiave), verifica la firma e risolve l'identità viva sull'Engine.
Questa delega non viene restituita nel contratto HTTP e non è riutilizzabile come
Bearer all'ingresso API. L'header della API key viene rimosso dalla richiesta
normalizzata prima dei controller. Non sono aggiunti account, ruoli o privilegi.

Risposte: 401 chiave errata/scaduta/revocata/ambigua; 403 permesso o identità non
ammessi; 503 registro, firma o servizio d'identità non disponibili. Non si prova
un'altra credenziale quando quella presentata fallisce.

## HL7 e ACK

Il vecchio listener MLLP TCP non autenticato **non viene avviato**. Non basta una
allowlist IP o MSH-3 per autenticare un mittente. `mllp.enabled=true` produce un
errore di avvio esplicito. Anche il metodo legacy `hl7mllp` nega l'invocazione:
non effettua più chiamate con tenant e chiavi tecniche hardcoded.

I mittenti devono inviare a
`POST /sinergia-api/v1/api/hl7/postMessageHL7/` su **HTTPS**:

- un solo messaggio ER7 HL7 v2.5, ADT^A01, ADT^A04 o ADT^A08;
- separatori standard `MSH|^~\&|`, segmenti separati da CR, senza framing MLLP;
- applicazione mittente/destinataria, MSH-10 (control ID), MSH-11 (P/T/D),
  PID-3 (identificativo paziente) e PID-5 (cognome) obbligatori;
- massimo 262144 byte UTF-8, configurabili con `api.hl7.max-message-bytes`.

Niente batch, più MSH, FHS/BHS, NUL o framing TCP. La validazione HAPI è attiva.
Questa è una whitelist iniziale coerente con il mapping anagrafico esistente:
nuovi eventi/versioni richiedono mapping e test espliciti.

**Cambio di risposta REST:** `data` contiene l'ACK HL7 codificato, non più il
risultato arbitrario della regola. `MSA-2` riporta sempre MSH-10 originale.

| Esito | HTTP | ACK |
|---|---|---|
| Regola HL7 restituisce booleano `true` | 200 | AA |
| Regola restituisce false/null/altro, o chiamata fallita | 200 | AE |
| Messaggio interpretabile ma evento/versione/campi non ammessi | 200 | AR |
| Messaggio non interpretabile o senza control ID | 400 | Nessun ACK inventato |
| Messaggio troppo grande | 413 | Nessun ACK |
| Autenticazione/autorizzazione negata | 401/403/503 | Nessuna esecuzione |

`EA` non è un codice ACK: usare `AE`. Non considerare HTTP 200 da solo come
successo applicativo. Non effettuare retry ciechi su AE: una chiamata interrotta
può aver prodotto effetti prima dell'errore. La deduplicazione persistente per
control ID non è inclusa.

Il logging resta invariato per richiesta esplicita e può ancora esporre credenziali
o dati clinici. **Non dichiarare il servizio pronto alla pubblicazione** sulla
sola base di queste modifiche. Usare dati sintetici nei test. TLS del gateway,
rete interna e custodia delle chiavi sono responsabilità dell'installazione.

## Verifiche ripetibili

```sh
cd sinergia-utils && mvn -s ../maven-settings.xml install -DskipTests
cd ../sinergia-api && mvn -s ../maven-settings.xml -Djacoco.skip=true test
python3 -m unittest discover -s scripts -p 'test_*.py'
```

I test coprono registro e firma reali con chiavi temporanee di test, revoca e
rotazione, catena Spring Security, isolamento del profilo, indisponibilità
dell'Engine, parsing e correlazione degli ACK. Le chiamate applicative sono simulate:
non inviano messaggi clinici a un sistema esterno.