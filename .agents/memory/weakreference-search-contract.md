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

La ricerca avanzata usa un contesto lookup esplicito, verificato sulla proprietà
corrente, invece di duplicare in filtri modificabili l'ambito e le restrizioni
della configurazione. Una ricerca generica salvata in precedenza non vale come
ricerca lookup verificata.

**Why:** copiare la configurazione nella sidebar consente di rimuoverla e lascia
il dialogo dipendente da uno snapshot del browser; riusare una ricerca generica
evita del tutto la verifica della proprietà corrente.

**How to apply:** mantenere il percorso lookup opt-in separato dalla ricerca
legacy, risolvere sempre la configurazione sul server e non riusare risultati
generici quando si apre il dialogo di selezione dei riferimenti.
