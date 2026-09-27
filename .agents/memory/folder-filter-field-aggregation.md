---
name: Pannello Filtri per liste a cartelle
description: Come popolare il dropdown "Colonna" del pannello Filtri quando l'entità cartella (zoonFolder) non ha campi filtrabili propri, e come invalidare i filtri custom quando si cambia cartella.
---

# Filtro per liste a cartelle (zoonFolder)

Un'entità cartella (es. "Archivio") spesso ha `entityComponentList` vuota o senza campi
`tableColumn`, quindi il pannello Filtri (`zoon-filters.component.ts`) non ha nulla da proporre nel
dropdown "Colonna". La configurazione `contents` della cartella e le opzioni di creazione
(`getHierarchyCreationOptions`, basata su permessi `addable`) NON sono fonti affidabili per questo
scopo: descrivono cosa si *può creare*, non cosa c'è davvero nella cartella selezionata.

**Soluzione**: un nuovo endpoint `getHierarchyContentTypes(parentId)` (stessa catena a 4 livelli di
`getHierarchyCreationOptions`: engine → entity → core → client) riusa lo stesso `search()` con lo
stesso filtro virtuale `zoonParentSearch` che produce le righe della tabella, e restituisce i tipi di
entità realmente presenti (con conteggio). Il componente Angular passa questi tipi al filtro solo
quando `entityConfig?.zoonFolder === true`; i campi searchable/tableColumn di quelle entità vengono
uniti a quelli della cartella con dedup per nome (mai rinominati/namespaced: il motore applica il
nome del campo alla lettera su tutte le collection della cartella in fan-out, quindi un nome
prefissato non troverebbe nulla).

Quando si cambia cartella, un filtro custom applicato in precedenza può riferirsi a un campo che non
esiste più nel nuovo set: va rimosso (solo i filtri `type === 'custom'`, mai i filtri di sistema),
altrimenti la ricerca torna silenziosamente vuota senza spiegazione.

**Why:** confermato con dati Mongo reali che l'entità cartella ha `searchable=true` ma
`tableColumn=false` sui propri campi, e che `contents`/permessi creazione non coincidono col
contenuto reale (cartelle con contenuto storico o aggiunto dopo la configurazione).

**How to apply:** qualunque nuova superficie che deve descrivere "cosa c'è davvero" sotto un nodo
gerarchico (non "cosa si può creare") deve riusare `search()` + `zoonParentSearch`, mai la config
`contents` o i permessi di creazione. Il branch che merge i campi va isolato con un guard esplicito
sul flag `zoonFolder`, così i percorsi normale/searchResults restano bit-per-bit invariati.
