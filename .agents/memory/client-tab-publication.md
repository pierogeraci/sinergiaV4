---
name: Visibilità tab del Client, pubblicazione e catalogo
description: Come si combinano pubblicazione, flag di catalogo, policy/ACE e tab persistiti nell'app per decidere cosa vede l'utente nel Client.
---

Tre condizioni indipendenti decidono se un'entità diventa un tab del Client:
**pubblicata**, **inclusa nel catalogo**, **accessibile al profilo** (policy/ACE).
Ne basta una mancante per non avere il tab.

Pubblicazione e catalogo sono decisioni diverse. La pubblicazione dice che la definizione è
stabile e versionata, quindi utilizzabile a runtime: solo da pubblicata un'entità è risolvibile
per nome e creabile come contenuto dentro una cartella. Il flag di catalogo dice soltanto se
merita un tab proprio. Un'entità pubblicata ma esclusa dal catalogo resta creabile dentro il
suo genitore: è la configurazione giusta per i tipi che esistono solo dentro una gerarchia.

**Why:** una bozza con policy/ACE compariva come tab, e la pubblicazione era l'unico interruttore
disponibile: nasconderla dal Client significava lasciarla in bozza, il che la rendeva anche
inutilizzabile come contenuto. Il flag separa le due cose senza indebolire la pubblicazione.

**How to apply:**
- Il flag non concede nulla: spegnerlo nasconde il tab, accenderlo non sostituisce i permessi
  né la pubblicazione.
- Per un flag booleano nuovo su entità già esistenti, la sola scelta sicura è che l'assenza del
  campo valga come comportamento precedente. Campo nullable in persistenza e nel DTO di richiesta,
  default esplicito nel dominio: un primitivo `false` farebbe sparire di colpo tutti i tab.
- Esiste anche un filtro separato "solo contenuto" (entità referenziata da altre e né ricercabile
  né creabile in autonomia): continua ad applicarsi a prescindere dal flag.
- L'elenco dei tab della singola app è persistito a parte dal catalogo: costruire i tab come
  intersezione fra elenco dell'app e catalogo corrente, e non cancellare la configurazione
  salvata quando un'entità sparisce dal catalogo — può tornare visibile.
- Attenzione: l'elenco entità dell'Admin costruisce il DTO a mano in un punto diverso dai
  mapper; un campo nuovo va aggiunto anche lì o arriva null solo su quella lista.

La ricerca globale e avanzata richiede un catalogo distinto dai tab: entità pubblicate,
ricercabili e autorizzate dal profilo, anche se escluse dal catalogo del Client. L'elenco
dei tab conserva invece il vincolo di inclusione nel catalogo; i conteggi delle attività
possono richiedere un terzo ambito accessibile che non implica ricercabilità.

**Why:** un'entità ricercabile ma raggiungibile solo tramite una cartella poteva essere
esclusa dal menu Entità perché la ricerca riutilizzava l'elenco dei tab. Rendere il tab
visibile o allargare il catalogo dei tab avrebbe cambiato la navigazione senza motivo.

**How to apply:** per menu Entità, ricerca testuale e opzione «tutte», usare il catalogo
ricercabile; per i tab usare quello del Client. Non sostituire mai il controllo di
pubblicazione e policy/ACE con il solo flag `searchable`.

Il servizio di configurazione dei filtri può restituire il filtro Entità con elenco
opzioni vuoto; l'opzione «Tutte le entità» non è garantita dal backend.

**Why:** nel database locale il menu avanzato appariva vuoto nonostante il catalogo
ricercabile fosse caricato; senza una scelta predefinita, la ricerca dalla maschera
non poteva partire anche se l'utente scriveva testo.

**How to apply:** costruire «Tutte» e le singole opzioni dal catalogo ricercabile
autorizzato; se manca quel catalogo, segnalare l'errore anziché cercare senza ambito.

La selezione di una singola entità nella ricerca avanzata restringe i risultati, ma
non cambia la destinazione: anche per le entità cartella si apre «Risultati ricerca».

**Why:** usare la pagina specifica dell'entità trasformava la ricerca di Fascicolo
in navigazione delle cartelle, perdendo l'elenco omogeneo dei risultati. Inoltre
lo stato dei filtri per-entità vive in sessionStorage: i termini della ricerca
avanzata rimasti lì possono far apparire l'albero delle cartelle popolato ma la
tabella vuota anche dopo che la navigazione è stata corretta.

**How to apply:** mantenere il filtro di entità nella query e lo stato della ricerca
nel contenitore comune dei risultati; non creare un tab esterno solo per aver
selezionato un'entità nel filtro.
