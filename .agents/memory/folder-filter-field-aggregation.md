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

## Ambito sconosciuto ≠ ambito vuoto

La risoluzione dell'ambito della cartella può fallire (errore HTTP sui tipi di contenuto o su una
delle configurazioni delle entità contenute). In quel caso l'ambito è **sconosciuto**, non vuoto:
pubblicare una lista vuota o parziale farebbe cancellare filtri ancora legittimi. Se anche una sola
configurazione non si risolve, si pubblica `null` e il pannello Filtri resta com'è; l'invalidazione
dei filtri custom scatta solo con un ambito risolto e non vuoto.

## Le config delle entità contenute non vanno nello store condiviso

Il pannello Filtri della ricerca globale costruisce le sue colonne dalle configurazioni presenti
nello store. Precaricare lì le entità figlie di una cartella cambierebbe il dropdown della ricerca
globale solo perché l'utente ha visitato una cartella. Le configurazioni risolte per la cartella
vanno tenute in una cache locale alla pagina e trasportate insieme al tipo di contenuto.

## Rimozione dei filtri: per id, mai per tipo

`removeArrayElem(type, filters.search, 'type')` cancella **tutti** i filtri di quel tipo e lascia
orfani i separatori `AND`/`OR`. Per togliere solo i filtri non più validi si usa `delFilter(id, ...)`
una volta per id, che gestisce anche i separatori.

## Ricostruire i campi non deve ricreare il form

Nel pannello Filtri le sottoscrizioni `valueChanges` (quelle che, scelta la colonna, mostrano il
campo "Valore" e restringono la lista operatori) vengono create **una sola volta**, subito dopo la
pubblicazione della configurazione dell'entità, e puntano all'istanza corrente del FormGroup.
Qualsiasi ricostruzione successiva del set di campi filtrabili deve quindi evitare
`initializeForm('custom')`: ricreare il FormGroup lascia le sottoscrizioni agganciate all'istanza
vecchia e il form del nuovo filtro smette di rispondere. Chi deve ricreare il form (es. apertura in
modifica di un filtro esistente) deve anche disiscriversi e risottoscrivere, come già fa quel flusso.

**Why:** il componente Filtri sopravvive alla navigazione fra pagine, quindi il form "morto" si
porta dietro il guasto anche sulle liste normali non alberate, non solo sulla cartella dove è
avvenuta la ricostruzione. Sintomo osservato: Colonna e Operatore selezionabili, campo "Valore" mai
visibile, per tutta la sessione fino al reload completo.

## Bundle stale nel browser

Se webpack-dev-server stampa "Errors while compiling. Reload prevented.", la scheda dell'utente
continua a eseguire il bundle precedente anche dopo il fix. Prima di cercare il bug nel codice,
verificare nei log dei microservizi **quali endpoint sono stati realmente chiamati** al momento
della prova: l'assenza della chiamata nuova dimostra il bundle vecchio e serve solo un hard refresh.

**How to apply:** qualunque nuova superficie che deve descrivere "cosa c'è davvero" sotto un nodo
gerarchico (non "cosa si può creare") deve riusare `search()` + `zoonParentSearch`, mai la config
`contents` o i permessi di creazione. Il branch che merge i campi va isolato con un guard esplicito
sul flag `zoonFolder`, così i percorsi normale/searchResults restano bit-per-bit invariati.
