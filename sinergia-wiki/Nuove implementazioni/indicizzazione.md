Passi
Complessità: Bassa = poche ore, Media = 1–3 giorni, Alta = oltre 3 giorni o rischio funzionale elevato. Sono stime, non misure.

Fase A — Fondamenta
#	Cosa si fa	Servizi	Complessità
0	Generatore di dati sintetici a volume e misure di riferimento (lista, filtro, ricerca testuale, cartelle, referenze)	script in sinergia-infra	Media
1	Installazione di OpenSearch in sviluppo e su Rocky: utente di servizio, TLS, rete chiusa, configurazione per ambiente	sinergia-infra	Media
2	Contratto dell'indice: alias con versione, un indice per tenant, campi separati per tipo, analizzatore italiano più sottostringa, campi autorizzativi	sinergia-infra, sinergia-wiki	Media
3	Nuovo servizio indicizzatore: costruisce il documento di ricerca dalla definizione dell'entità	nuovo modulo sinergia-indexer, sinergia-infra	Alta
4	Allineamento continuo da MongoDB (change stream) con punto di ripresa; cancellazioni, tag, nomi dei file	sinergia-indexer	Alta
5	Reindicizzazione completa e per entità, controllo di allineamento, stato di avanzamento; avvio alla pubblicazione dell'entità quando serve	sinergia-indexer, sinergia-engine	Media
Fase B — Ricerca
#	Cosa si fa	Servizi	Complessità
6	Engine: collegamento a OpenSearch e traduzione dei filtri attuali, con la stessa semantica; backend scelto da configurazione	sinergia-engine	Alta
7	Modalità ombra: le due ricerche girano insieme e le differenze vengono registrate	sinergia-engine	Media
8	Autorizzazioni come filtro nella query, con ricontrollo delle righe restituite	sinergia-engine	Alta (rischio maggiore)
9	Conteggi con tetto e paginazione a cursore lungo tutta la catena	sinergia-engine, sinergia-entity, sinergia-core, sinergia-client, sinergia-client-doc	Media
10	Filtri speciali su OpenSearch: ricerca per referenza, tag, asset, ambito cartelle	sinergia-engine	Alta
11	Interfacce: paginazione, "oltre 10.000", messaggio di ricerca non disponibile; Admin: stato e comando di reindicizzazione	sinergia-client-ui, sinergia-client-ui-doc, sinergia-admin-ui	Media
12	Attivazione per installazione e ritiro della modalità ombra	sinergia-engine, sinergia-infra	Bassa

Ordine e dipendenze
0 → 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11 → 12.
13 e 14 sono indipendenti e possono partire in qualsiasi momento.
15 richiede 5 e conviene dopo 14. 16 richiede 15. 17 richiede 16 e 8.
Il risultato utile minimo (ricerca veloce sulle pratiche) si ottiene al passo 12.
Rischi da tenere presenti
Il passo 8 cambia il punto in cui si decide chi vede cosa: va chiuso solo con la modalità ombra senza differenze.
In questo ambiente di sviluppo c'è un limite di processi: OpenSearch e l'indicizzatore potrebbero non stare accesi insieme a tutti gli altri servizi. I collaudi andranno fatti spegnendo quelli non necessari.
Passi 14–17: i tempi dipendono dal volume reale dei file e dalla quota di scansioni.
Prompt da usare
Copia questo testo e sostituisci N con il numero del passo. Le righe fra parentesi quadre sono facoltative.

Esegui il passo N del piano «Indicizzazione e ricerca con OpenSearch».
Prima di iniziare:
- Rileggi nelle note di progetto il piano OpenSearch a passi e l'analisi di
  scalabilità della ricerca, e rispetta le regole fisse dell'architettura.
- Verifica che i passi da cui dipende il passo N siano già presenti nel codice;
  se mancano, fermati e dimmelo.
- Dimmi in poche righe cosa farai e quali servizi toccherai, poi procedi senza
  aspettare conferma, salvo decisioni che cambiano il comportamento per l'utente.
Vincoli:
- Esegui solo il passo N. Non anticipare passi successivi.
- MongoDB resta la fonte di verità. Solo l'engine interroga OpenSearch.
- Nessun ripiego automatico su MongoDB se OpenSearch non risponde: errore esplicito.
- Autorizzazioni: mai meno restrittive di oggi; ciò che non si risolve è negato.
- Non cambiare la semantica dei filtri di ricerca esistenti.
- Tenant sempre esplicito; nessuna creazione implicita di indici o strutture
  all'avvio senza procedura dichiarata.
- Non sostituire i JAR in esecuzione: build di verifica in cartella separata.
- Moduli Client (sinergia-client, sinergia-client-doc, sinergia-client-ui,
  sinergia-client-ui-doc): [modificali direttamente | dammi un prompt separato].
- [Vincoli specifici di questo passo: ...]
Verifica e consegna:
- Scrivi i test automatici del passo ed eseguili; riporta numeri e esito.
- Collauda sul sistema avviato quando il passo ha effetti visibili.
- Aggiorna la wiki in Markdown e HTML con lo script di verifica.
- Chiudi con: cosa è stato fatto, cosa è stato verificato e come, limiti noti,
  e cosa serve per il passo successivo. Poi fermati.
Per un passo di sola analisi, aggiungi in testa: Analizza senza modificare il codice.