---
name: Visualizzazione datetime
description: Regola di visualizzazione dei campi datetime nell’interfaccia Angular
---

I campi configurati come `datetime` devono mostrare sempre sia la data sia l’orario, anche quando la configurazione eredita un pattern composto soltanto da un token temporale come `LT`.

**Why:** alcune configurazioni esistenti usano un pattern solo-orario per un valore che resta una data completa; seguire letteralmente il pattern rende invisibile la data all’utente.

**How to apply:** mantenere questa regola nel pipe comune di visualizzazione, così tabella, dettaglio, lookup e strutture usano lo stesso comportamento.