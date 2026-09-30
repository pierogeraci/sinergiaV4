---
name: Campi di configurazione presenti ma non collegati
description: Prima di costruire un aggiramento, verificare se la piattaforma ha già il campo e manca solo il trasporto fino al client.
---

## Rule
Un campo può esistere nella maschera dell'Admin UI, avere etichetta e traduzioni, essere validato, salvato su Mongo e persino già compilato dagli utenti, e **non produrre alcun effetto** perché non viene copiato nel DTO che il motore invia al client. Prima di progettare un aggiramento (codice JS di pre-esecuzione, regole a fasi, parametri nuovi lungo la catena dei microservizi), cercare il nome del campo nel modello di dominio e seguirlo fino al DTO di uscita.

**Why:** la maschera delle azioni espone un campo per la richiesta di conferma da sempre, ma il DTO delle azioni dell'item non lo trasportava. Il campo risultava quindi "inesistente" a chi guardava solo il comportamento dell'applicazione, e la strada intrapresa era molto più costosa della realtà: bastava aggiungere il campo al DTO e alla mappa delle azioni di entità.

**How to apply:** il segnale d'allarme è un campo configurabile il cui effetto non si osserva mai. Verifica rapida: interrogare l'endpoint che serve l'oggetto al client e controllare se la chiave compare nel JSON. Se manca la chiave il problema è il mapping, non la configurazione.

## Trappola all'attivazione
Attivare un campo rimasto inerte **cambia il comportamento dei dati esistenti**. Gli utenti possono averlo compilato nel tempo attribuendogli il significato sbagliato (per esempio un messaggio di esito riuscito scritto in un campo che chiede conferma *prima* di agire): appena il campo diventa attivo, quei valori iniziano a produrre effetti indesiderati. Prima di attivarlo, censire i valori già presenti in tutte le configurazioni e segnalarli all'utente invece di modificarli d'iniziativa.

## Copertura di una conferma
Una richiesta di conferma va applicata a **tutti** i punti da cui l'azione può partire — dettaglio, menu della riga in tabella, selezione multipla — non solo a quello usato per la prova. Se un solo percorso la salta, l'operazione distruttiva resta raggiungibile senza consenso, e la selezione multipla è il caso peggiore perché colpisce più item insieme. Concentrare il controllo in un unico metodo condiviso dal componente.
