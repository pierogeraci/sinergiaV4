---
name: Archiviazione dei file — analisi
description: Stato dello storage file dell'engine al 06/12/2026 e direzione proposta (GridFS, S3 compatibile, filesystem); nulla implementato.
---

Analisi in sola lettura chiesta dall'utente. Punti non ovvi:

- Oggi esiste solo GridFS. La porta dei file non è sostituibile così com'è: espone tipi GridFS e query Mongo ai servizi, e i dati di business del file (pratica, versione, cancellazione logica, miniatura) vivono nei metadati GridFS. Prima di qualsiasi secondo archivio va separato il catalogo dei file dal contenuto binario.
- Il contenuto viene caricato interamente in memoria in più punti (caricamento, zip multi-file, SDK delle regole, acquisizione esterna): il passaggio a flussi è parte del lavoro, non un extra.
- MinIO Community non è più una scelta sicura: il repository open source è stato archiviato nell'aprile 2026 e l'edizione gratuita successiva non ammette l'uso in produzione (verificato sul web il 06/12/2026). Proporre il contratto «compatibile S3», non il prodotto MinIO.

Direzione proposta (non approvata): catalogo file in Mongo + porta neutra per il contenuto con tre adattatori (GridFS, S3 compatibile, filesystem), scelta per installazione, tipo di archivio registrato su ogni file, oggetti immutabili con impronta, stessa batteria di test di contratto sui tre adattatori.

**Why:** l'utente vuole poter scegliere l'archivio per installazione, anche il filesystem Linux, con terabyte di allegati.

**How to apply:** sostituisce il passo 14 del piano OpenSearch con sotto-passi (catalogo e porta neutra, flussi lungo la catena, tre adattatori, integrità e pulizia orfani); eseguire solo su indicazione dell'utente.

## Vincolo aggiunto dall'utente (06/12/2026)

Un'installazione già fatta su GridFS deve poter ricevere la modifica **senza alcun cambiamento ai dati salvati**. Risposta data: possibile se posto come requisito; il catalogo resta la collection dei file GridFS esistente, letta così com'è; i campi nuovi (tipo di archivio, impronta) sono facoltativi e la loro assenza significa «GridFS, impronta non calcolata»; identificativi dei file invariati; nessuno script di migrazione obbligatorio. Non introdurre quindi una collection di catalogo separata che richieda di travasare i dati esistenti, e conservare le anomalie note dei dati legacy (versione come testo, allegati senza pratica collegata).
