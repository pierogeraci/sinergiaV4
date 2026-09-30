---
name: Messaggi di errore attraverso la catena engine → core → client
description: Perché il testo di un errore di business arriva all'Angular come JSON annidato su più livelli e come renderlo visibile all'utente.
---

Ogni microservizio Zoon che inoltra una chiamata reincapsula la risposta di errore del servizio
a valle: il corpo ricevuto viene messo **come stringa** dentro il proprio campo `message`.
Su una catena `engine → core → client` il payload che arriva all'Angular contiene quindi il JSON
originale annidato su tre livelli, con escaping progressivo.

**Conseguenza pratica:** un handler di eccezione che restituisce un corpo strutturato
(es. `{errorCode, messages[]}`) non lo consegna intatto al frontend. Lo status HTTP invece
sopravvive, perché la traduzione `HttpStatusCodeException → eccezione tipizzata` avviene per
codice di stato.

**Lato Angular:** gli snackbar di errore storici reagiscono solo a `messageMultilingual` sul primo
livello del corpo. Un errore di business che non usa quel campo non produce alcun avviso: l'utente
vede solo lo spinner fermarsi, con il salvataggio fallito in silenzio. Serve una funzione che scenda
nell'annidamento (con limite di profondità e `JSON.parse` in try/catch) fino a trovare il campo utile.

**Why:** il comportamento nasce dal wrapper REST condiviso tra i microservizi, non da un singolo
handler: non è correggibile in un solo punto senza cambiare il contratto di tutti i servizi.

**How to apply:** quando aggiungi un errore di business che deve mostrare un testo all'utente finale,
non fermarti al test sul servizio che lo genera — verifica il payload che arriva davvero al frontend
e, se il campo non è al primo livello, estrailo esplicitamente prima di mostrarlo.
