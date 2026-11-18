---
name: Limiti di integrazione BPMN ↔ item
description: perché molti elementi BPMN ammessi non funzionano davvero con Sinergia; leggere prima di abilitare nuovi elementi
---
- Fase 4 fatta: timer/segnali/scadenze/sotto-processi evento riallineano l'item (lettura + callback da KIE); restano disallineati rami paralleli, call activity, multi-istanza, lane (Fase 3 non fatta). Dettagli in kie-callback-listener.md.
- Policy di fine: ora la scheda di fine usa la policy del nodo End (uniqueId); senza policy/nodo la scheda resta senza policy e ActionService e SDK search negano (mai ricadere su Start). Annullato: solo se tutti gli End hanno la stessa policy, altrimenti nega. Chiusi storici invariati. Provato su KIE reale (gateway con due End, policy distinte).
- Il nodo corrente (con policy) va salvato nel riepilogo del task a creazione E a ogni avanzamento: senza, l'item creato è invisibile (404 sul GET, che passa da search con filtro policy) e perde le azioni. Nodo non configurato = nessuna policy = accesso negato.
- Harness collaudo: azione SALVA con regola `sdk.save(item, {tenantId,currentUserInfo})` per creare; il task deve essere Ready per gruppo `kie-server`; execute/action vuole `containerId`/`processId` in query; ogni nuova prova usa nomi nuovi (entità, regola, container) perché i resti restano nel DB e in sinergia-replit.xml.
- Il selettore policy dell'Admin appare su tutti i nodi, ma a runtime contano solo task umano corrente e StartNode.
- Decisione utente per la policy finale: obbligatoria su End; accesso negato se manca; Aborted usa una policy End configurata (riferimento esplicito se ambiguo); i chiusi storici restano invariati fino a bonifica approvata; la policy End può consentire scrittura e azioni.
- Fase 2 realizzata: variabili di processo sono solo lettura dati (mai autorizzazione); `esito` e `sinergia*` riservati; campo item `workflowOutcome` = nome End. KIE ignora in silenzio le variabili NON dichiarate nel BPMN (verificato): vanno dichiarate. Provati su KIE reale: variabili legate aggiornate dopo l'avvio, gateway esclusivo su `esito`, scrittura workflowOutcome.
- Business rule task: prima del completamento del work item l'engine ricopia ora anche le proprietà legate (rilette dopo la regola), come per i task umani; senza, un gateway su una variabile legata scritta dalla regola dà "XOR split could not find at least one valid outgoing connection" (riprodotto su KIE reale). Scelta utente: poter usare la variabile legata e non solo `esito`.
- Analisi completa con fondamenta F1–F7 e fasi: sinergia-wiki/analisi-bpmn-integrazione-sinergia.md.
- La verifica della wiki rifiuta le pagine che contengono la stringa "zoon" (anche nei nomi di campo del codice).

**Why:** emerso dall'analisi richiesta dall'utente; l'utente ha chiesto solo analisi, nessuna implementazione.
**How to apply:** prima di ammettere elementi BPMN o progettare automatismi, partire dalle fondamenta (correlazione, riallineamento, stato multiplo) e verificare i punti marcati come ipotesi. Quando si corregge la policy End, preservare le quattro decisioni dell'utente sopra.
