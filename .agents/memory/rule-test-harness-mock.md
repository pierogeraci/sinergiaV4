---
name: Collaudo regole d'azione con mock esterno
description: come eseguire una regola d'azione su un item reale senza configurare l'azione, e trappola di sdk.executeRule
---
Una regola d'azione vuole `itemList` con un oggetto Item: via `/ws-impl/rules` il corpo JSON non può fornirlo.
Si usa una regola "runner" temporanea che carica l'item con `sdk.getItemById(id, "<entità>Instances", params)` e chiama `sdk.executeRule`.

- `sdk.executeRule(nome, params)` NON inietta `sinergiaSDK` né `logger` nella regola chiamata: passarli a mano.
- Le regole stanno in `master.RuleModel` (name, code, language, usage); l'engine non logga le eccezioni delle regole nel workflow: il runner deve catturarle e restituirle.
- `resources.mimeType` degli asset può essere incompleto ("application"): ricavare il tipo dall'estensione.

**Why:** collaudo della regola di invio al servizio di conservazione (mock in sinergia-infra/mock-conservazione, script collaudo.sh che pulisce le regole temporanee).
**How to apply:** per ogni regola d'azione che chiama servizi esterni, collaudare con copia temporanea puntata al mock e rimuoverla a fine prova.

- HttpURLConnection con setFixedLengthStreamingMode: sulle risposte 401 getErrorStream() è null (corpo perso). Streaming solo per corpi grandi.
- Il log della regola usa il logger dell'engine (JaninoCodeEngine); la cattura dei log del workflow engine può fermarsi: per verificare, il runner aggancia un ListAppender logback e restituisce le righe.
