Regole fisse
L'anagrafica dei file è un elenco proprio di Sinergia in MongoDB, indipendente da GridFS.
Il contenuto sta dietro un contratto unico: scrivi, leggi, elimina, verifica.
Gli identificativi dei file non cambiano. Ogni scheda registra archivio e posizione.
L'archivio si sceglie in configurazione per installazione. Archivio non disponibile = errore esplicito, mai ripiego su un altro.
File mai sovrascritti; prima il contenuto, poi la scheda; impronta SHA-256.
Cancellazione prima logica, poi fisica differita; pulizia dei contenuti orfani.
Lettura e scrittura a flusso, con limite di dimensione dichiarato.
Tenant sempre esplicito; accesso al contenuto solo attraverso l'engine.
Nessun indice creato in automatico all'avvio: script in sinergia-infra.
Stessa batteria di test su tutti gli archivi.
Documentazione solo in sinergia-wiki.
Passi
#	Cosa si fa	Servizi	Complessità
F0	Rilevazione di come i file viaggiano fra tutti i servizi; test che fissano il comportamento attuale	sinergia-engine (lettura degli altri)	Media
F1	Contratto scritto: struttura dell'anagrafica, operazioni sul contenuto, stati, configurazione. Da approvare	sinergia-wiki	Bassa
F2	Anagrafica dei file e script degli indici	sinergia-engine, sinergia-infra	Media
F3	Contratto del contenuto e archivio GridFS; i servizi dell'engine smettono di dipendere da GridFS	sinergia-engine	Alta
F4	Conversione dei file esistenti: crea le schede, non tocca il contenuto; ripetibile, con rapporto e verifica	sinergia-infra, sinergia-engine	Media
F5	Flussi nell'engine: caricamento, scaricamento, zip, miniature, acquisizione esterna, regole	sinergia-engine	Alta
F6	Flussi lungo la catena dei servizi	sinergia-entity, sinergia-core, sinergia-client, sinergia-client-doc, sinergia-client-api	Alta
F7	Archivio filesystem Linux: scrittura atomica, cartelle distribuite, permessi e SELinux su Rocky	sinergia-engine, sinergia-infra	Media
F8	Modulo S3 predisposto: struttura e configurazione pronte, non attivo; selezionarlo dà un errore esplicito	sinergia-engine	Bassa
F9	Sospeso. Scelta del prodotto compatibile S3 con prova a volume, completamento del modulo	sinergia-engine, sinergia-infra	Media
F10	Integrità: verifica periodica delle impronte, pulizia orfani, cancellazione fisica differita	sinergia-engine	Media
F11	Spostamento dei file da un archivio all'altro, riprendibile e verificato	sinergia-engine, sinergia-infra	Media
F12	Stato dell'archivio in Admin, backup e ripristino coordinati, pacchetto di aggiornamento Rocky	sinergia-admin-ui, sinergia-infra	Media
F13	Documentazione	sinergia-wiki	Bassa
Ordine consigliato

Prima della messa in produzione dell'installazione in collaudo: F0, F1, F2, F3, F4.
Poi: F5, F6, F7, F8, F10, F11, F12.
F9 quando avrai deciso di approfondire il prodotto S3.
F13 accompagna ogni passo.
L'elenco dei servizi di F6 è una stima: lo conferma il passo F0.

Prompt di avvio
Copia il testo e sostituisci <N> con il codice del passo.

Riprendi il piano di archiviazione dei file di Sinergia.
Prima di tutto rileggi nella memoria di progetto:
- .agents/memory/file-storage-plan.md
- .agents/memory/file-storage-analysis.md
- .agents/memory/product-stage.md
Esegui SOLO il passo F<N>. Non anticipare i passi successivi.
Regole:
1. Rispondi sempre in italiano.
2. Prima di modificare, verifica sul codice che le premesse del piano
   siano ancora vere; se non lo sono, fermati e dimmelo.
3. Rispetta le regole fisse scritte nel piano.
4. Se il passo tocca sinergia-client o sinergia-client-doc, chiedimi
   prima se modificarli o se preferisco un prompt separato.
5. Il passo F9 (prodotto compatibile S3) resta sospeso finché non te
   lo chiedo espressamente.
6. Niente indici o strutture create in automatico all'avvio: script
   in sinergia-infra.
7. Scrivi i test del passo e verificali; non dichiarare concluso un
   passo non verificato.
8. Aggiorna la documentazione in sinergia-wiki e rigenera l'HTML con
   python3 docs/wiki-riscrittura/verifica-wiki.py --package
9. A fine passo fermati e riferisci: cosa è stato fatto, cosa è stato
   verificato, cosa resta aperto, qual è il passo successivo.
10. Aggiorna la memoria di progetto con le decisioni durevoli.