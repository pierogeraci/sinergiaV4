---
name: Etichette catalogo e configurazione entità
description: La stessa proprietà multilingua ha significati diversi nei due payload del Client.
---

Per la voce iniziale di un albero di entità, usare l'etichetta localizzata del **catalogo Client**: rappresenta il plurale. Non prendere l'etichetta dalla **configurazione completa** dell'entità, anche se la proprietà ha lo stesso nome: nei payload reali è il singolare.

**Why:** un controllo della risposta runtime per un'entità cartella mostrava il singolare nella configurazione e il plurale nel catalogo. Il codice di sincronizzazione poteva suggerire il contrario; fidarsi di quel percorso senza verificare il payload avrebbe visualizzato la parola sbagliata.

**How to apply:** distinguere sempre metadati di navigazione del catalogo dai metadati del form/configurazione quando si mostrano etichette di entità. Il fallback non deve inventare plurali con suffissi; per la creazione restano validi i permessi della configurazione.