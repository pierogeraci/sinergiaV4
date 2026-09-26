---
name: Nomi dei contenuti nei permessi
description: Contratto fra elenco dei componenti multipli e autocomplete dei permessi Admin.
---

Una definizione di contenuto può avere `multiple=true` e un riferimento all'entità contenuta con `name` assente, pur avendo etichette e un'entità referenziata risolvibile. Non confondere un'opzione invisibile con un contenuto non multiplo.

**Why:** l'endpoint dei componenti multipli restituiva correttamente il contenuto, ma con nome nullo; l'autocomplete dell'Admin UI lo scartava perfino a ricerca vuota.

**How to apply:** negli elenchi di componenti esposti ai form, risolvere il nome dell'entità referenziata quando manca nel riferimento, poi usare un'etichetta o l'id come indicazione visibile. L'interfaccia non deve escludere opzioni ricevute dal server solo perché il campo `name` è assente. Questo riguarda la visualizzazione, non l'assegnazione automatica di permessi.