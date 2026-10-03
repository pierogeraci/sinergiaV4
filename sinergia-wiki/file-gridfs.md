# File binari e GridFS

[Indice](README.md) · [Persistenza](persistenza.md)

## Confine dell'adapter

`MongoDbFileManagementAdapter` realizza il port file nel package
`it.csa.sinergia.engine.infrastructure.persistence`.
Gestisce allegati, documenti, immagini, PDF e thumbnail nel database
del tenant, attraverso `fs.files` e `fs.chunks`.
Non usare GridFS direttamente nelle regole o nei controller:
la logica di accesso passa dai casi d'uso e dall'adapter.

Questo capitolo riporta comportamento statico. Dove le descrizioni
di origine offrivano più strategie possibili, qui si distingue
l'implementazione dalle opzioni progettuali non collaudate.

## Metadati

`ConstFileMetadataField` definisce il vocabolario del documento
`metadata` in `fs.files`.

| Campo | Significato |
| --- | --- |
| `fileType` | Tipo logico del contenuto |
| `creationProfile`, `creationDate` | Autore e data creazione |
| `modificationProfile`, `modificationDate` | Ultima modifica |
| `description` | Descrizione |
| `itemId` | Item logico associato |
| `thumbnailId` | ObjectId/riferimento della risorsa di anteprima |
| `version` | Versione fornita dal FileModel; attenzione al formato numerico a segmenti |
| `mimeType` | MIME del binario |
| `endDate` | Fine validità; null per attivo |
| `cancellationProfile`, `cancellationDate` | Cancellazione logica |

Il nome originale, lunghezza, upload date e informazioni GridFS stanno
anche nel documento standard file. Non duplicarli in metadati arbitrari.
I campi sono tecnici, non una sostituzione dei permessi dell'Item.

## Inizializzazione

L'adapter verifica/assicura `fs.files`, `fs.chunks` e indici minimi,
mantiene uno stato di inizializzazione per database e può rieseguire
l'ensure in caso di namespace/collection mancanti.
Il retry tecnico non rende idempotente una sequenza applicativa di
upload e commit. L'inizializzazione è distinta dall'initializer
di prima installazione, che richiede database vuoti.

## Upload

FileModel contiene stream, nome, content type/MIME, tipo logico,
itemId, descrizione, versione e profili. Validare database, nome,
contenuto e fileType; itemId può dipendere dal caso d'uso
di upload ancora non associato.

```mermaid
sequenceDiagram
 participant S as Servizio
 participant A as Adapter file
 participant G as GridFS tenant
 S->>A: FileModel e databaseName
 A->>A: valida e costruisce metadata
 A->>G: assicura collection e salva stream
 G-->>A: ObjectId file
 A-->>S: ID per riferimento e commit
```

L'adapter costruisce audit, descrizione, itemId, versione, MIME e
`endDate=null` e salva lo stream. La versione nel metadato viene
dal modello: non promettere incremento automatico per ogni upload.
Il servizio applicativo decide quando creare la versione.

L'asset pending richiede conferma nel salvataggio condiviso dell'Item;
non scambiare l'ID del file con l'ID del documento genitore.
I binari di asset embedded possono non avere `metadata.itemId`:
il percorso applicativo di versionamento deve risolverli anche tramite
ObjectId fisico, non fingere che un lookup per itemId basti sempre.

## Lettura

| Metodo / criterio | Esito e vincolo |
| --- | --- |
| `getFileById` | Optional risorsa attiva per `_id`; include filtro endDate |
| `getMaxVersionFileByItemId` | File attivo del dato itemId con versione massima |
| `getFiles` | Lista delle risorse secondo Query metadati |
| `searchFiles` | SearchResults con pagina e count coerenti |
| thumbnail | Lettura per riferimento, stream/Base64 secondo metodo |

L'ultima versione viene confrontata nel codice attuale come
`major * 1000 + minor` dai primi due segmenti separati da punto,
con minor zero se assente. Non è SemVer completo: ulteriori
segmenti non partecipano, minor ≥1000 può falsare l'ordine e
formati non numerici producono errore.
Un file privo di versione valida richiede diagnosi, non un numero inventato.
L'output include stream, metadata, nome, MIME e dimensione.
Chi consuma lo stream deve chiuderlo.

I filtri possono coinvolgere itemId, fileType, MIME, creatore/modificatore,
date, thumbnail e versione. Per ricerca ordinaria l'adapter aggiunge
`metadata.endDate=null` sia alla query risultati sia alla count.
Paging usa skip/limit e sort previsti dal Pageable.
Pagina vuota valida ha totale zero; errore del database non è una pagina vuota.

## Aggiornamento e versioni

`updateFile(id, fileModel, databaseName)` non sovrascrive in-place
i chunk del vecchio file:

1. Valida ID, modello, stream, nome, database e tipo.
2. Carica il file e ne controlla attività; assente genera errore,
   cancellato non è aggiornabile.
3. Per MIME supportato genera e salva thumbnail.
4. Costruisce metadati dal modello e salva **un nuovo file**.
5. Marca il vecchio attivo con fine validità e audit cancellazione.
6. Restituisce il **nuovo ObjectId**, da riallineare nei riferimenti.

Le operazioni file/thumbnail/marcatura non sono documentate come
un'unica transazione atomica. Un errore intermedio può richiedere
riconciliazione autorizzata; non riprovare senza verificare quale ID
sia già stato creato.
La sovrascrittura distruttiva è un'opzione progettuale da approvare,
non il comportamento di questo metodo.

`replaceMetadataFieldValue` aggiorna il singolo campo metadata senza
riscrivere il binario, gli ID o i chunk. Audit e compatibilità della
ricerca restano responsabilità del caso d'uso. Non confonderlo con
una nuova versione del contenuto.

## Cancellazione e ripristino

- `logicalDeleteFileById`: imposta endDate e audit, conserva i chunk.
- `restoreDeletedFileById`: riattiva il file secondo il contratto;
  verificare conflitti con versioni attive prima di offrirlo nella UI.
- `deleteFileById`: elimina fisicamente il file selezionato e i chunk;
  il metodo ordinario ricerca il file attivo.
- `deleteAllFilesByItemId`: pulizia dedicata di tutte le versioni,
  comprese quelle cancellate, e thumbnail; include il caso di ID file
  coincidente con l'ID item.

La cancellazione fisica è irreversibile. Retention, obblighi privacy
e batch di cleanup vanno definiti dall'organizzazione, non dedotti
da una possibilità dell'adapter.
Il ripristino del binario non ricostruisce automaticamente relazione
con l'Item, permessi o gerarchia.

## Thumbnail

Per MIME supportati dalla configurazione `contentTypes`, la generazione
ridimensiona immagini o renderizza la prima pagina PDF e salva una
risorsa indipendente, normalmente JPEG.
`generateAndSaveThumbnail` collega il nuovo ID al file originale;
`getThumbnailAsBase64` legge il file e codifica il contenuto.
Non tutti i metodi gestiscono l'assenza allo stesso modo: la lettura
Base64 di un ID inesistente può sollevare errore di risorsa non trovata.
Il Client può mostrare un'icona quando il riferimento è assente.

Prevedere costi CPU/RAM per PDF, file grandi e generazione massiva,
cache delle anteprime e rimozione delle thumbnail non più collegate
attraverso un caso d'uso autorizzato.

## Errori e diagnosi

| Problema | Controllo |
| --- | --- |
| Argomenti null/vuoti | FileModel, database, nome, stream, fileType |
| File assente | ID fisico, tenant e endDate; non cercare nel database tecnico |
| Nuova versione non visibile | Nuovo ID restituito e aggiornamento riferimento |
| Ricerca per itemId vuota | Metadato presente o asset embedded risolto per ObjectId |
| Thumbnail fallita | MIME configurato, stream leggibile, PDF/immagine non corrotti |
| File scaricabile ma non nell'Item | Commit del riferimento, accessi al contenuto e configurazione corrente |
| Namespace/indici mancanti | Ensure e permessi Mongo; non creare indici arbitrari sulle collection interne |

Errori I/O e driver sono tecnici; assenza può essere Optional o eccezione
secondo il metodo. Il dominio traduce in disponibilità applicativa.
Usare le costanti metadata, evitare campi duplicati, rileggere dopo
update e tenere stream/risorse GridFS fuori dai contratti di business.