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
