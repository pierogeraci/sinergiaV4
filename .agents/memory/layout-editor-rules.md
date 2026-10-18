---
name: Regole approvate editor layout Admin
description: Decisioni D1-D6 confermate dall'utente per l'editor visuale dei layout e la form del Client (mockup A).
---

Regole approvate (contratto Admin→Client invariato, nessuno Step 9):
- D1: il dispositivo nel Client dipende dalla larghezza della finestra (soglie Bootstrap 576/768/992).
- D2: campo non posizionato su un dispositivo = eredita dal più piccolo (non nascosto).
- D3: campi nascosti dai permessi: i seguenti scorrono, senza buchi.
- D4 (rivista dall'utente il 18/10/2026): i contenuti incorporati si collocano nelle sezioni come gli altri campi, larghezza libera; quelli non collocati restano nel riquadro «Allegato» in fondo. I contenuti per riferimento (gerarchia) restano fuori dalla form. Ogni contenuto può scegliere quale layout dell'entità contenuta usare (vuoto = layout effettivo, prima sezione come prima).
- D5: sezioni e righe vuote non supportate: avviso al salvataggio.
- D6: un campo appartiene a una sola sezione, validato nell'Admin.

**Why:** l'utente ha confermato i default che preservano il comportamento attuale ed evitano migrazioni di schema.

**How to apply:** i prossimi step (griglia pura, store, canvas, pannello, salvataggio, allineamento planner/Client) devono rispettare queste regole; cambiarle richiede l'estensione del contratto (DTO, sync, SQL, aggiornamento Rocky). L'utente chiede gli step uno alla volta.

Nota tela: `_admin-ui.scss` dà a ogni `.cdk-drop-list` bordo tratteggiato e padding globali; nella tela vanno azzerati localmente, altrimenti le guide delle 12 colonne non si allineano.

Pannello (scelte dello Step 4, da mantenere coerenti):
- «Applica a tutti i dispositivi» è un'opzione che vale per le modifiche di larghezza successive, solo dove il campo è già collocato nella stessa sezione; dove non entra resta invariato con avviso. Un solo passo di annulla.
- Stati dei campi disponibili: in uso (sul dispositivo corrente, non trascinabile, clic = seleziona), altri disp. (aggiungibile solo nella propria sezione, D6), nuovo.
- L'elenco del pannello è legato a un `cdkDropList`: deve restare lo stesso array finché non cambia qualcosa (cache), altrimenti `*ngFor` ricrea gli elementi a ogni change detection e il trascinamento si interrompe.
- Lo snackbar dell'Admin tronca i messaggi oltre ~55 caratteri con «…»: i testi `outcome.*` vanno tenuti brevi.

Salvataggio (Step 5): errori bloccano, avvisi (sezione vuota, righe vuote) chiedono «Salva comunque»; al salvataggio `row` sezione = posizione e righe compattate anche nello store.
- I layout reali esistenti contengono già buchi nei numeri di riga (es. layoutNotice su laptop): l'allineamento Client/Planner non deve presumere righe 0..n-1 nei dati non ancora risalvati.

Allineamento planner (Step 6): un campo non collocato su un dispositivo eredita dal più piccolo anche l'ordine (zs-ord), non solo larghezza; senza più piccoli, il più grande più vicino. L'Admin carica le sezioni ordinate per `row` (a parità, ordine ricevuto), come il planner del Client.
**Why:** prima larghezza e ordine potevano venire da dispositivi diversi; e i layout salvati prima dell'editor possono avere `row` disallineato dalla lista.

Client e campi nascosti (Step 7): le interruzioni di riga/offset dello stile generato sono relativi al campo precedente nel layout; con un campo nascosto dai permessi vanno ricalcolati sui soli visibili (util in sinergia-common/utils, applicata in item-details su copie, mai sulla config dello store). Il breakpoint D1 (576/768/992) era già corretto nel Client.

D4 nell'editor (rivisto 18/10/2026): i contenuti incorporati sono trascinabili nelle sezioni come gli altri campi; solo quelli per riferimento restano «automatico» e il salvataggio li toglie dal layout. Il layout scelto per un contenuto si salva per nome (gli id dei layout cambiano a ogni salvataggio); se sparisce si segnala e si blocca il salvataggio del contenuto, mai sostituito in silenzio.
L'elenco `/contents` dell'engine non porta i layout delle entità: la form del contenuto li legge dall'entità contenuta (id corrente dall'elenco). Le strutture restano collocabili: lasciate invariate per scelta dell'utente (il planner usa il loro posto per sezione e ordine).

Trascinamento nella tela: il rilascio usa la colonna sotto il puntatore (campo esistente: colonna iniziale + spostamento orizzontale; dalla palette: parte dal puntatore), adattata allo spazio libero; rilascio sopra un altro campo = riordino per posizione come prima; spazio insufficiente = avviso.
**Why:** il solo riordino per indice non permetteva di spostare un campo nelle celle vuote (segnalato dall'utente sull'entità project, la più completa: usarla per i test).

Spostamento fra sezioni nella tela: vale per tutti i dispositivi in un solo passo di annulla (sugli altri dispositivi il campo va in una riga nuova in fondo alla sezione, stesse colonne). La palette invece continua a bloccare un campo già collocato altrove.
**Why:** con il solo dispositivo corrente il campo finiva in due sezioni e la regola D6 bloccava il salvataggio.
Trascinamenti nell'editor: segnaposto nascosto nella zona «nuova riga» e suggerimenti non interattivi, altrimenti la CDK (posizioni memorizzate a inizio drag + elementFromPoint) non raggiunge le sezioni successive.

Ordine delle righe: zone sottili fra le righe (e prima della prima) inseriscono il campo da solo in una riga nuova in quel punto; le successive scendono. Le zone CDK aggiunte devono annullare il min-height globale di 40px delle liste CDK e non cambiare altezza durante il drag.
**Why:** senza, un campo non poteva salire sopra righe piene (richiesta utente).

Salvataggio layout con contenuti collocati: i contenuti nascono senza relazione componente→layout (le proprietà la ereditano al versionamento). Aggiornamento e cancellazione del layout devono crearla/ignorarla su tutti e 4 i dispositivi, mai esigerla: un errore dopo il versionamento dell'entità lascia l'Admin su un id ritirato («perde» l'entità).
**Why:** segnalato dall'utente il 18/10/2026 (`..._PROPERTY2PERMISSION_NOT_FOUND` su laptop/tablet); corretto, test unitario con Mockito perché quelli Spring richiedono Docker.
