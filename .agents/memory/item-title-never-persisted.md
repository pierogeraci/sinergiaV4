---
name: Titolo dell'item, calcolo e persistenza
description: perché il titolo di un item è derivato ma va persistito, e chi decide il valore quando c'è una regola del titolo.
---

Il titolo generico di un item è un valore **derivato ma persistito**: si calcola in scrittura e si salva
sul documento.

**Why:** ordinamento e filtri girano sul database, non sulla risposta. Un titolo che esiste solo perché
ricostruito a runtime in lettura fa ordinare e cercare su un campo vuoto. Per anni è stato così, ed è la
ragione per cui in giro si trova ancora codice che dà per scontato che quel campo sia sempre nullo.

**How to apply:**
- In scrittura il titolo va **sempre ricalcolato**, mai riusato quello in arrivo: il client rimanda
  indietro il valore che ha ricevuto in lettura, e conservarlo congela il titolo al primo rename.
- Chi vince, quando si legge o si valida: senza regola del titolo vincono le proprietà dell'entità (il
  campo salvato può essere il residuo di percorsi che non lo calcolano); con una regola del titolo vince
  il campo salvato, perché la regola non è rieseguibile in lettura e derivare il titolo dalle proprietà
  mostrerebbe all'utente un valore diverso da quello su cui lavorano ordinamento e ricerca.
- Le bonifiche massive dei dati esistenti non vanno fatte con un changelog Mongock: i changelog puntano
  a un nome di database fisso mentre i dati veri stanno nel database del tenant. Un runner all'avvio non
  può eseguire regole utente (non c'è utente né workflow) e deve avanzare oltre i record che non riesce
  a bonificare, altrimenti si ferma sul primo blocco non risolvibile.
