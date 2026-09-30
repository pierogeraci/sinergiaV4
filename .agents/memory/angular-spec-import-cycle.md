---
name: Ciclo di import nelle spec Angular della Client UI
description: Perché alcune spec Angular esplodono con un errore TDZ finché non si importa zoon.module per primo.
---

Alcune spec della Client UI falliscono al caricamento con un errore di tipo "Cannot access '<X>' before initialization" appena importano in profondità un servizio o una pipe dei moduli Zoon.

**Why:** esiste un ciclo di import preesistente fra il modulo principale e i file di configurazione/servizi; l'ordine di valutazione dei moduli ES lo espone solo quando il primo import della spec è un file interno al ciclo.

**How to apply:** nella spec mettere l'import del modulo principale (`zoon.module`) come **prima** riga di import; gli import specifici vengono dopo. Serve solo alle spec che importano file profondi (pipe, servizi); le spec di componente in genere non ne hanno bisogno. Non è una soluzione al ciclo — è un workaround: se un giorno il ciclo viene spezzato, questo accorgimento diventa inutile.
