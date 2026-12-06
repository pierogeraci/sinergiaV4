# Ricerca nella finestra «Inserisci documento esistente»

La ricerca aperta dal pulsante **Inserisci documento esistente** della pagina
Cartelle è distinta dalla ricerca generale del Documentale.

Il testo digitato viene cercato nel titolo e nei campi configurati come
**ricercabili** di ciascun tipo ammesso e aggiungibile nella cartella:

- testo: corrispondenza parziale senza distinzione fra maiuscole e minuscole;
- numeri interi e decimali: ricerca parziale della rappresentazione numerica,
  anche se il dato storico è stato memorizzato come testo; per i decimali sono
  accettati sia il punto sia la virgola;
- date: ricerca nel formato ISO e nel formato `GG/MM/AAAA`, anche inserendo una
  data come `10-11-2026` o `1/2/2026`. La conversione delle date BSON usa UTC;
- riferimenti: ricerca nel titolo, nella rappresentazione italiana/inglese e
  negli identificativi già memorizzati nel riferimento. Non vengono letti
  campi arbitrari del documento destinazione né attraversati ulteriori riferimenti.

Sono comprese le proprietà strutturate e i valori multipli. I campi non
ricercabili restano esclusi. Un oggetto senza una rappresentazione supportata
non viene trasformato interamente in testo: i suoi campi interni non devono
diventare ricercabili per effetto della conversione.

Restano invariati i controlli di accesso, i tipi ammessi nella cartella, i limiti
di paginazione e l'esclusione dei documenti già presenti nella cartella scelta.
Un documento presente in un'altra cartella può essere proposto; l'inserimento
richiede conferma e ne comporta lo spostamento, non la duplicazione.

Una stringa di 24 caratteri esadecimali mantiene la ricerca per identificativo
esatto dell'istanza. Il nome tecnico del tipo, ad esempio `exitProtocol`, non
è una selezione del tipo: viene cercato come testo nei campi supportati.

## Contratto tecnico

Il Documentale invia il filtro virtuale `sinergiaFolderInsertSearch`. L'Engine
lo espande per ciascuna entità corrente, con alternative `OR_GROUPED` in AND
con i vincoli già applicati alla ricerca. Il filtro `sinergiaGeneralSearch`
delle altre schermate è indipendente ed è descritto in
[Persistenza](persistenza.md).

I test Mongo usano un database temporaneo isolato e coprono valori BSON nativi,
formati storici, campi assenti, riferimenti singoli e multipli, testo letterale
e vincoli obbligatori.
