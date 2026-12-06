---
name: Piano indicizzazione e ricerca con OpenSearch
description: Lista dei passi proposta all'utente il 06/12/2026 per ricerca robusta su terabyte di dati e RAG; da eseguire solo un passo alla volta su sua indicazione.
---

Stato: **proposto, non approvato né implementato**. L'utente lancia i passi con un prompt che cita il numero. Eseguire solo il passo indicato, poi fermarsi e riferire.

**Why:** l'utente controlla l'avanzamento passo per passo (stesso metodo del requisito Cartelle) e ha chiesto finora solo analisi.

**How to apply:** rileggere questo file e `search-scalability-analysis.md` all'inizio di ogni passo; se un passo tocca i moduli Client chiedere se modificarli o consegnare un prompt separato.

## Regole fisse dell'architettura

- MongoDB resta la fonte di verità; OpenSearch serve ricerca, filtri, ordinamenti, conteggi e in seguito i vettori.
- Solo l'engine interroga OpenSearch; le interfacce non lo raggiungono mai.
- Backend di ricerca scelto da configurazione esplicita; nessun ripiego automatico su MongoDB se OpenSearch non risponde (errore esplicito).
- Tutti i campi scalari indicizzati, separati per tipo; il flag ricercabile si applica quando si costruisce la query, usando solo i campi visibili al profilo.
- Autorizzazioni: nell'indice la chiave policy, il flag senza workflow e i profili di condivisione; chiavi visibili risolte a ogni ricerca; le righe della pagina si ricaricano da MongoDB e si ricontrollano; non risolvibile = negato.
- Un indice per tenant dietro alias versionato; tenant sempre esplicito.
- Semantica dei filtri esistente invariata (unione legacy AND/OR, gruppi OR obbligatori, vincoli obbligatori, restrizioni lookup).
- Indicizzatore come servizio separato dall'engine (memoria dell'engine limitata sui file grandi).
- Modello di embedding legato alla versione dell'indice vettoriale; fornitore dei modelli configurabile (locale o esterno) con interfaccia compatibile OpenAI.

## Passi

0. Dati sintetici a volume e misure di riferimento — script infra — media.
1. Installazione OpenSearch (ambiente di sviluppo e Rocky), utente di servizio, TLS, configurazione — infra — media.
2. Contratto dell'indice: alias, mappature per tipo, analizzatore italiano e sottostringa, campi autorizzativi — infra, wiki — media.
3. Nuovo servizio indicizzatore: documento di ricerca costruito dalla definizione entità — nuovo modulo, infra — alta.
4. Allineamento continuo da change stream con punto di ripresa, cancellazioni, tag, nomi file — indicizzatore — alta.
5. Reindicizzazione completa/per entità, riconciliazione, stato; avvio alla pubblicazione entità — indicizzatore, engine — media.
6. Engine: porta di ricerca e adattatore OpenSearch, traduzione dei filtri, interruttore di configurazione — engine — alta.
7. Modalità ombra: confronto risultati e conteggi fra i due backend — engine — media.
8. Autorizzazioni come filtro con ricontrollo — engine — alta (rischio maggiore).
9. Conteggi con tetto e paginazione a cursore lungo la catena — engine, entity, core, client, client-doc — media.
10. Filtri virtuali su OpenSearch: referenza, tag, asset, ambito cartelle — engine — alta.
11. Interfacce: paginazione, conteggi con tetto, errore di ricerca non disponibile; Admin: stato e comando di reindicizzazione — client UI, client UI doc, admin UI — media.
12. Attivazione per installazione e ritiro della modalità ombra — engine, infra — bassa.
13. MongoDB: indici mirati, limiti e timeout, pulizia eventi — engine, infra — media.
14. File su storage a oggetti: adattatore dietro la porta file, doppia lettura, migrazione verificata — engine, infra — alta.
15. Estrazione testo dai file (Tika, OCR) in coda riprendibile e ricerca nel contenuto — indicizzatore, engine — alta.
16. Frammenti, embedding e indice vettoriale con fornitore configurabile — indicizzatore, infra — alta.
17. RAG: ricerca ibrida filtrata, chiamata al modello, citazioni, interfaccia — engine o servizio nuovo, client UI — alta.
18. Documentazione wiki e pacchetto di aggiornamento Rocky — wiki, infra — media (trasversale a ogni passo).

## Semplificazioni dopo la precisazione «nessuna installazione cliente»

Raccomandazione confermata su OpenSearch (divario con mongot ridotto: restano maturità, alta disponibilità nativa, isolamento). Proposto all'utente: passo 7 ridotto a test di equivalenza automatici in sviluppo; passo 12 quasi assorbito (un solo percorso di ricerca, il vecchio va rimosso e non tenuto come alternativa); passo 14 senza doppia lettura né migrazione; contratti di paginazione sostituiti senza retrocompatibilità; tipi dei dati corretti alla fonte; MongoDB portato da subito all'ultima versione supportata. Da verificare al passo 1 se OpenSearch può girare nell'ambiente di sviluppo (limite di processi).
