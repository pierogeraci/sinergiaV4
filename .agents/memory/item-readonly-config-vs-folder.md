---
name: Sola lettura item in cartella: causa è la configurazione
description: Perché un utente ristretto modifica item dentro una cartella in sola lettura, e come ispezionare le policy reali in Mongo
---
Il caso "utente ristretto modifica un item in una cartella read-only" è dovuto alla policy dell'entità dell'item (il ruolo ristretto ha lo stesso permesso di scrittura dell'admin), non a un difetto del Client: la cartella padre non influenza i permessi dell'item.
**Why:** verificato con browser (permessi/azioni identici per admin e utente ristretto) e in Mongo (db master, porta 27029).
**How to apply:** prima di toccare il codice, leggere le policy della versione corrente dell'entità con filtro `latestVersion:true, endDate:null` (ordinare per `version` sceglie versioni terminate). Controllare che esista un permesso di sola lettura e che il ruolo ristretto lo usi. Test: utente ristretto `SINERGIA_E2E_RESTRICTED_*`, profilo Back Office; cartella Anagrafiche → Anagrafica esterna → PA Italiane (PAI).
