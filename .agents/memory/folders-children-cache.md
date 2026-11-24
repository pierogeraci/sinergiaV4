---
name: Cache figli cartelle nel front-end
description: cache breve con richieste condivise per i figli delle cartelle; quando va svuotata
---
Il servizio HTTP del Client condivide le richieste in corso e riusa per 30 s i figli di una cartella; errori mai in cache.

**Why:** albero e pannello chiedevano lo stesso nodo due volte; la cache evita le riletture ma può mostrare dati vecchi dopo modifiche fatte altrove.
**How to apply:** ogni nuova operazione che cambia il contenuto di una cartella deve chiamare `invalidateFolderChildren()` (sposta/cancella lo fanno già; la pagina lo fa all'ingresso, a ogni cambio contenuto e al retry).
