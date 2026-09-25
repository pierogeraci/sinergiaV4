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
