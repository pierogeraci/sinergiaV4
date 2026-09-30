# Piano a fasi — gerarchia di entità a cartelle (Archivio → Catalogo → Documento)

Revisione del piano originale con l'introduzione esplicita di `zoonAncestors` accanto a `zoonParentId`.

## Modello dati di riferimento

Sull'item (campi di primo livello di `ItemDocument`, **non** dentro `data`):

| Campo | Tipo | Radice | Significato |
|---|---|---|---|
| `zoonParentId` | `ObjectId` | `null` | padre diretto |
| `zoonAncestors` | `ObjectId[]` | `[]` | catena ordinata dalla radice al padre diretto |

Invarianti da mantenere sempre:

1. `zoonAncestors.isEmpty() ⇔ zoonParentId == null`
2. `zoonAncestors.last == zoonParentId`
3. `zoonAncestors == parent.zoonAncestors + [parent.id]`
4. `zoonAncestors` non contiene l'id dell'item stesso (anti-ciclo)
5. `zoonAncestors.size()` è la profondità: soggetta a un limite massimo configurabile

Vincoli strutturali già noti e non negoziabili:

- `containerId` è l'id container KIE/jBPM, **mai** il padre.
- Gli item vivono in `<entityName>Instances`: ogni query cross-tipo è un fan-out su N collection.
- Gli item non sono versionati: l'`ObjectId` è stabile, quindi è un riferimento sicuro.
- `contents` (con `byReference = true`) definisce l'**ammissibilità dei tipi**, non l'appartenenza fra istanze.
- Policy/ACE sono un **post-filtro**: count, paginazione e regole d'integrità non possono basarsi sui risultati filtrati.

---

## Fase 0 — Contenuto per riferimento *(completata)*

`byReference` su `ZoonContent` (dominio, documento, DTO, mapper), guard in `ItemService` per non materializzare lo scheletro `data.zoonFileAsset`, i permessi campo-livello `<content>_campo` e i `requiredAsset`; toggle "Contenuto per riferimento" in Admin UI; tendina "Tipo di contenuto" aperta a tutte le entità non di sistema.

Nessun impatto da `zoonAncestors`.

---

## Fase 1 — Campi di gerarchia sull'item

**Obiettivo.** Introdurre `zoonParentId` e `zoonAncestors` su dominio `Item`, `ItemDocument`, DTO item e mapper, senza ancora alcun comportamento.

**Cosa cambia con `zoonAncestors`.**
- Il campo va aggiunto insieme a `zoonParentId`, non in una fase successiva: introdurne uno solo significa scrivere item con gerarchia incompleta che poi vanno bonificati.
- Serializzazione: array vuoto alla radice, mai `null`, per evitare il caso ambiguo "campo assente".
- Item preesistenti: sono tutti radici implicite. Nessuna migrazione dati obbligatoria in questa fase, ma il codice di lettura deve trattare campo assente = radice.

**Verifica.** Compilazione; un item creato e uno letto espongono i due campi; item legacy senza campi si leggono come radici.

---

## Fase 2 — Indici Mongo per collection di istanze

**Obiettivo.** Rendere interrogabile la gerarchia prima di costruirci sopra le query.

**Cosa cambia con `zoonAncestors`.**
- Due indici distinti: `{zoonParentId: 1}` (figli diretti) e `{zoonAncestors: 1}` (multikey, sottoalbero). Il secondo è quello che rende la navigazione a più livelli e lo spostamento praticabili.
- Gli indici vanno creati **per ogni collection `<entityName>Instances`** delle entità candidate, non una volta sola: serve un runner all'avvio idempotente, sulla falsariga del runner di sincronizzazione entità già presente.
- Vanno combinati con il criterio di tenant usato dalle query esistenti.

**Verifica.** `getIndexes()` sulle collection coinvolte; `explain()` di una query per parent e di una per ancestor mostra l'uso dell'indice.

---

## Fase 3 — Lettura: figli diretti, sottoalbero, breadcrumb

**Obiettivo.** Esporre le tre letture della gerarchia usando il punto di innesto dei campi di ricerca "virtuali" (`zoonGeneralSearch`, `zoonTagSearch`, `zoonAssetSearch`), non la catena AND∪OR legacy.

**Cosa cambia con `zoonAncestors`.**
- Tre filtri virtuali invece di uno:
  - figli diretti → criterio su `zoonParentId`;
  - sottoalbero → criterio su `zoonAncestors` (un solo passaggio, niente ricorsione applicativa);
  - breadcrumb → risoluzione dei titoli degli id in `zoonAncestors`, in ordine.
- Come già fa la tag-search con l'`IN` su `_id`, i criteri puntano a campi di **primo livello**, non a `data.*`.
- **Nodo aperto (decisione rinviata all'inizio della Fase 3, delegata all'implementazione):** un `ObjectId` in `zoonAncestors` non dice in quale collection sta l'antenato. Due opzioni: fan-out sulle collection candidate (nessuna denormalizzazione, più query) oppure una collection indice della gerarchia (`itemId`, `entityName`, `parentId`, `ancestors`, `title`, `tenant`) ricostruibile dagli item, che risolve anche figli e sottoalbero cross-entità con una query sola al prezzo di una denormalizzazione da mantenere allineata. La scelta va fatta misurando il numero reale di entità candidate: con poche entità il fan-out è preferibile perché evita una seconda fonte di verità.
- Il **count** va calcolato prima del post-filtro ACE: il totale mostrato può eccedere gli elementi visibili, come già accade nella search.

**Verifica.** Su un albero di prova a 3 livelli: figli diretti del livello 1, sottoalbero completo dalla radice, breadcrumb di una foglia nell'ordine corretto.

---

## Fase 4 — Scrittura: creazione di un item dentro un contenitore *(completata)*

**Obiettivo.** Creare un item con padre esplicito e catena antenati coerente.

**Cosa cambia con `zoonAncestors`.**
- La catena non arriva mai dal client: si legge il padre e si calcola `parent.zoonAncestors + [parent.id]` server-side. Un `zoonAncestors` in ingresso va ignorato.
- Se il padre non è risolvibile la creazione fallisce (fail-closed), come per la risoluzione dell'entità in validazione: nessun fallback a radice silenzioso.
- Validazione di ammissibilità del tipo: l'entità del figlio deve comparire fra i `contents` con `byReference = true` dell'entità del padre.
- Guard di profondità massima.

**Verifica.** Creazione a 3 livelli; tentativo con padre inesistente respinto; tentativo con tipo non ammesso respinto; invarianti 1–5 verificate sui documenti Mongo.

---

## Fase 5 — Spostamento con propagazione ai discendenti *(completata)*

**Obiettivo.** Cambiare il padre di un nodo e riallineare l'intero sottoalbero.

**Cosa cambia con `zoonAncestors`.** È la fase che `zoonAncestors` modifica di più: senza catena antenati lo spostamento è un'operazione O(1) sul nodo; con la catena è un aggiornamento di massa sui discendenti.
- Individuazione dei discendenti: query su `zoonAncestors == nodeId` (fan-out sulle collection, o singola query sulla collection indice).
- Aggiornamento: sostituzione del **prefisso** `oldAncestors(node) + [node]` con `newAncestors(node) + [node]` in ogni discendente; il resto della catena è invariato.
- Anti-ciclo: rifiutare se il target coincide col nodo o se il nodo compare in `target.zoonAncestors`. Con la catena il controllo è una singola verifica di appartenenza, senza risalita.
- Ammissibilità del tipo sul nuovo padre, come in Fase 4.
- Profondità: dopo lo spostamento il discendente più profondo non deve superare il limite.
- Atomicità: l'aggiornamento tocca più documenti e potenzialmente più collection. Serve un'operazione a batch con esito verificabile e un **job di riparazione idempotente** che ricalcoli le catene dai `zoonParentId` — il `zoonParentId` resta la fonte di verità, `zoonAncestors` è derivato.

**Verifica.** Spostamento di un nodo con sottoalbero di 2 livelli: tutte le catene dei discendenti riallineate; spostamento ciclico respinto; job di riparazione eseguito su catene corrotte artificialmente le ripristina.

---

## Fase 6 — Integrità: cancellazione, ritiro, orfani *(completata)*

**Obiettivo.** Nessun nodo orfano, nessuna cancellazione che nasconda contenuto.

**Cosa cambia con `zoonAncestors`.**
- "Contenitore non vuoto" si verifica con un `exists` su `zoonParentId`, contato **senza** filtro ACE: altrimenti chi non vede i figli riesce a cancellare il padre.
- La cancellazione a cascata (se ammessa) usa `zoonAncestors` per selezionare il sottoalbero in un colpo solo.
- Il job di riparazione della Fase 5 va esteso: item il cui `zoonParentId` non risolve più diventano orfani da segnalare, non da riattaccare silenziosamente alla radice.
- Coerenza col ritiro dell'entità: un item il cui padre appartiene a una versione di entità ritirata deve restare navigabile (risoluzione per nome, lista vuota invece di 404).

**Verifica.** Cancellazione di contenitore non vuoto respinta anche per utente senza ACE sui figli; cascata coerente; riparazione che segnala gli orfani.

---

## Fase 7 — Autorizzazioni e visibilità nell'albero *(completata)*

**Obiettivo.** Definire cosa vede un utente che ha accesso a un nodo ma non ai suoi antenati o discendenti.

**Cosa cambia con `zoonAncestors`.**
- Il breadcrumb attraversa item su cui l'utente può non avere ACE: va deciso se mostrare il nodo non accessibile in forma ridotta (solo titolo) o interrompere la catena. Il default sicuro è interrompere e mostrare il percorso parziale.
- Nessuna eredità implicita di permessi lungo la catena: `zoonAncestors` è un indice di navigazione, non un canale autorizzativo. Se in futuro servisse un'eredità, va modellata su Policy/ACE, non dedotta dall'array.
- Count e paginazione della vista "contenuto della cartella" ereditano il problema noto del post-filtro ACE: dichiararlo esplicitamente nella UI o accettare pagine parzialmente vuote.

**Verifica.** Utente con ACE solo sulla foglia: breadcrumb parziale, sottoalbero filtrato, nessun titolo non autorizzato esposto.

---

## Fase 8 — Client UI: navigazione, spostamento, collaudo end-to-end

**Obiettivo.** Rendere l'albero usabile: vista contenuto cartella, breadcrumb cliccabile, azione di spostamento.

**Cosa cambia con `zoonAncestors`.**
- Il breadcrumb si costruisce dall'array restituito dal server, in un solo giro; non va ricostruito lato client risalendo padre per padre.
- La creazione dentro una cartella passa il padre corrente; il client non invia mai la catena.
- Collaudo end-to-end sullo scenario reale Archivio → Catalogo → Documento: creazione ai tre livelli, navigazione, spostamento di un Catalogo con Documenti dentro, verifica delle catene su Mongo, cancellazione respinta su contenitore non vuoto.

**Verifica.** Percorso completo in browser più ispezione dei documenti Mongo a valle.

---

## Riepilogo dell'impatto di `zoonAncestors` sul piano originale

| Fase | Impatto |
|---|---|
| 1 | campo aggiunto insieme a `zoonParentId`, non dopo |
| 2 | nuovo indice multikey oltre a quello sul parent |
| 3 | sottoalbero e breadcrumb diventano query dirette; emerge il nodo "in quale collection sta l'antenato" |
| 4 | catena calcolata server-side dal padre, fail-closed |
| 5 | fase riscritta: propagazione di massa ai discendenti + job di riparazione |
| 6 | cascata e rilevamento orfani si appoggiano alla catena |
| 7 | nuova questione: breadcrumb su antenati non autorizzati |
| 8 | breadcrumb servito dal backend invece che ricostruito dal client |
