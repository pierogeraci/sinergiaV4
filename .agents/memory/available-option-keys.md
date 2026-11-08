---
name: Compatibilità dei valori delle tendine
description: Conservare le chiavi letterali delle opzioni legacy quando si corregge la visualizzazione.
---

Non estrarre automaticamente codici dalle etichette delle liste legacy: per
esempio `PAI (PA Italiana)` non diventa `PAI`. Non togliere punteggiatura dai valori
persistiti durante una correzione del caricamento.

**Why:** configurazione, dati esistenti e regole possono confrontare la stringa
completa. Separare codice ed etichetta è una migrazione semantica, non una
correzione della tendina vuota.

**How to apply:** preservare la chiave e normalizzare soltanto la rappresentazione
delle etichette per il Client. Per introdurre codici separati, censire prima i
valori salvati e le regole dipendenti e concordare la migrazione.
