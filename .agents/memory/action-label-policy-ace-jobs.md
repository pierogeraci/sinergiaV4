---
name: Snapshot autorizzativi annidati
description: Come trattare permessi e azioni copiati dentro policy, ACE e job quando l'entità evolve.
---

## Rule
Le copie di permessi e azioni annidate in policy, ACE e job identificano ciò che l'utente ha selezionato, ma non sono la fonte corrente di campi, flag o label. Per costruire una risposta item, mantenere la selezione fatta dalle policy e risolvere ogni riferimento contro le definizioni top-level dell'entità corrente, prima per ID e poi per nome stabile. Se un riferimento non esiste più, non concederlo.

**Why:** la creazione di nuove versioni dell'entità lascia copie profonde storiche nei percorsi annidati. Usarle direttamente rende invisibili nuovi campi e label; nel caso peggiore può conservare un permesso revocato. Il fail-closed evita che una definizione rimossa resti autorizzata tramite uno snapshot.

**How to apply:** quando si leggono autorizzazioni o metadati per un item, usare policy/ACE/job solo per stabilire l'appartenenza dell'utente. Risolvere poi il contenuto dalla versione numericamente più alta dell'entità; usare i marker latest solo per distinguere duplicati della stessa versione. Aggiornare anche le copie annidate in scrittura quando il formato persistito lo richiede.
