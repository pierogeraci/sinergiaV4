---
name: Ispezionare la Client UI autenticata in headless
description: Come aprire una schermata autenticata della Client UI in un browser headless senza passare dal login (password scaduta + reCAPTCHA).
---

# Misurare il DOM reale della Client UI autenticata

Il login via UI dell'utente locale finisce spesso sul flusso "password scaduta"
con reCAPTCHA che fallisce su localhost: non è percorribile in automazione.

**Ricetta:** ottenere il JWT con la chiamata REST di login del microservizio
client, poi iniettarlo in `sessionStorage` **prima** del boot dell'app
(`evaluateOnNewDocument`), sotto le chiavi dello store del Client
(prefisso applicativo + `auth` / `clientConfig` / `clientState`). Per aprire
direttamente la scheda di un item, popolare anche lo stato corrente con l'id
dell'item: la rotta da sola non basta, il Client legge l'id dallo store.

**Why:** tre tentativi di correzione di un difetto CSS erano stati dichiarati
"fatti" sulla sola base della build e della presenza delle regole nel bundle, e
ogni volta smentiti dall'utente. La misura diretta nel browser ha individuato la
causa reale in pochi minuti.

**How to apply:**
- Con l'utente E2E completo (secret) il login via UI funziona: i primi due
  `input` e il pulsante «ENTRA». Le credenziali vanno passate solo da env.
- Il browser headless disponibile nel container è quello di sistema; installare
  solo il client di automazione (versione "core", senza scaricare il browser) e
  puntarlo all'eseguibile già presente.
- Per i problemi di layout, non fermarsi allo screenshot: percorrere la catena
  degli antenati stampando per ciascuno `clientHeight`, `scrollHeight`,
  `display`, `overflow` e `flex`. È l'unico modo per capire quale antenato non
  ha un'altezza vincolata.
- Per verificare lo scorrimento senza dipendere dai dati reali, duplicare via
  DOM le righe della lista e rimisurare.
