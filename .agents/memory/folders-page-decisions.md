---
name: Pagina Cartelle del Documentale — decisioni dell'utente
description: Scelte approvate per la pagina Cartelle di sinergia-client-ui-doc (mockup cartelle): servizi ammessi, conteggi, visibilità, funzioni incluse/escluse.
---

- Si interviene solo su `sinergia-client-doc` e `sinergia-client-ui-doc`; tutti gli altri servizi
  non vanno toccati. Home, Ricerca, Risultati ed Edit restano intatti.
- Radici: tutte le entità cartella visibili nel catalogo Client del profilo.
- Sottocartelle di entità nascoste nel Client: si mostrano comunque (il filtro vale solo per le radici).
- Conteggi nei nodi: figli diretti esatti, non totali ricorsivi.
- Contenuto: tabelle semplici per entità (niente scelta colonne/export).
- Incluse: conteggi, Nuova cartella/sottocartella, Inserimento documento, tab Storia,
  Cancella cartella vuota, ricerca su tutte le cartelle, Inserisci istanza esistente e Togli.
- Escluse: metadati ereditati, struttura automatica di sottocartelle, CUP, funzioni del mockup
  dentro Home/Ricerca/scheda item.

**Why:** scelte esplicite dell'utente (21/11/2026) dopo il confronto fra mockup e modello Sinergia.

**How to apply:** "Inserisci" e "Togli" usano lo spostamento del core: un item ha un solo padre,
quindi inserire significa spostarlo dalla cartella precedente e togliere significa portarlo alla
radice; la UI deve dirlo. L'utente procede passo per passo: implementare un passo alla volta.

## Radici paginate (rootsAll)
Il core non espone un conteggio e filtra radici e ACE dopo la paginazione: una pagina può essere
vuota con altre dopo. La fine si deduce da due pagine vuote consecutive; `truncated` è vero se
l'ultima pagina consentita contiene ancora radici. Una cartella oltre un buco più largo non si trova.
**Why:** l'utente ha escluso modifiche al core, quindi non si può avere un totale esatto.
**How to apply:** la UI deve avvisare quando `truncated` è vero, mai presentare l'elenco come completo.

## Figli, spostamento e cancellazione (client-doc)
Il core non espone la cancellazione gerarchica: la cartella vuota si cancella eseguendo la sua unica
azione `actionType=ELIMINA` presente in `actions` dell'item (già filtrata per profilo), passando l'item
intero come corpo e `containerId` vuoto se assente; successo = `deleted:true` nella risposta.
Il controllo "vuota" del client-doc usa conteggi filtrati per ACE: la garanzia vera è il blocco del motore.
Spostamento = endpoint core esistente; assenza di newParentId = radice.
**Why:** servizi diversi da client-doc/client-ui-doc non vanno toccati.
**How to apply:** nessuna azione Elimina o più d'una → 409; mai scegliere a caso fra azioni ambigue.

## Ricerca cartelle (searchFolders)
Cerca `data.title` CONTAINS sulle entità cartella del catalogo Client ∪ catalogo ricercabili.
Mostra solo cartelle raggiungibili nell'albero: percorso completo (breadcrumb = antenati + sé, stessi id)
e radice di un'entità visibile nel Client. `sinergiaAncestors` arriva come hex (ToStringSerializer).
**Why:** il breadcrumb del motore è parziale per ACE; un risultato non navigabile nell'albero confonderebbe.
**How to apply:** cartelle di entità né visibili né ricercabili non sono trovabili: limite noto.
