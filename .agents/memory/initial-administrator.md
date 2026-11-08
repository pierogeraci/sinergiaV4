---
name: Amministratore iniziale
description: Il primo admin deve essere visibile e gestibile come utente applicativo.
---

L'amministratore iniziale non deve essere soltanto una credenziale tecnica
di bootstrap: deve comparire anche in Gestione utenti con un profilo
amministratore utilizzabile.

**Why:** dopo la nuova inizializzazione l'utente poteva accedere all'Admin,
ma ha segnalato che il proprio account non compariva nell'elenco utenti.

**How to apply:** mantenere una sola identità amministratore fra l'archivio
di autenticazione e quello applicativo. Quando il login esiste già,
riutilizzarne l'identificativo senza creare un secondo account o cambiare
la password. Verificare insieme accesso, identità corrente e lista utenti
dal browser, non soltanto l'emissione del token.