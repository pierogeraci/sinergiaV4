---
name: Eccezione nel template che svuota interfacce non correlate
description: Perché un dialogo (o qualsiasi vista) può risultare vuoto pur avendo i dati giusti, e come riconoscere la causa.
---

Un'eccezione sollevata dall'espressione di un template interrompe l'intero giro di
rilevamento delle modifiche di Angular. Le viste aggiornate dopo quella che ha
fallito non vengono più disegnate: restano create ma senza contenuto dinamico.

**Effetto tipico:** una finestra di dialogo appare con la sagoma corretta ma senza
titolo, senza messaggio e con i pulsanti privi di etichetta — mentre l'istanza del
componente contiene i valori giusti. Il difetto sembra del dialogo, ma il dialogo
è solo la vittima: il colpevole è un altro componente della stessa pagina.

**Come riconoscerlo, in ordine:**
1. Se le proprietà dell'istanza sono valorizzate ma il DOM è vuoto, il blocco di
   aggiornamento del template non è mai stato eseguito.
2. Prova decisiva: cerca un binding come `[ngClass]` con un valore noto e verifica
   se la classe è stata applicata. Se non lo è, il rilevamento delle modifiche non
   ha girato su quella vista.
3. A quel punto l'errore in console che sembrava rumore di fondo è la causa. Non
   archiviarlo come "preesistente e non correlato": un'eccezione di template non
   resta mai confinata al componente che la solleva.

**Sintomo che conferma la diagnosi:** il difetto dipende dai dati, non dal codice.
Se su un record vecchio l'interfaccia funziona e su uno nuovo no, è quasi sempre
un dato mancante che fa saltare un'espressione.

**Trappola ricorrente in questo progetto:** i servizi restituiscono liste vuote
invece di valori assenti. In JavaScript una lista vuota è comunque "vera", quindi
un controllo di sola esistenza entra nel ramo sbagliato e poi legge un campo che
non c'è. Controllare sempre il campo che si sta per usare, non il contenitore.
