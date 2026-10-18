---
name: Item senza modello di entità
description: Item creati senza type/sinergiaEntityModelId top-level; effetti sul Client e perché i salvataggi successivi non li riparano.
---

Alcuni item (dati Rocky, creati il 15-16/10/2026) non hanno `type` né `sinergiaEntityModelId` sul documento. Nel Client la form mostra il toast "errore nel caricamento dei dati disponibili di una lista" (400 "SinergiaEntity ID cannot be null" dai valori disponibili) e altri 400 sulle chiamate che risolvono la definizione dall'item.

**Why:** in creazione il server copia questi campi solo dal payload del client (template di "nuovo item"); se mancano non li ricava dall'entità risolta. In modifica fonde solo `data` nel documento persistito, quindi un nuovo Salva non li ripristina mai.

**How to apply:** l'UUID nell'URL del Client è una chiave di navigazione casuale (uuidv4), non l'id del record: individuare l'item dai log (idDataAssociated) per orario. Riparazione dati o correzione lato server solo con consenso dell'utente.
