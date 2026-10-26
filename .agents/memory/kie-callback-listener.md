---
name: Callback KIE e riallineamento item
description: listener nel KJAR, segreto condiviso, trappole scoperte nel collaudo reale di attese e segnali
---
- Il KJAR generato dal server contiene descriptor+listener (Java 11); il listener chiama l'engine con segreto condiviso; il riallineamento è idempotente e legge lo stato di KIE, non l'evento.
- Trappole verificate su KIE reale: l'avvio di un sotto-processo evento a segnale funziona solo con `isInterrupting="true"` esplicito; la GET dell'item riceve il nome entità (non la collection "...Instances"): normalizzare prima di cercare; le variabili `sinergia*` vanno dichiarate nel BPMN o il callback non trova l'item.
- Una chiamata senza token restituisce 500 (non 401) per l'exception handler globale: fail-closed comunque.
- Rocky: proprietà `sinergia.callback.url/token` nella JVM di KIE ancora da configurare; container vecchi senza listener.

**Why:** il collaudo ha mostrato tre difetti invisibili ai test unitari.
**How to apply:** ogni nuovo elemento BPMN con eventi va provato su KIE reale con container nuovo e senza leggere l'item prima del controllo su Mongo.
