---
name: Riferimenti a configurazioni versionate
description: Come trattare gli ID di entità e layout inviati da schermate Admin rimaste aperte durante il versioning.
---

Le associazioni di gerarchia e i layout vengono trasferiti alla versione più recente dell'entità. Una schermata Admin ancora aperta può quindi inviare ID non più associati alla gerarchia corrente.

**Why:** rifiutare l'ID storico con un 404 impedisce di salvare una configurazione valida anche quando esiste una versione corrente dello stesso oggetto logico.

**How to apply:** prima di scrivere una configurazione, risalire all'entità pubblicata più recente usando il nome logico; per le risorse figlie versionate, come i layout, usare il nome univoco nella nuova entità per individuare l'ID corrente. Ogni salvataggio può creare un nuovo ID dell'entità: usare quello restituito e riaprire il record corrente dall'elenco, perché il vecchio URL può rimandare alla lista. Restituire l'ID aggiornato alla UI dopo il salvataggio.