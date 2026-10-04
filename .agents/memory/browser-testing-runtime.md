---
name: Verifica browser quando il tester non è disponibile
description: Ripiego sul browser locale se il callback documentato rifiuta il tipo testing.
---

Se il callback del tester rifiuta il tipo `testing`, non ripetere la stessa
chiamata: verificare il flusso con Playwright locale e il browser già installato.

**Why:** il runtime ha restituito `Unknown config kind: testing` nonostante
quel tipo fosse previsto dalla skill.

**How to apply:** controllare prima i client di automazione e i browser
disponibili, evitando installazioni inutili. Per verificare il login usare
il modulo reale, non iniettare un token. Leggere le credenziali private solo
nel codice di automazione e non stamparle, né includerle nei report o nelle
eccezioni; riportare esclusivamente percorsi, stati HTTP ed esiti.

## Certificati della preview nelle richieste intercettate

Il browser Chromium può aprire la preview proxied mentre `route.fetch()` di
Playwright Python rifiuta il certificato con `unable to verify the first certificate`.

**Why:** la richiesta di automazione usa un diverso percorso di validazione TLS
rispetto alla navigazione del browser; il suo errore non dimostra un guasto dell'API.

**How to apply:** per testare risposte ritardate o incomplete, acquisire prima
la risposta reale tramite `fetch` nel browser autenticato e riutilizzarla nella
risposta intercettata. Non disabilitare TLS nell'app per far passare il test.