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

**Come si applica**: prima di aggiungere un'entità alla lista tab/profilo, verificare che il suo
nome non compaia tra i `contents[].content.name` di nessun'altra `ZoonEntity` (fix aggiunto in
`ItemService.collectContentEntityNames()`). Il vecchio filtro lato Angular (Set hardcoded con solo
`DocumentoAsset` in `ZoonClientComponent.embeddedAssetEntityKeys`) era manuale e non copriva i
nuovi content byReference: la fonte di verità va tenuta lato backend, generica per nome contenuto.
