---
name: Contratto titolo nei log
description: Regole durevoli per il titolo dei log mostrati nella Storia della Workplace e per le verifiche inter-servizio.
---

Il titolo della Storia deve essere risolto dalla rappresentazione effettiva dell’item, inclusi i titoli derivati dalle proprietà dell’entità, prima di costruire `additionalData`. Se il titolo non è realmente disponibile, il valore deve restare JSON `null`: non va mai trasformato nella stringa `"null"` né sostituito con nome entità o identificativo.

**Why:** il campo `data.title` può essere assente anche quando l’entità definisce un titolo calcolato; inoltre la concatenazione manuale del JSON trasforma i null in testo e rompe i titoli contenenti caratteri speciali.

**How to apply:** mantenere la stessa risoluzione del titolo nei percorsi di visualizzazione e di azione/salvataggio, serializzare i payload con un mapper JSON e verificare sia il fallback sia l’API della cronologia. Nelle chiamate dirette a zoon-entity, il contesto `FrameworkServerConfigDTO` deve puntare al base URL effettivo dell’engine, altrimenti il recupero secondario può fallire per un 404 indipendente dal titolo.