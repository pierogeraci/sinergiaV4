---
name: Stato Angular aggiornato ma vista ferma
description: Distinguere un evento non eseguito da un aggiornamento della vista non pianificato, senza eccezioni in console.
---

Nei controlli interattivi Angular, verificare il DOM dopo ogni transizione, non soltanto il valore del componente o il primo clic.

**Why:** nella login Admin, il primo cambio di visibilità della password era visibile, ma i successivi modificavano lo stato senza aggiornare input e attributi accessibili; non comparivano eccezioni. Spostare il bersaglio del clic dall'SVG al pulsante non cambiava il risultato.

**How to apply:** se lo stato cambia ma il DOM resta fermo, verificare la pianificazione del rilevamento modifiche prima di intervenire su selettori o icone. Una notifica esplicita della vista può essere necessaria anche per caricamento ed esito asincrono. Collaudare entrambi i versi della transizione e il retry.

Per gli avanzamenti workflow automatici, distinguere la riconciliazione sul server
dalla notifica alla vista già aperta. Il riallineamento non deve ricostruire la
form mentre l'utente scrive.

**Why:** nella prova con timer reale, KIE era già in attesa di segnale ma il
Client continuava a mostrare l'attesa del timer: il callback lato server non
produce da solo un evento Angular. Rileggere l'intero item nella form avrebbe
inoltre sovrascritto modifiche non salvate.

**How to apply:** collaudare etichetta e popup lasciato aperto senza navigazioni
né azioni del Client; conservare un campo modificato e non salvato attraverso
gli eventi. Aggiornare separatamente i metadati workflow, scartando risposte
superate da nuove azioni o navigazioni.
