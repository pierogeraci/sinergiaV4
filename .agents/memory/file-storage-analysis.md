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

## Precisazione dell'utente e raccomandazione finale (06/12/2026)

L'installazione esistente è **in collaudo**, non in produzione: l'utente chiede la soluzione più robusta nel tempo, non quella a zero modifiche sui dati. L'ipotesi «riusare la collection dei file GridFS come catalogo» è quindi stata scartata.

Raccomandazione data (in attesa di conferma): catalogo dei file come collection propria con schema esplicito, indipendente da GridFS; contenuto dietro porta neutra; identificativi dei file invariati; conversione una tantum, ripetibile e verificata, dei file di collaudo (crea le schede, non tocca il contenuto); archivio di riferimento per la produzione = compatibile S3, filesystem come seconda scelta supportata, GridFS solo per sviluppo e installazioni minime. Nessun prodotto S3 è stato provato: la scelta del prodotto va fatta con una prova.
