---
name: Limiti di integrazione BPMN ↔ item
description: perché molti elementi BPMN ammessi non funzionano davvero con Sinergia; leggere prima di abilitare nuovi elementi
---
- L'item segue KIE solo durante creazione/signal/assignTask: nessuna variabile di correlazione all'avvio, nessun callback da KIE, nessuna riconciliazione. Timer, segnali, rami paralleli, call activity e multi-istanza parallela lasciano l'item disallineato.
- Un'attesa non umana dopo un signal (o subito dopo l'inizio) produce "Nessun task pronto" dopo che KIE ha già avanzato; in creazione l'item è già salvato.
- Policy di fine: ora la scheda di fine usa la policy del nodo End (uniqueId); senza policy/nodo la scheda resta senza policy e ActionService e SDK search negano (mai ricadere su Start). Annullato: solo se tutti gli End hanno la stessa policy, altrimenti nega. Chiusi storici invariati; non provato con un processo reale.
- Collaudo reale su KIE tentato e NON completato: SALVA built-in non avvia il workflow (serve regola con sdk.save e mappa con "tenantId"/"currentUserInfo"; Janino non accetta static import); l'engine richiede un task Ready (gruppo potenziale `kie-server`, mai l'utente `sinergia` negli actor); `sinergia.ApprovalProcess` non ha potential owner. Il 500 in creazione restava senza stack leggibile (log workflow tronchi: riavviare il workflow prima di riprodurre).
- Il selettore policy dell'Admin appare su tutti i nodi, ma a runtime contano solo task umano corrente e StartNode.
- Decisione utente per la policy finale: obbligatoria su End; accesso negato se manca; Aborted usa una policy End configurata (riferimento esplicito se ambiguo); i chiusi storici restano invariati fino a bonifica approvata; la policy End può consentire scrittura e azioni.
- Fase 2 realizzata: variabili di processo sono solo lettura dati (mai autorizzazione); `esito` e `sinergia*` riservati; campo item `workflowOutcome` = nome End. KIE ignora in silenzio le variabili NON dichiarate nel BPMN (verificato): vanno dichiarate. Non provati su KIE: setProcessVariables dopo l'avvio, gateway su esito, scrittura workflowOutcome (la creazione via sdk.save produce un item che il GET search non trova: causa non chiarita).
- Analisi completa con fondamenta F1–F7 e fasi: sinergia-wiki/analisi-bpmn-integrazione-sinergia.md.
- La verifica della wiki rifiuta le pagine che contengono la stringa "zoon" (anche nei nomi di campo del codice).

**Why:** emerso dall'analisi richiesta dall'utente; l'utente ha chiesto solo analisi, nessuna implementazione.
**How to apply:** prima di ammettere elementi BPMN o progettare automatismi, partire dalle fondamenta (correlazione, riallineamento, stato multiplo) e verificare i punti marcati come ipotesi. Quando si corregge la policy End, preservare le quattro decisioni dell'utente sopra.
