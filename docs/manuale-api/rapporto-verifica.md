# Rapporto di verifica — Manuale API esterna Sinergia / CSA

Edizione 1 · 4 ottobre 2026 · sinergia-api **1.9.0** · contratto `/v1/api`.

## Esito e ambito

**PASS dei controlli documentali offline. Non è un collaudo end-to-end dell'installazione né una certificazione dell'esposizione Internet.**

Il lavoro ha confrontato i quattro controller pubblicati, le implementazioni dei servizi API, filtri JWT/API key e limiti, trasporto ed eccezioni, DTO, test esistenti e gli hop applicativi pertinenti di Core, Entity, Engine e User Manager. Il manifest `fonti-correnti.json` conserva percorso e SHA-256 delle fonti verificate, senza estrarre registri, chiavi o configurazioni segrete. La versione è quella del POM, non una versione dedotta da un servizio avviato.

Nessuna modifica al comportamento runtime, autenticazione, DTO, quote, Swagger runtime o infrastruttura. Nessun avvio dello stack/database, provisioning, deploy, invio HL7 o richiesta mutativa. Il materiale archiviato è invariato.

## Copertura e prove eseguite

| Controllo | Esito |
|---|---|
| Controller → OpenAPI → schede → cURL | 57 operazioni, 44 percorsi; conteggio ricalcolato dai sorgenti |
| Distribuzione | Authentication 5; User Manager 14; Item Manager 37; HL7 1 |
| Validazione OpenAPI | openapi-spec-validator 0.7.2, OpenAPI 3.0.1; riferimenti risolti, operationId univoci, schemi degli esempi controllati |
| Sicurezza per operazione | Solo POST login pubblico; tutte le altre Bearer; alternativa X-API-Key solo item/HL7 e subordinata a provisioning esatto |
| Parametri | Nomi/posizione/obbligatorietà/tipo confrontati con firme; header impliciti e differenze primo hop rilevati senza ipotizzare alias |
| Esempi | 67 blocchi JSON parsati; 74 blocchi shell verificati con bash -n; 57 cURL allineati a metodo, URL, header obbligatori, JSON, requestBody e media type OpenAPI |
| Markdown/HTML | 35 pagine sincronizzate con la procedura wiki; stessi contenuti, non riassunti distinti |
| Terminologia e riservatezza | Nomenclatura Sinergia/CSA senza nomi precedenti nelle pubblicazioni; rilevatori mirati per JWT, private key, token di accesso e URL con credenziali; esempi sintetici. Nessun registro reale ispezionato |
| Archivio wiki | PDF, Markdown, HTML e OpenAPI attuali inclusi con identici byte; strumenti esclusi; nessun file dell'archivio storico incluso/modificato |
| Riproducibilità | Rigenerazioni Markdown/OpenAPI e PDF con hash identici sugli stessi sorgenti/font/librerie; HTML confrontato dal generatore |

**Sono test documentali eseguiti**, non semplici dichiarazioni: il comando `verifica.py` termina con exit code non zero su divergenze; gli esiti strutturati sono in `esito-verifica.json`. Le suite Java di sicurezza, confine e HL7 sono state consultate staticamente; **non sono state rieseguite** in questo lavoro. In particolare, un test di upload su controller di prova non certifica il binding del controller applicativo reale.

## Controlli PDF

- 114 pagine A4, copertina con edizione/data/versione verificata, indice con numeri pagina e collegamenti interni.
- 91 segnalibri e 182 collegamenti; tutte le 57 operazioni presenti come testo e segnalibri.
- Font effettivamente usati: DejaVu Sans, Sans Bold e Sans Mono, tutti incorporati.
- Testo selezionabile/ricercabile; tutti i blocchi di codice integralmente estraibili anche con a capo visivo; zero span oltre il bordo delle pagine.
- Digest del Markdown incluso nei metadati e confrontato; PDF/HTML non sono sintesi alternative del manuale.
- Ispezione visiva: 1, 2, 22, 38, 86, 87, 88, 107, 112, 113, 114.
- Campioni: copertina, indice, login, ricerca, tabella collaboratori, multipart, download e HL7; righe lunghe JSON/cURL osservate anche nelle pagine successive alle intestazioni.
- Esito visivo: Copertina, indice, tabelle, JSON/cURL e HL7 leggibili. Nessun testo tagliato; codice lungo a capo visivo. La tabella ripete l'intestazione quando spezzata. Copiare gli esempi eseguibili da Markdown/HTML/OpenAPI, non dalle righe impaginate del PDF.

## Divergenze e limiti del contratto esistente

Il manuale documenta il prodotto attuale, non sostituisce le chiamate esterne con rotte interne e non promette che i flussi incompatibili funzionino.

1. Molte operazioni item inoltrano nomi legacy al Core, che richiede itemId/collectionName/assetId e altri identificativi correnti. Aggiungere header interni nel cURL non risolve un adapter API che non li inoltra.
2. Il cambio persistente del profilo inoltra jcrUUID, ma Core richiede itemId; x-profile-id seleziona il contesto della richiesta e ne verifica la proprietà, non prova scrittura della preferenza.
3. POST ricerca manca di collectionName nel primo hop. GET/DELETE/count delegano al percorso paged dove Core dichiara solo POST. Il controller Engine corrente restituisce List<ItemDTO>; SearchResults interno e SearchDTO legacy non sono risposte equivalenti né prova di un cursore searchId.
4. Ricerca di riferimenti: Entity invia POST mentre Engine dichiara GET; filtri e searchKey non sono consumati dal controller Engine corrente. Download multiplo: Entity usa entityId ma Engine richiede entityIds.
5. Tre upload espongono @RequestBody MultipartFile: -F è diagnostico, non un binding standard dimostrato. Il multipart combinato è diverso: dataItem è JSON nel campo testuale e file la parte binaria; upload e azione non sono atomici.
6. Logout legacy non revoca JWT stateless e può fallire senza sessione online; controllo token non rinnova scadenza. confirmPassword non è confrontato nel ramo locale del cambio password.
7. Swagger runtime non è stato modificato: la specifica offline ha sicurezza corretta per operazione, l'export runtime grezzo può divergere. Solo UI disabilitata in prod non dimostra blocco di /v3/api-docs; la pubblicazione rimane responsabilità della configurazione reale.
8. Quote socket/IP e concorrenza sono locali per istanza, non per cliente distribuito. Retry di scritture/HL7 possono duplicare effetti; un timeout non prova annullamento remoto. HL7 restituisce ACK AA/AE/AR dentro HTTP 200; MLLP non autenticato è disabilitato, non un'alternativa disponibile.
9. La sanitizzazione del trasporto downstream non equivale a sanitizzazione universale delle eccezioni locali. Gli status non sono attribuiti a ogni rotta indistintamente; errori fuori controller/connettore possono avere formato nativo.

La matrice completa sotto distingue compatibilità del **solo primo hop** da funzionamento end-to-end. Nessun esito positivo della matrice equivale a una prova operativa. I modelli dinamici sono esempi della configurazione fittizia documentoDemo, non schemi universali.

## Riproduzione

Usare i comandi in `docs/manuale-api/README.md`, Python 3.13, dipendenze fissate e font DejaVu. `genera-manuale-rest.py` usa esclusivamente la specifica editoriale locale e non la sovrascrive con un export runtime. Le fonti editoriali e gli strumenti rendono riproducibile il pacchetto senza servizi.

## Impronte della consegna

| File | SHA-256 |
|---|---|
| manuale-api-esterna-sinergia.md | `8c9a7822c5221d0c7c33de4af441ddde0af855c05f33364a41c7e084819461f6` |
| manuale-api-esterna-sinergia.pdf | `6522ad6886475964144d2633f0c3f47743a05f6e08bd6d9deb68ad4890ac481f` |
| sinergia-api.openapi.json | `73aa95d8c0cf444eeecd9b52ca77da574683f211ebee002cf4d09fc9bc1d4359` |

## Matrice controller → OpenAPI → manuale → esempi

Copertura statica dei sorgenti correnti; non prova end-to-end. Tutti i cURL sono illustrativi e non eseguiti.

| Controller | Metodo/percorso | operationId / scheda / cURL | Primo hop |
|---|---|---|---|
| AuthenticationController.java | `POST /v1/api/authenticate/login/` | `userLogin_1`: presente in OpenAPI, manuale e x-curl-example | Engine identità; nessuna chiamata applicativa Core. |
| AuthenticationController.java | `POST /v1/api/authenticate/login/token/` | `userLogin`: presente in OpenAPI, manuale e x-curl-example | Engine identità; nessuna chiamata applicativa Core. |
| AuthenticationController.java | `PUT /v1/api/authenticate/logout/` | `userLogout`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| AuthenticationController.java | `PUT /v1/api/authenticate/logout/token/` | `userLogoutByToken`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| AuthenticationController.java | `PUT /v1/api/authenticate/password/change/` | `userPasswordChange`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| HL7Controller.java | `POST /v1/api/hl7/postMessageHL7/` | `hl7`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/` | `getItemByJcrUUID`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/{entityType}/new/` | `getNewItemActionsPermissions`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/versions/` | `getItemVersions`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/actions/` | `runActionOnItem`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: containerId. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/histories/` | `getAllItemHistories`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: search. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/notesAttachs/all/` | `getAllItemNotesAttachs`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/notes/` | `createItemNote`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `PUT /v1/api/users/profiles/items/notes/` | `updateItemNote`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/notes/` | `deleteItemNote`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/attachs/` | `saveItemAttach`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/attachs/` | `deleteItemAttach`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, noteId. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/tags/` | `getAllItemTags`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId. |
| ItemManagerController.java | `PUT /v1/api/users/profiles/items/tags/` | `associateItemTag`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/tags/` | `saveItemTag`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/tags/` | `deleteItemTag`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, tagId. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/workflow/` | `getItemWorkflowImage`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/reference/search/` | `findItemsReferenceByFilters`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. Parametri facoltativi al confine ma richiesti dal Core: searchId, search. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/properties/available/values/` | `findAvailableValuesByFilters`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `PUT /v1/api/users/profiles/items/assets/lock/` | `lockAsset`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `PUT /v1/api/users/profiles/items/assets/unlock/` | `unlockAsset`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/assets/upload/` | `uploadFile`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/assets/actions/` | `uploadFileAndRunAction`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/files/download/` | `downloadFile`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId. Parametri facoltativi al confine ma richiesti dal Core: version. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/files/download/multi/` | `downloadMultiFile`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/assets/` | `deleteItemAsset`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetId, collectionName. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/assets/multi/` | `deleteItemAssetsMulti`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, assetIdList, collectionName. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/assets/version/` | `deleteItemAssetVersion`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName. |
| ItemManagerController.java | `PUT /v1/api/users/profiles/items/assets/restore/version/` | `restoreItemAssetVersion`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: assetId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/assets/update/version/` | `updateItemAssetVersion`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: assetId, increaseType, collectionName. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/assets/` | `getAllItemAssets`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/relatedItems/` | `relatedItems`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/favorites/` | `saveItemUserProfileFavorite`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/favorites/` | `deleteItemUserProfileFavorite`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `GET /v1/api/users/profiles/items/collaborators/` | `getItemCollaborators`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/collaborators/` | `addItemCollaborators`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, profileIdList, collectionName. Parametri facoltativi al confine ma richiesti dal Core: text. |
| ItemManagerController.java | `DELETE /v1/api/users/profiles/items/collaborators/` | `removeItemCollaborators`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId, structuredId, collectionName. |
| ItemManagerController.java | `POST /v1/api/users/profiles/items/rules/` | `executeRule`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `GET /v1/api/users/profiles/` | `getUserProfilesByIdUserAndActive`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `GET /v1/api/users/profiles/currentlyUsed/` | `getUserProfileByIdUserAndCurrentlyUsed`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `PUT /v1/api/users/profiles/currentlyUsed/` | `saveUserProfileCurrentlyUsedByIdUser`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: itemId. |
| UserManagerController.java | `GET /v1/api/users/profiles/entities/` | `getEntities`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `GET /v1/api/users/profiles/entities/config/` | `getUserProfileEntitiesConfig`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `GET /v1/api/users/profiles/entities/config/widgets/` | `getWidgetsConfigs`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `POST /v1/api/users/profiles/entities/search/paged/` | `findPagedItemsByFilters`: presente in OpenAPI, manuale e x-curl-example | Header richiesti dal Core ma non inoltrati con quel nome: collectionName. |
| UserManagerController.java | `DELETE /v1/api/users/profiles/entities/search/paged/` | `deleteQuery`: presente in OpenAPI, manuale e x-curl-example | Metodo non dichiarato dal Core (dichiarato: POST). |
| UserManagerController.java | `GET /v1/api/users/profiles/entities/search/paged/` | `getPage`: presente in OpenAPI, manuale e x-curl-example | Metodo non dichiarato dal Core (dichiarato: POST). |
| UserManagerController.java | `GET /v1/api/users/profiles/entities/search/count/` | `getCount`: presente in OpenAPI, manuale e x-curl-example | Metodo non dichiarato dal Core (dichiarato: POST). |
| UserManagerController.java | `GET /v1/api/users/profiles/notifications/unreads/count/` | `getUserProfileNotificationsUnread`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `GET /v1/api/users/profiles/notifications/paged/` | `getAllPagedUserProfileNotificationsItemsByUserProfile`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `PUT /v1/api/users/profiles/notifications/reads/` | `saveReadUserProfileNotification`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |
| UserManagerController.java | `PUT /v1/api/users/profiles/notifications/reads/all/` | `saveReadAllUserProfileNotification`: presente in OpenAPI, manuale e x-curl-example | Nessun header obbligatorio mancante rilevato nel primo hop. Non prova compatibilità del payload o degli hop successivi. |

