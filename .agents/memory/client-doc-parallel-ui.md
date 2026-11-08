---
name: Client Doc (UI parallela)
description: Il Documentale sostituisce il Client nell'avvio generale; Client originale spento e sorgenti intoccabili.
---
Il Documentale sostituisce il Client originale nell'avvio generale e nella preview. `sinergia-client-doc` e `sinergia-client-ui-doc` devono essere sempre avviati. Lasciare `sinergia-client` e `sinergia-client-ui` spenti; non modificarne i sorgenti. Il servizio Documentale mantiene la porta 8086, mentre la UI occupa la porta principale 5000.

**Why:** l'utente ha richiesto esplicitamente questa sostituzione e ha chiarito che l'esclusione del Documentale dalla verifica era un errore: deve rimanere avviato.

**Why:** l'utente ha vietato qualsiasi modifica a sinergia-client e sinergia-client-ui.

**How to apply:** il servizio parte dentro lo script infrastructure (limite 10 workflow) via start-client-doc.sh, il suo fallimento non ferma il workflow. Dopo un ripristino dell'ambiente ~/.m2 può contenere jar vuoti (swagger-ui) per download concorrenti: cancellare la cartella e ricostruire prima di riavviare i workflow Java uno alla volta.

## Ambito delle entità per i dati di collaudo

Nel Documentale, preparare record solo per le entità attualmente flaggate in Admin con
`showInClientCatalog`, pubblicate, accessibili al profilo e **non di tipo cartella**
(`sinergiaFolder` non deve essere true). Lo stesso ambito vale per le entità
visibili nella home e nel menu di creazione del Documentale. Verificare separatamente
la disponibilità dell'azione Salva; non cambiare permessi o flag per ampliare l'elenco.

**Why:** l'utente ha ribadito che le entità da considerare sono soltanto quelle
visibili nel menu Client, oltre ai controlli di pubblicazione e permessi, e ha
precisato che le cartelle devono essere escluse.

**How to apply:** rileggerne la configurazione corrente e il catalogo autorizzato
prima degli inserimenti; non usare come elenco tutte le entità ricercabili o tutte
le definizioni presenti nel database.

## Caricamento delle liste

Fuori dalla Home del Documentale, le liste continuano a caricare gruppi di 10 record con scorrimento progressivo. Solo i tre widget della Home (modificati di recente, workflow e preferiti) usano pagine a pulsanti, con 10 righe iniziali e scelta 10/20/50/100.

**Why:** l'utente ha scelto esplicitamente il caricamento progressivo da 10, poi la paginazione a pulsanti per i widget Home e ha chiesto che il valore iniziale sia 10.

**How to apply:** mantenere separati i comportamenti: scorrimento progressivo fuori dalla Home e paginazione esplicita solo nei widget Home, senza cambiare il Client originale o l'Admin.

Le liste aggregate possono ricevere dal server un blocco per ciascuna entità. Conservare le righe eccedenti per i successivi incrementi visibili, senza scartarle. Se più widget condividono lo scroll, applicare gli incrementi dal buffer dopo la conclusione dell'evento, non durante i suoi listener né in una microtask.

**Why:** un incremento sincrono o in microtask può aumentare l'altezza della pagina prima che il widget successivo rilevi il fondo, impedendogli di caricare altri record.

**How to apply:** collaudare lo stesso scroll con una lista per entità e una aggregata presenti insieme; entrambe devono avanzare di 10 record.

## Conteggi dei tab Home

Ogni tab per entità nella sezione «Modificati di recente» deve mostrare subito il totale che corrisponde ai suoi filtri, senza scaricare le righe della lista per calcolarlo.

**Why:** l'utente ha richiesto il conteggio immediato per ogni tab senza caricare tutti i dati.

**How to apply:** mantenere i conteggi indipendenti dalla pagina o dal blocco di righe attualmente visibile e applicare gli stessi filtri della lista recente.

Il widget «Modificati di recente» non deve mostrare il sottotitolo esplicativo sotto il nome dell'entità.

**Why:** l'utente ha chiesto di togliere la frase che indicava il periodo di 30 giorni.

**How to apply:** lasciare invariati il titolo, i filtri e il conteggio, senza rendere una riga di sottotitolo vuota.

Il nome dell'entità nei tab recenti usa la denominazione plurale del catalogo ed è centrato verticalmente accanto alla relativa icona.

**Why:** l'utente ha chiesto il nome plurale allineato al centro con il logo.

**How to apply:** usare `labelMultilingual` del catalogo (non la label singolare della configurazione completa) e allineare i due elementi nell'intestazione.

## Aggiornamento del widget Workflow

Il widget Home «Workflow / I miei elementi» non deve ricaricare automaticamente la lista a intervalli. Il caricamento iniziale e il pulsante di aggiornamento manuale restano disponibili.

**Why:** l'utente ha chiesto di eliminare il refresh automatico ogni 15 secondi.

**How to apply:** gli intervalli possono aggiornare etichette relative al tempo, ma non devono inviare nuove richieste per aggiornare i dati del widget.
