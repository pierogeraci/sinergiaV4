---
name: Storico audit mancante
description: Come trattare i metadati audit assenti nelle configurazioni preesistenti.
---

Se lo storico audit di una configurazione non è registrato, dichiararlo nella UI; non attribuire date o autori deducendoli dall'ObjectId o dall'entità contenitore.

**Why:** l'audit del contenitore può riferirsi ad altre modifiche; inventare uno storico per riempire il riquadro mostrerebbe informazioni non attendibili.

**How to apply:** conservare i valori storici disponibili e registrare dal server le operazioni future. Non salvare nuovamente un record dell'utente solo per far comparire i metadati.
