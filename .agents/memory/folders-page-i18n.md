---
name: Traduzioni pagina Cartelle
description: dove stanno e come si aggiungono i testi della pagina Cartelle nel Client UI doc
---
I testi della pagina Cartelle usano chiavi `sinergia-client.folders.*` in `assets/i18n/it-IT.json` e `en-GB.json` (stesse chiavi in entrambi).
Nei template pipe `translate`; nel TS `TranslateService.instant`. Cartella/sottocartella: suffissi `.root`/`.sub` scelti da `ckey()`.

**Why:** l'utente ha richiesto i18n come passo B18 del piano Cartelle.
**How to apply:** nuovi testi della pagina = nuova chiave in entrambi i file; nei test Playwright servire en-GB al posto di it-IT registrando la route prima di `goto`.
