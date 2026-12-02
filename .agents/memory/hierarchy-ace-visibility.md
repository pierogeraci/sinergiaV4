---
name: Autorizzazioni e visibilità nell'albero a cartelle (Fase 7)
description: Distinguere la scomparsa di un nodo dal controllo ACL reale, soprattutto senza workflow; identità e autorizzazione del breadcrumb.
---

# Autorizzazioni e visibilità nell'albero a cartelle (Fase 7)

## Regola
La gerarchia è un indice di navigazione, non una concessione di accesso. L'accesso a un item non
autorizza a leggere titoli o identità dei suoi antenati.

**Why:** la ricerca generale conserva un bypass storico per gli item senza workflow. Il vecchio
collaudo con un nodo eliminato logicamente dimostrava soltanto la gestione di un risultato mancante,
non il diniego di una policy: le due prove non sono equivalenti. Inoltre un endpoint sotto
`/ws-impl` può essere pubblico tramite i proxy UI; gli header e i default admin locali non provano
l'identità del chiamante.

**How to apply:** verificare JWT, proprietà del profilo e ambito tenant prima di calcolare il
breadcrumb, poi verificare ogni nodo con policy correnti o condivisione esplicita anche senza
workflow. Se manca un antenato, non ricostruire né indovinare i titoli omessi e non presentare come
adiacenti nodi separati da un buco. Provare dinieghi ACL reali, identità falsificate e cambio di
profilo, non soltanto cancellazioni logiche.

La correzione del breadcrumb non autorizza una riscrittura globale della ricerca: children,
subtree e ricerca generale conservano la loro semantica preesistente, compreso il caso senza
workflow. Non descriverli come protetti in modo equivalente senza un collaudo specifico.

**Nota paginazione (già nota, solo documentata esplicitamente ora):** il post-filtro ACE avviene
dopo la paginazione Mongo, quindi `pageSize` conta i documenti letti dal DB, non i risultati
restituiti al chiamante: una pagina può tornare più corta (anche vuota) senza essere l'ultima. Vale
per `getChildren`/`getSubtree` esattamente come per la ricerca generale (vedi
general-search-filter-table.md).

Le query raw restano riservate ai controlli interni d'integrità: non devono diventare un canale
alternativo per leggere dal Client nodi esclusi dalle autorizzazioni.

## Sola lettura sulla cartella non si propaga ai contenuti (verificato nel codice, non ancora implementato)
I permessi di un item (campi, azioni, flag) e il salvataggio di un item esistente non consultano mai il padre: solo la creazione controlla `addable` sul padre. Un utente in sola lettura sulla cartella può quindi avere la form in modifica su un item contenuto, se la policy dell'item lo consente.
**Why:** l'utente vuole sola lettura anche sugli item dentro la cartella; la regola "nessuna autorizzazione dedotta dagli antenati" andrebbe cambiata esplicitamente.
**How to apply:** il punto di intervento è il calcolo dei permessi effettivi in ItemService (refreshPermissionsFromLatestEntity), più un blocco server-side nel salvataggio di item esistenti; il front-end segue i permessi ricevuti.
