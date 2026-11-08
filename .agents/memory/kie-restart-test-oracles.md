---
name: Oracoli di test per restart KIE
description: Distingue l'identità del proprietario applicativo dall'owner tecnico esposto dalle REST KIE nei test di persistenza.
---

L'owner in `TaskSummaryDocument` è un ID profilo applicativo; `task-actual-owner` restituito da KIE REST può rappresentare un attore tecnico. Non confrontare i due valori come se fossero la stessa identità. Verificare l'owner atteso tramite il riepilogo SDK persistito e usare snapshot REST KIE per confrontare stabilità di task, stato, nodi e owner prima/dopo il restart.

**Why:** un collaudo reale ha mostrato valori diversi nei due contratti anche quando il controllo SDK dell'assegnazione era corretto; l'uguaglianza letterale produceva un falso fallimento.

**How to apply:** nei test di assegnazione e restart, usare l'API applicativa per l'owner atteso e KIE REST per verificare la persistenza della propria rappresentazione.
