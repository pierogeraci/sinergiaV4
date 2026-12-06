---
name: Piano archiviazione dei file
description: Passi F0–F13 consegnati all'utente il 06/12/2026 per anagrafica file e archivi intercambiabili (GridFS, filesystem, S3 sospeso); eseguire un passo alla volta su sua indicazione.
---

Stato: **proposto, nulla implementato**. L'utente avvia i passi con un prompt che cita il codice del passo (es. «passo F3»). Eseguire solo quel passo, poi fermarsi e riferire. Sostituisce il passo 14 del piano di ricerca.

**Why:** l'utente controlla l'avanzamento passo per passo e ha chiesto finora solo analisi.

**How to apply:** all'inizio di ogni passo rileggere questo file e `file-storage-analysis.md`, poi verificare sul codice che le premesse siano ancora vere. Se il passo tocca `sinergia-client` o `sinergia-client-doc`, chiedere prima se modificarli o consegnare un prompt separato.

## Regole fisse

- Anagrafica dei file = collection propria in MongoDB con schema esplicito, indipendente da GridFS; è l'unica fonte per ricerca, versioni, stato, autorizzazioni.
- Contenuto dietro una porta neutra (scrivi, leggi, elimina, verifica esistenza); nessun tipo GridFS o query Mongo fuori dagli adattatori.
- Identificativi dei file invariati; ogni scheda registra archivio e posizione del contenuto.
- Archivio scelto da configurazione esplicita per installazione; archivio non configurato o non disponibile = errore esplicito, mai ripiego silenzioso su un altro archivio.
- Oggetti immutabili; prima il contenuto poi la scheda; impronta SHA-256; cancellazione logica poi fisica differita; pulizia orfani.
- Flussi, mai file interi in memoria; limite di dimensione dichiarato.
- Tenant sempre esplicito; accesso al contenuto solo attraverso l'engine.
- Nessun DDL o indice creato implicitamente all'avvio: script in `sinergia-infra`.
- Stessa batteria di test di contratto su tutti gli adattatori.
- Modulo S3: va creato ma resta non attivo finché l'utente non ha scelto un prodotto compatibile S3 (MinIO open source non più mantenuto). Non implementare F9 senza sua indicazione esplicita.
- Documentazione solo in `sinergia-wiki`, Markdown e HTML rigenerato.

## Passi

- F0 Rilevazione dei flussi dei file in tutti i servizi e test che fissano il comportamento attuale — engine (lettura degli altri) — media.
- F1 Contratto: schema dell'anagrafica, porta del contenuto, formato chiavi, stati, chiavi di configurazione; da far approvare — wiki — bassa.
- F2 Anagrafica dei file: collection, accesso ai dati, script indici — engine, infra — media.
- F3 Porta neutra e adattatore GridFS; i servizi dell'engine passano ad anagrafica + porta — engine — alta.
- F4 Conversione ripetibile e verificata dei file esistenti (crea le schede, non tocca il contenuto) — infra, engine — media.
- F5 Flussi nell'engine: caricamento, scaricamento, zip, miniature, acquisizione esterna, SDK delle regole; limite di dimensione — engine — alta.
- F6 Flussi lungo la catena dei servizi — entity, core, client, client-doc, client-api — alta (elenco da confermare con F0).
- F7 Adattatore filesystem Linux: scrittura atomica, cartelle distribuite, permessi e SELinux su Rocky — engine, infra — media.
- F8 Modulo S3 predisposto: struttura, configurazione, adattatore dietro la porta non attivo; selezionarlo dà errore esplicito — engine — bassa.
- F9 SOSPESO: scelta del prodotto compatibile S3 (analisi e prova) e completamento dell'adattatore — engine, infra — media.
- F10 Integrità: verifica periodica delle impronte, pulizia orfani, cancellazione fisica differita, rapporto — engine — media.
- F11 Spostamento dei file fra archivi, riprendibile e verificato — engine, infra — media.
- F12 Stato dell'archivio in Admin, backup e ripristino coordinati, pacchetto Rocky — admin UI, infra — media.
- F13 Documentazione wiki — wiki — bassa (trasversale a ogni passo).

Ordine consigliato: F0, F1, F2, F3, F4 prima della messa in produzione dell'installazione in collaudo; poi F5, F6, F7, F8, F10, F11, F12; F9 quando l'utente lo sblocca.
