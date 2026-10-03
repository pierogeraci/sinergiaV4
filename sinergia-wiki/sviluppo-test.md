# Sviluppo e test

[Indice](README.md) · [Persistenza](persistenza.md) · [Regole](manuale-regole.md)

## Package engine

Radice `it.csa.sinergia.engine`:

| Area | Responsabilità |
| --- | --- |
| `application.inputport` | Casi d'uso invocabili, API applicative |
| `application.outputport` | Contratti verso storage, IDM, KIE, codice e comunicazioni |
| `application.service` | Orchestrazione e TxFacade dove previste |
| `application.mapper` | Mapper inbound e contratti di trasformazione |
| `domain.model` | Modelli, value object, aggregate e oggetti di ricerca |
| `domain.service` | Invarianti, salvataggi, autorizzazioni e gestione versioni |
| `domain.exception` | Eccezioni e codici applicativi |
| `domain.event` e `domain.event.listener` | Eventi e reazioni del dominio |
| `infrastructure.rest` | Controller, request/response DTO e validazione sintattica |
| `infrastructure.persistence` | Adapter Mongo/GridFS e documenti |
| `infrastructure.mapper` | Modello→documento/sistema esterno e inverso |
| `infrastructure.workflow`, `infrastructure.jbpmn` | KIE e Business Central |
| `infrastructure.idm`, `infrastructure.codengine` | Identità e Janino |
| `infrastructure.event`, `infrastructure.exception` | Pubblicazione e conversione errori HTTP |
| `config` | Composizione bean e configurazione di sicurezza/servizi |

Il package è un criterio di organizzazione; controllare la collocazione
della specifica classe prima di scrivere import.
Config collega implementazioni dei port, mapper, adapter e servizi.
Scansione Spring e annotazioni di configurazione non devono sostituire
una composizione esplicita delle dipendenze.

## Regole di progettazione e stato reale

Obiettivo: dominio indipendente dalla tecnologia, port nell'application,
adapter senza regole di business, controller sottili.
Nel codice attuale sono presenti dipendenze ObjectId/Lombok, listener
Spring e traduzioni business negli adapter. Perciò queste sono
linee guida da applicare alle estensioni, non divieti universalmente
già soddisfatti.

Domain service valida semanticamente; DTO/controller valida formato.
Application coordina i casi d'uso; Infrastructure restituisce
oggetti/Optional/liste o errori tecnici secondo contratto.
Transazioni sulle TxFacade che implementano l'input port, dove
previste: un metodo rappresenta un caso d'uso.
Replica set è necessario per transazioni Mongo. Chiamate REST,
KIE, SMTP e GridFS non diventano atomicamente distribuibili.

## Percorsi di estensione

### Nuova funzionalità REST

1. Definire caso d'uso e invarianti, inclusi negativi e tenant.
2. Creare/estendere input port, modelli e domain service.
3. Definire request/response DTO e validazione sintattica.
4. Definire documenti di persistenza se necessari.
5. Implementare mapper inbound e outbound dedicati.
6. Esporre controller sottile che invoca l'input port.
7. Collegare bean in Config e transazione nella facade applicativa.
8. Aggiungere test sul comportamento e sugli errori.

### Nuovo componente esterno

Definire output port; implementare adapter e oggetti di dialogo
in Infrastructure; comporre in Config. Per sostituire tecnologia
riscrivere adapter e DTO tecnici preservando il port, senza
spostare client tecnologici nei servizi di dominio.
Per nuove primitive Mongo estendere il port esistente e `MongoDbAdapter`;
la scelta business della collection rimane nel caso d'uso.
Per file usare l'adapter GridFS; per configurazioni tecniche valutare
una ChangeUnit, non un bootstrap con credenziali fisse.

## Mapping

“Entity” nel contesto mapper può indicare un `*Document @Document`,
non necessariamente `SinergiaEntity`.
La formulazione corretta è **vietato il mapping diretto privo di
mapper dedicato**, non vietata la conversione DTO↔dominio in sé.

`InputObj2DomainObjMapper<T,U>` espone andata e ritorno inbound;
`DomainObj2OutputObjMapper<T,U>` espone andata e ritorno verso documento,
Keycloak, KIE o output DTO. Il codice attuale colloca contratti e
implementazioni in più aree; verificare import invece di imporre
la descrizione teorica di un dominio puro.

Aggiornamento tipico: DTO completo→dominio→regole→output object→audit→save.
Non presumere che tutti i DTO update siano patch o tutti sostituzioni
integrali: primitive Mongo parziali e merge Item sono contratti distinti.
Audit: preservare creazione; aggiornare modifica; cancellazione secondo
percorso. Campi spesso `creationUser`, `creationDate`, `modificationUser`,
`modificationDate`, `cancellationUser`, `cancellationDate`, ma documenti
base possono usare nomi differenti.

Ai confini JSON ObjectId deve essere hex completo. Jackson può
serializzarlo come oggetto timestamp/data se il mapper non lo converte.
Collezioni opzionali possono essere null; non dereferenziarle.
Ogni append di header deve escludere sia null sia undefined.

## Error handling

`CommonExceptionHandler`, `@ControllerAdvice`, traduce:

| Eccezione | HTTP | Payload attuale |
| --- | --- | --- |
| ResourceNotFoundBusinessException | 404 | Stringa errorCode |
| BusinessRuleViolationException | 409 | Stringa errorCode |
| AuthorizationDeniedException | 403 | Codice forbidden |
| TechnicalException | 500 | Stringa errorCode |
| IllegalArgumentException | 400 | Messaggio |
| MethodArgumentNotValidException | 400 | Mappa campo→messaggio |
| Exception non specificata | 500 | Codice internal server error |
| ItemValidationException | 400 | Messaggi della validazione secondo handler dedicato |

Codici in `BusinessExceptionErrorCode`, usati dal frontend per i18n.
Non inventare il valore letterale di una costante dal suo nome.
I microservizi possono reincapsulare il JSON come stringa in `message`:
il Client deve estrarre il messaggio utile senza mostrare stack
o nascondere l'errore. ServletRequest/Response non vanno serializzati
nel log aspect; su JDK modulari la riflessione Gson può causare
InaccessibleObjectException.

## Strategia di test

Le specifiche architetturali richiedono verifiche di integrazione
reali su servizi, adapter, mapping, sicurezza, persistenza e
workflow, usando componenti esterni simulati ma protocolli reali.
I sorgenti contengono anche test unitari, Mockito, test controller
e script Python/browser. Non è corretto dire “non esistono test
unitari” o “ogni servizio è già coperto”: sono obiettivi, non misure.

| Base | Uso descritto |
| --- | --- |
| TestContainersManager | Contesto Spring, MongoDB, Keycloak con import realm e stub jBPM |
| TestContainersManagerLight | Setup ridotto per test che non richiedono intero IDM/workflow |
| TestContainersManagerRS | MongoDB replica set, verifica PRIMARY, Keycloak e server jBPM simulato |

Per transazioni usare RS: avviare Mongo con replSet, eseguire initiate,
attendere PRIMARY via driver prima delle assertion; non basta una
porta aperta. WireMock simula KIE/Business Central nei test dove
previsto; realm import Keycloak prepara identità per il test.
Le caratteristiche effettive dipendono dalla classe corrente:
leggere setup/teardown e riuso container, non avviare tutte le basi
indiscriminatamente.

Su workstation con Docker autorizzato:

```bash
cd sinergia-engine
mvn test
```

**Comando non eseguito in questa riscrittura**. Su Replit non
usare Docker/Testcontainers come workaround automatico;
scegliere test senza container o un ambiente esterno adatto.
Se Maven settings sono necessari, specificare il file verificato
per quell'ambiente. Installare la libreria condivisa prima dei consumatori.
L'engine nel workspace usa JDK24; le sorgenti infrastrutturali che
citano Java 8 non sono istruzioni per compilarlo.

### Ambiti minimi

- CRUD, assenza, duplicati, metadati e mapper round-trip.
- Ereditarietà, versionamento, relazioni e ID ritirati.
- Tenant/thread isolation e ripristino contesto su errore.
- Policy/ACE positive e negative, profili disabilitati/altrui.
- Search logica mista, gruppi OR, vincoli obbligatori e paging/count.
- GridFS upload, nuova versione, soft/hard delete, thumbnail e restore.
- Janino compile/run, ritorni invalidi e SDK test read-only.
- KIE avvio/task/completamento/errori semantici e retry.
- Eventi persistenza/publicazione, listener e failure.
- Notifiche, cataloghi e storico con engine non disponibile.

Frontend: build non prova rendering; browser reale necessario per
CSS, modali, albero lazy e filtri. Errori di template possono fermare
change detection e svuotare aree non correlate.
Test sintetici curl con header/DTO errati possono produrre falsi
negativi. Testa regola non prova associazione all'entità o side effect.
Conservare i casi negativi nelle rinomine e nel refactoring.

### Criterio di consegna

Registrare comando, ambiente, prerequisiti, esito e limiti.
Una verifica statica non si presenta come test live; una prova
precedente non si presenta come rieseguita. Collaudo applicativo
e deployment sono attività separate da questa documentazione.