---
name: Contratto degli errori di login (client)
description: Il 401 del login non rispetta il contratto ResultResponse; il client deve normalizzare l'errore invece di fidarsi del payload.
---

# Errori di login: il payload del backend non è affidabile

Il gestore delle eccezioni di zoon-client incapsula l'eccezione stessa dentro il corpo della
risposta. Il risultato per un 401 da credenziali errate non è un `ResultResponse` con
`code` e `messageMultilingual`, ma un dump serializzato dell'eccezione (decine di KB di
stack trace, campo `message` annidato). In altri ambienti lo stesso endpoint può invece
rispondere con il payload strutturato, oppure con un 401 senza corpo.

**Regola:** nel client Angular ogni gestione di errore del login (e in generale di
`err.error`) deve normalizzare il payload prima di usarlo: `code` ricavato dal corpo se
presente, altrimenti dallo status HTTP; messaggio preso da `messageMultilingual` solo se
contiene testo per la lingua corrente, altrimenti messaggio di fallback localizzato.
Il testo tecnico presente nel corpo non va mai mostrato all'utente.

**Why:** accedere direttamente a `err.error.messageMultilingual[lingua]` genera un
TypeError con il corpo reale (nessun `messageMultilingual`) o con un 401 vuoto: l'utente
non vede alcun messaggio e il flusso si interrompe silenziosamente.

**How to apply:** vale per tutte le chiamate di autenticazione (login, logout, recupero e
cambio password) e per qualunque snackbar costruito da una risposta di errore.

# L'interceptor non deve gestire il 401 del login

L'interceptor globale interpreta ogni 401 come sessione scaduta: cancella session storage,
svuota lo store e reindirizza al login. La richiesta di login non consuma una sessione: un
suo 401 significa solo credenziali errate e va escluso da quella gestione, altrimenti un
tentativo fallito distrugge una sessione ancora valida presente nello store.
