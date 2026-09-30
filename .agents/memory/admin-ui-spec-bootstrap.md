---
name: Spec isolate dell'Admin UI
description: Due dipendenze di inizializzazione possono impedire ai test Karma di eseguire i casi, anche se l'app compila.
---

Nell'Admin UI una spec mirata può fallire prima di eseguire qualunque assertion: gli import condivisi hanno una dipendenza circolare che espone un errore TDZ, e l'import del token di ambiente dall'entrypoint può avviare il bootstrap dell'app dentro Karma, dove manca il nodo root. La compilazione dell'app e il typecheck delle spec non rilevano questi problemi di esecuzione.

**Why:** un test del popup profilo ha incontrato prima il ciclo negli import e, una volta aggirato, il bootstrap indesiderato dell'app. Correggere solo l'ordine degli import o solo i provider del test non rende affidabile la suite.

**How to apply:** prima di interpretare un fallimento Karma come bug del componente, distinguere errori di inizializzazione dai casi eseguiti. Per rendere affidabili le spec, isolare il token di ambiente dall'entrypoint con effetti collaterali e spezzare il ciclo del registro degli import condivisi; non dichiarare test browser passati sulla base del solo build.