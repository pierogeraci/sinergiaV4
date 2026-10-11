---
name: Autorizzazioni e visibilità nell'albero a cartelle (Fase 7)
description: Come children/subtree/breadcrumb della gerarchia ereditano il filtro ACE standard, senza alcun canale autorizzativo separato basato su zoonAncestors.
---

# Autorizzazioni e visibilità nell'albero a cartelle (Fase 7)

## Regola
`getChildren`/`getSubtree`/`getBreadcrumb` (e la risoluzione interna degli antenati nel breadcrumb)
passano tutti dallo stesso `ItemService.search()` usato da qualunque altra vista item: ogni nodo è
incluso o escluso in base alle ACE della sua policy corrente, per-item, indipendentemente dagli
altri nodi della catena. `zoonParentId`/`zoonAncestors` sono solo l'indice di navigazione — non
esiste (e non deve mai esistere) un percorso di codice che deduce l'autorizzazione su un nodo da
quella di un suo antenato o discendente.

**Breadcrumb, default sicuro:** se un antenato non risolve nella ricerca ACE-filtrata (non
autorizzato, cancellato logicamente, o comunque assente dai risultati), quell'antenato viene
semplicemente omesso dalla catena costruita — il ciclo si ferma al primo buco — ma l'item richiesto
resta comunque l'ultima voce del breadcrumb restituito. Nessun titolo di nodo non autorizzato viene
mai esposto.

**Sottoalbero:** il filtro è per-item, non per ramo — un discendente intermedio non autorizzato non
compare, ma i suoi discendenti a loro volta autorizzati restano visibili nella lista piatta.

**Why:** items senza `taskSummary` (nessun workflow associato) saltano il filtro ACE per costruzione
(`ItemService.search`, ramo "No workflow state → item accessibile senza policy filtering"): per
testare il comportamento Fase 7 in ambiente locale senza configurare policy/ACE reali, un soft-delete
(`endDate` valorizzato) su un item produce lo stesso effetto — sparisce dai risultati di ricerca —
ed è un modo rapido per verificare che breadcrumb/sottoalbero degradino correttamente.

**Nota paginazione (già nota, solo documentata esplicitamente ora):** il post-filtro ACE avviene
dopo la paginazione Mongo, quindi `pageSize` conta i documenti letti dal DB, non i risultati
restituiti al chiamante: una pagina può tornare più corta (anche vuota) senza essere l'ultima. Vale
per `getChildren`/`getSubtree` esattamente come per la ricerca generale (vedi
general-search-filter-table.md).

**How to apply:** qualunque nuova vista sulla gerarchia deve passare da `ItemService.search()` (o da
un equivalente che applica lo stesso filtro ACE), mai da una query Mongo raw esposta direttamente al
client — quelle raw restano riservate ai path interni fail-closed (assertHierarchyContainerEmpty,
findDescendantsAcrossCollections) che devono vedere tutto a prescindere dall'utente.

## Sola lettura sulla cartella non si propaga ai contenuti (verificato nel codice, non ancora implementato)
I permessi di un item (campi, azioni, flag) e il salvataggio di un item esistente non consultano mai il padre: solo la creazione controlla `addable` sul padre. Un utente in sola lettura sulla cartella può quindi avere la form in modifica su un item contenuto, se la policy dell'item lo consente.
**Why:** l'utente vuole sola lettura anche sugli item dentro la cartella; la regola "nessuna autorizzazione dedotta dagli antenati" andrebbe cambiata esplicitamente.
**How to apply:** il punto di intervento è il calcolo dei permessi effettivi in ItemService (refreshPermissionsFromLatestEntity), più un blocco server-side nel salvataggio di item esistenti; il front-end segue i permessi ricevuti.
