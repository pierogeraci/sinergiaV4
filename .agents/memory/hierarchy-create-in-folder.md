---
name: Creazione in gerarchia (Fase 8) — endpoint e test diretto
description: Come funziona la creazione di cartelle/entità dentro un nodo della gerarchia a cartelle (creationOptions + parentId), e come testarla via curl bypassando l'UI.
---

# Creazione in gerarchia a cartelle

## Due percorsi di creazione, due sorgenti di permesso
- Prima di attribuire il menu vuoto a un difetto del calcolo permessi, confrontare risposta HTTP reale, permessi correnti della policy e stato pubblicato dell'entità figlia. Un permesso corretto può far emergere un secondo blocco: se il figlio è ancora Bozza, la risoluzione per nome fallisce; non aggirare la pubblicazione.

**Why:** un'ipotesi basata sul solo snapshot `addable` dell'item ha nascosto la configurazione mancante; dopo averla aggiornata tramite API, il controllo successivo ha rivelato che il figlio non era pubblicato.

**How to apply:** nei problemi di creazione gerarchica, verificare ogni vincolo in sequenza prima di modificare codice o concedere permessi.
- **Root** (nessun padre): riusa `entityConfig.creatable` già esistente, nessun nuovo endpoint. Il bottone "+" alla radice dell'albero appare solo se l'entità sfogliata è creatable.
- **Dentro una cartella**: nuovo endpoint `GET .../hierarchy/creationOptions/{parentId}` (presente identico in zoon-engine, zoon-entity, zoon-core, zoon-client). Fail-closed: parentId inesistente o non risolvibile → lista vuota, mai errore 500.
- **Azione nell'intestazione della lista**: per le entità cartella, non dedurre la creazione del contenuto dal flag `creatable` dell'entità sfogliata. Mostrarla solo dopo la selezione di una cartella con almeno un contenuto **non cartella** fra le opzioni autorizzate del suo item; nasconderla alla radice e se ci sono solo sottocartelle. Se sono ammessi più tipi normali, offrire la scelta e mantenere il padre selezionato.

**Why:** `creatable` descrive la creazione della cartella alla radice, non i suoi possibili contenuti. Riutilizzarlo per il pulsante della lista avvia un nuovo item del tipo sbagliato e senza padre.

## Propagazione del padre alla creazione
- Il flusso esistente "nuovo item" (`GET .../items/{entityType}/new/`) accetta ora un header opzionale `parentId`, propagato per tutti e 4 i layer (stesso pattern di `containerId`/`jcrUUIDOrigin`).
- In zoon-engine, `ItemService.getNewEntityCustom` si limita a "proporre" il padre: se `parentId` è un ObjectId valido lo mette su `ItemDTO.zoonParentId`, senza validarlo né scriverlo. La validazione reale (ammissibilità del content, permesso addable, profondità) avviene solo al salvataggio in `ItemSaveService.applyHierarchyOnCreate` — mai qui.
- Aprire l'URL dell'editor da solo **non** avvia una nuova creazione: il Client legge `itemState.id` dallo store, non l'id nella rotta. L'azione nell'albero deve seguire il flusso standard della lista (buffer dello stato corrente, `id = create_new`, `entityName` del tipo scelto, `zoonParentId` solo per i figli, poi navigazione). Altrimenti l'editor può rimanere sul vecchio item o non inizializzarsi.

**Why:** il Client usa l'identificativo della rotta per la navigazione, ma i dati e la modalità dell'editor vengono dallo store; sembrano ridondanti finché non si apre una nuova creazione dall'albero.

**How to apply:** nuovi ingressi alla creazione devono riutilizzare il flusso dello stato della lista, non fare solo `router.navigate` su `/item/create_new`.

## Schede delle entità figlie
L'elenco iniziale delle entità dell'app non è un catalogo completo delle entità apribili: una cartella può consentire di creare un tipo figlio assente da quell'elenco. Per la scheda del figlio usare la configurazione dell'entità caricata all'apertura, non presumere che il tipo sia presente nell'elenco iniziale.

**Why:** all'apertura di un nuovo Fascicolo da Archivio, la ricerca del tipo nell'elenco iniziale restituiva `undefined`; l'aggiunta della scheda falliva prima che il form finisse di inizializzarsi.

**How to apply:** i nuovi ingressi all'editor che aggiungono schede esterne devono passare allo store i metadati dell'entità aperta (nome, etichetta e tipo), anche quando non fa parte delle entità iniziali dell'app.

## Testare via curl bypassando l'UI (login locale)
Il login via Angular UI (`/`) fa scattare spesso il flusso "password scaduta" con reCAPTCHA che fallisce su localhost (`Localhost is not in the list of supported domains`), bloccando ogni test e2e con testing subagent. Per bypassare:
```
curl -X POST http://127.0.0.1:8083/zoon-client/authenticate/login/ \
  -H 'Content-Type: application/json' -d '{"username":"admin","password":"Test1234!"}'
```
restituisce un JWT locale valido (campo `data`) senza passare dal gate password-scaduta.
Con il Client spento (8083 non attivo) il canale che funziona è l'engine: `POST http://127.0.0.1:8085/public/local-auth/login` con lo stesso corpo → campo `accessToken`. I login diretti su user-manager/core falliscono (header impliciti e frameworkServerConfig nullo). Per provare codice SDK senza scritture: `POST /api/rule/test` (SDK in sola lettura). Usarlo come `Authorization: Bearer <token>` per colpire gli endpoint REST direttamente.

**Attenzione ai context-path**: ogni microservizio ha un `server.servlet.context-path` in `application.yml` (es. zoon-client → `/zoon-client`) più il `@RequestMapping` del controller (es. `ItemManagerController` → `/clients/users/profiles/items`): l'URL completo è `http://127.0.0.1:<port>/<context-path><request-mapping><path>`. Sbagliare uno dei due segmenti dà 404 generico che sembra "endpoint non esiste" ma è solo un path sbagliato.

**Why:** verificare la Fase 8 (creazione in gerarchia) su ambiente Replit senza fixare prima il login UI (task tracciato separatamente) richiedeva un modo per esercitare la catena backend end-to-end.
