---
name: Preferiti server-owned
description: Il preferito e' per-profilo sul documento condiviso ma esposto al client in forma collassata; ogni scrittura generica deve ripristinare il valore persistito.
---

# Il preferito appartiene al server

Il preferito di un item ha due rappresentazioni diverse: sul documento
condiviso e' l'insieme dei profili che lo hanno marcato, mentre al client
viene esposto il solo stato del profilo chiamante.

## La regola

Solo le operazioni dedicate di aggiunta e rimozione possono modificare quel
campo. Ogni altro percorso di scrittura deve ripristinare il valore gia'
persistito prima di scrivere, invece di lasciar passare quello del payload.

**Why:** il client rimanda indietro l'item come lo ha ricevuto, quindi nella
forma collassata del proprio profilo. Un merge o un upsert che accetta il
payload cosi' com'e' sostituisce l'insieme con quel singolo stato: i preferiti
di tutti gli altri profili spariscono perche' un utente qualsiasi ha salvato un
campo non correlato. Il danno e' silenzioso, il salvataggio riesce.

**How to apply:** vale per ogni percorso che fonde o sovrascrive i dati
dell'item partendo dalla richiesta, compresi i nuovi endpoint di scrittura. Lo
stesso ragionamento va applicato a qualunque futuro campo per-profilo esposto
in forma collassata.

## Corollari

- Chi legge il campo per modificarlo deve convertire difensivamente: gli item
  antecedenti all'insieme hanno un valore scalare, e un cast diretto fallisce.
- Letture e scritture devono normalizzare allo stesso modo il nome della
  collection ricevuto dal chiamante. Se la normalizzazione manca in scrittura,
  l'update non trova il documento **e restituisce comunque successo**.
- La rotta Client UI per aggiungere o rimuovere un preferito richiede gli
  header `itemId` e `collectionName`; il nome Angular `itemJCRUUID` è solo il
  nome dell'argomento locale.

**Why:** gli endpoint Java risolvono `itemId` dall'header per nome del
parametro, mentre le chiamate Angular storiche usavano `itemJCRUUID`; senza
allineamento Spring risponde con errore prima di raggiungere il motore.

**How to apply:** quando si aggiungono nuovi chiamanti alla rotta dei
preferiti, inviare l'UUID come `itemId` e la collection normalizzata come
`collectionName`; una richiesta senza autenticazione deve fallire dopo il
binding degli header, nella fase di sicurezza.
