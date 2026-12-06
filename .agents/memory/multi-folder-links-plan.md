---
name: Item in più cartelle — decisioni e piano
description: Scelte dell'utente per collegare un'istanza a più cartelle e piano a passi M0–M12; rileggere prima di implementare.
---

## Decisioni dell'utente (dicembre 2026)
- Solo le istanze NON cartella possono stare in più cartelle; le cartelle restano con un solo padre.
- Modello: padre principale invariato (governa antenati, percorso, spostamento, cascata) + elenco di cartelle collegate sull'item stesso, scritto solo dal server. Niente lista di padri alla pari, niente collezione separata di relazioni.
- Cancellazione di una cartella: i collegamenti (non principali) si tolgono da soli; resta il blocco se la cartella è il padre principale di almeno un item.

**Why:** più padri alla pari trasformano l'albero in un grafo (percorsi multipli, cascata ambigua, riscritture non atomiche senza transazioni multi-documento); il collegamento sull'item si aggiorna con una sola scrittura atomica e la ricerca per cartella resta una sola query.

**How to apply:** piano M0–M12 consegnato all'utente; eseguire un passo alla volta solo su sua indicazione. Il Client originale è spento: l'interfaccia riguarda solo il Documentale. Il collegamento non concede accesso e rispetta i tipi ammessi dalla cartella; i conteggi dei figli diretti includono i collegati.

## M0 e M1 completati
- M0: database locale censito; nessun campo link già presente. I test di contratto, mapper e salvataggio coprono la compatibilità base. I test di gerarchia che avviano Testcontainers non possono essere usati come baseline in questo ambiente perché Ryuk/Docker non è disponibile.
- M1: campo persistito `sinergiaLinkedFolderIds`, vuoto per default, mappato nel dominio e ignorato nei payload REST pubblici. I normali salvataggi non possono introdurre collegamenti: sugli item nuovi il campo si azzera, sugli item esistenti viene mantenuto dal documento persistito.
- L'indice ascendente è stato creato al riavvio dell'Engine in tutte le 94 collection d'istanza correnti. Nessun backfill: i documenti legacy sono interpretati come lista vuota.

**Why:** gli ID delle cartelle non devono diventare visibili a chi legge un item ma non ha accesso a tutte le sue cartelle collegate.

**How to apply:** per mostrare i collegamenti in M6 usare un endpoint dedicato che filtra le cartelle con autorizzazione corrente; non serializzare direttamente `sinergiaLinkedFolderIds` nell'ItemDTO pubblico.

## M2 completato (collega/scollega, solo Engine)
- Endpoint `POST/DELETE /item/hierarchy/links/{itemId}?folderId=` su ItemController; logica in ItemHierarchyMoveService (`linkItemToFolder`/`unlinkItemFromFolder`). Scrittura = un solo `$addToSet`/`$pull` via `addIdToField`/`removeIdFromField`.
- «È cartella» = flag `sinergiaFolder` dell'entità (versione corrente). Accesso all'item = nuovo `ItemUseCase.isItemAccessible` (ricerca con ACE); `getEffectiveItemPermissions` NON lancia se non c'è accesso, quindi non basta.
- Limite `sinergia.engine.config.hierarchy.max-linked-folders` (default 20, env HIERARCHY_MAX_LINKED_FOLDERS). Controllo limite non atomico (race accettata). Scollega: se la cartella non esiste più basta l'accesso all'item (residuo).
- Non ancora fatto: filtro per cartella/conteggi (M3+), cancellazione cartella.

## M3 completato (contenuto cartella include i collegati, solo Engine)
- `sinergiaParentSearch` e `children/childrenPage` ora selezionano «padre principale OPPURE collegato»: gruppo OR messo in `lookupRestrictions` (obbligatorio, non aggirabile dall'OR del chiamante). Niente modifiche al mapper.
- NON ancora adeguati: conteggi figli (`getHierarchyChildCounts`, raggruppano per sinergiaParentId), ambito cartelle della Ricerca (`sinergiaFolderScope`, anche sottocartelle), controlli d'integrità/cancellazione (SDK), Client.
- Collaudo live senza UI: token da `POST :8085/public/local-auth/login`, poi `/ws-impl/...` con `Authorization: Bearer` + `X-TENANT-ID: master` (gli altri header li ricava il filtro locale). Mongo reale su porta 27029, db `master`. Coppia usabile: item `pai` dentro `personalDetailsFolder`; scollegare sempre a fine prova.

## Parte «conteggi» di M3 (fatta, ma erroneamente chiamata M4 all'utente)
- `getHierarchyChildCounts`/`contentTypes`: seconda passata raggruppata su `sinergiaLinkedFolderIds`; il gruppo arriva come lista (nessun `$unwind`) e viene distribuito sulle cartelle richieste lato servizio. Stessa logica di visibilità della prima passata.
- Restano da adeguare: ambito cartelle della Ricerca (`sinergiaFolderScope`), cancellazione cartella/integrità, Client e Documentale.

## Numerazione reale del piano (testo in attached_assets, «Passi M0–M12»)
M3 = contenuto+conteggi+ricerca sottoalbero+candidati inserimento; M4 = cancellazione; M5 = spostamento e riparazione; M6 = percorso e «presente anche in»; M7 regole; M8 core; M9 client-doc; M10 UI doc; M11 collaudo; M12 wiki.
- Fatto: M3 solo contenuto/figli/conteggi (MANCANO ricerca sul sottoalbero con collegati e candidati all'inserimento); M5 e M6 fatti. **M4 cancellazione NON fatta.**
- M5: spostare in cartella già collegata la promuove a padre principale (link tolto); la riparazione toglie collegamenti a cartelle inesistenti/cancellate, duplicati, uguali al padre (esito: linkRepairedItems/linksRemoved).
- M6: `GET /ws-impl/item/hierarchy/linkedFolders/{itemId}`: accesso all'item verificato (404 se non accessibile), cartelle non visibili omesse; letto dal documento persistito, non dall'ItemDTO.

## M3 completato e M4 (cancellazione)
- Ambito cartelle della ricerca (`sinergiaFolderScope`): gruppo OR obbligatorio fra le restrizioni «antenati/padre IN ambito OPPURE collegamenti IN (ambito ∪ id delle sottocartelle)». Gli id delle sottocartelle si leggono senza filtro di accesso (vincolo strutturale; la visibilità delle righe resta alla ricerca). `getSubtree` resta solo strutturale (padre principale).
- «Candidati all'inserimento» non esiste nell'Engine: è solo nel servizio del Documentale (esclude chi ha già la cartella come padre) → va adeguato in M9, non in M3.
- Cancellazione: un solo helper condiviso di pulizia dei collegamenti, chiamato DOPO la cancellazione da ogni punto (metodi SDK/Elimina/azioni multiple, cancellazione gerarchica, rimozione istanze di un'entità). Pulizia incompleta = eccezione dedicata (500); l'Elimina built-in pulisce comunque le risorse dell'item prima di rilanciarla.
- **Why:** senza transazioni multi-documento l'unico stato residuo accettabile è un collegamento verso cartella inesistente, che la riparazione rimuove.
- Non provato dal vivo: la cancellazione di una cartella con collegati (richiederebbe cancellare cartelle reali, non ripristinabili senza scrivere a mano su Mongo). Coperto solo da test unitari; da fare in M11 su una cartella creata apposta.
- Ricetta di prova dal vivo del sottoalbero: spostare temporaneamente l'item fuori dal ramo, collegarlo a una sottocartella profonda del ramo, cercare con ambito ricorsivo, poi scollegare e riportare.

## M7 e M8
- SDK regole: `linkItemToFolder`, `unlinkItemFromFolder`, `getLinkedFolders(itemId, parameters)`; identità = profilo in `parameters` (obbligatorio), stessi controlli del Client. Restano fuori dall'allow-list API (identità passata dalla regola, non dalla chiave): disattivati nell'uso API. Solo la lettura è ammessa nel test read-only.
- Il core non parla con l'engine: la catena è core → sinergia-entity → engine. Le rotte nuove vanno quindi aggiunte in entrambi (il piano citava solo il core). Rotte core: `/jcr/entities/users/profiles/items/hierarchy/links/{itemId}?folderId=` (POST/DELETE) e `.../linkedFolders/{itemId}` (GET); provate dal vivo con admin.
- Non provati dal vivo i metodi SDK dentro una regola reale (solo test unitari): da fare in M11.

## M9 (servizio del Documentale)
- Rotte: `hierarchy/links/{itemId}?folderId=` (POST/DELETE), `hierarchy/linkedFolders/{itemId}`, `hierarchy/remove/{itemId}?folderId=` (header collectionName) → `removed: PRIMARY|LINK`. «Togli» decide sul server: principale = alla radice (i collegamenti restano), altrimenti scollega; se l'item non è nella cartella = 409 (lo scollega del motore è idempotente e direbbe sempre ok).
- Candidati all'inserimento: i collegamenti non sono sull'item, quindi «già presente» si ricava con una seconda ricerca per tipo (stessi criteri + `sinergiaFolderScope` non ricorsivo, AND_MANDATORY). La risposta non distingue collega/sposta: la scelta è dell'interfaccia (M10), `currentParentId` resta.
- Riga «collegata» in una cartella = `sinergiaParentId` della riga diverso dalla cartella aperta (nessun campo nuovo dal server).
- Conteggi/figli: nessuna modifica nel servizio, arrivano già dal motore (verificato dal vivo).
- Trappole di collaudo: ricerca candidati per id non trova nulla (data.itemId nullo sugli item reali) → usare un testo; item di prova con dati: `pai` «Comune di Roma». Test client-doc: `mvn test` senza `-o` (provider surefire non in cache); unico errore atteso UserLoginServiceTest (Testcontainers).
- client-doc gira come background shell (`sinergia-infra/scripts/start-client-doc.sh`), non come workflow: dopo modifiche fermare la shell e rilanciare lo script.

## M10 (interfaccia del Documentale)
- Richiesta dell'utente: nessun pulsante nuovo nella pagina; la scelta «Collega qui» / «Sposta qui» sta dentro la finestra «Inserisci documento esistente» (passo di conferma). Proposta predefinita: collega se il documento ha già una cartella, sposta se non ne ha.
- «Togli»: la rotta `remove` accetta `expected=PRIMARY|LINK` (ciò che l'utente ha confermato); se la situazione è cambiata → 409. Senza, un «togli collegamento» confermato poteva diventare «togli dalla principale».
- Segno sulle righe collegate e testo di «Togli» derivano da `sinergiaParentId` dell'item completo ≠ cartella aperta; senza item completo si assume principale (decide il server).
- «Presente anche in» è nell'intestazione della scheda item (sotto assegnatari), visibile solo se ci sono collegamenti; clic apre la cartella.
- File i18n: NON riscriverli con json.dumps (formattazione disomogenea → diff enorme): modificare riga per riga.
- Collaudo browser: login reale con le credenziali E2E FULL su :5000, cartella «PA Estere (PAE)», documento «Comune di Roma»; il flusso collega → scheda → togli collegamento ripristina i dati da solo.

## M11 (collaudo)
- Verificati via API: link idempotente, non-cartella 400, id inesistente 409, remove con expected errato 409, move in cartella collegata la promuove, DELETE con principali 409. Difetto corretto: client-doc rifiutava cartelle con soli collegati (precheck sui conteggi, ora rimosso) e la UI nascondeva «Cancella cartella» (ora blocca solo per figli principali/ignoti; spec aggiunte).
- Le cartelle create dalla UI di prova non hanno l'azione Elimina permessa (RESOURCE_ACTION_ENTITY_NOT_FOUND, policy start-node): cancellazione reale non provata; residui «ZZ-M11-SoloLink»/«ZZ-M11-X» sotto PA Estere. Nessun secondo profilo ristretto: permessi negati, cascata e SDK in regola reale non provati.

## M12 (documentazione)
- Aggiornate `sinergia-wiki/persistenza.md` e `modello-runtime.md` con modello del campo, indice, autorizzazioni, ricerca/conteggi, spostamento, cancellazione, pulizia e limiti di atomicità.
- HTML rigenerato dal Markdown; 66 pagine controllate come sincronizzate. Manifest e ZIP pubblicabile aggiornati e verificati su 166 file. La verifica integrale del wiki non è stata eseguita: `OLD` risulta assente dal checkout e lo script di verifica fa riferimento alla vecchia collocazione.
