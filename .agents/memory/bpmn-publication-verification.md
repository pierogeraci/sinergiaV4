---
name: Pubblicazione BPMN verificata
description: Regole di PUBLISHED per i processi BPMN su KIE (engine) e come collaudarle sul KIE locale
---
PUBLISHED solo con container riletto STARTED, processo a catalogo e istanza di prova abortita senza residui; ogni altro esito = FAILED con failureCode.

**Why:** createContainer può rispondere positivo con container FAILED/CREATING; FAILED conserva il numero versione (nessun riuso) quindi il retry non ricrea nulla.
**How to apply:** ogni modifica ai passi di pubblicazione deve mantenere la pulizia anche per chiamate KIE che terminano dopo il timeout. Dettagli: sinergia-wiki/prova-compatibilita-editor-bpmn.md.
