---
name: Il titolo dell'item non viene mai salvato
description: data.title resta nullo in scrittura; chi ha bisogno del titolo deve risolverlo dalle proprietà dell'entità.
---

Il campo dati "title" di un item nasce nullo e nessun percorso di salvataggio lo popola: resta nullo
per sempre anche quando l'utente ha compilato la proprietà che fa da titolo (tipicamente "titolo").

**Why:** esiste un campo di configurazione dell'entità per la regola del titolo, ma il motore non lo
usa: la funzionalità non è mai stata implementata. Il titolo mostrato in elenco viene sintetizzato a
runtime dalla prima proprietà stringa ricercabile non vuota.

**How to apply:**
- Chiunque abbia bisogno del titolo (colonne di ricerca, regole, log) deve risolverlo dalle proprietà
  dell'entità con l'helper condiviso, mai leggere il campo grezzo aspettandosi un valore.
- Il valore risolto non va persistito: la mappa dei dati è la stessa che finisce su MongoDB e una
  copia del titolo diventerebbe stantia al primo rename. Se lo si valorizza temporaneamente, va
  ripristinato in un blocco finally — e se la chiave non c'era va **rimossa**, non messa a null,
  altrimenti si aggiunge ai dati salvati un campo che il chiamante non aveva inviato.
- Conseguenza nota e non risolta: ordinamento e ricerca per titolo lavorano su un campo nullo.

**Trappola:** una regola scritta contro il campo "title" rifiuta o accetta *qualunque* item, perché
legge sempre null. Prima di dare la colpa al motore delle regole, controllare che il campo letto sia
effettivamente popolato in scrittura.
