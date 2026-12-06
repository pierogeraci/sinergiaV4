---
name: Scalabilità della ricerca — analisi
description: Stato di indici e ricerca testuale dell'engine al 06/12/2026 e criteri per scegliere le soluzioni su grandi volumi.
---

Analisi richiesta dall'utente in sola lettura (nessuna modifica eseguita). Punti non ovvi da ricordare:

- Non esiste full-text: la ricerca testuale è un "contiene" via regex non ancorata case-insensitive (e `$expr/$regexMatch` per scalari/date). Nessun indice B-tree la può servire: indicizzare i campi `searchable` accelera solo uguaglianza, intervalli, prefissi e ordinamento, non la casella di ricerca.
- Un text index Mongo cambierebbe il comportamento (parole intere con stemming, non sottostringhe): va concordato con l'utente, non è una ottimizzazione trasparente.
- I dati locali sono troppo pochi (poche centinaia di item) per misurare: ogni scelta va validata con dati sintetici a volume, non con `explain` sull'ambiente corrente.
- Le collection più grandi oggi non sono gli item ma gli eventi di sincronizzazione e lo storico delle definizioni entità: crescono senza scadenza.

**Why:** l'utente vuole un sistema robusto per grandi moli di dati e deve decidere fra più strade; le misure e i volumi attesi non sono ancora noti.

**How to apply:** prima di implementare chiedere volumi attesi e se è ammesso un motore esterno; proporre gli indici come procedura esplicita derivata dalla definizione entità; non presentare gli indici sui campi come soluzione della ricerca testuale.

## Vincoli dichiarati dall'utente (06/12/2026)

- Volumi nell'ordine dei terabyte, fino a 100 utenti contemporanei.
- OpenSearch era già previsto come motore di indicizzazione (nel repository non ce n'è ancora traccia).
- Evoluzione prevista: RAG su modelli LLM. L'utente parla di "GridFS come db vettoriale": GridFS conserva solo file a blocchi e non fa ricerca vettoriale; i vettori vanno in OpenSearch (k-NN), GridFS o uno storage a oggetti resta la sorgente dei file.

Direzione proposta (non ancora approvata né implementata): Mongo fonte di verità, OpenSearch per ricerca/liste/conteggi/vettori, indicizzatore separato alimentato da change stream con reindicizzazione completa, autorizzazioni come filtro sulla chiave policy risolta a query time con ricontrollo sull'engine, nessun ripiego silenzioso sulle regex Mongo se OpenSearch è fermo.

Gli eventi esistenti riguardano solo la configurazione (non gli item) e risultano quasi tutti in stato PENDING: non sono riusabili così come sono per alimentare l'indice.

Precisazioni dell'utente: i terabyte sono soprattutto file allegati; i modelli LLM e di embedding possono essere locali oppure un servizio esterno, a scelta dell'installazione. Conseguenze: i dati strutturati restano piccoli (il problema di Mongo è GridFS, non le pratiche); il fornitore dei modelli va reso configurabile, ma il modello di embedding è legato all'indice (cambiarlo richiede rigenerare tutti i vettori).
