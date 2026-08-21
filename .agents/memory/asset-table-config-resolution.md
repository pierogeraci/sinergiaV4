---
name: Configurazione colonne Asset
description: Come il tab Asset del Client individua la definizione delle colonne per gli asset contenuti.
---

Il tab Asset deve costruire le colonne dati dalla configurazione dell'entità
contenuta reale dell'asset (ad esempio `documentoAsset`), ricavata dalle righe
restituite, dalle permission o dalla configurazione dell'entità padre.

**Why:** `zoonDoc` è un flag dell'entità Documento padre, non il nome della
configurazione dell'asset. Cercarlo come chiave nello store non trova nulla e
porta il componente nella modalità di fallback, nella quale compaiono solo le
icone azione anche se l'API restituisce campi come `descrizione`.

**How to apply:** per ogni tabella o form che mostra asset embedded, usa
`entityJcrName` dell'asset o il nome della proprietà `containedEntity` di tipo
`asset`; risolvi prima la relativa configurazione nello store. Le colonne
vengono poi determinate soltanto dalle proprietà abilitate come colonne nella
configurazione di quell'entità.