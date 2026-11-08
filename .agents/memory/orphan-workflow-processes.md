---
name: Processi rimasti attivi dopo la ripresa dei workflow
description: Come riconoscere processi applicativi orfani che rendono inaffidabili log e verifica dei servizi.
---

Dopo una ripresa dell'ambiente, i workflow possono avviare nuove istanze mentre
le vecchie JVM o i server UI continuano a occupare le porte.

**Why:** tutti i nuovi avvii fallivano per porte occupate, ma le richieste HTTP
raggiungevano i vecchi processi. Inoltre i nuovi build sostituivano i JAR usati
dalle vecchie JVM, rendendo le risposte non affidabili.

**How to apply:** correlare porta, PID, directory di lavoro e processo proprietario
prima di diagnosticare il codice. Fermare soltanto le istanze applicative duplicate
identificate, poi riavviare i workflow esistenti; non coinvolgere i processi database.

Per fermare un server UI temporaneo non usare `pkill -f "serve-ui.js admin|client"`: la
riga di comando è identica a quella dei server reali (4200/5000), distinti solo da
SINERGIA_UI_PORT nell'ambiente. Selezionare i PID leggendo /proc/<pid>/environ.

