---
name: Contratto di rinomina Sinergia/CSA approvato
description: Decisione approvata su nomi canonici e limiti di applicazione alla nuova installazione
---

Il contratto dei nomi approvato è in `docs/contratto-rinomina-sinergia.md`. Usarlo come fonte di verità prima di qualunque intervento di rinomina; in particolare, il package engine è `it.csa.sinergia.engine` e `user_login` appartiene allo schema dello user manager nella nuova installazione.

**Why:** l'utente ha approvato esplicitamente la tabella unica prima dell'implementazione, per evitare variazioni incoerenti fra codice, dati e KIE. I database esistenti non devono essere migrati da questa rinomina.

**How to apply:** rileggere il contratto prima di scegliere i nomi e consultare `docs/inventario-contratti-persistiti-sinergia.md` per produttori, consumatori, seed e copertura test. Se emergono destinazioni non verificate (domini, email, diritti sul marchio), non inventarle e chiedere una decisione specifica. L'approvazione del contratto non equivale all'autorizzazione a modificare il codice.