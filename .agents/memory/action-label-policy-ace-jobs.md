---
name: Snapshot autorizzativi annidati
description: Come trattare permessi e azioni copiati dentro policy, ACE e job quando l'entità evolve.
---

## Rule
Le copie di permessi e azioni annidate in policy, ACE e job identificano ciò che l'utente ha selezionato, ma non sono la fonte corrente di campi, flag o label. Per costruire una risposta item, mantenere la selezione fatta dalle policy e risolvere ogni riferimento contro le definizioni top-level dell'entità corrente, prima per ID e poi per nome stabile. Se un riferimento non esiste più, non concederlo.

**Why:** la creazione di nuove versioni dell'entità lascia copie profonde storiche nei percorsi annidati. Usarle direttamente rende invisibili nuovi campi e label; nel caso peggiore può conservare un permesso revocato. Il fail-closed evita che una definizione rimossa resti autorizzata tramite uno snapshot.

**How to apply:** quando si leggono autorizzazioni o metadati per un item, usare policy/ACE/job solo per stabilire l'appartenenza dell'utente. Risolvere poi il contenuto dalla versione numericamente più alta dell'entità; usare i marker latest solo per distinguere duplicati della stessa versione. Aggiornare anche le copie annidate in scrittura quando il formato persistito lo richiede.

## Sintomo tipico: azione nuova che non arriva mai al Client
Aggiungere un'azione a un job e non vederla comparire nell'item non è un problema di permessi né di frontend. Il salvataggio del job crea un job con un nuovo identificativo, mentre la policy continua a incorporare la fotografia del job precedente. La catena entità → policy → ACE → job → azioni legge quella copia vecchia, quindi l'azione non entra nell'elenco restituito.

**Come diagnosticarlo:** confrontare l'identificativo del job nella definizione top-level dell'entità con quello del job copiato dentro l'ACE. Se differiscono, la policy è agganciata a una versione superata. L'elenco azioni top-level dell'entità può contenere l'azione nuova e trarre in inganno: serve solo come allow-list, non basta a farla comparire.

**Attenzione:** la stessa asimmetria vale per permessi e componenti annidati nel job, non solo per le azioni.
