---
name: Navigazione Admin per utenti e ruoli applicativi
description: Separazione concettuale fra le liste amministrative e la gestione dell'organigramma.
---

Il pannello principale dell'Admin deve offrire accessi diretti a Definizione
ruoli applicativi e Gestione utenti. Nelle viste lista e modifica di entrambe
non mostrare la gestione dell'organigramma sulla sinistra.

Il pulsante Annulla nelle modifiche deve tornare alla rispettiva lista:
utenti per un utente, ruoli applicativi per un ruolo applicativo.

**Why:** l'utente distingue queste due funzioni amministrative dalla navigazione
gerarchica dell'organigramma, anche se tecnicamente sono ospitate nello stesso
modulo.

**How to apply:** mantenere l'organigramma nelle sue sezioni pertinenti; una
futura riorganizzazione delle route non deve reintrodurlo nelle liste o nelle
rispettive pagine di modifica.