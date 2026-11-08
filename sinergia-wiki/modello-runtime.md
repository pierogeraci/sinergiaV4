# Istanze, gerarchie e versioni

[Indice](README.md) · [Modello delle entità](modello-entita.md)

## Collection e relazioni

Le definizioni del tenant sono in `SinergiaEntityModel`, la gerarchia in
`SinergiaEntityHierarchy`; la classe documento non determina da sola il
nome della collection. Le collection delle relazioni sono indicate dai
servizi: non aggiungere automaticamente suffissi `Collection` o `Document`.

| Relazione | Riferimento | Lista dei consumatori |
| --- | --- | --- |
| Property2Entity | `propertyId` | `entityIds` |
| Property2Structured | `propertyId` | `childrenIds` dei blocchi |
| Content2Entity | `contentId` | `childrenIds` |
| Layout2Entity | `layoutId` | `childrenIds` |
| Workflow2Entity | `workflowId` | `childrenIds` |
| Policy2Entity | `policyId` | `childrenIds` |
| Job2Entity | `jobId` | `childrenIds` |
| Permission2Entity | `permissionId` | `childrenIds` |
| Action2Entity | `actionId` | `entityIds` |
| Policy2Workflow | `policyId` | Workflow utilizzatori |
| Job2Policy | `jobId` | Policy utilizzatrici |
| Permission2Job | `permissionId` | Job utilizzatori |
| Action2Job | `actionId` | Job utilizzatori |
| Job2ApplicationRole | `jobId` | Application role utilizzatori |
| Component2Permission | Component | Permessi che lo riferiscono |
| Component2Layout | Component | Layout che lo riferiscono |

Le relazioni ereditano ID, audit e metadati dalla base documento.
Per le ultime relazioni consultare i rispettivi DTO/documenti prima di
scrivere una query: questa tabella ne indica la semantica, non inventa
campi singolari `jobId`/`policyId` per ogni coppia.
`Property2Structured` ha `propertyId` e `childrenIds`: non una coppia
`structuredPropertyId`/`propertyIds` inversa.

I servizi creano i legami, aggiungono/rimuovono consumatori, ricercano
per ID del componente e del consumatore, eliminano associazioni inutili
e pubblicano eventi. L'unicità logica del record per componente va
distinta dalla presenza di un indice Mongo che la imponga.

```mermaid
flowchart TD
 E[SinergiaEntity: versione] --> C[Componenti embedded]
 C --> R[Relazioni inverse di utilizzo]
 R --> E
 E --> H[Gerarchia definizioni: entityId e childrenIds]
 E --> I[ItemDocument: sinergiaEntityModelId]
 I --> D[DTO filtrato per profilo]
```

## Ereditarietà delle definizioni

`parentId` nella definizione e `entityId`/`childrenIds` nella gerarchia
realizzano una adjacency list N-livello. Esempio non collaudato:
A root, B figlia di A, C figlia di B; le liste sono A→[B], B→[C], C→[].
Riusare un componente in più entità non significa avere più padri per
la stessa entità: il riferimento padre è singolo.

In creazione il figlio eredita componenti e le relazioni inverse
registrano il nuovo utilizzatore. Se A e B usano P e B riceve una
proprietà distinta P2, A può continuare a usare P mentre il legame
di B viene spostato su P2. È necessario riallineare sia lista embedded
sia relazione inversa.

## Versionamento delle definizioni

L'aggiornamento di una definizione pubblicata crea una nuova versione;
la precedente viene ritirata (`latestVersion=false`, chiusura della
validità), la nuova ha ID distinto e numero incrementato.
Componenti vengono copiati/riallineati secondo i servizi; non tutti
gli oggetti hanno invariabilmente un nuovo ID a ogni aggiornamento.

La gerarchia sostituisce vecchio ID con nuovo ID nelle liste dei padri,
aggiorna `parentId` dei figli e sposta il nodo sulla versione corrente.
Le relazioni di proprietà, contenuti, Job, permessi, azioni, policy,
workflow e layout devono seguire lo stesso passaggio.
Le operazioni in-place dedicate sono diverse: non creano una versione
e mantengono metadati di creazione.

Un URL Admin può contenere una versione ritirata: riaprire la corrente
prima di scrivere. La cascata contenuto→entità deve ignorare
consumatori storici, ritirare relazioni superate ed evitare ricorsione
inversa. Non descrivere l'intero processo come atomicamente garantito:
le transazioni richiedono supporto replica set e il coinvolgimento di
servizi esterni non è una singola transazione Mongo.

Il runtime può risolvere una definizione ritirata per nome; non
convertire indiscriminatamente ogni assenza in successo o definizione
vuota, soprattutto sul percorso di scrittura/validazione.

## Item, documento e DTO

Le istanze sono in `<entityName>Instances`.
`Item` è il wrapper di dominio, `ItemDocument` la persistenza,
`ItemDTO` la vista per il Client.

| Campo del documento | Utilizzo |
| --- | --- |
| ID e audit ereditati | Identità della singola istanza, validità e autore |
| `sinergiaEntityModelId` | Definizione/versione d'origine |
| `data` | LinkedHashMap con proprietà e metadati runtime |
| `containerId`, `processId`, `type` | Riferimenti workflow e tipo |
| `permissions` | ItemPermissionsDTO, ricalcolato nel contesto corrente |
| `actions` | ItemActionDTO; label e definizioni correnti devono prevalere su snapshot |
| `requiredAsset` | Mappa dei requisiti sui contenuti |
| `currentUserInfo` | Contesto operativo; non prova autonomamente identità |
| `taskSummary` | Nodo e informazioni del task persistito |
| `sinergiaParentId` | Padre nella gerarchia degli Item |
| `sinergiaAncestors` | Lista di antenati, prodotta dal server |

Titolo e altri valori possono essere in `data`, non assumere campi
top-level `title` e `tenantId` in ogni documento.
Metadati di proiezione includono `itemId`, `jcrUUID`, nome/label entità,
titolo, repr, preferito, collaborazione e informazioni workflow.
`itemId` e `jcrUUID` devono essere riallineati all'ObjectId corrente;
non utilizzare un identificativo residuo come fallback.

### Proprietà e weak reference

Proprietà autorizzate diventano chiavi `data`; le strutturate sono
liste di record con ID e valori figli. Weak reference contiene ID,
entità destinazione, label e rappresentazione sintetica, non il record
completo dell'altro Item. Propagare il tenant esplicitamente anche nelle
note e nei riferimenti: l'ID dell'Item non è un tenant.

### Contenuti e asset

`sinergiaFileAsset` ospita i contenuti/asset autorizzati,
`sinergiaAssetVersion` i riferimenti alle versioni secondo il contratto.
Un Item senza asset può non contenere ancora la voce dedicata.
Upload, conferma e salvataggio dei riferimenti sono passi distinti.
Le proprietà editabili dell'entità contenuta richiedono una risoluzione
dedicata; la configurazione del padre non basta.

I file vivono in GridFS; le note tecniche in `sinergiaNoteInstances`,
gli allegati in `sinergiaAttachmentInstances`.
I tag sono risorse tecniche: non occorre creare una definizione
artificiale di entità `tag`. Il flag `sinergiaTag` abilita la capability.

### Permessi e azioni runtime

Le liste `visible`, `writable`, `addable`, `removable` vengono dai
Job ottenuti attraverso policy/ACE e contesto verificato.
Ogni azione conserva nome, label, icona, colore, condizioni hidden/disabled,
script pre/post, tipo, conferma e componenti richiesti.
Il layout e le condizioni frontend non concedono accesso.

Il nodo workflow **persistito**, non il taskSummary fornito dal browser,
determina l'autorizzazione. Per Item nuovi o senza stato jBPM si usa
la policy Start; il fallback alle policy entità è limitato a Start
senza ACE, non all'utente che non trova azioni consentite.

## Titolo, validazione e preferiti

Il titolo è derivato ma persistito a ogni salvataggio nel percorso
condiviso. La regola TITLE decide quando restituisce una String non
vuota; null/vuoto ricade sulle proprietà. Errore di esecuzione o
tipo inatteso blocca la scrittura. Senza regola si usa la proprietà
stringa ricercabile individuata dal resolver, non un vecchio titolo
conservato anche dopo aver svuotato il campo.

La validazione risolve l'entità dal documento persistito quando
disponibile, non da un nome arbitrario nel payload; se non è
risolvibile, la scrittura viene bloccata. Ritorno null/lista vuota
significa valido; lista di messaggi String non vuoti significa
rifiuto; tipo diverso, messaggio nullo/vuoto o regola non eseguibile
è errore tecnico. La validazione UI resta distinta.

I preferiti sono server-owned e per profilo: il DTO espone un flag
scalare, mentre la persistenza conserva l'insieme dei profili.
Un save generico deve mantenere quelli degli altri utenti.

## Gerarchia degli Item

È distinta dall'ereditarietà delle definizioni. `containerId` è KIE,
non una cartella. Padre esplicito e antenati governano l'albero.
L'ammissibilità dipende dai contenuti `byReference`, dalla pubblicazione
e dagli accessi. Gli antenati non si accettano dal Client.

Creazione: interrogare le opzioni ammissibili e propagare `parentId`
nella catena di creazione. Spostamento: validare il nuovo ambito,
impedire cicli, poi sostituire il prefisso degli antenati dei discendenti.
Children, subtree e breadcrumb applicano l'ACE standard per Item;
un breadcrumb parziale è possibile quando un antenato non è visibile.
I vincoli di parent scope restano obbligatori anche con filtri OR.

Il controllo di integrità su figli e discendenti deve vedere i dati
raw, non la sola lista filtrata per ACE. Il conteggio raw può
differire da quello visibile. La cancellazione ordinaria non può
eludere i blocchi passando dallo SDK.
La cascata è un'operazione dedicata: prevalidare l'intero insieme,
rispettare l'ordine, preservare risorse condivise (es. note multi-parent),
segnalare pulizia parziale come errore. Non usare pulizia manuale Mongo
per correggere un albero.

## Limiti delle garanzie

Versioni di definizioni, versioni di file e stato workflow sono tre
cicli diversi. Gli Item non diventano automaticamente versionati a ogni
save. La lista di definizioni può conservare lo storico, ma non è
uno storico completo di tutte le modifiche dei dati.
Permessi post-filtro e paginazione raw non garantiscono conteggi
visibili perfetti. Le regole devono considerare questi limiti.