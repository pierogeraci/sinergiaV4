# MongoDB – Gestione dei file binari (GridFS)

La gestione dei file binari (allegati, documenti, immagini, PDF, eventuali thumbnail) in ZoonEngine è realizzata tramite **MongoDB GridFS** ed è incapsulata nel sottopackage di persistence dello strato infrastructure.

Le classi principali coinvolte sono:

- `MongoDbFileManagementAdapter`
- `ConstFileMetadataField`

Queste classi implementano l’output port dedicato alla gestione dei file, nascondendo completamente i dettagli di GridFS al dominio e all’application layer.

L’obiettivo è:

- offrire un modello uniforme per salvare, leggere, ricercare e cancellare file binari;
- collegare i file alle entità logiche tramite metadati strutturati;
- supportare versioning, soft delete, ricerca e thumbnail.

---

## 1. Ruolo e responsabilità di `MongoDbFileManagementAdapter`

`MongoDbFileManagementAdapter` è l’adapter dedicato alla gestione dei file binari tramite GridFS.

Responsabilità principali:

- salvare file binari con metadati strutturati;
- leggere file tramite id tecnico o criteri logici (es. itemId + versione);
- gestire ricerca paginata dei file;
- applicare soft delete tramite `metadata.endDate`;
- gestire versioni multiple dei file;
- generare e leggere thumbnail (per immagini e PDF);
- inizializzare automaticamente le collezioni GridFS (`fs.files`, `fs.chunks`) per ogni database tenant.

Tutte le operazioni rispettano il contesto multi-tenant del framework utilizzando `databaseName` per selezionare il database corretto.

## 2. Modello dei metadati (`ConstFileMetadataField`)

La classe `ConstFileMetadataField` definisce tutte le costanti utilizzate per leggere e scrivere i metadati associati ai file salvati in GridFS.  
I metadati sono memorizzati all’interno del documento `fs.files` nel sotto-documento `metadata`.

I principali campi definiti sono:

- **fileType** → tipo logico del file (allegato, documento, immagine, ecc.)
- **creationProfile** → utente/profilo che ha caricato il file
- **creationDate** → data di creazione
- **modificationProfile** → autore dell’ultima modifica
- **modificationDate** → data dell’ultima modifica
- **description** → descrizione testuale
- **itemId** → identificativo logico dell’elemento a cui il file è associato
- **thumbnailId** → riferimento al file thumbnail (se presente)
- **version** → versione del file
- **mimeType** → MIME type del contenuto
- **endDate** → data di fine validità (soft delete)
- **cancellationProfile** → autore della cancellazione logica
- **cancellationDate** → data della cancellazione logica

Questa struttura consente di:

- legare ogni file a un item logico;
- tracciare audit completi di creazione/modifica/cancellazione;
- gestire versioning;
- filtrare file attivi/storici tramite `endDate`;
- collegare file e relative thumbnail.

## 3. Inizializzazione e gestione delle collezioni GridFS

Per ogni database (tenant), `MongoDbFileManagementAdapter` garantisce che le collezioni GridFS siano correttamente inizializzate prima di qualunque operazione di lettura o scrittura.

Le collezioni coinvolte sono:

- `fs.files`
- `fs.chunks`

### 3.1 Verifica e creazione delle collezioni

L’adapter:

1. verifica se le collezioni esistono nel database del tenant;
2. se non presenti, le crea automaticamente;
3. applica gli indici minimi necessari per un corretto funzionamento di GridFS.

### 3.2 Prevenzione di inizializzazioni multiple

Per evitare costi inutili o condizioni di race:

- viene mantenuta una struttura di stato in memoria che traccia quali database sono già stati inizializzati;
- se il database è già stato preparato, l’adapter non ripete i controlli.

### 3.3 Gestione degli errori di inizializzazione

In caso di errori MongoDB del tipo:

- namespace inesistente,
- collezione non trovata,
- indici mancanti,

l’adapter intercetta l’errore e:

1. forza l’ensure delle collezioni GridFS,
2. ripete l’operazione richiesta.

### 3.4 Comportamento trasparente

Tutta questa logica è nascosta ai livelli superiori:

- dominio e application layer non devono preoccuparsi delle collezioni GridFS;
- ogni operazione di salvataggio/lettura file garantisce automaticamente un contesto GridFS pronto e valido nel database tenant.

Questo approccio mantiene l’infrastructure coerente e resiliente, eliminando punti deboli tipici delle integrazioni GridFS multi-tenant.

## 4. Salvataggio dei file

Il salvataggio di un file avviene a partire da un oggetto applicativo (es. `FileModel`) che incapsula:

- contenuto del file (InputStream, byte[] o equivalente);
- nome del file (filename);
- MIME type;
- tipo logico del file (`fileType`);
- identificativo logico dell’elemento a cui il file è associato (`itemId`);
- descrizione testuale (opzionale);
- informazioni di creazione/modifica (profili).

```mermaid
sequenceDiagram
    participant APP as Application Layer
    participant FILES as FileManagementAdapter
    participant GRID as GridFS
    participant META as Metadata Builder

    APP ->> FILES: uploadFile(fileModel, dbName)
    FILES ->> FILES: validate(fileModel, dbName)
    FILES ->> META: buildMetadata(fileModel)
    META -->> FILES: metadata

    FILES ->> FILES: ensureGridFsInitialized(dbName)

    FILES ->> GRID: store(stream, filename, metadata)
    GRID -->> FILES: fileId (ObjectId)

    FILES -->> APP: fileId
```

### 4.1 Validazioni in ingresso

Prima di procedere con il salvataggio, `MongoDbFileManagementAdapter` esegue una serie di controlli:

- `databaseName` non nullo e non vuoto;
- contenuto del file non nullo;
- `fileName` valorizzato;
- `fileType` valorizzato;
- eventuali campi obbligatori di contesto (es. `itemId`), in base al caso d’uso.

In presenza di dati mancanti o incoerenti, vengono sollevate eccezioni tecniche (es. `IllegalArgumentException` o analoghe).

### 4.2 Costruzione dei metadati

A partire dal modello applicativo, viene costruito un documento di metadati basato sulle costanti di `ConstFileMetadataField`, che normalmente include:

- `fileType`
- `creationProfile`
- `creationDate`
- `modificationProfile`
- `modificationDate`
- `description`
- `itemId`
- `version`
- `mimeType`
- `endDate` inizialmente impostato a `null`
- eventuali altri metadati applicativi

Questi metadati vengono salvati nel campo `metadata` del documento `fs.files`.

### 4.3 Persistenza in GridFS

Una volta validati i dati e costruiti i metadati:

1. l’adapter garantisce che GridFS sia inizializzato per il database (`fs.files` e `fs.chunks` esistono e sono indicizzate);
2. utilizza `GridFsTemplate` o `GridFSBucket` per:
   - salvare lo stream binario del file;
   - associare i metadati al documento `fs.files`;
3. viene restituito l’identificativo del file salvato (tipicamente un `ObjectId`).

Questo id può essere memorizzato nel dominio o a livello applicativo per collegare altre entità logiche al file fisico.

### 4.4 Gestione della versione

La gestione del campo `version` nei metadati può seguire due strategie tipiche:

- **Versione passata dal chiamante**  
  È il servizio applicativo a decidere la versione, che viene poi salvata così com’è nel metadato `version`.

- **Versione derivata dallo storico**  
  L’adapter può calcolare una nuova versione in base al numero di file esistenti per uno stesso `itemId` e tipo, incrementandola automaticamente.

La scelta dipende dalle regole di business del progetto: in ogni caso, il campo `version` nei metadati rappresenta la chiave per distinguere versioni diverse dello stesso file logico.


## 5. Lettura dei file

`MongoDbFileManagementAdapter` espone diverse modalità di lettura dei file salvati in GridFS.  
La lettura restituisce sempre una struttura contenente:

- lo stream binario del file;
- i metadati letti da `fs.files`;
- eventuali informazioni aggiuntive (nome file, MIME type, ecc.).

### 5.1 Lettura tramite identificativo tecnico (`ObjectId`)

Questa è la modalità più diretta:

1. l’adapter interroga la collezione `fs.files` filtrando per `_id`;
2. recupera i metadati associati;
3. apre lo stream dei chunk da `fs.chunks`;
4. restituisce la risorsa completa (stream + metadata).

Se il file non esiste o è stato cancellato tramite soft delete:

- può essere restituito un valore vuoto,
- oppure può essere sollevata un’eccezione tecnica (in base alla configurazione dell’adapter).

### 5.2 Lettura per `itemId` + ultima versione

Molti casi d’uso richiedono di recuperare **l’ultima versione** di un file logico associato a un determinato `itemId`.

La procedura è:

1. ricerca dei documenti `fs.files` filtrando per:
   - `metadata.itemId == <itemId>`;
   - `metadata.endDate == null` (solo file attivi);
2. selezione del documento con la `version` più elevata;
3. recupero dello stream e dei metadati.

Questo meccanismo è alla base del versioning dei file in ZoonEngine.

### 5.3 Lettura tramite criteri specifici sui metadati

È possibile leggere file filtrando per metadati come:

- tipo logico del file (`fileType`);
- MIME type (`mimeType`);
- profilo creatore o modificatore;
- intervalli di date (`creationDate`, `modificationDate`);
- presenza o meno di thumbnail (`thumbnailId`);
- versione (`version`).

Queste ricerche possono essere:
- personalizzate con query dedicate,
- oppure integrate nel modello di ricerca paginata (vedi sezione 6).

### 5.4 Struttura della risorsa in output

Indipendentemente dalla modalità di lettura, il risultato include sempre:

- **stream binario** (per download o ulteriori elaborazioni);
- **metadati completi** come definiti in `ConstFileMetadataField`;
- **nome del file originale** (se disponibile);
- **MIME type**;
- **dimensione del file**.

Questo permette ai livelli superiori (API, UI, altri adapter) di gestire file e metadati in modo uniforme.

## 6. Ricerca e paginazione dei file

Analogamente a quanto avviene per la ricerca dei documenti MongoDB, anche i file binari salvati in GridFS possono essere recuperati tramite ricerche filtrate e paginate.

L’adapter effettua due operazioni distinte:

1. **search (query principale)**  
   – recupero dei documenti `fs.files` filtrati sui metadati  
2. **count (query di conteggio)**  
   – numero totale di risultati compatibili con i criteri applicati  


## 7. Cancellazione logica, ripristino e cancellazione fisica

La gestione dei file binari in ZoonEngine segue lo stesso modello di **soft delete** utilizzato per i documenti MongoDB.  
L’obiettivo è mantenere uno storico completo delle risorse, evitando la rimozione fisica salvo nei casi strettamente necessari.

---

### 7.1 Cancellazione logica (soft delete)

Quando viene richiesto di cancellare un file, `MongoDbFileManagementAdapter` esegue un aggiornamento sui metadati nel documento `fs.files`:

- imposta `metadata.endDate` con la data corrente;
- imposta `metadata.cancellationProfile` con il profilo che ha effettuato l’operazione;
- imposta eventuale `metadata.cancellationDate`;
- aggiorna i metadati di modifica (`modificationProfile`, `modificationDate`) se previsti.

Il file non viene eliminato fisicamente dai chunk:  
viene semplicemente considerato "non più attivo".

Le ricerche standard includono sempre il filtro:

metadata.endDate == null

per escludere i file cancellati.

---

### 7.2 Ripristino dei file cancellati

In scenari che prevedono la possibilità di “ripristinare” un file:

- l’adapter può riportare `metadata.endDate` a `null`;
- aggiorna i metadati di audit (profilo/data del ripristino);
- il file torna visibile nelle ricerche standard.

Il ripristino è un’operazione applicativa opzionale, ma pienamente supportata dalla struttura dei metadati.

---

### 7.3 Cancellazione fisica

La **cancellazione fisica** viene effettuata solo in scenari amministrativi o di cleanup, ed è gestita con attenzione poiché:

- elimina definitivamente il documento da `fs.files`;
- elimina TUTTI i chunk associati in `fs.chunks`;
- è irreversibile.

Questa operazione è solitamente delegata a:

- job batch amministrativi,
- script di manutenzione,
- processi di retention (policy GDPR, contratti, ecc.).

---

### 7.4 Considerazioni sul modello di cancellazione

- Il soft delete garantisce ricostruibilità e audit completo.
- La cancellazione fisica è un’eccezione da usare con parsimonia.
- UI e API utilizzano solo file con `endDate == null`.
- Le business rule di interpretazione (es. visibilità, permessi) restano nel dominio/application layer.


I risultati vengono incapsulati in una struttura simile a `SearchResults<GridFSFile>` contenente:

- lista dei file della pagina corrente,
- numero totale di elementi,
- numero totale delle pagine,
- pagina corrente,
- dimensione della pagina.

---

### 6.1 Filtri applicabili

Le ricerche possono filtrare su qualunque metadato presente in `metadata`, tra cui:

- `itemId`
- `fileType`
- `creationProfile`
- `modificationProfile`
- `mimeType`
- intervalli di date (`creationDate`, `modificationDate`)
- presenza o assenza di thumbnail (`thumbnailId`)
- `version`

Il filtro implicito applicato normalmente è: metadata.endDate == null

per escludere i file cancellati tramite soft delete.

---

### 6.2 Ordinamento e paginazione

L’adapter applica:

- `skip` in base alla pagina richiesta,
- `limit` in base alla dimensione della pagina,
- `sort` secondo i campi specificati (es. `creationDate DESC`).

---

### 6.3 Sequence Diagram (Mermaid) – Ricerca paginata GridFS

```mermaid
sequenceDiagram
    actor UI
    participant APP as Application Layer
    participant FILES as File Management Adapter
    participant GRID as GridFS

    UI ->> APP: richiesta ricerca file(criteria)
    APP ->> FILES: searchFiles(criteria, dbName)
    FILES ->> FILES: costruzione query su metadati\naggiunta filtro endDate == null
    FILES ->> GRID: find(query + pageable)
    GRID -->> FILES: lista file (pagina corrente)
    FILES ->> GRID: count(query senza paginazione)
    GRID -->> FILES: totale elementi
    FILES -->> APP: SearchResults<GridFSFile>
    APP -->> UI: risultati paginati
```

### 6.4 Gestione dei risultati vuoti ###

Se la ricerca non trova risultati:

la lista ritorna vuota,

- total = 0,
- totalPages = 0,

nessuna eccezione tecnica viene sollevata.

Come per gli altri adapter, è il livello application/business a decidere se:

- restituire una pagina vuota,
- considerare la situazione un errore applicativo,
- applicare una strategia alternativa.

## 8. Aggiornamento dei file e dei metadati

`MongoDbFileManagementAdapter` supporta operazioni di aggiornamento sia sul **contenuto binario del file** sia sui **metadati**, seguendo gli stessi principi generali della persistenza MongoDB: aggiornamenti atomici, audit coerente e isolamento multi-tenant.

---

### 8.1 Aggiornamento del contenuto del file (sovrascrittura)

L’aggiornamento del contenuto avviene quando:

- si vuole sostituire fisicamente il file con una nuova versione dello stesso contenuto;
- si vuole correggere un file esistente senza introdurre una nuova versione logica;
- si vuole aggiornare il formato o il MIME type.

La procedura tipica è:

1. ricevere un modello applicativo con:
   - nuovo stream del file,
   - nuovo MIME type,
   - eventuale nuova descrizione.
2. validare `databaseName`, id del file e stream non nullo.
3. aggiornare i metadati:
   - `modificationProfile`,
   - `modificationDate`,
   - `mimeType`,
   - eventuali altri campi specifici.
4. sovrascrivere il contenuto tramite GridFS:
   - eliminazione del contenuto precedente,
   - salvataggio del nuovo stream,
   - aggiornamento del documento `fs.files`.

In alternativa, se richiesto dal business, invece di sovrascrivere il contenuto è spesso preferibile salvare una **nuova versione** del file tramite il meccanismo descritto nella sezione precedente.

```mermaid
sequenceDiagram
    participant APP as Application Layer
    participant FILES as MongoDbFileManagementAdapter
    participant GRIDFS as GridFsTemplate
    participant MONGO as MongoTemplate
    participant THUMB as generateThumbnail()

    APP ->> FILES: updateFile(id, fileModel, databaseName)

    FILES ->> FILES: validate id,\nfileModel, content,\nfileName, databaseName,\nfileType

    FILES ->> MONGO: getMongoTemplate(databaseName)
    FILES ->> GRIDFS: getGridFsTemplate(databaseName)

    FILES ->> GRIDFS: findOne(_id = id)
    GRIDFS -->> FILES: existingFile

    alt existingFile == null
        FILES ->> FILES: log.warn("Nessun file trovato...")
        FILES -->> APP: throw ResourceNotFoundBusinessException
    else existingFile != null
        FILES ->> FILES: meta = existingFile.getMetadata()
        alt meta != null and meta["endDate"] != null
            FILES -->> APP: throw BusinessRuleViolationException\n("file is already logically deleted")
        else file aggiornabile
            FILES ->> FILES: thumbnailId = null

            alt contentTypes.contains(fileModel.contentType)
                FILES ->> THUMB: generateThumbnail(fileModel.content,\nfileModel.contentType)
                THUMB -->> FILES: thumbnailBytes or IOException

                alt IOException
                    FILES -->> APP: throw TechnicalException("Failed generateThumbnail")
                else thumbnail generata
                    FILES ->> GRIDFS: store(ByteArrayInputStream(thumbnailBytes),\n"thumbnail_" + fileModel.fileName,\n"image/jpeg")
                    GRIDFS -->> FILES: thumbnailId
                end
            else contentType non supportato
                FILES ->> FILES: thumbnailId rimane null
            end

            FILES ->> FILES: build newMetadata\n(fileType, creationProfile,\ncreationDate=now,\nmodificationProfile,\nmodificationDate=now,\nendDate=null,\ndescription,\nversionNumber,\nitemId,\nmimeType,\nthumbnailId)

            FILES ->> FILES: withEnsureRetry(databaseName, store(..., newMetadata))
            FILES ->> GRIDFS: store(fileModel.content,\nfileModel.fileName,\nfileModel.getContentType(),\nnewMetadata)
            GRIDFS -->> FILES: newIdObj

            FILES ->> FILES: newFileId = toObjectId(newIdObj)
            FILES ->> FILES: log.info("Nuova versione salvata...")

            FILES ->> MONGO: updateFirst(\nQuery _id = id AND metadata.endDate = null,\nmarkDeleted(endDate, cancellationProfile,\n  cancellationDate, modificationProfile,\n  modificationDate),\nMONGODB_FILE_COLLECTION)
            MONGO -->> FILES: UpdateResult

            FILES ->> FILES: log.info/log.warn su esito updateFirst
            FILES -->> APP: newFileId
        end
    end
```
---

### 8.2 Aggiornamento dei metadati (parziale o completo)

In scenari in cui i file non devono essere modificati a livello binario, ma solo nei metadati associati, l’adapter espone metodi che permettono di aggiornare uno o più campi del documento `metadata`.

Esempi di aggiornamenti tipici:

- modificare la **descrizione** del file;
- aggiornare `modificationProfile` e `modificationDate`;
- cambiare il **fileType** per un errore o riclassificazione;
- aggiornare campi applicativi personalizzati;
- aggiornare la versione quando gestita esternamente;
- aggiungere o modificare campi per processi batch o migrazioni.

La procedura segue aggiornamenti selettivi, senza toccare:

- stream binario del file,
- id del file,
- chunk associati.

---

### 8.3 Vantaggi dell’approccio usato

Questo modello di aggiornamento garantisce:

- **efficienza** — non è necessario leggere/riscrivere l’intero file, salvo quando si aggiorna realmente il contenuto;
- **coerenza dei metadati** — i campi di audit riflettono le attività applicative;
- **sicurezza** — gli aggiornamenti sono sempre legati al contesto tenant corretto;
- **flessibilità** — i metadati possono evolvere senza modificare la struttura dello stream o le collezioni GridFS;
- **adattabilità** — le regole di business decidono quando creare nuove versioni vs aggiornare l’esistente.

---

### 8.4 Linee guida per gli sviluppatori

- Utilizzare sempre gli adapter di file management, mai accedere direttamente a GridFS.  
- Evitare aggiornamenti binari frequenti: preferire versioni multiple quando applicabile.  
- Quando si introducono nuovi metadati, definire costanti in `ConstFileMetadataField`.  
- Considerare l’impatto dei metadati aggiornati sulla ricerca e sulle UI.  
- Mantenere coerenza tra `modificationProfile` / `modificationDate` e le azioni applicative.  
- Non confondere aggiornamento parziale con versioning: sono due operazioni diverse con scopi diversi.

## 9. Gestione delle thumbnail

`MongoDbFileManagementAdapter` supporta la generazione, il salvataggio e il recupero di thumbnail associate a file binari, tipicamente immagini (PNG/JPG) e documenti PDF.  
Le thumbnail migliorano notevolmente la fruibilità delle UI, consentendo un’anteprima rapida dei contenuti.

---

### 9.1 Generazione delle thumbnail

La generazione di una thumbnail avviene nel momento in cui:

- un file viene caricato (upload),
- oppure come operazione esplicita richiesta da servizi applicativi.

Processo generale:

1. recupero dello stream del file sorgente;
2. identificazione del MIME type (`image/*`, `application/pdf`, ecc.);
3. generazione della thumbnail:
   - **per immagini**: ridimensionamento secondo parametri predefiniti (larghezza, altezza);
   - **per PDF**: renderizzazione della prima pagina come immagine;
4. conversione dell'immagine in un formato stabile (tipicamente JPEG o PNG);
5. salvataggio della thumbnail come file indipendente in GridFS;
6. aggiornamento del file originale con:
   - `metadata.thumbnailId` → id del file thumbnail generato.

I parametri di generazione (dpi, qualità, risoluzione, formato output) possono essere configurati tramite proprietà applicative o impostazioni interne dell’adapter.

```mermaid
sequenceDiagram
    participant FILES as FileManagementAdapter
    participant GRID as GridFS
    participant IMG as Image/PDF Processor
    participant ORIG as File Originale

    FILES ->> GRID: getFileStream(originalFileId)
    GRID -->> ORIG: stream originale

    ORIG ->> IMG: generateThumbnail(stream, mimeType)
    IMG -->> FILES: thumbnailStream

    FILES ->> FILES: buildThumbnailMetadata(originalMetadata)

    FILES ->> GRID: store(thumbnailStream, thumbnailName, thumbnailMetadata)
    GRID -->> FILES: thumbnailId

    FILES ->> GRID: update fs.files(originalFileId)\nset metadata.thumbnailId = thumbnailId
    GRID -->> FILES: ack

    FILES -->> FILES: thumbnailId
```
---

### 9.2 Lettura delle thumbnail

Per recuperare una thumbnail associata a un file esistente:

1. viene letto `metadata.thumbnailId` dal file originale;
2. se presente, l’adapter recupera il file thumbnail tramite GridFS;
3. restituisce:
   - stream binario della thumbnail,
   - metadati associati,
   - MIME type dell’immagine generata.

Le UI possono decidere se:

- restituire la thumbnail come stream binario,
- convertirla in Base64 per l’anteprima inline,
- cache locale per velocizzare il rendering.

---

### 9.3 Assenza della thumbnail

Se il file non dispone di una thumbnail (perché non generata o non applicabile):

- `thumbnailId` è null,
- l’adapter segnala l’assenza tramite valore vuoto (no eccezioni),
- la decisione sul fallback (icona generica, immagine predefinita) è responsabilità della UI o dello strato application.

---

### 9.4 Considerazioni su performance e storage

- Le thumbnail sono più leggere dei file originali e riducono i tempi di rendering e trasferimento.
- La generazione lato server evita dipendenze client (browser/JS).
- Il salvataggio come file separati in GridFS mantiene la logica semplice e disaccoppiata.
- Le politiche di retention possono prevedere la cancellazione fisica delle thumbnail non più collegate.

---

### 9.5 Vantaggi del modello implementato

- Nessun accesso diretto a GridFS da parte del dominio o dei controller.
- Anteprime veloci e standardizzate.
- Metadati chiari (`thumbnailId`) per legare file ↔ anteprima.
- Supporto per immagini e PDF senza estendere il port su più tecnologie.

## 10. Gestione degli errori e considerazioni per gli sviluppatori

La gestione degli errori nello strato di file management segue gli stessi principi adottati nello strato di persistenza MongoDB:  
gli adapter tecnici **non** implementano logiche di business, ma si occupano esclusivamente di sollevare eccezioni tecniche o restituire risultati coerenti con l’operazione richiesta.

---

### 10.1 Gestione degli errori tecnici

L’adapter può sollevare eccezioni tecniche quando:

- i parametri richiesti sono nulli, vuoti o inconsistenti (`IllegalArgumentException`);
- il file non esiste in GridFS;
- il database specificato non è valido;
- si verificano errori I/O nel salvataggio o lettura degli stream;
- la generazione della thumbnail fallisce per file corrotti o formati non supportati.

Gli errori sollevati da GridFS o dal driver MongoDB vengono incapsulati in eccezioni tecniche controllate, senza generare errori di business.

---

### 10.2 Gestione dei casi “not found”

Quando un file non esiste o è stato cancellato logicamente:

- i metodi di lettura possono restituire valori vuoti,
- oppure sollevare eccezioni tecniche (a seconda del metodo previsto).

La conversione di questi casi in:

- “file non disponibile”,
- “nessuna anteprima”,
- “errore applicativo”

è responsabilità dello strato **application** o **domain**, non dell’infrastructure.

---

### 10.3 Linee guida per gli sviluppatori

Per mantenere lo strato di persistenza coerente e robusto, si raccomanda di:

- utilizzare sempre `MongoDbFileManagementAdapter` per la gestione dei file, evitando accessi diretti a GridFS;
- rispettare il naming standard dei metadati in `ConstFileMetadataField`;
- evitare duplicazioni dei metadati (es. campi personalizzati che replicano informazioni già presenti);
- scegliere consapevolmente tra:
  - **nuova versione del file** → mantiene lo storico, preferibile per requisiti audit/knowledge;
  - **sovrascrittura del file** → solo se definito dai requisiti di business;
- valutare l’impatto delle modifiche ai metadati sui meccanismi di ricerca e sulla visualizzazione via UI;
- mantenere il dominio libero da dettagli implementativi (es. `GridFSFile`, `GridFsResource`, `ObjectId`);
- considerare le performance nei casi di generazione massiva di thumbnail o file voluminosi.

---

