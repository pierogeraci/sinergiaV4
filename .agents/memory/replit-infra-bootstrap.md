---
name: Bootstrap della nuova installazione
description: Vincoli di avvio dopo la rinomina: UI separate, runtime esplicito, nessun restore dei vecchi dati.
---

Non avviare i backend rinominati usando implicitamente le variabili condivise
della vecchia installazione. Non ripristinare il vecchio auto-restore.

**Why:** l'utente ha richiesto database nuovi e vuoti e ha vietato migrazioni,
restore e modifiche ai database precedenti. Le variabili condivise presenti
nell'ambiente possono ancora puntare all'installazione originale.

**How to apply:** seguire `docs/ui-infrastruttura-sinergia.md`. Le UI possono
essere avviate e verificate indipendentemente dai database; un login visibile
non dimostra che il backend sia operativo. Caricare esplicitamente un runtime
destinato alle istanze nuove prima di avviare i servizi. Il marker del runtime
è una conferma dell'operatore, non una prova che il database sia vuoto: sono gli
installer autorevoli a verificarlo. Il proxy è previsto anche per le UI Windows,
quindi non ripristinare URL backend assoluti nei bundle per aggirarne l'assenza.

Non cambiare le asserzioni negative dei test durante una rinomina di percorsi.

**Why:** sostituire indiscriminatamente i vecchi nomi nei test può trasformare
«il vecchio campo deve essere assente» in «il nuovo campo deve essere assente»,
oppure rendere due casi negativi identici.

**How to apply:** nei validatori aggiornare i percorsi e gli elenchi dei moduli,
preservando le stringhe che identificano contratti precedenti da rifiutare.