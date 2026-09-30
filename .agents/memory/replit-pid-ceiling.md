---
name: Limite di processi del container Replit
description: Con tutti i servizi attivi non c'è margine per avviare una nuova JVM; come liberarne senza far cadere il workspace.
---

Il container ha un tetto di processi (cgroup pids.max) di circa 1024. Con l'intero stack avviato —
microservizi Java, dev server Angular, MongoDB, PostgreSQL, il server di workflow — si resta stabilmente
intorno a 1000 processi/thread: restano poche decine di slot.

**Why:** una JVM nuova (per esempio la suite di test Maven) ne chiede parecchie decine solo per
avviarsi. Il sintomo non dice "troppi processi": arriva come OutOfMemoryError "unable to create native
thread" oppure come "JNI error", che fanno pensare a un problema di memoria o di installazione. La
memoria libera invece è sufficiente.

**How to apply:**
- Prima di lanciare test o build che avviano una JVM, controllare pids.current contro pids.max.
- Per liberare slot, fermare il processo con più thread (il server di workflow ne usa oltre cento) e
  riavviarlo dopo. Contare i thread per processo, non la memoria.
- **Mai** avviare un processo pesante mentre si è già al tetto: il fork fallisce a metà, la shell non
  riesce più nemmeno a partire e il workspace si riavvia portandosi giù tutti i workflow. Il recupero
  richiede di far ripartire l'infrastruttura e poi ogni servizio, poche alla volta.
- Committare il lavoro **prima** di operazioni al limite delle risorse.

## Mitigazione per WildFly nello stack completo
Limitare i processori visibili alla JVM di WildFly con `-XX:ActiveProcessorCount=2` nelle sue
`JAVA_OPTS` prima di avviare l'infrastruttura.

**Why:** con tutti i servizi e KIE attivi lo stack era arrivato a circa 973/1024 thread/processi e
un successivo reset ha lasciato i workflow falliti. Dopo il ripristino con questo limite, lo stack
completo si è attestato a circa 741/1024; è una mitigazione osservata, non una garanzia assoluta.

**How to apply:** dopo ogni reinstallazione di WildFly sotto `/home/runner/services`, aggiungere
il flag a `standalone.conf` prima di avviare KIE; verificare comunque `pids.current` a stack completo.
