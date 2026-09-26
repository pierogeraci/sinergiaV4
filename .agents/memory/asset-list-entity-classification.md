---
name: Classificazione della lista asset
description: Come si decide se un contenuto embedded appartiene alla lista asset di un item, e perché la pubblicazione dell'entità non c'entra.
---

Nel pannello asset di un item vanno elencati solo i contenuti la cui **definizione di entità** porta il flag di documento/asset. Mai filtrare per etichetta, per nome dell'entità, per suffissi o per la chiave della mappa in cui il contenuto è salvato.

**Why:** lo stesso contenitore embedded ospita contenuti eterogenei: nel bucket legacy la chiave non descrive ciò che contiene, ed è la singola riga a dichiarare la propria entità. Filtrare sulla chiave fa comparire le note fra gli asset (o, al contrario, nasconde asset veri salvati in un bucket legacy).

**How to apply:**
- Risolvere il nome dell'entità riga per riga (prima la riga, poi il bucket, infine la chiave), classificare con quel nome ed escludere fail-closed quando la definizione non è risolvibile.
- La riga va **esposta e autorizzata** con l'entità che l'ha classificata, non con la chiave del bucket: in un bucket misto le due cose divergono e i permessi finirebbero sull'entità sbagliata.
- La label del bucket vale solo per le righe della stessa entità; per le altre usare quella della riga o nessuna.

## Stato di pubblicazione

La lookup "ultima versione per nome" usata ovunque nel motore **rifiuta le definizioni non PUBLISHED** lanciando un'eccezione. Serve quindi una variante che ignori lo stato quando conta il *tipo* del contenuto già salvato e non la sua disponibilità operativa: un'entità in Bozza descrive comunque i contenuti esistenti.

**Why:** in ambienti reali le entità asset possono restare in Bozza; con la sola lookup pubblicata l'asset vero spariva dalla lista mentre il contenuto non-asset restava.

**How to apply:** usare la variante any-status solo per la classificazione. Il percorso dei permessi resta sulla lookup pubblicata, così il fallback esistente (nessuna policy → accesso pieno sul nome dell'entità) non cambia comportamento. La lookup pubblicata deve richiedere esplicitamente PUBLISHED, non limitarsi a escludere la Bozza, altrimenti uno stato nullo passerebbe.

## Visibilità della scheda Documenti

Mostrare la scheda di un item solo quando la definizione dell'entità contenitore ha almeno un contenuto embedded (`byReference` diverso da true) la cui **entità referenziata** ha `zoonDoc=true`. Questo è diverso dal filtrare le righe degli asset già salvati: la scheda deve poter apparire anche quando l'item non ha ancora file.

**Why:** i componenti del form sincronizzati come `type=asset` derivano dai contenuti embedded, ma la loro generazione non verifica il flag della definizione referenziata. Quindi la sola configurazione del form non dimostra che il contenuto sia davvero un Asset. Inoltre i contenuti `byReference` sono item indipendenti della gerarchia, non file del pannello Documenti.

**How to apply:** risolvere la definizione referenziata nel motore indipendentemente dallo stato di pubblicazione e trasmettere alla configurazione Client un booleano derivato; non inferirlo da nome, label, flag del padre, componenti del form o asset già caricati. Le entità JCR legacy prive di definizione Mongo non devono far fallire il caricamento della configurazione: per questa condizione il valore è false. Il tab centrale cambia gli indici numerici memorizzati; azzerare o riallineare la selezione quando appare/scompare.
