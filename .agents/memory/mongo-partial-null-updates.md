---
name: Null e collection negli aggiornamenti Mongo
description: Due rischi delle verifiche solo in memoria: null omesso e collection normalizzata soltanto in lettura
---

Le operazioni che azzerano un riferimento Mongo devono verificarne la rilettura dal database, non soltanto il valore dell'oggetto restituito dal servizio.

**Why:** il converter Mongo può omettere i campi null. Se il documento convertito alimenta un aggiornamento parziale, il campo precedente resta persistito. Lo spostamento alla radice sembrava riuscito ma il figlio rimaneva nella cartella.

**How to apply:** per azzeramenti intenzionali, usare un null esplicito o unset; nei test eseguire una lettura indipendente e controllare anche gli elenchi inversi.

La normalizzazione del nome collection deve essere identica in lettura e scrittura.

**Why:** la lettura degli item accetta il nome logico e risolve la collection delle istanze; un upsert col nome logico grezzo può invece creare una seconda collection, dando successo senza aggiornare il documento originale.

**How to apply:** quando un servizio legge tramite un helper e scrive direttamente tramite un adapter, verificare il nome risolto e rileggere attraverso il percorso pubblico.