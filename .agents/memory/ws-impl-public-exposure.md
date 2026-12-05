---
name: /ws-impl esposto dai proxy UI
description: i percorsi /ws-impl dell'engine non sono interni anche se l'engine ascolta su loopback
---
`/ws-impl/**` è permitAll nell'engine e si fida degli header di identità, ma i proxy delle UI
(Admin, Client, Client sotto `/admin/`) lo inoltrano: chiunque raggiunga una UI lo raggiunge.
Un nuovo endpoint sensibile sotto `/ws-impl` deve verificare da sé un token firmato (per le
regole API: delega di sinergia-api con `integration_key_id`, chiave riletta dall'archivio).

**Why:** la revisione ha respinto il canale delle regole API che contava sul loopback.
Il canale di acquisizione di sinergia-client-api ha la stessa esposizione (non ancora corretta).

**How to apply:** non considerare mai loopback o header come confine; collaudare con chiamate
anonime e header falsificati attraverso entrambi i proxy.

I nuovi cataloghi devono avere la stessa verifica dell'identità dei cataloghi già protetti, non soltanto controlli sui valori degli header.

**Why:** i controlli di policy eseguiti con un ruolo dichiarato dal chiamante non provano che quel ruolo gli appartenga.
**How to apply:** verificare l'appartenenza del profilo a un'identità autenticata prima di calcolare il catalogo; includere sempre una prova anonima e una con header falsificati.
