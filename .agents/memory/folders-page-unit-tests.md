---
name: Esecuzione spec pagina Cartelle
description: come lanciare le spec della pagina Cartelle nonostante una spec preesistente rotta
---
`ng test --include` compila comunque tutte le spec: una spec preesistente (sinergia-asset-preview) non compila e blocca tutto.

**Why:** errore TS2554 nel costruttore della spec dell'anteprima asset, non legato alle Cartelle.
**How to apply:** tsconfig temporaneo con `include` solo sulla cartella sinergia-folders-page, `--ts-config=` su di esso, più `--include='…/sinergia-folders-page/**/*.spec.ts'` (senza, Karma cerca tutte le spec e fallisce), `CHROME_BIN=/repl/tools/bin/chromium`, `--browsers=ChromeHeadlessNoSandbox`; poi rimuoverlo. Le spec istanziano i componenti con mock, senza TestBed.
