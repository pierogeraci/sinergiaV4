---
name: Ordine delle colonne di tabella
description: Da dove deriva oggi l'ordine delle colonne nel Client e quale soluzione è stata proposta (dicembre 2026) per ordinarle dall'Admin.
---

Oggi l'ordine delle colonne non è configurabile: deriva dalla posizione della property
nell'array embedded dell'entità, seguita da audit e Cartelle. La modifica di una
property la rimuove e la riaccoda, quindi la sua colonna finisce in fondo.
Il Client segue l'ordine di entityComponentList (EntityComponent.order), non tableConfig.order.
EntityComponent.order governa anche altri elenchi (filtri, dettaglio Cartelle); la form usa formConfig.order.

Proposta d'analisi (non ancora approvata): lista ordinata di nomi a livello di entità,
normalizzata dal server, trasmessa come ordine esplicito di tabella e applicata solo alle colonne.

**Why:** gli id delle property cambiano a ogni modifica, l'array non è stabile e
riordinare il payload cambierebbe anche la form «Dettagli» delle entità senza layout.

**How to apply:** non usare la posizione nell'array né un numero per property; seguire le
rinomine come per il campo Apri; omissione nel PUT = conserva l'ordine.

Decisioni dell'utente (04/12/2026): lookup = stesso ordine delle liste, saltando le colonne
non attive in lookup (nessun ordinamento separato); con tipo base ogni entità ha il proprio
ordine (colonne ereditate nuove in fondo); form entità ridisegnata con font DM Sans del mockup.
L'utente indica lui quali passi del piano eseguire e quando.

**Why:** l'utente ha scelto esplicitamente queste opzioni e vuole controllare l'esecuzione.

**How to apply:** eseguire solo il passo indicato; non anticipare i successivi.

Nella proposta grafica l'utente ha chiesto di togliere l'anteprima della tabella
e ha richiamato l'attenzione su tutte le altre funzioni e i campi della gestione entità.

**Why:** il mockup parziale poteva sembrare una sostituzione della schermata completa.

**How to apply:** aggiungere soltanto il riquadro di riordino, senza anteprima;
preservare tutti i campi, le sezioni e le azioni esistenti. Un estratto del mockup
va indicato esplicitamente come tale, non come schermata completa.
