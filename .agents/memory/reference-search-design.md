---
name: Ricerca per referenza (weakreference) — vincoli di progetto
description: Cosa sapere prima di implementare una ricerca "pratiche che referenziano istanze trovate per criteri".
---

- I riferimenti in `data.<prop>` (oggetto o array, anche dentro strutturate) hanno `itemId` stringa hex; il resto è uno snapshot che invecchia: cercare per `itemId`, mai sulla copia.
- `entityReferenceListIds` punta quasi sempre a versioni ritirate delle entità: risolvere la destinazione per nome.
- `OR_GROUPED` è un unico gruppo $or globale della query (già usato dal testo libero): un nuovo gruppo di alternative va espresso con `LookupFilterExpression`/lookupRestrictions, non con OR_GROUPED.
- Soluzione proposta all'utente (dicembre 2026): filtro virtuale server-side in due fasi (fase 1 con ACE sull'entità referenziata, tetto esplicito; fase 2 per-entità su tutti i campi weakreference), applicato sia a search sia a count come `sinergiaFolderScope`.

## Comportamento confermato dall'utente
La ricerca per referenza deve funzionare anche senza criteri e deve cercare in tutti i campi di riferimento, senza selettore del campo.

**Why:** l'utente ha scelto esplicitamente «Anche senza criteri» e «Tutti i campi».
**How to apply:** con destinazione selezionata e criteri vuoti cercare i collegamenti a qualsiasi sua istanza autorizzata; non imporre un campo compilato.

**Why:** analisi dati reali: snapshot con campi copiati, riferimenti a versioni chiuse, nessun indice sui campi di riferimento.
**How to apply:** rileggere prima di implementare la ricerca per referenza o filtri simili cross-entità.

## Percorsi dei campi di riferimento (verificati dicembre 2026)
- Un gruppo strutturato è salvato come lista di righe: il riferimento annidato sta in `data.<gruppo>.<figlio>.itemId`. Il percorso puntato di Mongo attraversa sia la lista di righe sia la lista di riferimenti (provato su collection temporanea).
- La ricerca generale legacy e quella di inserimento in cartella cercano i figli strutturati come `data.<figlio>` piatto: non prenderle come modello per i percorsi.
- `itemId` compare anche in campi tecnici (es. `data.favorite`): mai cercare genericamente "qualsiasi itemId" nei dati, solo nei percorsi derivati dalla definizione.
- Sui dati locali tutti i 31 riferimenti esistenti puntano a un'istanza presente nella collection dell'entità indicata; nessun dato strutturato con riferimenti compilati.
- Engine senza context path: login locale su `:8085/public/local-auth/login` (con `/sinergia-engine` risponde 401 vuoto).

## Selezione delle destinazioni (passo 4)
- Oracolo affidabile per collaudare le destinazioni senza criteri: tutte le pagine di `/item/search/paged` sulla stessa entità (id in `data.itemId`, non a livello radice); con criteri, query Mongo ∩ quell'insieme.
- I riferimenti di primo livello possono essere liste di oggetti (`data.paClient[0].itemId`): il percorso puntato li attraversa.
- Dati esistenti: campi dichiarati DOUBLE salvati come stringa (es. `estimatedAmount`) non corrispondono a criteri numerici; non è un difetto della selezione.
- Il nuovo servizio di catalogo/selezione usa l'identità verificata: in prova passare `x-profile-id` esplicito, altrimenti viene scelto il profilo di default.

## Ricerca inversa (passo 5)
- Il servizio di ricerca dell'Engine è `/ws-impl/item/search/paged` (anche conteggi con `countOnly` + `countScope: SEARCH`); `sortOrder` nel corpo dà 500 (DTO senza costruttore vuoto): ometterlo nelle prove.
- Un ramo `OR` legacy si unisce al blocco AND (AND∪OR): nei test non aspettarsi intersezione col testo OR, solo che il vincolo di referenza resti obbligatorio.
- Dati locali utili per collaudo: `project.paClient`→`pae`/`pai`, `contactDetails`→`contactDetail` su 6 entità, `offices`→`office`.

## Volumi (passo 6)
- Il vincolo ripete l'elenco destinazioni per ogni campo di riferimento: la query cresce come destinazioni × campi e si avvicina ai 16 MB di Mongo oltre ~400.000 valori; tempi lineari (~1,5 s a 50.000 destinazioni visibili).
- Scelta: limiti configurabili con rifiuto esplicito (codici `REFERENCE_SEARCH_*`), mai risultati parziali; la UI deve invitare a restringere i criteri. Alternative scartate per ora: `$lookup` con predicato ACL in Mongo, complemento "non nascoste".
- Nei test Maven lanciati in background con `&` dentro un comando che termina, il processo viene ucciso: usare il background tracciato.

**Why:** analisi del passo 3 sui dati e sul salvataggio del Client; collaudo dei passi 4, 5 e 6.
**How to apply:** riusare la mappa unica dei campi per catalogo, ricerca e conteggi; nomi non validi = errore esplicito.
