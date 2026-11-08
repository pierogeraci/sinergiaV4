---
name: Stili dell'albero Angular nel Client
description: Un bundle JS aggiornato non garantisce che gli stili locali siano visibili nell'albero.
---

Quando un pannello Angular con nodi CDK appare con pulsanti e icone predefiniti, controllare **separatamente** che il CSS specifico arrivi al browser e che la schermata autenticata lo applichi. La sola compilazione e la presenza delle regole nel chunk JavaScript non bastano come verifica visiva.

**Why:** la schermata reale del Client mostrava controlli neri e riquadrati, anche se il bundle servito includeva template e stili aggiornati. Cambiare solo il contenitore del pannello non ha eliminato il problema; il CSS è stato poi caricato nel foglio globale con selettori circoscritti all'albero. Il risultato autenticato resta da verificare visivamente, quindi non attribuire con certezza il problema al solo outlet CDK.

**How to apply:** confrontare uno screenshot del tab autenticato con il design approvato. Se gli stili incapsulati non si vedono, preferire selettori globali strettamente limitati al componente e verificare anche la risposta HTTP del foglio CSS; non generalizzare regole per tutti i pannelli Material.