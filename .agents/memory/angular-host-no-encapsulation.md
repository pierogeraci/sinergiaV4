---
name: Selettore host nei componenti Angular senza incapsulamento
description: Un override compilato può essere inattivo se conserva :host con ViewEncapsulation.None.
---

Nei componenti Angular con `ViewEncapsulation.None`, non dare per scontato che `:host` venga trasformato in un selettore DOM utilizzabile. Per le regole dei discendenti usare una classe specifica del componente senza `:host`, e verificare il CSS servito.

**Why:** nel Client UI un override `:host ::ng-deep` del drawer compariva letteralmente nel bundle compilato, ma non poteva selezionare il sidenav. Build e caricamento della pagina passavano mentre il pannello continuava a non scorrere.

**How to apply:** se una regola sembra presente nel chunk ma inefficace, controllare l'incapsulamento del componente e il selettore emesso prima di aumentare `!important` o aggiungere altri wrapper.