---
name: Figli asincroni nell'albero Angular CDK
description: Vincolo del rendering dei nodi annidati quando i figli arrivano dopo l'espansione.
---

Per i nodi annidati caricati su richiesta, la funzione `getChildren` del CDK deve restituire un Observable che emetta quando arrivano i figli, non un array da assegnare in seguito.

**Why:** il nodo CDK legge i figli quando si inizializza. Se l'array allora è assente, non osserva l'assegnazione successiva; riemettere solo le radici non aggiorna il contenitore del nodo già montato. Il sintomo è una cartella espansa senza figli né messaggio di vuoto, pur con risposta HTTP contenente sottocartelle valide.

**How to apply:** negli alberi con caricamento asincrono, associare un flusso a ciascun nodo e pubblicare la nuova lista di figli al completamento della richiesta. Non attribuire quel sintomo al filtro delle entità o al CSS senza confrontare prima la risposta dell'endpoint e il ciclo di vita del nodo CDK.