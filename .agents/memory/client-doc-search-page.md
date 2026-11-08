---
name: Pagina Ricerca e breadcrumb Documentale
description: Ricerca come pagina dedicata (/search) con breadcrumb Home>Ricerca>Risultati>istanza nel client-ui-doc.
---
La voce Ricerca apre la rotta `search`, non più il dialogo; i risultati usano la rotta esistente `search-results`. Il breadcrumb è calcolato dall'URL (SinergiaBreadcrumbService) e l'istanza prende il titolo dal widget item. Campi di entità: solo `searchable==='1'`, esclusi asset/structure/contenuti e campi correlati; riferimenti filtrati con `<prop>.itemId`.

**Why:** richiesta utente con mockup; Client originale intoccabile.

Il breadcrumb deve sostituire la barra secondaria Home/Ricerca, non aggiungere una terza riga di navigazione. La navigazione principale resta nella testata.

**Why:** l'utente ha indicato la barra secondaria e chiesto che lì ci fosse un breadcrumb.

**How to apply:** mantenere un solo breadcrumb sotto la testata, senza ripristinare il menu secondario duplicato.

**How to apply:** filtri riferimento/data non ancora verificati con dati reali (entità di test senza istanze). Dopo un ripristino, infrastructure-start.sh e serve-ui.js possono perdere il supporto `client-doc`: ripristinarli da git (95098ca).

## Risultati di Ricerca a schede

La ricerca dedicata mostra una scheda per ogni entità ricercabile quando è selezionato «Tutte le entità»; con un'entità selezionata mostra solo la relativa scheda. Ogni scheda conserva tutti gli altri filtri della ricerca, mostra il totale con una richiesta count-only e usa la paginazione a pulsanti da 10 record iniziali. Le righe scorrono separatamente dalla barra di paginazione, che deve restare visibile sopra il footer anche su schermi bassi e mobile. Non applicare automaticamente il filtro Home «modificato dall'utente autenticato negli ultimi 30 giorni».

**Why:** l'utente ha chiesto la stessa presentazione a schede della Home, mantenendo i filtri della ricerca e senza il vincolo recente/utente; ha segnalato righe e paginatore irraggiungibili sotto il footer e richiesto la barra del mockup.

**How to apply:** isolare questo comportamento dai risultati della ricerca globale; riusare solo il layout, i conteggi e la paginazione Home, non i suoi filtri fissi.

## Ciclo di vita delle tabelle nei tab

Cambiare entità deve reinizializzare completamente la tabella, comprese configurazione, sottoscrizioni e query; non basta cambiare il nome passato alla stessa istanza.

**Why:** il cambio tab poteva aggiornare l'etichetta mantenendo le righe e la configurazione dell'entità precedente, senza inviare una nuova richiesta.

**How to apply:** mantenere istanze distinte per tab oppure un cambio entità che ricrei tutto lo stato; nel collaudo confrontare gli identificativi delle righe con la risposta API anche tornando a un tab già visitato.

## Conteggi e paginazione con ACL

Il conteggio di ogni scheda deve riusare l'espansione dei filtri della lista (testo libero, campi, TAG/ASSET e ambito Item) e lo stesso post-filtro di policy. Il motore pagina i candidati Mongo prima di applicare le ACL, quindi una richiesta da 10 può restituire meno di 10 righe visibili anche se esistono altri risultati: il Client deve accumulare pagine candidate fino a riempire la pagina visibile o raggiungere il totale autorizzato.

**Why:** la verifica autenticata ha trovato conteggi rifiutati per filtri di Ricerca e pagine da 10 candidate con solo 8 righe autorizzate; considerare una risposta corta come fine nascondeva risultati successivi.

**How to apply:** quando si cambia conteggio o paginazione, confrontare count-only e pagine reali con le stesse ACL e filtri, inclusi gli ambiti di ricerca non `NORMAL`.
## Totali dei tab: due liste, due conteggi

I conteggi "solo totale" dichiarano sempre l'ambito: `RECENT` per "Modificati di recente da me" (validazione rigida utente+30 giorni), `SEARCH` per i risultati della ricerca (filtri del chiamante, stessa espansione testo/tag/asset della ricerca, stesso filtro policy/ACE).

**Why:** l'utente ha chiarito che sono due liste diverse; il vecchio conteggio unico rifiutava i filtri della ricerca e i tab restavano senza totale.

**How to apply:** non riusare il conteggio recente per altre liste; il totale di ricerca deve passare dallo stesso costruttore di query dei risultati, così non divergono. Nei dati di prova locali i due totali coincidono perché tutti i record sono stati modificati di recente dallo stesso utente.
