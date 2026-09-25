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
