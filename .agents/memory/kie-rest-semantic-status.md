---
name: Esiti semantici KIE REST
description: KIE può restituire HTTP 200 anche quando il container non esiste o un'operazione fallisce.
---

Non usare il solo status HTTP come prova di deploy o per decidere se un
container KIE esiste. Verificare sempre il corpo della risposta.

**Why:** KIE Server 7.74.1 può rispondere HTTP 200 con `type: FAILURE`
per un container inesistente. Una logica che crea il container soltanto
dopo un HTTP 404 non funziona su un server nuovo.

**How to apply:** cercare il container nel catalogo ottenuto con esito
SUCCESS; se assente crearlo, quindi rileggere stato STARTED e coordinate
Maven. Per una prova funzionale avviare il processo e rileggere l'istanza,
controllando ID, process ID, container e stato. Non ignorare genericamente
FAILURE per aggirare la risposta del container mancante.