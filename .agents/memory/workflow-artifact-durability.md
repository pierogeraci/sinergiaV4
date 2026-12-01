---
name: Durabilità degli artefatti workflow
description: I KJAR pubblicati fanno parte dello stato da conservare; database e catalogo KIE non contengono necessariamente i binari originali.
---

Considerare i KJAR e i POM pubblicati parte dello stato applicativo da salvare,
non una cache eliminabile. Il repository Maven nella home può sparire durante
la ricreazione dell'ambiente anche quando i database nel workspace restano.

**Why:** durante una copia sono rimasti catalogo KIE e definizioni archiviate
senza numerosi artefatti Maven. I backup dei soli database non bastavano;
un precedente backup completo conteneva invece alcuni originali.

**How to apply:** inventariare i riferimenti del catalogo, delle istanze persistite
e delle configurazioni correnti prima di dichiarare completa una copia.
Confrontare i pacchetti con i backup completi, senza limitarsi alla cache attuale.
Conservare anche il catalogo prima di riavviare KIE: i container non caricabili
possono sparire dal catalogo effettivamente esposto.

Distinguere assenza del pacchetto, assenza di istanze e indisponibilità di un
workflow configurato: non sono la stessa cosa. Verificare le istanze reali
prima di sostenere che un artefatto mancante impedisca la loro riapertura.
Non inventare né sostituire silenziosamente gli originali: la ricostruzione
ufficiale dal BPMN archiviato può produrre byte diversi e richiede una decisione
esplicita, soprattutto se esistono istanze della stessa versione.
