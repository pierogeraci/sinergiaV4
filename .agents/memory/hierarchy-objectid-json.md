---
name: ObjectId della gerarchia via JSON
description: Perché gli ID di padre e antenati devono attraversare il Client come stringhe esadecimali complete.
---

Gli ObjectId di padre e antenati della gerarchia vanno serializzati sul confine HTTP come stringhe esadecimali di 24 caratteri e deserializzati con validazione rigorosa. Non esporre il bean BSON come JSON con soli `timestamp` e `date`.

**Why:** Il JSON del bean conserva il timestamp ma perde i byte che distinguono un item dall'altro. Quando il Client rimanda quel valore nel salvataggio, Jackson può ricostruire un ObjectId diverso con lo stesso timestamp: la ricerca del padre fallisce anche se la cartella originale esiste.

**How to apply:** Quando si aggiungono campi ObjectId a DTO di item che attraversano Client/Core/Engine, verificare con un round-trip JSON che il valore esadecimale prima e dopo sia identico. I documenti Mongo interni restano ObjectId BSON.