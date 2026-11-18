---
name: Ripubblicazione BPMN nello stesso container
description: Perché "Pubblica" su una versione esistente non passa da /publish, e dove stanno le credenziali KIE reali usate dall'engine.
---

La ripubblicazione di una versione PUBLISHED/UNPUBLISHED riusa numero, containerId e release-id; non assegna
un nuovo numero e non avvia l'istanza di prova. PUBLISHED con container STARTED = nessuna operazione;
PUBLISHED con container assente su KIE = container ricreato (caso utile dopo perdita dello stato KIE).

**Why:** /publish crea versione e container nuovi, quindi le istanze esistenti (legate al containerId) non
verrebbero riagganciate; l'istanza di prova in un container con istanze reali sarebbe rumore.

**How to apply:** non riusare mai numeri di versione e non aggirare i controlli di ritiro (`WORKFLOW_IN_USE`).
Per test manuali su KIE: le credenziali usate dall'engine sono per tenant in Mongo
`SinergiaEngine.KieServerConfig`, non quelle di default in application.yaml (danno 401). Collaudare solo su
processi di test (`e2eChart…`), mai sui container `master.sinergia.*`.
