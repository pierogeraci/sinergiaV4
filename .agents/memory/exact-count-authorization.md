---
name: Conteggi e firma autorizzativa
description: Vincolo di equivalenza fra raggruppamento dei conteggi e visibilità per-item della lista.
---

I conteggi esatti possono raggruppare i candidati solo per dati sufficienti a
determinare la stessa decisione di visibilità della lista; la decisione ACE
rimane calcolata dalle policy correnti, non dagli snapshot memorizzati.

**Why:** leggere tutti i documenti per contare costa molto, ma tradurre o
semplificare le ACL separatamente dalla lista rischia di esporre totali non
autorizzati. Il raggruppamento è valido soltanto mentre gli item di una firma
hanno la stessa decisione autorizzativa.

**How to apply:** prima di aggiungere dipendenze per-item al controllo di
visibilità della lista, estendere la firma dei conteggi o rinunciare a quel
percorso per il nuovo caso; conservare il confronto con tutte le pagine
candidate, comprese quelle vuote dopo il post-filtro ACE. Misure e procedura
sono nel capitolo conteggi di `sinergia-wiki/sviluppo-test.md`.

**Ricalcolo degli item condivisi:** quando si riconta la condivisione solo per i
gruppi negati, un gruppo senza workflow non deve mai combaciare con un gruppo
negato: un nodo senza policy ha gli stessi campi null e l'item verrebbe contato
due volte (era successo sia nei conteggi di ricerca sia in quelli per cartella).
Il conteggio in blocco per cartella usa il padre solo come chiave di gruppo.
