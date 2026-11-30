---
name: Chiave stabile delle policy
description: perché gli item perdono la policy dopo una modifica dei permessi e come si risolvono i riferimenti
---
L'id di una policy cambia a ogni modifica (versionamento), ma gli item fermi su un nodo concluso
conservano il vecchio policyId, spesso senza policyName: diventano invisibili a tutti.
Regola: chiave `key` generata dal server (= primo id), conservata negli update; risolutore unico
id → chiave (autorevole, niente ricaduta sul nome) → nome → storico della stessa entità (solo per
riferimenti con il solo id; lo storico dà identità, mai permessi). Ambiguità = negato. Nessuna
riscrittura dei dati (scelta dell'utente).

**Why:** cartelle `folder` nascoste su Rocky `sinergia-test`; approvato dall'utente il 30/11/2026.

**How to apply:**
- Ogni nuovo punto che legge la policy di un item (visibilità, conteggi, azioni, SDK) deve usare il
  risolutore, mai un confronto diretto per id.
- I metodi `findDocumentList*` dell'adapter escludono le versioni chiuse: per lo storico serve una
  query che le includa.
- Rischio accettato: update con versioning=false o su entità DRAFT non lasciano il vecchio id nello
  storico → item legacy restano negati.
- Diagnosi Rocky: `check-policy-history.py` ricalca la scelta della versione corrente dell'engine;
  se cambia quella logica, aggiornare anche lo script.
- Collaudo e2e: PUT `/api/sinergiapolicy/{entityId}/policy` con Bearer del login locale crea una
  nuova versione dell'entità (cambia anche entityId): rileggere l'entità corrente prima del PUT successivo.
