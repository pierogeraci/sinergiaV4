---
name: Ordine delle colonne di tabella
description: Da dove deriva oggi l'ordine delle colonne nel Client e quale soluzione è stata proposta (dicembre 2026) per ordinarle dall'Admin.
---

Oggi l'ordine delle colonne non è configurabile: deriva dalla posizione della property
nell'array embedded dell'entità, seguita da audit e Cartelle. La modifica di una
property la rimuove e la riaccoda, quindi la sua colonna finisce in fondo.
Il Client segue l'ordine di entityComponentList (EntityComponent.order), non tableConfig.order.
EntityComponent.order governa anche altri elenchi (filtri, dettaglio Cartelle); la form usa formConfig.order.

Proposta d'analisi (non ancora approvata): lista ordinata di nomi a livello di entità,
normalizzata dal server, trasmessa come ordine esplicito di tabella e applicata solo alle colonne.

**Why:** gli id delle property cambiano a ogni modifica, l'array non è stabile e
riordinare il payload cambierebbe anche la form «Dettagli» delle entità senza layout.

**How to apply:** non usare la posizione nell'array né un numero per property; seguire le
rinomine come per il campo Apri; omissione nel PUT = conserva l'ordine.

Contratto engine (passo 1, 05/12/2026): `tableColumnOrder` = lista di nomi; null in richiesta
conserva, [] torna all'ordine naturale (salvato come null). Normalizzata, mai respinta: esclusi
Apri, Cartelle, nomi ignoti/non colonna/figli di strutture. Audit ammessi anche con flag spento
(posizione conservata). Non elencate = in coda all'applicazione. Copiata dal tipo base solo alla
creazione; rinomina proprietà la segue.

**Why:** un nome superato non deve bloccare il salvataggio; il toggle audit non deve perdere la posizione.

**How to apply:** chi applica l'ordine (sync) mette le colonne non elencate in coda nell'ordine naturale.

Servizio entità (passo 3): l'ordine scelto va solo nell'ordine della config di tabella (elencate 1..n,
le altre ordine naturale + n); l'ordine del componente resta naturale. Nessuna colonna salvata: le
config vengono ricreate a ogni sync. Il Client oggi ignora quel valore (segue l'ordine della lista
componenti): finché non ordina per `order` della config tabella, nulla cambia a video.

**Why:** l'ordine del componente governa anche filtri, form e dettaglio Cartelle.

Decisioni dell'utente (04/12/2026): lookup = stesso ordine delle liste, saltando le colonne
non attive in lookup (nessun ordinamento separato); con tipo base ogni entità ha il proprio
ordine (colonne ereditate nuove in fondo); form entità ridisegnata con font DM Sans del mockup.
L'utente indica lui quali passi del piano eseguire e quando.

**Why:** l'utente ha scelto esplicitamente queste opzioni e vuole controllare l'esecuzione.

**How to apply:** eseguire solo il passo indicato; non anticipare i successivi.

Nella proposta grafica l'utente ha chiesto di togliere l'anteprima della tabella
e ha richiamato l'attenzione su tutte le altre funzioni e i campi della gestione entità.

**Why:** il mockup parziale poteva sembrare una sostituzione della schermata completa.

**How to apply:** aggiungere soltanto il riquadro di riordino, senza anteprima;
preservare tutti i campi, le sezioni e le azioni esistenti. Un estratto del mockup
va indicato esplicitamente come tale, non come schermata completa.

Client (passo 4): l'ordine si applica ordinando per `entityComponentTableConfig.order` (stabile, solo se
tutti hanno un ordine numerico) sia in `buildEntityTableConfig` sia nelle colonne lookup di
`lookup-extended`. Il ramo lookup «copy» (entityComponentRelated) non è toccato. Spec nuova scritta ma non eseguita.

**Why:** configurazioni senza ordine numerico devono restare nell'ordine del server.

Admin (passo 5): riquadro nella form entità; elenco = campi colonna reali + audit (proprietà di
sistema del GET), esclusi Apri/Cartelle/figli. PUT invia null se non toccato, [] se torna naturale,
altrimenti la lista completa (audit comprese anche se nascoste). Collaudo con PUT intercettato e
abortito (Playwright locale su :4200, login «Accedi»): nessuna nuova versione creata.

**Why:** null deve conservare l'ordine salvato quando si modificano altri campi.

Admin (passo 6): la form entità è divisa in 5 schede numerate (Identità, Funzioni, Elenco, Regole, Script) con
DM Sans, via classe `entity-form-redesign` solo nel componente; controlli Material e formControl invariati,
barra azioni sticky. Il resto dell'Admin non cambia (gli stili globali `.entity-management-form-page` sono condivisi).

**Why:** quella classe globale serve anche altre pagine; la ridefinizione resta confinata alla form entità.
