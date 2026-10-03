---
name: Limiti sul confine API esterno
description: Scelte di isolamento degli errori e quota locale rispetto al gateway.
---

Normalizzare gli errori prima del traduttore della libreria condivisa, senza
cambiare la libreria per tutti i microservizi.

**Why:** il traduttore legacy accorpa 401 e 403 e usa il corpo interno come
messaggio; questo comportamento non è un contratto sicuro per chiamanti esterni.

**How to apply:** mantenere status HTTP ma non esporre i corpi downstream;
verificare anche i metodi ereditati quando si sostituisce il trasporto.

Le quote locali per indirizzo socket sono una protezione dell'istanza, non quote
distribuite per cliente. Non fidarsi degli header forwarded arbitrari.

**Why:** un proxy può aggregare gli indirizzi, mentre più repliche hanno contatori
indipendenti. Una quota distribuita richiede un gateway fidato o storage condiviso.

**How to apply:** chiarire questa distinzione prima della pubblicazione; non
dichiarare il solo limite locale sufficiente per un'esposizione Internet.