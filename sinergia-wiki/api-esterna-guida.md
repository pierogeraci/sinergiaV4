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

## Servizi definiti da regole

Servizi aggiuntivi possono essere creati in Admin come regole con uso API e
invocati con `POST /sinergia-api/v1/api/rules/{nome}` e `X-API-Key`, senza
ricompilare: vedere [Servizi API definiti da regole](api-regole-esterne.md).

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
