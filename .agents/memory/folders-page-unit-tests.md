---
name: Esecuzione spec pagina Cartelle
description: come lanciare le spec della pagina Cartelle nonostante una spec preesistente rotta
---
`ng test --include` compila comunque tutte le spec: una spec preesistente (sinergia-asset-preview) non compila e blocca tutto.

**Why:** errore TS2554 nel costruttore della spec dell'anteprima asset, non legato alle Cartelle.
**How to apply:** tsconfig temporaneo con `include` solo sulla cartella sinergia-folders-page, `--ts-config=` su di esso, più `--include='…/sinergia-folders-page/**/*.spec.ts'` (senza, Karma cerca tutte le spec e fallisce), `CHROME_BIN=/repl/tools/bin/chromium`, `--browsers=ChromeHeadlessNoSandbox`; poi rimuoverlo. Le spec istanziano i componenti con mock, senza TestBed.

Per mantenere intatti i sorgenti consegnati tramite ZIP, gli harness di verifica
possono stare fuori dal modulo. In tal caso la risoluzione dei tipi deve puntare
esplicitamente al `node_modules/@types` del modulo UI.

**Why:** TypeScript risolve le definizioni anche in base alla posizione del
tsconfig, non soltanto alla directory da cui si lancia Angular: un harness esterno
può segnalare Jasmine assente anche quando la dipendenza è correttamente installata.

**How to apply:** configurare `typeRoots` nell'harness esterno prima di cambiare
dipendenze o sorgenti importati per un errore di risoluzione dei tipi.
