---
name: Stato Angular aggiornato ma vista ferma
description: Distinguere un evento non eseguito da un aggiornamento della vista non pianificato, senza eccezioni in console.
---

Nei controlli interattivi Angular, verificare il DOM dopo ogni transizione, non soltanto il valore del componente o il primo clic.

**Why:** nella login Admin, il primo cambio di visibilità della password era visibile, ma i successivi modificavano lo stato senza aggiornare input e attributi accessibili; non comparivano eccezioni. Spostare il bersaglio del clic dall'SVG al pulsante non cambiava il risultato.

**How to apply:** se lo stato cambia ma il DOM resta fermo, verificare la pianificazione del rilevamento modifiche prima di intervenire su selettori o icone. Una notifica esplicita della vista può essere necessaria anche per caricamento ed esito asincrono. Collaudare entrambi i versi della transizione e il retry.
