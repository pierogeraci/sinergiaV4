---
name: Verifica delle utility Java locali
description: Non equiparare l'uscita riuscita di una utility Java a una scrittura effettivamente completata.
---
Per le utility Java eseguite fuori dal processo Spring verificare sempre il risultato persistito:
un codice di uscita zero non prova che tutte le operazioni previste siano state raggiunte.

**Why:** in questo ambiente un helper terminava con uscita zero dopo la creazione della bozza,
prima del salvataggio dell'anteprima, senza stampare eccezioni; la causa non è stata isolata.
Il controllo sul documento riletto ha identificato la scrittura incompleta.

**How to apply:** usare rilettura tramite il servizio applicativo e verifiche su stato,
contenuto e anteprima prima di dichiarare conclusa una creazione. Non dedurre da questo
episodio un difetto generale del renderer o della JVM.
