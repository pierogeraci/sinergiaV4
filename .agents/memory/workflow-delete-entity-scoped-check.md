---
name: Blocco eliminazione workflow limitato all'entità
description: perché eliminare/sostituire un workflow controlla solo le istanze KIE legate alle pratiche dell'entità, non tutto il container
---
Regola: eliminare o sostituire un workflow è bloccato solo da pratiche aperte dell'entità o da istanze KIE attive/sospese il cui id compare in `taskSummary.processInstanceId` di una pratica dell'entità (stesso container+processo). Istanze attive di altre entità nello stesso container non bloccano più.
**Why:** scelta dell'utente (22/11/2026): il container `sinergia-workflows_1.0.0` è condiviso da decine di entità, quindi qualsiasi istanza altrui bloccava tutto. Rischio accettato: un'istanza KIE senza pratica collegata (KIE non conosce l'entità) non viene più considerata.
**How to apply:** non ripristinare il conteggio per container senza chiederlo; la lista delle istanze attive deve leggere tutte le pagine, una lista troncata renderebbe il controllo falso-negativo.
