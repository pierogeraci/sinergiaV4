# Persistenza e ricerca

[Indice](README.md) · [Modello runtime](modello-runtime.md) · [GridFS](file-gridfs.md)

## Database e selezione del tenant

`SinergiaEngine` contiene configurazioni tecniche comuni:
`AssociationConfig`, `RuleConfigurationDocument`, `KieServerConfig`,
`BusinessCentralServerConfig`. Non è un tenant.

Ogni tenant contiene definizioni, gerarchie, ruoli applicativi, relazioni,
utenti/gruppi/ruoli/profili, regole applicative, eventi, istanze e GridFS.
Un tenant `master` conserva questo nome.
Le collection canoniche sono `SinergiaEntityModel`,
`SinergiaEntityHierarchy`, `SinergiaApplicationRoleModel`,
`SinergiaApplicationRoleHierarchy`, `GroupCollection`, `RoleCollection`,
`UserCollection`, `ProfileCollection`.

Gli adapter ricevono `databaseName` esplicito. Il wrapper `inDb` valida
il nome, salva il contesto precedente, imposta `TenantContext`, esegue
l'operazione e ripristina/pulisce il contesto in `finally`, anche su errore.
Questo evita contaminazione fra chiamate sullo stesso thread;
il chiamante deve comunque fornire il tenant autorizzato. Un parametro
libero non garantisce isolamento da solo.

## Adapter e contratti

`MongoDbAdapter<T>` implementa `MongoDbOutputPort` nel package
`it.csa.sinergia.engine.infrastructure.persistence`.
`MongoTemplate`, Criteria e operatori Mongo restano negli adapter.
Un documento `@Document` può ereditare metadati comuni dalla base.
`PersistenceConstant` centralizza database tecnico, nomi, campi e GridFS.

Campi ricorrenti: `creator`, `creationDate`, `lastModifiedAuthor`,
`lastModifiedDate`, `enabled`, `label`, `searchable`; altre classi
usano `creationUser`/`modificationUser`. Verificare la classe e il
mapper, non normalizzare l'audit inventando colonne uniformi.

| Operazione | Semantica |
| --- | --- |
| `save(entity, databaseName, collectionName)` | Inserisce/aggiorna secondo ID |
| `upsert(...)` | Inserimento o aggiornamento condizionato |
| `update(...)` | Aggiornamento parziale dei campi valorizzati |
| `findById(...)` | Optional; non presumere filtro di validità se non specificato |
| `findByIdNotDeleted(...)` | Solo documento attivo |
| `findDocumentByFieldEqualsTo(...)` | Ricerca singola per campo |
| `findDocumentByMultiFieldEqualsTo(...)` | Ricerca singola con più uguaglianze |
| `findDocumentListByFieldEqualsTo(...)` | Lista per campo |
| `findAll(...)`, `findByIds(...)` | Ricerca multipla |
| `logicalDelete(id, databaseName, collectionName, username)` | Marca documento attivo e restituisce esito |
| ricerca paginata | Query dei risultati e count senza paginazione |

Altre primitive pubbliche: `findByChild`, `searchByAttributeInArray`,
`findDocumentByFieldEqualsToNotDeleted`, `deleteBulkByIds`,
`deleteById`, `searchByCriteria`, `findAllNotDeleted` e metodi
di modifica array esposti dal port corrente. Delete fisico/bulk
non è il delete logico degli Item: usarlo solo nel caso d'uso
autorizzato e dopo controllo dell'integrità.
`replaceFieldValue` supporta sostituzione anche di riferimenti,
`addIdToField`/`removeIdFromField` aggiornano le liste,
`findAllIdsByChildId` risolve consumatori, `addChildDocumentToList`/
`removeChildDocumentFromList` gestiscono embedded,
`updateSubItemById` modifica un campo del subdocumento.
`ensureAscendingIndex` è idempotente per un indice ascendente;
`dropCollection` è una primitiva distruttiva, non una procedura
di inizializzazione o una soluzione ordinaria di diagnostica.

Validare entità, database e collection; preservare ID e audit.
Assenza di dati è Optional/lista vuota/boolean secondo il metodo:
il dominio decide se è una risorsa mancante o un risultato normale.
L'infrastruttura può comunque sollevare errori tecnici e, in alcuni
adapter attuali, anche eccezioni di business: “non lancia mai” non è
una garanzia corretta.

### Aggiornamenti parziali

Null omesso può **conservare il valore precedente**. Se l'intento è
svuotare un campo, non basta costruire un oggetto con quel campo null:
usare il contratto esplicito di unset/set del percorso previsto.
Rileggere dopo la scrittura per confermare l'effetto.
La normalizzazione della collection deve essere identica in
lettura e scrittura.

### Cancellazione logica

`endDate=null` indica documento attivo; un valore indica fine validità.
La cancellazione seleziona ID attivo, imposta fine e audit e ritorna
true se modifica un documento. False può indicare assenza o già
cancellato, non autorizza un retry con un tenant diverso.

Le ricerche ordinarie “non cancellati” includono il filtro; ricerche
storiche e primitive raw richiedono attenzione separata.
Soft delete mantiene lo storico ma non è una retention infinita
approvata né un meccanismo automatico di ripristino di tutto il grafo.

## Ricerca

### Oggetti

`SearchCriteria`: `filters`, `pageNumber`, `pageSize`, `sortOrder`.
Non espone un campo generico `searchType` nel modello attuale.
`SearchFilter`: campo, operatore, condizione logica e valore.
`SearchSortOrder`: campo e direzione ASC/DESC.
`SearchResults<T>` descrive risultati, totale, pagina, dimensione e pagine.

Gli operatori attuali sono EQ, NE, GT, GTE, LT, LTE, IN, NIN, CONTAINS.
CONTAINS viene tradotto in confronto testuale secondo il mapper;
non pubblicare STARTS_WITH come enum se non disponibile.
Conversioni di tipi e ObjectId dipendono dal campo.

| Condizione | Uso |
| --- | --- |
| AND | Blocco AND secondo la composizione del mapper |
| OR | Alternative secondo la composizione compatibile del mapper |
| OR_GROUPED | Alternative in un `$or` racchiuso in AND con gli altri vincoli |
| AND_MANDATORY | Vincolo in AND con l'intero risultato, non eludibile tramite OR |

Il mapper compatibile combina blocchi AND e OR con una **unione**:
non trattare una lista mista come normale AND globale.
Per ricerca libera su più campi usare OR_GROUPED; per parent scope,
tenant/proprietà obbligatoria usare il vincolo obbligatorio previsto.
Non modificare la semantica compatibile dentro una nuova regola.

Esempio non collaudato:

```java
SearchFilter filter = new SearchFilter(
    "data.title", SearchOperationType.CONTAINS,
    SearchLogicalCondition.OR_GROUPED, "approvazione");
SearchCriteria criteria = new SearchCriteria();
criteria.setFilters(List.of(filter));
criteria.setPageNumber(0);
criteria.setPageSize(20);
criteria.setSortOrder(
    new SearchSortOrder("creationDate", SearchSortDirection.DESC));
```

Import dal package `it.csa.sinergia.engine.domain.model.search`.
Il paging usa pagina **zero-based**, tradotta in skip/limit mediante
PageRequest; non applicare `(page-1)*size` al modello attuale.
Count deve usare gli stessi filtri senza paging. Risultato vuoto
valido: lista vuota e totale zero, non errore di connessione mascherato.
La proiezione ACE post-ricerca può ridurre la pagina rispetto al count raw.

### Filtri virtuali e contenuti

`sinergiaGeneralSearch` è la ricerca generica multi-campo (campo «Cerca»);
`sinergiaTagSearch`, `sinergiaAssetSearch`, `sinergiaParentSearch`
sono contratti virtuali, non necessariamente campi Mongo materializzati.

Il testo di `sinergiaGeneralSearch` è diviso in termini separati da spazi;
una frase fra virgolette resta un termine unico e i termini oltre il decimo
sono ignorati. Un'istanza è trovata quando **ogni** termine corrisponde ad
almeno una di queste alternative, anche diverse da termine a termine:

| Alternativa | Confronto |
|---|---|
| Titolo e proprietà ricercabili di tipo testo (tendine comprese) | contiene, senza distinzione fra maiuscole e minuscole |
| Proprietà ricercabili numeriche | contiene sulla forma testuale, solo per termini numerici (la virgola vale come punto) |
| Proprietà ricercabili di tipo data | contiene sulla forma ISO o `gg/mm/aaaa hh:mm:ss` (UTC), solo per termini che possono essere una data o un anno |
| Proprietà ricercabili di tipo riferimento | contiene su titolo e descrizione breve salvati nel riferimento (`title`, `repr.it`, `repr.en`) |
| Proprietà ricercabili dei gruppi strutturati | come sopra, sul percorso `data.<gruppo>.<proprietà>` |
| Identificativo dell'istanza | uguaglianza esatta, solo per termini di 24 caratteri esadecimali |
| Tag | il nome di un tag dell'istanza contiene il termine |
| File | nome, estensione, descrizione o collegamento esterno di un file dell'istanza contiene il termine |

Le proprietà booleane non partecipano. Dei riferimenti si cerca la copia
salvata nell'istanza, senza leggere l'entità destinazione: una destinazione
rinominata dopo il collegamento si trova con il nome salvato. I percorsi dei
file derivano dai contenuti della definizione corrente dell'entità: i file
salvati sotto un nome di contenuto non più presente non sono cercati.

Il vincolo è un gruppo a sé, in AND con gli altri filtri, e vale allo stesso
modo per risultati e conteggi. Quando la stessa richiesta contiene anche
`sinergiaTagSearch` o `sinergiaAssetSearch`, i tre restano alternative fra
loro. `matchingSearch` riporta le etichette dei campi leggibili che contengono
almeno un termine, più `Identificativo`, `Tag` e `Asset` quando pertinenti.
Il Client normalizza anche workflow concluso verso status task IN/NIN,
e filtri TAG/ASSET verso la ricerca generica secondo il relativo servizio.
In liste a cartelle le colonne filtrabili derivano dal contenuto reale
di search e parent scope, non soltanto dal catalogo `contents`.
Al cambio cartella invalidare filtri custom non più applicabili.

## Array ed embedded

Usare aggiornamenti mirati per ID e campo quando possibile:
`$addToSet` evita duplicati, `$push` aggiunge in coda, `$pull` rimuove.
`arrayFilters` identifica elementi embedded per modifiche selettive.
Audit e validità devono seguire l'operazione.

Questo riduce round-trip, payload e sovrascritture concorrenti.
Atomicità della singola update Mongo non implica atomicità fra
collection, GridFS o microservizi. Controllare esito/matched count e
non applicare “read-modify-save” sull'intera proiezione filtrata.

### Collegamenti aggiuntivi alle cartelle

Gli Item non-cartella possono avere, oltre al padre principale,
`sinergiaLinkedFolderIds`: una lista di `ObjectId` delle altre cartelle
in cui compaiono. Il campo appartiene al documento dell'Item nella sua
collection `<entityName>Instances`; non esiste una collection separata
di relazioni. I documenti precedenti al campo sono interpretati come
senza collegamenti.

L'indice ascendente su `sinergiaLinkedFolderIds` è creato all'avvio
dell'Engine, insieme agli indici del padre e degli antenati, nelle
collection delle entità applicative non di sistema. La creazione è
idempotente. Le scritture di collegamento usano aggiornamenti mirati
(`$addToSet`/`$pull`): il primo evita duplicati e non riscrive l'intero
documento. I normali salvataggi dell'Item non accettano il campo dal
payload: conservano il valore già persistito.

La cancellazione di una cartella rimuove il suo ID dagli array in tutte
le collection applicative, senza filtro di accesso. La cartella viene
cancellata prima della pulizia, perché Mongo non garantisce una
transazione atomica fra tutti i documenti coinvolti. Un'interruzione
può quindi lasciare collegamenti verso una cartella non più esistente;
la riparazione li rimuove, insieme a duplicati e collegamenti uguali al
padre principale. Un errore durante la pulizia viene segnalato, non
considerato una cancellazione completamente riuscita.

## Mongock

Le ChangeUnit nel package `infrastructure.changelog` gestiscono
dati tecnici iniziali: associazioni tipi/widget e template delle
regole in `SinergiaEngine`. Il framework registra esecuzioni e lock;
`@Execution` applica la change, `@RollbackExecution` gestisce il
rollback dichiarato. ID e ordine devono essere stabili e univoci.

Nuova change: definire obiettivo, database di destinazione, prerequisiti,
ordine, idempotenza, comportamento di rollback, poi provare su
replica set isolato. Non modificare una change già applicata per
forzarne riesecuzione; non cancellare manualmente tracking/lock.
Rollback non garantisce annullamento di effetti esterni.

Le ChangeUnit di provisioning KIE con credenziali fisse non
sono parte del nuovo bootstrap. Configurazioni KIE reali per il
tenant si forniscono separatamente.
Le collection interne Mongock non devono essere precreate con indici
arbitrari. Il template `entityaction` è intenzionalmente vuoto
finché l'autore non lo scrive; non sostituirlo con codice inventato.

### Documenti inizializzati e tracking

`AssociationConfigDocument` contiene `id`, `type`, `values`
(mappa di liste String), `placeholder`, `entityType`, `multipleLookup`,
`actionCreation`, `multiple`, `filters`, `patterndate` (mappa String).
I seed distinguono Boolean, Date, Double, Long, String e WeakReference.
`RuleConfigurationDocument` contiene `id`, `language`, `ruleType`,
`ruleCode`: i template dei sette utilizzi sono letti dal classpath
con `getResourceAsStream`, non sono regole business già attive.
Il codice non sostituisce la configurazione esplicita di un tenant.

Le collection tecniche del runner sono `mongockChangeLog`
(changeId, autore, timestamp, order, executionId, stato secondo
versione runner) e `mongockLock` (chiave, owner, stato/scadenza).
Sequenza: avvio runner → acquisizione lock → lettura change applicate →
esecuzione mancanti → registrazione esito → rilascio lock.
L'annotazione `@ChangeUnit` dichiara id/order/author.
Le change operano tramite `MongoDbOutputPort` sui documenti
di configurazione, senza aggiungere logica business.
Rollback vuoto non offre recupero automatico; conservare il record
d'esecuzione e definire una nuova change invece di forzare riesecuzioni.

## Prima installazione MongoDB

Procedura documentata, **non eseguita in questa riscrittura**:

1. Preparare replica set nuovo, PRIMARY disponibile, driver Node `mongodb`.
2. Fornire `MONGODB_URI` tramite configurazione sicura, senza stampare URI.
3. Passare tenant esplicito ed eventualmente un JSON di definizioni nuove.

```text
node sinergia-infra/db/mongodb/init-sinergia-engine.js master [definizioni-nuove.json]
```

Formato illustrativo non installato automaticamente:

```json
[
  {"entityName":"documento","labelSingleIT":"Documento","sinergiaDoc":true},
  {"entityName":"cartella","labelSingleIT":"Cartella","sinergiaFolder":true}
]
```

L'initializer controlla database tecnico e tenant prima di scrivere e
rifiuta collection preesistenti. Non è drop, restore, migrazione o riuso
parziale. Le creazioni non sono una transazione unica: dopo interruzione
il retry fallisce e occorre una nuova istanza vuota, senza pulizia automatica.
Per aggiungere tenant a installazione esistente serve un percorso distinto.

Accetta nomi, etichette, icona/colore e flag booleani previsti; rifiuta
campi sconosciuti, componenti annidati non costruiti dall'Admin,
metadati esportati, ObjectId preassegnati, nomi riservati, duplicati
e tipi errati. ID, tenant, classe, versione e stato sono assegnati
dall'initializer. Definizioni DRAFT nascoste dal catalogo; configurare
proprietà, accessi, layout e workflow prima della pubblicazione.

Indici delle istanze: `sinergiaParentId`, `sinergiaAncestors` e
`sinergiaLinkedFolderIds`; GridFS è predisposto nel tenant. Non creare
identità Mongo indipendenti da quelle dei servizi utenti. Snapshot non
sono input.

La prova precedente riportata in un documento di installazione copriva
isolamento, indici, rifiuto export/retry e seed tecnici simulati.
Non equivale a un collaudo end-to-end: Mongock, sincronizzazione SQL
e KIE richiedono una prova coordinata sui database nuovi.