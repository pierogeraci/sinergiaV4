---
name: Filtri ricerca globale: workflow_ended, TAG, ASSET
description: Semantica e implementazione dei filtri workflow state, TAG e ASSET nella ricerca globale.
---

# Filtri ricerca globale: workflow_ended, TAG, ASSET

## Semantica dei filtri (configurazione DB zoon_configurator)

- **workflow_ended** (Filter 5, type='checkbox', grouped='1')
  - Voice 16 key='0' rsql='==false' → "Aperto" (workflow attivo)
  - Voice 17 key='1' rsql='==true' → "Chiuso" (workflow terminato)
- **include** (Filter 6, type='checkbox')
  - Voice 18 rsql='generalTAG==generalString' → TAG (pre-selected by default)
  - Voice 19 rsql='generalASSET==generalString' → ASSET

## Implementazione frontend (toSearchFilter in zoon-widget-entity-http.service.ts)

- `rsqlPF==='workflow_ended'`, `rsqlSF==='true'` → `{fieldName:'taskSummary.status', operationType:'IN', logicalCondition:'AND', value:['Completed','Aborted']}`
- `rsqlPF==='workflow_ended'`, `rsqlSF==='false'` → `{fieldName:'taskSummary.status', operationType:'NIN', logicalCondition:'AND', value:['Completed','Aborted']}`
- `rsqlPF==='generalTAG'` → `{fieldName:'zoonTagSearch', operationType:'EQ', logicalCondition:'AND', value:text}`
- `rsqlPF==='generalASSET'` → `{fieldName:'zoonAssetSearch', operationType:'EQ', logicalCondition:'AND', value:text}`
- NIN su `taskSummary.status` include documenti dove il campo è null (items senza workflow = "Aperti")

## Implementazione backend (ItemService.searchResultsForEntityList)

**zoonTagSearch** (costante VIRTUAL_FIELD_TAG_SEARCH in ConstEntityProperty):
- Query su `tagInstances` con `data.name CONTAINS text` e `pageSize=Integer.MAX_VALUE` (no truncation)
- Raccoglie item IDs da `data.entries[].taggedEntity.itemId` (String → ObjectId)
- Aggiunge filtro `_id IN [matchingIds]` con `OR_GROUPED` → si unisce via OR con i filtri di general/asset text search
- Se nessun tag matcha: filtro `_id EQ "__tag_search_no_match__"` con OR_GROUPED (branch OR che contribuisce nulla)

**zoonAssetSearch** (costante VIRTUAL_FIELD_ASSET_SEARCH in ConstEntityProperty):
- Aggiunge filtri `OR_GROUPED CONTAINS` su: `data.resources.originalFilename`, `data.resources.fileExtension`, `data.resources.description`, `data.resources.externalLink`
- Aggiunge anche le structured-property string fields searchable dell'entità
- Questi filtri si uniscono via OR con i filtri general text e tag

**Logica OR vs AND:**
- `OR_GROUPED` → i filtri entrano nel blocco `$or` del mapper, OR-ati tra di loro
- `AND` → filtro obbligatorio che si applica in $and indipendentemente dagli OR
- i filtri workflow generici usano AND (vincolo obbligatorio), TAG/ASSET usano OR_GROUPED (alternative al text search)

## Eccezione: pagina Ricerca Documentale

La pagina Ricerca Documentale seleziona sempre gli stati aperto e chiuso e li invia come filtri nativi
su `taskSummary.status`: `NIN` e `IN` con `logicalCondition: OR_GROUPED`. Così entrambi gli stati
sono alternative tra loro, ma il gruppo resta obbligatorio insieme a testo, date, entità e altri filtri.

**Why:** il mapper legacy unisce il blocco OR al blocco AND; usare `OR` potrebbe quindi bypassare gli
altri criteri. `OR_GROUPED` mantiene il gruppo di stati in AND con la ricerca restante.

**How to apply:** non cambiare il mapping workflow generico per questa esigenza; nella pagina Documentale
riconoscere gli stati tramite RSQL della configurazione e generare i due filtri `OR_GROUPED`.

**Why:** TAG e ASSET sono alternative OR al general text search nella UI; traslarli come AND-filter restringerebbe i risultati richiedendo che un item soddisfi sia il testo che il tag. OR_GROUPED preserva la semantica intesa: un item appare se soddisfa ALMENO uno dei criteri (testo O tag O asset).

**How to apply:** Qualsiasi nuovo filtro che è alternativa OR alla ricerca testuale va aggiunto con `OR_GROUPED`; i vincoli obbligatori di sistema (scope, workflow generico, date) vanno con `AND`. Per l'eccezione della pagina Ricerca Documentale, vedi la sezione dedicata sopra.

## Provenienza del risultato nella colonna "Trovato in"

La provenienza dalla ricerca per tag è un'informazione della **singola risposta di ricerca**:
annotare solo i risultati il cui ID è presente fra quelli trovati dal ramo tag. Non salvare
la provenienza nell'item né contrassegnare come "Tag" tutti i risultati della ricerca combinata.

**Why:** la ricerca unisce con OR testo e tag; un risultato che corrisponde solo al titolo
non è un risultato trovato nel tag. Inoltre la stessa riga può essere trovata da ricerche
successive con criteri diversi, quindi una provenienza salvata diventerebbe falsa.

**How to apply:** per eventuali nuove origini (come asset), mantenere i match per origine
durante la ricerca e comporre l'etichetta solo dopo il filtraggio dei risultati visibili,
senza aggiornare i documenti persistiti. Per i campi testuali riutilizzare le definizioni
ricercabili già caricate per la query, confrontare i valori originali dei soli risultati
restituiti (non il titolo di fallback) e indicare soltanto i campi leggibili dall'utente.
Un titolo ricostruito dopo la query non dimostra che Mongo abbia trovato il testo in `title`;
il nome di un campo nascosto potrebbe rivelare informazioni non autorizzate.
