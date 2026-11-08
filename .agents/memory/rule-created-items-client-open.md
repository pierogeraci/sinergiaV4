---
name: Item creati da regola e apertura nel Client
description: campi che una regola deve scrivere perché il Client mostri e apra l'item creato via SDK
---
Un item creato da regola con sdk.saveItem compare nella lista ma non si apre se mancano `data.entityJcrName`
(il Client lo usa come entità della form: senza, GET entities/config con header vuoto → 404 → redirect al workplace).
Scrivere anche `entityLabelMultilingual` (etichetta singolare) come fa il Client. L'engine non li popola.
La colonna cliccabile della lista è la prima proprietà configurata come link (per i protocolli `registerCode`):
se è vuota la riga non ha link.

**Why:** collaudo della regola di protocollazione: riga visibile ma dettaglio non apribile.
**How to apply:** ogni regola che crea item da API esterne; verificare aprendo il dettaglio nel Client, non solo la lista.
