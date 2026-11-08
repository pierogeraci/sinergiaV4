# Componenti e flussi

[Indice](README.md) · [Architettura](architettura.md)

## Responsabilità

| Modulo | Responsabilità e interazioni |
| --- | --- |
| `sinergia-engine` | Interpreta modelli, produce ItemDTO, applica policy/ACE, esegue regole, persiste in MongoDB/GridFS e coordina KIE |
| `sinergia-client` | Backend del Client UI: login e contesto, richieste applicative, cataloghi, notifiche, storico; inoltra al Core e ai servizi utenti |
| `sinergia-core` | Orchestrazione dei servizi, applicazioni e cataloghi configurati, notifiche e comunicazioni fra i servizi |
| `sinergia-api` | Facciata d'integrazione verso le funzionalità Core; non un accesso diretto indiscriminato ai database |
| `sinergia-configurator` | Organizzazioni, applicazioni, configurazioni, endpoint e integrazioni B2B; persistenza SQL |
| `sinergia-entity` | Catalogo e configurazioni utilizzate dai servizi e dal Client; proiezioni SQL sincronizzate dal dominio engine |
| `sinergia-user-manager` | Utenti e dati SQL, login locale, caselle notifiche, preferenze per tenant e profilo engine |
| `log-manager` | Registrazione e archiviazione attività, storico personale verificato, audit |
| `communicator` | Invio email, template e allegati; configurazione SMTP distinta dalle notifiche interne |
| `sinergia-utils` | Contratti e utility condivisi; la copia locale ricostruita non prova equivalenza con la libreria privata originale |
| `sinergia-admin-ui` | Gestione entità, proprietà, contenuti, regole, layout, workflow, policy, gruppi, ruoli e utenti |
| `sinergia-client-ui` | Applicazioni, tab, ricerca, dettaglio Item, azioni, contenuti, albero cartelle, notifiche e storia |
| `sinergia-infra` | Script di build/avvio e installer; non una fonte automatica di snapshot da ripristinare |

Le singole pagine di overview elencate in precedenti indici non erano tutte
disponibili come fonti. Questa tabella documenta le responsabilità presenti,
senza inventare API per i capitoli mancanti.

## Flussi principali

1. **Configurazione**: Admin UI → REST engine → input port → servizi del
   meta-modello → MongoDB. Gli eventi propagano le variazioni ai cataloghi
   SQL e alle integrazioni previste.
2. **Lettura applicativa**: Client UI → Client → Core/servizi → engine
   `/ws-impl` → ricerca Item → proiezione filtrata per l'identità verificata.
3. **Scrittura**: richiesta azione → controllo della policy del nodo
   persistito → built-in oppure Janino → SDK/persistenza e, se richiesto,
   avanzamento KIE. Il Client non decide da solo l'autorizzazione.
4. **File**: caricamento → GridFS → riferimento nell'Item/asset →
   conferma al salvataggio. Un upload riuscito non implica asset già committato.
5. **Notifica interna**: engine → Core → User Manager → PostgreSQL →
   pannello Client. **Email**: engine/servizi → communicator → SMTP.
6. **Storia**: Client → Core → log-manager; proprietà delle attività
   ricavata da JWT e record engine, non da un numero di profilo arbitrario.

## Endpoint e configurazione

`/ws-impl` è il contratto di integrazione framework dell'engine.
Non anteporre un context path dedotto dal nome del modulo:
usare `SINERGIA_ENGINE_API_URL`, assoluto HTTP(S), terminante in `/ws-impl`.
Il resolver rifiuta credenziali in URL, query, frammenti e destinazioni
non conformi. Nessun fallback implicito al database o a localhost.

I context path `/sinergia-client`, `/sinergia-core`, `/sinergia-api`,
`/sinergia-configurator`, `/sinergia-entity`, `/sinergia-user-manager`
si usano soltanto dove previsti dalle configurazioni reali dei servizi.
Esempi di porte in locale: log-manager 8080, User Manager 8082, Client 8083,
Entity 8084, engine 8085, Configurator 8087, Core 8088, API 8090,
communicator 8099. Business Central può usare 8081; KIE Server una porta
dedicata. Sono valori da verificare per conflitti, non endpoint aziendali.

Proxy UI, CORS e URL di servizio devono essere coerenti. Nei frontend
preferire URL relativi per servizi sullo stesso origin; normalizzare lo
slash dei base path. Non dedurre identità o tenant dal dominio HTTP.

## Gestione Client e Admin

Admin gestisce la configurazione; Client utilizza modelli pubblicati.
Un layout mostra componenti, un permesso ne consente lettura/scrittura,
un Job mette a disposizione azioni: nessuno dei tre sostituisce gli altri.
Le modifiche a configurazioni versionate richiedono di riaprire la
definizione corrente, evitando schede con ID ritirati.

I cataloghi dei tab e di ricerca hanno requisiti distinti; il Core
interseca i tab dell'applicazione con quelli visibili. Un errore di
caricamento deve fermare lo spinner e mostrare Riprova, non simulare
una lista vuota. Dettaglio in [Cataloghi](cataloghi-applicazioni-engine.md).