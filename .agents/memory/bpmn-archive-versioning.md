---
name: Archivio processi BPMN e numerazione versioni
description: Regole di concorrenza dell'archivio bozze/versioni BPMN nell'engine (piano editor BPMN, passo A1)
---

Collection per tenant `SinergiaBpmnProcessVersion` + contatore `SinergiaBpmnProcessCounter`; adapter `BpmnProcessMongoAdapter`.
La bozza non ha numero: lo riceve solo in `claimForPublication`. Una versione FAILED conserva il numero (mai riusato).

**Why:** due amministratori o un doppio clic non devono produrre due container con la stessa versione Maven (gli artefatti non si sovrascrivono).
**How to apply:** ogni transizione è un findAndModify condizionale sullo stato; si occupa prima la bozza e poi si numera; indici univoci parziali (una bozza per processo, una versione per processo). Test con mongod reale: variabile LOOKUP_TEST_MONGOD, mvn senza `-o`.
