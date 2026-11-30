---
name: Etichette catalogo e configurazione entità
description: La stessa proprietà multilingua ha significati diversi nei due payload del Client.
---

Per la voce iniziale di un albero di entità, usare l'etichetta localizzata del **catalogo Client**: rappresenta il plurale. Non prendere l'etichetta dalla **configurazione completa** dell'entità, anche se la proprietà ha lo stesso nome: nei payload reali è il singolare.

**Why:** un controllo della risposta runtime per un'entità cartella mostrava il singolare nella configurazione e il plurale nel catalogo. Il codice di sincronizzazione poteva suggerire il contrario; fidarsi di quel percorso senza verificare il payload avrebbe visualizzato la parola sbagliata.

**How to apply:** distinguere sempre metadati di navigazione del catalogo dai metadati del form/configurazione quando si mostrano etichette di entità. Il fallback non deve inventare plurali con suffissi; per la creazione restano validi i permessi della configurazione.

Nel Documentale il catalogo generale di sessione esclude le entità cartella. Per i gruppi dell'albero usare il catalogo dedicato alle cartelle: la sua `labelMultilingual` è già plurale. Non dedurre un campo plurale dalla struttura della configurazione.

**Why:** verificato sul payload reale di `communication`: il catalogo dedicato restituisce «Comunicazioni»/«Communications», mentre cercare la voce nel catalogo generale porta al nome tecnico.

**How to apply:** rileggere le etichette anche se l'elenco delle radici è identico alla copia in cache; un cambio label non cambia necessariamente i nodi.
**Origine dei valori (entità del motore):** la sincronizzazione porta il singolare del motore nella label della configurazione (form, intestazione item, "Crea nuovo") e il plurale nel titolo (intestazione della lista). Se nel Client compare il nome tecnico, controllare prima la copia di sessione del browser: le configurazioni delle entità referenziate dai lookup vanno sempre ricaricate, non solo quando mancano.
