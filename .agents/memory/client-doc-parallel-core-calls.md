---
name: Chiamate parallele dal client-doc al core
description: Perché le chiamate al core da thread di un pool devono ricevere i contesti della richiesta, e come i conteggi della pagina Cartelle trattano gli errori.
---

Le chiamate verso il core costruiscono gli header di identità leggendo tre contesti legati al
thread della richiesta: sicurezza (JWT), attributi della richiesta HTTP e contesto applicativo
condiviso. Un thread di un pool non li possiede: la chiamata partirebbe senza utente.

**Why:** i conteggi dei figli delle cartelle si calcolano in parallelo con un tetto; senza copia
dei contesti il core riceverebbe richieste anonime o, se i thread non venissero ripuliti,
con l'identità di un altro utente.

**How to apply:** per nuove composizioni parallele nel client-doc riusare l'esecutore che copia
e poi azzera i contesti in ogni compito; il chiamante deve attendere tutti i risultati prima di
rispondere. L'ID di traccia non viene propagato nei thread di lavoro.
Un conteggio non disponibile vale `null` (sconosciuto), mai 0; un errore su radici o catalogo
fa fallire l'intera risposta, perché un elenco parziale sembrerebbe completo.
