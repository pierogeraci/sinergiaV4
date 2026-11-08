---
name: Item senza modello di entità
description: Item creati senza type/sinergiaEntityModelId top-level e lookup per id di versione che falliscono appena l'entità cambia; regole di fix e riparazione.
---

Alcuni item (dati Rocky del 15-16/10/2026) non avevano `type` né `sinergiaEntityModelId`. Nel Client la form mostrava il toast "errore nel caricamento dei dati disponibili di una lista". L'endpoint dei valori disponibili rispondeva 400 con "SinergiaEntity ID cannot be null".

Seconda causa, più ampia: `findById` sulle definizioni esclude le versioni con `endDate`. Ogni item punta alla versione con cui è stato creato. Appena l'entità viene modificata, il lookup per id di quell'item dà 404, anche se l'item è integro. Il toast compare quindi anche su item "buoni".

**Regole:**
- Alla creazione, il server lega l'item alla definizione risolta (id + type note/entity), senza fidarsi del payload. Se la definizione manca, l'item non viene scritto.
- Per la definizione corrente, risolvere per nome (data.entityName, poi collection), mai via id di versione + findById.
- Riparazione dati: usare la versione PUBLISHED in vigore alla creazione dell'item, cioè l'ultima per _id prima di creationDate e non ancora chiusa. Le versioni 0 sono valide; molte v0 vecchie non hanno endDate, quindi non basta filtrare su "endDate assente". Note e allegati tecnici vanno esclusi.

**Why:** un Salva non ripara gli item esistenti, perché fonde solo `data`. La riparazione dei soli dati non bastava, per la seconda causa.

**How to apply:** l'UUID nell'URL del Client è una chiave di navigazione, non l'id del record: individuare l'item dai log (idDataAssociated). Su Rocky la riparazione la esegue l'operatore con lo script mongosh in sinergia-infra/scripts/rocky (prima in sola verifica).
