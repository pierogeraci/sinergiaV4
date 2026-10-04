---
name: Ricerca free-text tabella client UI
description: Perché la ricerca nella filter-table restituiva sempre tutta la lista e come funziona ora la catena generalEntity→zoonGeneralSearch.
---
- La search box della tabella (zoon-widget-entity) produce un filtro UI `type: generalEntity` (RSQL-style, senza fieldName). Il sanitizer in `zoon-widget-entity-http.service.ts#postSearchPaged` lo scartava → il backend riceveva sempre `filters: []`. Ora lo traduce in `{fieldName:"zoonGeneralSearch", operationType:"EQ", logicalCondition:"AND", value:<testo>}`.
- Anche i filtri per proprietà della sidebar (type `base`/`custom`, operatori RSQL `==,!=,=gt=,=ge=,=lt=,=le=,=*=` su `rsqlPF/rsqlSF`) venivano scartati: ora lo stesso sanitizer li traduce in SearchFilter (`data.<prop>` + EQ/NE/GT/GTE/LT/LTE/CONTAINS, array→IN); i filtri `system` con rsqlPF `entity` restano esclusi (già coperti da collectionName).
- Lato engine `ItemService` intercetta `zoonGeneralSearch` e lo espande in filtri CONTAINS (regex case-insensitive) su tutte le proprietà string `searchable` (prefissate `data.`; NON richiedere tableColumn: il seed le marca searchable ma non tableColumn). Se nessuna proprietà è ricercabile, aggiunge un filtro never-match su `_id` (una ricerca non deve tornare tutto).
- **SearchCriteriaMapper**: semantica legacy = AND-block ∪ OR-block (unione, coperta da test `searchByCriteria_OR_shouldReturnUnion`). NON cambiarla in $and globale — regressione. Per gruppi di alternative da mettere in AND col resto usare `SearchLogicalCondition.OR_GROUPED` (introdotto per la ricerca generale: `endDate==null AND (campo1~q OR campo2~q)`).
- `SearchCriteria.clone()` non deve chiamare `super.clone()` (classe non Cloneable → CloneNotSupportedException a runtime); copia manuale con lista filters nuova e mutabile.
- Test engine con Testcontainers non eseguibili su Replit (niente Docker): verificare via curl su :8085 `/ws-impl/item/search/paged` e :8084 `/zoon-entity/jcr/entities/items/search/paged/` (context-path `/zoon-entity`).

## Ricerca globale (estensione)
- La ricerca globale/avanzata non chiama HTTP direttamente: salva i filtri nello store e naviga su `search-results/:id`; la POST parte dal widget entity.
- Il catalogo delle entità ricercabili e i widget di sistema sono indipendenti: un pannello ricerca correttamente popolato non dimostra che la pagina risultati sia inizializzata.
  **Why:** la prima installazione poteva fornire entità e filtri senza la destinazione della ricerca; il clic non inviava alcuna query.
  **How to apply:** verificare i widget di sistema e una navigazione reale dopo ogni inizializzazione; non usare i vecchi dump legacy per recuperare configurazioni mancanti.
- Il sanitizer del frontend traduce: entity→`entityList` nel body, item 1/2/3→`searchType` (MY_ITEMS/OTHER_ITEMS/FAVORITES), date preset→GTE/LT/LTE ISO su `creationDate`/`modificationDate` (campi root BSON Date). **Preset calcolati con setDate() (confini di calendario), mai aritmetica in ms: DST.**
- Engine: `coerceDate()` in SearchCriteriaMapper converte stringhe ISO in java.util.Date solo per GT/GTE/LT/LTE.
- **OTHER_ITEMS deve essere un unico filtro IN in AND** (assignee ∈ team): N filtri OR finirebbero nel blocco OR legacy e bypasserebbero gli altri vincoli (semantica AND∪OR del mapper).
- `data.title` è null negli item esistenti: `fillTitleFallback()` in ItemService lo popola dalla prima proprietà stringa searchable non vuota; il widget ha anche una colonna Titolo di fallback (type 'link', così viewItemDetails apre la form dell'item) quando tableConfig è vuota per searchResults.
- `closeInputFilter()` del search input va protetto con null-check su matDialogRef (componente usato anche fuori dialog).
- Non mappati (scartati dal sanitizer): state/workflow_ended, generalTAG, generalASSET.
