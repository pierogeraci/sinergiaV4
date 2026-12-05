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

**Why:** analisi del passo 3 sui dati e sul salvataggio del Client.
**How to apply:** riusare la mappa unica dei campi per catalogo, ricerca e conteggi; nomi non validi = errore esplicito.
