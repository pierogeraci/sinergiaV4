---
name: Configurazione dei logger Java con underscore
description: Evitare che la conversione delle variabili Spring lasci attivi logger sensibili.
---

Per un package Java contenente `_`, impostare il nome esatto del logger tramite
`SPRING_APPLICATION_JSON`, non tramite `LOGGING_LEVEL_*`.

**Why:** la conversione delle variabili d'ambiente Spring interpreta gli
underscore come separatori. Il logger può quindi restare attivo senza errori,
anche quando si voleva impedire la registrazione di password e token.

**How to apply:** verificare la configurazione con una richiesta contenente
credenziali fittizie, cercandole nei log prima di usare credenziali reali.
Disabilitare un logger nel runtime non equivale a correggere la redazione
dei dati sensibili nel codice per tutti gli ambienti.