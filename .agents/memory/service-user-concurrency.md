---
name: Utenti di servizio e limite contemporanei
description: le chiavi di integrazione occupano un posto nel limite utenti contemporanei del tenant
---
Il limite di utenti contemporanei per tenant dell'engine conta anche l'utente di servizio di
una chiave di integrazione; superato il limite la chiamata risponde 429.

**Why:** nei collaudi con più utenti in sequenza il limite (Replit: 2) produce errori che
sembrano transitori.

**How to apply:** nei collaudi attendere l'inattività o riusare lo stesso utente; in
produzione dimensionare il limite contando le integrazioni.
