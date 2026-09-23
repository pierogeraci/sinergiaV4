---
name: Entità content-only mostrate come tab indipendenti
description: Un'entità usata come "contents" di un'altra (embedded o byReference, es. Fascicolo dentro Archivio, come DocumentoAsset dentro Documento) non deve comparire come tab di primo livello nel Client, anche se ha policy/ACE proprie.
---

`ItemService.getAllCustomEntitiesForProfile()` (zoon-engine) costruisce la lista di entità/tab
per profilo controllando solo `policies` + `ACE` risolte per l'utente corrente. Non teneva conto
del fatto che un'entità può esistere solo come `contents` di un'altra entità (embedded asset o
figlio di gerarchia a cartelle byReference): in quel caso non deve mai comparire come tab
indipendente, si raggiunge solo navigando dal genitore.

**Perché è emerso**: abilitando permessi/ACE su un'entità content-only (per abilitare una
policy tipo "permessi_cartella" sul genitore) l'entità figlia iniziava a soddisfare da sola la
condizione policy+ACE e compariva come tab a sé stante, anche se semanticamente "non pubblica"
(non un'entità di primo livello).

**Come si applica**: non basta essere referenziata come `contents` di un'altra entità per essere
esclusa dai tab — un'entità può essere sia content di un genitore sia autonoma (es. Documento è
content di Fascicolo ma resta ricercabile/creabile e deve mantenere il proprio tab). Il criterio
corretto è: escludere un'entità-content solo se `searchable == false && creatable == false` sulla
sua stessa definizione (fix in `ItemService.collectContentOnlyEntityNames()`). Un primo tentativo
che escludeva chiunque fosse "contents di qualcosa" ha rotto il tab di Documento: verificare sempre
i flag searchable/creatable dell'entità content prima di escluderla, non solo la relazione.
