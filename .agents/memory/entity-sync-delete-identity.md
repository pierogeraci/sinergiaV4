---
name: Identità nelle cancellazioni asincrone
description: Proteggere una proiezione attiva da DELETE ritardati di entità omonime.
---

Le cancellazioni verso il catalogo Client devono riferirsi all'identità
engine sincronizzata, non soltanto al nome dell'entità.

**Why:** una definizione eliminata e una ancora attiva possono avere lo stesso
nome. Una cancellazione ripetuta o ritardata non deve rimuovere la proiezione
della definizione superstite. Il precedente errore di sincronizzazione ha
lasciato l'eliminazione registrata nell'Admin ma non applicata al Client.

**How to apply:** propagare e confrontare l'identità prima di cancellare;
trattare un DELETE già applicato come idempotente. Se una proiezione legacy
non contiene l'identità, negare anziché indovinarla dal nome e dichiarare
falsamente il successo. La riconciliazione dei dati preesistenti richiede
backup e verifica dei riferimenti prima di eliminare copie.