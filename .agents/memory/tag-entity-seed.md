---
name: Tag entity seed
description: Vincoli non ovvi per creare l'entità interna dei tag negli ambienti ricreati da zero.
---

Il motore risolve i tag come item di un'entità pubblicata. La pubblicazione via API amministrative
richiede anche un workflow con `defaultWorkflowId` valido: creare prima l'entità DRAFT, poi la
struttura delle proprietà, aggiungere il workflow tecnico, impostarlo come default e solo dopo
portare l'entità a PUBLISHED.

**Why:** `findByNameLastVersion()` ignora le entità DRAFT e `updateStatus()` rifiuta una pubblicazione
senza workflow/default valido; la scrittura diretta in Mongo lascia inoltre relazioni incoerenti.

**How to apply:** ogni reset deve eseguire il seed API con retry mentre engine e autenticazione
locale terminano il bootstrap; il seed deve essere idempotente e serializzato tra avvii concorrenti.