---
name: Contratto header impliciti nei controller
description: Perché un header rinominato lato Angular rompe i controller Zoon in silenzio e si manifesta come 500 invece di 400.
---

Nei controller Zoon (`zoon-client`, `zoon-core`) molti endpoint dichiarano `@RequestHeader()` **senza nome esplicito**: il nome dell'header atteso deriva dal nome del parametro Java. Il contratto HTTP è quindi implicito e invisibile sia leggendo il codice Angular sia leggendo la firma Java in diagonale.

Conseguenza pratica: lo stesso concetto viaggia con nomi diversi a seconda dell'endpoint. Su una stessa risorsa la GET può funzionare e la POST/PUT/DELETE fallire, perché solo una delle due usa il nome che il parametro Java impone.

**Why:** un disallineamento di questo tipo non produce errori di compilazione né lato Angular né lato Java, e non è rilevabile con `tsc`. Peggio, `ExceptionHandling` incapsula `MissingRequestHeaderException` in `TechnicalException` e restituisce **500**, non 400: l'errore sembra un guasto del server mentre è un header mancante nella richiesta. Questo maschera la diagnosi e porta a cercare la causa nel posto sbagliato.

**How to apply:**
- Davanti a un 500 su una mutazione, cercare subito `MissingRequestHeaderException` / `RequestHeaderMethodArgumentResolver.handleMissingValue` nel log del microservizio prima di ipotizzare bug di business logic.
- Per scoprire il nome atteso, leggere il **nome del parametro Java**, non le costanti usate verso valle: le costanti descrivono l'hop successivo, non l'header in ingresso.
- Il metodo GET analogo, se funziona, è il riferimento affidabile per il nome corretto.
- Correggere lato chiamante (Angular) mantiene coerenti i due hop successivi; rinominare lato Java per assecondare il client disallineerebbe l'inoltro verso core/engine.
- Verificare il fix mandando di proposito anche gli header vecchi: devono riprodurre il 500. Senza questo controllo non si distingue un fix da una coincidenza.
