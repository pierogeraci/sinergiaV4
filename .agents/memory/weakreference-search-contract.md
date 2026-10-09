---
name: Semantica della ricerca dei riferimenti
description: Perché i filtri dei lookup non vanno appiattiti nella semantica legacy della ricerca generale.
---

I lookup devono preservare i gruppi booleani del Client e combinare separatamente
in AND i filtri configurati, quelli aggiuntivi del chiamante, il testo e l'ambito
dei destinatari. Non adottare implicitamente l'unione AND/OR legacy della ricerca
generale.

**Why:** la ricerca generale conserva una semantica storica di unione; nei
riferimenti un OR che eluda una restrizione configurata rende selezionabili record
che l'amministratore aveva escluso. Il GET deve applicare la configurazione anche
se il Client non invia filtri.

**How to apply:** quando si estendono autocomplete o ricerca avanzata dei
riferimenti, usare il contratto descritto in
`sinergia-wiki/riferimenti-ricerca-filtri.md`; non cambiare per questo la semantica
delle altre ricerche.
