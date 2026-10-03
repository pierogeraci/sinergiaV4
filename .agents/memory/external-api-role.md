---
name: Ruolo di sinergia-api
description: Destinazione prevista del servizio REST come interfaccia verso sistemi esterni.
---

`sinergia-api` è pensato come interfaccia verso l'esterno.

**Why:** l'utente ha indicato questo ruolo nel richiedere l'analisi del servizio.

**How to apply:** valutare autenticazione, contratti REST e comportamento degli
errori come quelli di un confine esposto a chiamanti esterni, non soltanto come
quelli di un componente interno fidato.

La verifica dell'identità all'ingresso deve usare i record correnti dell'Engine,
non presumere che ruoli firmati nel JWT stabiliscano la proprietà di un profilo.

**Why:** l'identità del token e l'appartenenza effettiva del profilo sono verifiche
distinte; gli header del chiamante non sono una fonte attendibile.

**How to apply:** negare l'accesso quando l'identità non è risolvibile, senza
fallback su account tecnici. Il logging è stato esplicitamente escluso dall'utente
dalla prima fase di messa in sicurezza; non modificarlo come effetto collaterale.