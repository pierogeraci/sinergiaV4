---
name: Documentazione centralizzata
description: Posizione richiesta per documentazione e manuali e gestione dei README dei moduli
---

Tutta la documentazione, manuali inclusi, deve stare sotto `sinergia-wiki`.
Nei moduli lasciare README di rinvio alla documentazione centrale.

**Why:** l'utente ha richiesto la cartella unica e ha scelto esplicitamente di conservare README-rinvio nei moduli.

**How to apply:** collocare i contenuti completi nella wiki centrale e aggiornare i collegamenti dei README, senza duplicare i contenuti nei moduli.

La riscrittura del wiki conserva `OLD` come archivio sorgente invariato:
non collegarlo dalle pagine nuove né includerlo nei pacchetti pubblicabili.
I rapporti di copertura/verifica sono documenti di lavoro separati dal wiki.
Nel wiki nuovo, contenuti e percorsi non ammettono i nomi precedenti
neppure come sottostringhe o alias; applicare il contratto Sinergia/CSA.

**Why:** l'utente ha imposto archivio invariato, rapporto separato e zero
occorrenze senza eccezioni per la nuova edizione.

**How to apply:** distinguere sempre fonti archiviate, documenti di lavoro
e contenuti pubblicabili; non “ripulire” le fonti per far passare una scansione.

L'utente ha scelto la stessa documentazione in Markdown e HTML,
non una versione HTML sintetica o indipendente.

**Why:** l'utente ha richiesto la versione HTML della stessa documentazione
e ha chiesto di ricordare l'aggiornamento di entrambi i formati.

**How to apply:** seguire la regola di aggiornamento di entrambi i formati
in `replit.md` e la procedura documentale del wiki; mantenere qui
la motivazione della scelta, non duplicare le istruzioni operative.