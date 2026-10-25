---
name: Pubblicazione BPMN verificata
description: Regole di PUBLISHED per i processi BPMN su KIE (engine) e come collaudarle sul KIE locale
---
PUBLISHED solo con container riletto STARTED, processo a catalogo e istanza di prova abortita senza residui; ogni altro esito = FAILED con failureCode.

**Why:** createContainer può rispondere positivo con container FAILED/CREATING; FAILED conserva il numero versione (nessun riuso) quindi il retry non ricrea nulla.
**How to apply:** ogni modifica ai passi di pubblicazione deve mantenere la pulizia anche per chiamate KIE che terminano dopo il timeout. Dettagli: sinergia-wiki/prova-compatibilita-editor-bpmn.md.

Aperto su Rocky (rinviato dall'utente il 25/10/2026): l'installer non imposta `BPMN_MAVEN_REPOSITORY`, quindi l'engine scrive in `~/.m2` del suo utente mentre KIE legge `{root}/maven`; pubblicazione e importazione dal pacchetto falliranno finché non si allinea. Da verificare anche se i container pubblicati sopravvivono al riavvio di KIE gestito da Business Central.
