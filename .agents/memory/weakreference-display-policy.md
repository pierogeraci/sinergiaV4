---
name: Visualizzazione minima dei riferimenti
description: Comportamento dei lookup quando l'entità destinazione non ha colonne lookup configurate.
---

Se un'entità collegata non ha colonne lookup configurate, mostrare la rappresentazione del riferimento, senza attivare arbitrariamente altre colonne della sua configurazione.

**Why:** una selezione può essere salvata correttamente ma apparire come una riga vuota, con soltanto l'icona di rimozione. Attivare colonne sulla destinazione per aggirare il problema cambierebbe le scelte dell'amministratore anche negli altri lookup.

**How to apply:** distinguere sempre la rappresentazione minima del collegamento dalle colonne configurate; collaudare anche il caso senza colonne e la riapertura del riferimento salvato.
