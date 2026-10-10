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

Gli autocomplete limitano il lavoro per richiesta, non il numero totale di righe negate
oltre il quale un risultato è considerato irraggiungibile. Una pagina vuota
con continuazione non è la fine della ricerca; il Client deve poter proseguire.
La posizione del cursore non autorizza mai un destinatario o un record.

**Why:** un limite applicato prima delle ACE nasconde risultati accessibili
dietro molte righe negate; raccogliere invece tutto prima delle ACE non scala.

**How to apply:** preservare il cursore sulle pagine parziali o vuote e
ricostruire sempre ambito e permessi dal contesto corrente; non sostituire
questa semantica con un semplice limite Mongo seguito dal filtro ACE.

Non applicare il limite di suggerimenti alla lista con cui viene costruita una
sessione di ricerca avanzata, anche quando le verifiche autorizzative sono condivise.

**Why:** il contratto esistente delle sessioni pagina una lista completa già
autorizzata; troncarla come un autocomplete perderebbe risultati nel dialogo.

**How to apply:** per le sessioni conservare tutti i risultati autorizzati e
l'ordinamento richiesto, leggendo comunque il database in blocchi limitati.
Una migrazione a cursori per le sessioni richiede di aggiornare anche il loro
contratto di creazione e continuazione, non soltanto il servizio item.
