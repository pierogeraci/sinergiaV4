---
name: Modello di storage degli item e gerarchia a cartelle
description: Perché una gerarchia fra item non è banale in zoon-engine — collection per entità, containerId ingannevole, ACE post-filter. Leggere prima di progettare cartelle, alberi o relazioni padre-figlio fra istanze.
---

## `containerId` sull'item NON è un padre gerarchico

`ItemDocument` ha un campo `containerId` e gli endpoint item lo espongono come parametro
(`DELETE /ws-impl/contained?containerId=`, `GET /entitiesCustom/new/{entityType}?containerId=`).
Sembra il campo padre. Non lo è: è l'id del **container KIE/jBPM** (es. `zoon-workflows_1.0.0`),
valorizzato solo da `Item.setContexVariable(...)` durante l'esecuzione di un'azione.

**Perché:** eredità del modello JCR + naming collidente con il container di processo.
Nel delete il parametro viene ricevuto e completamente ignorato.

**Come applicarlo:** mai riusare `containerId` come parent di una gerarchia fra item.
Serve un campo nuovo e distinto.

## Gli item non sono versionati: l'`_id` è stabile

A differenza di entità, layout, workflow e asset (che versionano creando nuovi documenti),
l'item viene aggiornato **in place** sullo stesso `_id`. `data.itemId` e `data.jcrUUID` sono
alias riallineati all'ObjectId dopo ogni salvataggio.

**Perché conta:** un riferimento padre-figlio fra item può usare direttamente l'ObjectId
senza rischio di orfani da versionamento — rischio che invece esiste per i riferimenti
a definizioni di entità/layout.

## Una collection Mongo per entità

Gli item vivono in `<entityName>Instances`, non in una collection unica.
Qualsiasi query che attraversa tipi diversi (es. "contenuto di una cartella mista")
deve fare fan-out su N collection, come già fa la search multi-entità con `entityList`,
oppure appoggiarsi a una collection indice delle relazioni.

## L'autorizzazione è un post-filtro, non un criterio Mongo

Policy/ACE non entrano nella query: la search recupera da Mongo e **poi** scarta gli item
per cui l'utente non ha ACE risolvibili.

**Conseguenze durature:**
- count e paginazione sono calcolati su risultati non filtrati → il totale mostrato può
  eccedere gli elementi visibili e le pagine possono risultare parzialmente vuote.
- qualsiasi regola di integrità che conti i figli (es. "non cancellare un contenitore non vuoto")
  deve contare **senza** il filtro ACE, altrimenti chi non vede i figli riesce a cancellare.

## Punto di innesto per campi di ricerca "virtuali"

`zoonGeneralSearch`, `zoonTagSearch`, `zoonAssetSearch` sono intercettati in un unico blocco
di `ItemService`, rimossi dai filtri e tradotti in criteri reali prima del mapper Criteria.
È il pattern da riusare per un filtro tipo "figli di questo contenitore", invece di
infilarlo nella catena AND∪OR legacy.

## "Contenuti" (ZoonContent) dichiara i tipi, ma si materializza come asset embedded

Sulla definizione di entità, la lista `contents` dichiara quali entità possono stare dentro
quale (ha `entity` = contenitore, `content` = contenuto, più label, placeholder e `multiple`).
Come vocabolario dell'albero è corretta.

A livello di **istanza** però non produce item figli: alla creazione di un item l'engine
genera `data.zoonFileAsset[<contentName>] = { label, assetList: [] }` dentro il documento
del padre, e da lì derivano i permessi campo-livello prefissati `<contentName>_campo` e i
`requiredAsset`. Il contenuto è quindi una lista di asset dentro il padre, non un item
con identità propria.

**Non esiste da nessuna parte codice che recuperi "i figli di questa istanza" partendo da
`contents`**: né query, né weak reference. La ricorsività di `contents` riguarda solo la
cascata fra definizioni (con guardia anti-ciclo su ThreadLocal), mai le istanze.

**Come applicarlo:** `contents` va usata per l'ammissibilità dei tipi ("Archivio può contenere
Catalogo"), non per il legame fra istanze. Ma marcare un'entità come content ne attiva
automaticamente il comportamento asset embedded: se si vuole un contenuto per riferimento
serve un discriminante esplicito su ZoonContent, altrimenti si eredita la materializzazione
in `data`.

Da non confondere con il pannello "related": elenca item correlati per **filtro di ricerca**,
è read-only per costruzione (permessi forzati, creazione disattivata) e non implica contenimento.

## Modello di gerarchia concordato: `zoonParentId` + `zoonAncestors`

Decisione presa con l'utente: due campi di primo livello sull'item (non dentro `data`).
`zoonParentId` = padre diretto (`null` alla radice) ed è la **fonte di verità**;
`zoonAncestors` = catena ordinata radice→padre (array vuoto alla radice) ed è **derivato**,
quindi ricostruibile da un job di riparazione idempotente quando una propagazione fallisce a metà.

**Perché entrambi:** con il solo parent, sottoalbero e breadcrumb richiedono risalite ricorsive;
con la catena diventano una query singola su indice multikey. Il costo si sposta sullo spostamento,
che passa da O(1) a una sostituzione di prefisso su tutti i discendenti.

**Come applicarlo:** la catena non arriva mai dal client, si calcola server-side dal padre;
l'anti-ciclo è la verifica che il nodo non compaia in `target.zoonAncestors`;
la catena è un indice di navigazione, mai un canale di eredità dei permessi.

Il piano a fasi completo (0-8) vive in `docs/piano-gerarchia-entita-cartelle.md`.
Nodo ancora aperto: un ObjectId in `zoonAncestors` non dice in quale collection `<entityName>Instances`
sta l'antenato — fan-out sulle collection candidate o collection indice denormalizzata.
