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