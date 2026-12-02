---
name: Verifica browser locale
description: Ripiego sul browser locale, risposte HTTP simulate fedeli e gestione sicura dei report.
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

## Eventi di richiesta in Playwright Python

In questo runtime `Page` non espone `expect_request_failed`; usare
`expect_event("requestfailed", predicate=...)` per attendere una richiesta fallita.

**Why:** una risposta intercettata e annullata correttamente produceva un
`AttributeError` prima che il test potesse controllare lo stato persistito.

**How to apply:** verificare l'API della versione installata e preferire
`expect_event` quando manca il metodo di convenienza.

## Tendine Material consecutive con opzioni omonime

Nel test browser limitare la selezione dell'opzione al listbox con il nome
accessibile del campo, non all'intera pagina.

**Why:** durante l'animazione di chiusura il precedente overlay può essere
ancora presente: aprendo la seconda tendina con la stessa opzione «Oggi»,
una selezione globale trova due opzioni e fallisce anche se la UI funziona.

**How to apply:** usare `get_by_role("listbox", name=label, exact=True)` come
radice per cercare l'opzione; non aggirare il problema con clic forzati.

## Forma delle risposte simulate e blocchi del rendering

Prima di attribuire una vista vuota al change detection, controllare che le
intercettazioni restituiscano il tipo corretto per ogni richiesta distinta.

**Why:** un test Admin intercettava sia un dettaglio sia una lista con una regola
URL troppo permissiva: lo stato della form era corretto, ma il rendering si
fermava tentando di iterare l'oggetto restituito al posto della lista.

**How to apply:** delimitare le simulazioni per metodo e contratto esatto della
rotta, senza assumere equivalenza dello slash finale; distinguere errori del
template da mancate notifiche alla vista prima di modificare il codice applicativo.