---
name: Policy Start risolta sull'entità
description: La policy del nodo Start va presa dalla definizione dell'entità richiesta, non dalla relazione globale Policy2Entity.
---
La stessa policy (stesso id) può essere incorporata in più entità e Policy2Entity può elencare
versioni ritirate o entità cancellate. Leggere la relazione e prendere il primo figlio faceva
sparire «Nuovo» (un figlio cancellato lancia 404) o valutava i permessi sulla copia di un'altra entità.

**Regola:** creazione e Salva iniziale risolvono la policy Start per id fra le policy dell'entità
corrente (fail-closed se assente). Chi percorre la relazione salta i figli non risolvibili con warning.
La cancellazione di un'entità la stacca anche da Policy2Entity, come da Workflow2Entity.

**Why:** caso reale `document`/`purchase`: un'entità cancellata condivideva la policy Start.

**How to apply:** se un'entità creabile risulta `false` senza warning "non creabile", il motivo è
l'ACE (nessun Salva per il profilo), non la relazione. I residui storici restano innocui.
