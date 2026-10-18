---
name: Campi delle righe asset embedded
description: Da quale entità prendere i campi delle righe asset restituite dall'elenco asset dell'engine, e perché i valori "spariscono".
---

I campi di ogni riga asset vanno presi dall'entità dell'asset (quella che classifica la riga), mai dall'entità dell'item che lo ospita.

**Why:** l'elenco asset copiava solo i nomi delle proprietà dell'ospite; funzionava per coincidenza quando i nomi combaciavano (`titolo` in progetto/AssetDocument) e svuotava tutto con project/supplierInvoices (nessun nome in comune). Il salvataggio invece conserva tutte le chiavi inviate dal Client.

**How to apply:**
- La form dell'item mostra le righe dal dato grezzo dell'item; solo la scheda Documenti passa dall'elenco asset filtrato.
- Le righe già salvate restano con le chiavi dei nomi di allora: rinominare una proprietà dell'asset non le migra (es. `documentType` → `documentType-fp` resta vuoto sulle righe vecchie).
- Nomi di proprietà con `_` rompono le tendine nella form del Client (split su `_` per le strutture): segnalarlo prima di proporre nomi con underscore.
