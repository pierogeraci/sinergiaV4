---
name: Memoria engine e file grandi
description: heap ridotto dell'engine e file grandi in parallelo; come riconoscere un OOM
---
Con heap 768 MB ogni copia in più di un file grande (fino a 100 MiB) può esaurire la memoria
quando arrivano più upload insieme. Leggere il corpo una sola volta con dimensione nota e
tradurre l'OOM in un errore esplicito (503), mai in un 500 generico.

**Why:** gli OOM si presentano come errori intermittenti della regola e lo stack trace si
perde nei log DEBUG di Mongo.

**How to apply:** per un sospetto OOM controllare `java_heap_errors` con `jcmd <pid> VM.info`;
ogni nuovo percorso che riceve file usa lo stesso helper di lettura del corpo.
