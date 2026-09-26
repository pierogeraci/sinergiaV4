---
name: Avvio workflow Maven
description: Verificare la disponibilità reale dei microservizi dopo un restart di workflow che esegue Maven prima del server.
---

## Regola
Per i workflow dei microservizi che compilano con Maven prima di avviare Java, un restart segnalato come riuscito può ancora lasciare il server senza porta aperta: è partito il comando, ma Maven sta compilando. Attendere la porta del servizio e, se rilevante, il completamento dei job asincroni di avvio prima di dichiarare la verifica conclusa.

**Why:** Un restart ha riportato successo mentre il processo Maven era ancora attivo; il server Java e la sincronizzazione automatica sono diventati disponibili solo dopo.

**How to apply:** Dopo il restart di `zoon-engine` o `zoon-entity`, controllare la risposta HTTP sulla porta effettiva e i log del job atteso. Non ripetere subito il restart solo perché il primo controllo della porta fallisce.