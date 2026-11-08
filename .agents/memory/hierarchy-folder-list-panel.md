---
name: Cartelle nel Client - lista standard + pannello albero
description: Come le entità cartella (zoonFolder) vengono navigate nel Client UI e perché il filtro sul padre deve essere obbligatorio nel mapper di ricerca.
---

Le entità cartella non hanno una pagina propria: usano la **stessa pagina di lista** di ogni altra entità,
con l'albero delle istanze cartella in un pannello a scomparsa a sinistra (gemello del pannello filtri a destra).

**Why:** una pagina dedicata diverge subito da quella standard (colonne, azioni, ordinamenti, preferiti,
selezione multipla) e va rimessa in pari a ogni modifica della lista. Selezionare un nodo è quindi solo
un filtro in più sulla ricerca, non un altro modo di elencare gli item.

## Filtro virtuale sul padre
Il contenuto di una cartella si chiede con un campo virtuale nei filtri di ricerca (stesso punto di
innesto dei campi virtuali già esistenti per ricerca generale/tag/asset). Il motore lo estrae, lo
traduce nel filtro sul padre e **sostituisce la lista entità** con le entità candidate della gerarchia,
perché il contenuto è cross-entità.

**Fail-closed:** id assente o non valido deve far fallire la ricerca. Degradare a "nessun filtro"
mostrerebbe l'intero elenco al posto del contenuto di una cartella. Per lo stesso motivo il client deve
inoltrare anche un id vuoto (controllo su null/undefined, non sulla verità del valore): è il motore a
rifiutarlo.

## Perché AND non basta
Il mapper dei criteri unisce in **OR** il blocco dei filtri AND con il blocco dei filtri OR (semantica
legacy). Un filtro di ambito aggiunto come AND è quindi aggirabile: basta un ramo OR del chiamante per
far rientrare item fuori dalla cartella. Serve una condizione logica che venga messa in `$and` con
tutto il resto (`AND_MANDATORY`), distinta anche da `OR_GROUPED` — quest'ultimo confluisce in un unico
gruppo di alternative usato dalla ricerca generale multi-campo, quindi metterci dentro un vincolo di
ambito lo trasformerebbe in "cartella OPPURE testo trovato".

**How to apply:** ogni futuro filtro che *restringe l'ambito* della ricerca (cartella, tenant, stato)
va marcato come vincolo obbligatorio, mai come AND semplice.

## Limiti noti (accettati)
- Le radici si ottengono chiedendo una pagina dell'entità e scartando in memoria gli item con padre:
  non esiste un operatore "campo assente", quindi la paginazione avviene **prima** del filtro.
- Roots/children sono paginati con un default fisso e l'albero non ha continuazione: oltre quella
  soglia i nodi non compaiono.

## Ritorno dalla scheda item
Al ritorno alla lista, ripristinare la cartella selezionata **quando si è aperta la scheda**, non
dedurla soltanto dal padre persistito dell'item.

**Why:** la selezione dell'albero è il contesto di navigazione dell'utente e la lista può mostrare
contenuti di entità diverse. La creazione riceve un parentId, ma non è un sostituto generale del
contesto di provenienza. Selezione della radice e selezione di una cartella sono stati distinti.

**How to apply:** conservare una sola volta l'ID della cartella di provenienza (null esplicito per
la radice), ripristinare il filtro prima della prima ricerca e usare il breadcrumb della cartella
per espandere ed evidenziare un nodo annidato. Se la cartella non si risolve, non rimuovere
silenziosamente il filtro: mostrerebbe l'intero elenco al posto del contenuto richiesto.
