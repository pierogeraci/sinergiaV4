# Sviluppo e test

[Indice](README.md) · [Persistenza](persistenza.md) · [Regole](manuale-regole.md)

## Regressione dei riferimenti nel Client

Il collaudo browser permanente si trova in
`sinergia-client-ui/tests/browser/weakreferences.py`. Usa Playwright Python e
Chromium, il modulo di login reale e le risposte dei servizi effettivi.
Non simula risposte, non inietta token e non modifica configurazioni o record
di lavoro esistenti. Va eseguito su un ambiente di collaudo già avviato.

### Prerequisiti e matrice

Le fixture sono entità dedicate con prefisso `e2e`, create dallo script
idempotente `sinergia-client-ui/tests/browser/build_fixtures.py` (credenziali
solo da `SINERGIA_E2E_FULL_*`; non modifica entità o record di lavoro). Crea tre
destinazioni (`e2eTargetNone`, `e2eTargetDedicated` con colonne lookup,
`e2eTargetHidden` leggibile solo dall'amministratore) e quattro sorgenti
(`e2eRefSingleNone`, `e2eRefMultipleNone`, `e2eRefSingleDedicated`,
`e2eRefMultipleDedicated`). I record destinazione si creano una volta e sono
riutilizzabili: il collaudo non li elimina.

Vincoli emersi dal collaudo reale:

- un riferimento multiplo richiede i permessi `addable` e `removable` sulla
  proprietà, altrimenti l'input resta disabilitato;
- ogni modifica a un permesso pubblica una nuova versione dell'entità con un
  nuovo id: cercare sempre le entità per nome;
- le colonne lookup si leggono dalla configurazione dell'entità destinazione
  e solo se la proprietà riferisce una sola entità; con più entità il Client
  usa una configurazione generica. I casi con colonne dedicate riferiscono
  quindi solo `e2eTargetDedicated`, il record riservato non è ricercabile da
  essi (`hiddenSearchable: false`) e il controllo positivo per l'utente
  completo usa i valori privati delle colonne;
- se il riferimento multiplo non ha colonne lookup compare solo `Riferimento`.

Ogni utente esegue gli otto casi (quattro configurazioni, prima senza valori e
poi con un riferimento preesistente). Il test verifica ricerca, selezione,
salvataggio, riapertura dalla lista, conservazione del valore preesistente nei
multipli, intestazioni delle colonne, assenza di record e proprietà non
autorizzati nelle risposte e nell'interfaccia, ed errori JavaScript.

### Variabili dell'ambiente

Conservare le credenziali esclusivamente nei secret dell'ambiente:

- `SINERGIA_E2E_FULL_USER`, `SINERGIA_E2E_FULL_PASSWORD`;
- `SINERGIA_E2E_RESTRICTED_USER`, `SINERGIA_E2E_RESTRICTED_PASSWORD`.

Le impostazioni non riservate sono:

- `SINERGIA_E2E_BASE_URL`: origine del Client nell'ambiente di collaudo;
- `SINERGIA_E2E_FIXTURES`: percorso del manifest JSON delle fixture;
- `SINERGIA_E2E_CHROMIUM`: percorso facoltativo del Chromium già installato;
- `SINERGIA_E2E_ACTORS`: facoltativo, per eseguire solo `FULL` o `RESTRICTED`;
- `SINERGIA_E2E_DEBUG=1`: stampa scenario e riga dell'errore e salva
  `debug-failure.png` (senza log di chiamata né credenziali).

Il manifest ha `cases` con esattamente le quattro combinazioni. Ogni caso
contiene `name`, `tab` (scheda della sorgente), `titleLabel`, `lookupLabel`,
`multiple`, `columns` (`none` o `dedicated`), `search`, `visible`,
`preexisting`, `hidden`, `privateFields`, `privateValues` ed
`expectedHeaders`. I tre riferimenti sono `{ "id": "<ObjectId hex>", "label":
"<etichetta univoca>" }`, con `display` facoltativo quando la tabella mostra
valori di colonna invece del titolo. `expectedHeaders` elenca per `FULL` e
`RESTRICTED` le sole colonne dati (vuote per un singolo mostrato come chip).
`hiddenSearchable: false` indica che il record riservato non rientra
nell'ambito di ricerca del caso. Proprietà globali obbligatorie:
`saveResponsePattern`, `readResponsePattern`, `searchResponsePattern`
(espressioni sugli URL effettivi, specifiche degli endpoint degli item).
Facoltativi: `loginPath`, `saveButton`, `deleteButton`,
`listSearchPlaceholder`, `multipleSearchLabel`. Se mancano credenziali,
fixture o casi, il comando fallisce senza saltare nulla.

### Esecuzione e pulizia

```sh
python sinergia-client-ui/tests/browser/weakreferences.py
python -m unittest discover -s sinergia-client-ui/tests/browser -v
cd sinergia-client-ui && npm run test:weakreferences
```

Ogni caso crea una sorgente con un marcatore casuale
`sinergia-e2e-weakref-…`. La navigazione del Client è guidata dallo stato,
quindi il test usa l'interfaccia (scheda, filtro della lista per marcatore,
link della riga) e non URL diretti; i form dei multipli restano modificati e
richiedono la conferma di uscita. La pulizia nel blocco finale può eliminare solo
gli item creati dall'esecuzione corrente: l'identità viene ricavata dalla
risposta di creazione e il marcatore esatto viene ricontrollato nella form.
Non si eliminano tutti i record con un prefisso tramite una query.
Alla fine viene eseguito anche il logout tramite l'interfaccia reale:
chiudere soltanto il browser non chiude la sessione registrata dal server.
Il registro in `generated-artifacts/weakreferences/` contiene solo ID,
marcatore e percorso di riapertura, mai credenziali o risposte dei servizi.
Se la creazione ha un esito incerto, l'identità non viene indovinata: il
registro rimane per una verifica manuale. Qualunque pulizia incompleta fa
fallire il comando. Report, token, trace e screenshot del login non vengono
salvati.

Le verifiche di livello inferiore sono:

- Angular: `sinergia-lookup-extended.component.spec.ts`, selezione singola e
  multipla, duplicati, riapertura, fallback senza mutazioni della destinazione
  e colonne dedicate;
- Engine: `WeakreferenceClientContractTest` e `ItemServiceRelatedItemsTest`,
  identità, rappresentazione, propagazione del chiamante e record negati;
- Engine: `WeakreferenceSyncPathsTest`, due bootstrap consecutivi, parità del
  payload evento e aggiornamento rispetto alla definizione persistita;
- Entity: `SyncServiceImplAssetIdempotencyTest`, due sync consecutive senza
  duplicati e cambio del riferimento da multiplo a singolo.

Questi test non sostituiscono il collaudo browser autenticato: in particolare
la presenza di proprietà negate nelle risposte effettive va verificata con
le due utenze e le fixture predisposte.

Il comando Angular usa un tsconfig dedicato per evitare che errori nelle
spec non selezionate blocchino questa regressione. Il token dell'ambiente
è separato dall'entrypoint per evitare che un import dei servizi avvii
l'applicazione dentro Karma. Anche una suite Angular pulita non sostituisce
la verifica dell'assenza di errori nel browser autenticato.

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