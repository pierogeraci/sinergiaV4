"""Contenuto editoriale verificato; non è un contratto runtime né un SDK."""

ITEM = {
    "itemId": "650000000000000000000001", "entityName": "documentoDemo",
    "data": {"titolo": "Documento sintetico", "stato": "BOZZA"},
}
SEARCH = {
    "entityList": ["documentoDemo"], "filters": [
        {"fieldName": "data.stato", "operationType": "EQ",
         "logicalCondition": "AND", "value": "BOZZA"}],
    "pageNumber": 0, "pageSize": 10,
    "sortOrder": {"fieldName": "data.titolo", "direction": "ASC"},
    "searchType": "NORMAL",
}
HL7 = ("MSH|^~\\&|DEMO|LAB|SINERGIA|CSA|20261004120000||"
       "ADT^A01|DEMO-001|T|2.5\r"
       "PID|1||DEMO-PAZIENTE^^^DEMO^MR||SINTETICO^ESEMPIO||20000101|U\r"
       "PV1|1|I\r")
ACK = ("MSH|^~\\&|SINERGIA|CSA|DEMO|LAB|20261004120000||ACK|ACK-DEMO|T|2.5\r"
       "MSA|AA|DEMO-001\r")

# chiave = nome Java (il login sovraccarico usa il suffisso runtime _1).
# scopo, semantica di data ed effetti, esempio data, eventuale esempio corpo
DETAILS = {
    "userLogin_1": (
        "Autenticare l'utente con credenziali locali",
        "Restituisce in data la stringa JWT, non un oggetto accessToken. Richiede "
        "utente attivo, tenant corrispondente e almeno un profilo attivo posseduto. "
        "Il controllo passa dall'Engine, non dalle sessioni legacy del Core.",
        "JWT_FITTIZIO_NON_VALIDO",
        {"username": "integrazione.demo", "password": "PASSWORD_FITTIZIA"}),
    "userLogin": (
        "Controllare il JWT presentato senza rinnovarlo",
        "data è lo stesso JWT ricevuto. Non cambia exp, non crea un refresh token "
        "e non prolunga la sessione. L'identità viene comunque risolta nuovamente.",
        "JWT_FITTIZIO_NON_VALIDO", None),
    "userLogout": (
        "Richiedere il logout con credenziali",
        "data è un booleano del servizio legacy delle sessioni. Non è una revoca "
        "crittografica del JWT locale; se la sessione legacy non esiste può fallire. "
        "Eliminare il token dal chiamante, anche quando non è possibile chiudere "
        "la sessione. Non inviare credenziali di un altro utente.",
        True, {"username": "integrazione.demo", "password": "PASSWORD_FITTIZIA"}),
    "userLogoutByToken": (
        "Richiedere il logout della sessione tramite token",
        "data è un booleano atteso dal Core: la PUT esterna è delegata a POST "
        "nel Core e poi PUT nello user manager. Il servizio legacy cerca una "
        "sessione online e può fallire se non esiste. Il login locale diretto "
        "all'Engine non dimostra creazione di tale sessione. "
        "Anche un esito true non garantisce revoca del JWT.",
        True, None),
    "userPasswordChange": (
        "Cambiare la password dell'identità corrente",
        "data è booleano. Lo user manager locale usa l'username autenticato "
        "propagato, non quello nel corpo. oldPassword e newPassword sono letti; "
        "passwordOld/passwordNew sono alias dei medesimi valori. confirmPassword "
        "non è confrontato dal ramo locale: verificare l'uguaglianza nel chiamante. "
        "Nessuna revoca JWT è garantita dal cambio password.",
        True, {"oldPassword": "VECCHIA_PASSWORD_FITTIZIA",
               "newPassword": "NUOVA_PASSWORD_FITTIZIA",
               "confirmPassword": "NUOVA_PASSWORD_FITTIZIA"}),
    "getUserProfilesByIdUserAndActive": (
        "Elencare i profili dell'utente corrente",
        "data è una lista dinamica di profili. Conservare gli ID restituiti, "
        "non assumere ID numerici SQL. L'utente deve già possedere un profilo "
        "risolvibile, anche per questa chiamata.",
        [{"itemId": "650000000000000000000010", "name": "Profilo demo"}], None),
    "getUserProfileByIdUserAndCurrentlyUsed": (
        "Leggere il profilo attualmente utilizzato",
        "data descrive il profilo corrente. Senza x-profile-id il confine risolve "
        "il predefinito sull'Engine; un header seleziona il contesto della richiesta, "
        "non dimostra che la preferenza persistita sia cambiata.",
        {"itemId": "650000000000000000000010", "name": "Profilo demo"}, None),
    "saveUserProfileCurrentlyUsedByIdUser": (
        "Memorizzare il profilo utilizzato",
        "jcrUUID è il profilo destinatario, diverso dal x-profile-id di contesto. "
        "Entrambi devono appartenere all'utente. data è riletto dopo la scrittura. "
        "Divergenza: il Core richiede itemId mentre l'API inoltra jcrUUID; "
        "non dare per riuscita la persistenza. Per il contesto usare x-profile-id.",
        {"itemId": "650000000000000000000010"}, None),
    "getEntities": (
        "Consultare il catalogo delle entità del profilo",
        "data è il catalogo configurato e autorizzato. Il nome tecnico entityType "
        "va ottenuto qui; etichette visibili e nomi di collection non sono sinonimi. "
        "Una lista vuota non autorizza a usare direttamente una rotta interna.",
        [{"name": "documentoDemo", "label": "Documenti demo"}], None),
    "getUserProfileEntitiesConfig": (
        "Leggere configurazioni di entità",
        "data descrive campi, tipi, contenuti, azioni e permessi correnti. "
        "entityTypes è una stringa-lista separata da virgole dal Core, non un "
        "array HTTP automatico. data è una lista di configurazioni arricchite. "
        "La configurazione governa i successivi corpi dinamici.",
        [{"name": "documentoDemo", "properties": []}], None),
    "getWidgetsConfigs": (
        "Leggere configurazioni dei widget",
        "data contiene definizioni dinamiche dei widget disponibili. "
        "Non è un elenco di item né una garanzia che tutte le risorse contenute "
        "siano leggibili dal profilo.",
        [], None),
    "findPagedItemsByFilters": (
        "Avviare una ricerca di item",
        "Il corpo viene delegato senza conversione dall'API. Il criterio illustrato "
        "usa SearchCriteriaDTO del nuovo Engine: entityList, filters, pageNumber, "
        "pageSize e sortOrder. Il controller Engine corrente restituisce "
        "List<ItemDTO>: data atteso è un array, non un envelope paginato. "
        "SearchResults con totali è usato nella persistenza interna; SearchDTO "
        "legacy con items/lastPage/searchId è un altro modello, non una "
        "promessa di questa catena. Il Core corrente "
        "richiede collectionName, che questa API non inoltra: flusso da riallineare, "
        "non una query collaudata.",
        [ITEM], SEARCH),
    "getPage": (
        "Richiedere la pagina successiva di una ricerca legacy",
        "searchId è facoltativo al confine ma va conservato e inviato se il motore "
        "lo restituisce. Non inventarlo a partire dall'ID di un item. "
        "La rotta GET non è dichiarata dal Core corrente (solo POST): possibile 405 a valle. "
        "Il nuovo Engine usa pagina esplicita nel corpo, non un cursore garantito.",
        {"items": [], "lastPage": True, "searchId": "RICERCA_FITTIZIA"}, None),
    "deleteQuery": (
        "Liberare una ricerca legacy",
        "data è l'esito dinamico della liberazione della query, non elimina item. "
        "searchId obbligatorio identifica la ricerca già restituita. La rotta "
        "DELETE non è dichiarata dal Core corrente (solo POST su quel percorso): "
        "possibile 405 a valle.",
        True, None),
    "getCount": (
        "Contare i risultati della ricerca legacy",
        "data è il conteggio atteso. searchId omesso non equivale a un conteggio "
        "globale garantito. La costante count delega allo stesso percorso "
        "paged con GET, ma Core vi dichiara solo POST: possibile 405. "
        "Il nuovo Engine restituisce una lista, non espone totalElements "
        "in questa catena. Un conteggio raw interno può precedere "
        "il post-filtro ACE sugli item.",
        1, None),
    "getUserProfileNotificationsUnread": (
        "Contare le notifiche non lette",
        "data è un intero del profilo corrente; non il totale di altri profili. "
        "L'identità valida non assicura che il mapping notifiche downstream "
        "sia stato configurato nell'installazione.",
        2, None),
    "getAllPagedUserProfileNotificationsItemsByUserProfile": (
        "Leggere una pagina di notifiche",
        "data contiene la pagina dinamica. offset è l'offset richiesto dal servizio "
        "notifiche, non searchId. Ordinamento e nomi di campo devono essere "
        "supportati a valle. La lettura non marca automaticamente come lette.",
        {"items": [{"id": "NOTIFICA_DEMO", "text": "Notifica sintetica"}]}, None),
    "saveReadUserProfileNotification": (
        "Marcare una notifica come letta",
        "data booleano. Usare idUserProfileNotification ottenuto dalla lista del "
        "profilo, mai un ID di item. Modifica lo stato della notifica selezionata.",
        True, None),
    "saveReadAllUserProfileNotification": (
        "Marcare tutte le notifiche del profilo come lette",
        "data booleano. La scrittura interessa tutte le notifiche del profilo "
        "corrente, non soltanto la pagina appena letta.",
        True, None),
    "getItemByJcrUUID": (
        "Leggere un item con dati, azioni e permessi",
        "data è il DTO filtrato dell'item, non il documento Mongo grezzo. "
        "Usare l'ID restituito dalla ricerca. Il Core richiede itemId e "
        "collectionName, mentre API inoltra itemJCRUUID: integrazione non allineata.",
        ITEM, None),
    "getNewItemActionsPermissions": (
        "Ottenere un modello iniziale per un nuovo item",
        "data è il modello con valori iniziali e permessi: questa GET non salva "
        "l'item. containerJcrUUID è contesto workflow, non cartella padre. "
        "È obbligatorio al confine, ma a valle si chiama containerId ed è facoltativo. "
        "Non è esposto parentId dalla API esterna. Gli header di origine sono "
        "metadati opzionali e non autorizzano la creazione.",
        {"entityName": "documentoDemo", "data": {"titolo": "", "stato": "BOZZA"}}, None),
    "getItemVersions": (
        "Elencare le versioni dell'asset",
        "data è il catalogo delle versioni. Non promette il versionamento di ogni "
        "item applicativo. Usare gli identificatori versione restituiti, non "
        "numeri inventati; il parametro esterno itemJcrUUID indica qui l'asset.",
        [{"version": "1.0", "name": "demo.txt"}], None),
    "runActionOnItem": (
        "Eseguire un'azione ammessa sull'item",
        "data è il risultato dinamico dell'azione. Il corpo deve derivare dal "
        "modello letto e conservare ID, metadati e campi richiesti. actionName "
        "deve essere presente fra le azioni autorizzate nella configurazione "
        "corrente; il nome SALVA è solo l'ipotesi della configurazione demo. "
        "Le regole possono sostituire il built-in, scrivere o avviare workflow. "
        "Nessuna idempotenza implicita.",
        ITEM, ITEM),
    "getAllItemHistories": (
        "Consultare lo storico dell'item",
        "data è lo storico dinamico. search è una stringa facoltativa inoltrata "
        "come filtro, non un oggetto query standard. Il Core corrente la richiede: "
        "facoltatività al confine non significa facoltatività end-to-end. "
        "La lettura non ripristina una versione né un workflow.",
        [], None),
    "getAllItemNotesAttachs": (
        "Leggere note e allegati associati",
        "data è la lista dinamica richiesta; note e attachment sono booleani "
        "obbligatori indipendenti. true/false devono essere valori HTTP "
        "convertibili in Boolean. Non restituisce automaticamente i file binari.",
        {"notes": [], "attachments": []}, None),
    "createItemNote": (
        "Creare e associare una nota",
        "data booleano dell'adapter API, non ID della nota. Il modello Engine "
        "della nota usa text; altri campi dipendono dalla configurazione. "
        "Rileggere le associazioni per ottenere l'ID della nota. "
        "Il Core richiede itemId e collectionName non inoltrati con quei nomi.",
        True, {"text": "Nota sintetica di integrazione"}),
    "updateItemNote": (
        "Aggiornare una nota associata",
        "data booleano. jcrUUID identifica la nota, itemJcrUUID l'item padre. "
        "Non scambiare i due. Riutilizzare il modello della nota corrente. "
        "A valle i nomi sono noteId e itemId con collectionName: disallineamento.",
        True, {"text": "Nota sintetica aggiornata"}),
    "deleteItemNote": (
        "Rimuovere l'associazione della nota",
        "data booleano. La semantica richiesta è rimozione della relazione; "
        "non presumere cancellazione globale della nota se condivisa. "
        "A valle gli header noteId/itemId/collectionName non coincidono.",
        True, None),
    "saveItemAttach": (
        "Caricare un allegato associato all'item",
        "data booleano, non contenuto binario. Divergenza: il controller dichiara "
        "@RequestBody MultipartFile, non @RequestPart. Non esiste un binding "
        "multipart standard dimostrato per questa rotta. L'esempio -F è solo "
        "diagnostico, non una ricetta di upload funzionante. Il servizio converte "
        "il file in FileDTO per il Core se il binding riesce.",
        True, "file"),
    "deleteItemAttach": (
        "Rimuovere un allegato dall'item",
        "data booleano. jcrUUID è l'allegato ottenuto dalle associazioni, non il "
        "nome del file. Il Core usa attachmentId/itemId/collectionName: "
        "l'inoltro API corrente non è allineato.",
        True, None),
    "getAllItemTags": (
        "Elencare i tag associati",
        "data è lista di tag con ID utilizzabili nelle associazioni. Un tag è "
        "una risorsa tecnica, non necessariamente un'entità configurabile "
        "autonoma. Il Core richiede itemId.",
        [{"itemId": "650000000000000000000030", "name": "DEMO"}], None),
    "associateItemTag": (
        "Associare un tag esistente",
        "data booleano. tagJcrUUID identifica un tag esistente; non è testo "
        "libero. Richiede autorizzazioni di scrittura e campo tag. A valle "
        "tagId/itemId non coincidono con gli header API.",
        True, None),
    "saveItemTag": (
        "Creare un tag e associarlo",
        "data booleano: il testo è nell'header tag, non in JSON. Rileggere "
        "la lista per l'ID. Retry non controllati possono creare risorse "
        "duplicate. Il Core richiede itemId; collectionName è facoltativo a valle.",
        True, None),
    "deleteItemTag": (
        "Rimuovere l'associazione con un tag",
        "data è l'esito dinamico della rimozione. Non promette cancellazione "
        "globale del tag. Il Core richiede tagId/itemId.",
        True, None),
    "getItemWorkflowImage": (
        "Leggere l'immagine del workflow",
        "data contiene byte[] serializzato in JSON, tipicamente stringa Base64 "
        "con Jackson. Questa rotta non restituisce direttamente image/png "
        "né un download octet-stream. Richiede workflow associato all'item; "
        "il Core richiede itemId/collectionName.",
        "SU1NQUdJTkVfREVNTw==", None),
    "findItemsReferenceByFilters": (
        "Cercare item utilizzabili in un riferimento",
        "data dipende dalla proprietà di riferimento e dai filtri. entityType "
        "e propertyName identificano l'entità/proprietà configurate, non la "
        "collection arbitraria. filters è il corpo dinamico. search e searchId "
        "sono opzionali qui ma obbligatori nel Core; limit è inoltrato "
        "dall'API ma non consumato dal controller Core corrente. Secondo hop: "
        "Entity invia POST /search/weakReference mentre Engine dichiara GET; "
        "filters e searchKey non sono parametri del controller Engine corrente.",
        [{"itemId": "650000000000000000000002", "label": "Riferimento demo"}], SEARCH),
    "findAvailableValuesByFilters": (
        "Leggere valori disponibili per proprietà",
        "data dipende dai provider configurati per le proprietà. "
        "propertyNameList è separata da virgole dal controller Engine. "
        "itemJcrUUID omesso indica contesto nuovo solo se supportato a valle. "
        "Non sono valori universalmente enumerabili. Core usa itemId/collectionName.",
        {"stato": ["BOZZA", "APPROVATO"]}, None),
    "lockAsset": (
        "Bloccare un asset per la lavorazione",
        "data è l'esito dinamico del lock. jcrUUID è ID asset, non ID item padre. "
        "Il lock non estende JWT e non equivale a una transazione. "
        "Core richiede itemId e collectionName anziché jcrUUID.",
        True, None),
    "unlockAsset": (
        "Rilasciare il blocco dell'asset",
        "data è esito dinamico. Richiede identità autorizzata al rilascio; "
        "non forza il lock di un altro utente. Core usa itemId/collectionName.",
        True, None),
    "uploadFile": (
        "Caricare un file temporaneo",
        "data è il descrittore dinamico del file temporaneo, da riusare "
        "nell'azione di salvataggio, non il file binario. "
        "@RequestBody MultipartFile non dimostra binding multipart standard: "
        "esempio diagnostico non garantito, come per gli allegati.",
        {"itemId": "650000000000000000000020", "name": "demo", "extension": "txt"}, "file"),
    "uploadFileAndRunAction": (
        "Caricare un file ed eseguire un'azione",
        "Multipart esplicito: file è la parte binaria; dataItem è un campo "
        "testuale contenente JSON, non una parte application/json. Deve "
        "contenere data.sinergiaFileAsset.asset.assetList come array: il "
        "controller aggiunge il descrittore del file e delega l'azione. "
        "data è il risultato dinamico dell'azione. Upload e azione non "
        "sono una transazione atomica; un errore può lasciare un file temporaneo.",
        ITEM, {"itemId": "650000000000000000000001", "entityName": "documentoDemo",
               "data": {"titolo": "Documento sintetico",
                        "sinergiaFileAsset": {"asset": {"assetList": []}}}}),
    "downloadFile": (
        "Scaricare un file o una sua versione",
        "Il corpo di successo è binario, non ResultResponse. itemJcrUUID "
        "identifica l'asset; version omesso richiede la versione di default "
        "downstream. Content-Disposition propone nome ed estensione; il "
        "chiamante deve sanificare il nome prima di scriverlo su disco. "
        "Core richiede itemId invece di itemJCRUUID e version obbligatoria.",
        None, None),
    "downloadMultiFile": (
        "Scaricare più file in un archivio",
        "Il successo è binario con Content-Disposition, non lista JSON. "
        "Il tipo octet-stream non garantisce MIME ZIP anche se l'implementazione "
        "può produrre un archivio. itemJcrUUIDList è una stringa-lista; "
        "Nel primo hop il nome itemJCRUUIDList coincide ignorando maiuscole. "
        "Entity inoltra query entityId mentre Engine richiede entityIds come "
        "List<String>: disallineamento nel secondo hop. Il contratto di lista "
        "esterno non è collaudato, esempio con un solo ID.",
        None, None),
    "deleteItemAsset": (
        "Rimuovere un asset associato",
        "data booleano. itemJcrUUID è padre e assetJcrUUID è asset. La "
        "cancellazione è distruttiva e può eliminare il file associato: "
        "non confonderla con unlock. Core usa itemId/assetId/collectionName.",
        True, None),
    "deleteItemAssetsMulti": (
        "Rimuovere più asset associati",
        "data booleano. assetJcrUUIDList è stringa-lista, non array JSON. "
        "Nessuna atomicità o rollback multi-file dichiarati. Core usa "
        "itemId/assetIdList/collectionName; esempio con un solo ID.",
        True, None),
    "deleteItemAssetVersion": (
        "Eliminare una versione di asset",
        "data dinamico. version deve provenire dal catalogo dell'asset. "
        "Operazione distruttiva: non eseguire in Swagger su dati reali. "
        "Core richiede assetId invece di assetJcrUUID.",
        True, None),
    "restoreItemAssetVersion": (
        "Ripristinare una versione di asset",
        "data è il risultato del ripristino. increaseType è stringa "
        "di strategia versione delegata, non enum imposto dall'API. "
        "L'AssetService Engine riconosce major/minor senza distinguere maiuscole. "
        "Crea una nuova versione del contenuto recuperato, con metadato restoredFrom, "
        "anziché cancellare il passato. Core usa assetId/collectionName.",
        True, None),
    "updateItemAssetVersion": (
        "Caricare il contenuto di una nuova versione",
        "data dinamico. assetJcrUUID è l'asset da aggiornare. Il binding "
        "@RequestBody MultipartFile non è un multipart standard verificato; "
        "l'esempio -F è diagnostico. Core richiede assetId, increaseType e collectionName.",
        {"version": "1.1"}, "file"),
    "getAllItemAssets": (
        "Elencare gli asset dell'item",
        "data descrive asset associati, ID e metadati; non contiene "
        "necessariamente il binario. Permessi sui contenuti/asset possono "
        "differire da quelli sull'item padre. Core usa itemId/collectionName.",
        [{"itemId": "650000000000000000000020", "name": "demo.txt"}], None),
    "relatedItems": (
        "Leggere item correlati",
        "data è la lista dinamica dei riferimenti all'item. Non è l'albero "
        "delle cartelle e non espone automaticamente parentId. Rispetta "
        "i permessi del profilo. Core usa itemId/collectionName.",
        [], None),
    "saveItemUserProfileFavorite": (
        "Aggiungere l'item ai preferiti del profilo",
        "data dinamico. La preferenza è per-profilo: non sovrascrive "
        "i preferiti altrui e non rende pubblico l'item. "
        "Core usa itemId/collectionName.",
        True, None),
    "deleteItemUserProfileFavorite": (
        "Rimuovere l'item dai preferiti del profilo",
        "data dinamico; non cancella l'item né preferenze di altri profili. "
        "Core usa itemId/collectionName.",
        True, None),
    "getItemCollaborators": (
        "Elencare collaboratori dell'item",
        "data dinamico descrive profili/strutture e permessi concessi. "
        "Non è l'elenco globale degli utenti. Core usa itemId/collectionName.",
        [], None),
    "addItemCollaborators": (
        "Aggiungere collaboratori all'item",
        "data dinamico. profileJcrUUIDList identifica profili destinatari; "
        "permission è stringa configurata, non ruolo arbitrario. notify "
        "obbligatorio controlla la notifica, text è il testo opzionale. "
        "Modifica autorizzazioni e può inviare notifiche. Core usa "
        "itemId/profileIdList/collectionName: inoltro non allineato.",
        True, None),
    "removeItemCollaborators": (
        "Rimuovere un collaboratore",
        "data dinamico. structuredJcrUUID è l'identità strutturata "
        "restituita dall'elenco, non necessariamente userId. "
        "Riduce accessi; Core usa structuredId/itemId/collectionName.",
        True, None),
    "executeRule": (
        "Eseguire una regola applicativa",
        "Il corpo è un DTO di invocazione con name, parameters ed entityIdList, "
        "non il DTO Admin contenente code/language. data è arbitrario secondo "
        "la regola già configurata. Non inviare codice Java. Il permesso "
        "di rotta non restringe il nome regola; l'affidabilità dei permessi "
        "calcolati resta un tema distinto. Una regola può scrivere dati "
        "anche quando il suo nome sembra descrivere una consultazione.",
        {"esito": "DEMO"}, {"name": "RegolaDemo", "parameters": {
            "itemId": "650000000000000000000001"}, "entityIdList": []}),
    "hl7": (
        "Inviare un messaggio HL7 v2.5 tramite REST",
        "Inviare ER7 come text/plain UTF-8, segmenti CR, non JSON "
        "né framing MLLP. Sono ammessi ADT A01/A04/A08, MSH-11 P/T/D, "
        "MSH-3, MSH-5, MSH-10, PID-3 e PID-5 richiesti. data è ACK ER7: "
        "AA solo se la regola HL7 restituisce Boolean true; AE per false/null/"
        "altro o errore downstream; AR per messaggio interpretabile ma "
        "non ammesso. MSA-2 conserva MSH-10. HTTP 200 non è accettazione. "
        "Il timeout durante l'esecuzione regola viene convertito in AE, "
        "non necessariamente in HTTP 504. Nessuna deduplicazione garantita.",
        ACK, HL7),
}

VALUES = {
    "jcrUUID": "650000000000000000000010",
    "itemJcrUUID": "650000000000000000000001",
    "itemJcrUUIDList": "650000000000000000000020",
    "containerJcrUUID": "CONTAINER_DEMO",
    "entityType": "documentoDemo", "entityTypes": "documentoDemo",
    "jcrUUIDOrigin": "650000000000000000000002", "textOrigin": "Origine demo",
    "actionName": "SALVA", "version": "1.0",
    "assetJcrUUID": "650000000000000000000020",
    "assetJcrUUIDList": "650000000000000000000020",
    "tagJcrUUID": "650000000000000000000030",
    "limit": "10", "offset": "0", "orderBy": "data.titolo", "type": "ASC",
    "searchId": "RICERCA_FITTIZIA", "search": "demo",
    "propertyName": "documentoCollegato", "propertyNameList": "stato",
    "note": True, "attachment": True, "tag": "DEMO", "increaseType": "MAJOR",
    "profileJcrUUIDList": "650000000000000000000010",
    "permission": "PERMESSO_DEMO", "notify": False, "text": "Invito sintetico",
    "structuredJcrUUID": "650000000000000000000010",
    "idUserProfileNotification": "NOTIFICA_DEMO", "x-tenant-id": "tenant-demo",
}
PARAMETERS = {
    "itemJcrUUID": "ID restituito dell'item; per versions/download indica l'asset. "
                   "Nome legacy, String; formato non imposto dal controller.",
    "jcrUUID": "ID profilo su currentlyUsed, ID nota su notes, ID allegato su attachs "
               "oppure ID asset su lock/unlock: dipende dalla scheda, non è intercambiabile.",
    "assetJcrUUID": "ID asset restituito dall'elenco asset, non ID dell'item padre.",
    "tagJcrUUID": "ID del tag esistente restituito dalla lista tag.",
    "structuredJcrUUID": "Identificatore strutturato del collaboratore ottenuto dall'elenco.",
    "entityType": "Nome tecnico di entità restituito dal catalogo, non etichetta né tenant.",
    "propertyName": "Nome tecnico della proprietà di riferimento nella configurazione dell'entità.",
    "idUserProfileNotification": "ID della notifica del profilo restituito dalla pagina notifiche.",
    "note": "Booleano: includere le note nella lettura.",
    "attachment": "Booleano: includere gli allegati nella lettura.",
    "notify": "Booleano: inviare la notifica ai collaboratori, se supportato a valle.",
    "text": "Testo opzionale di notifica, non identità del collaboratore.",
    "tag": "Testo del tag da creare; non ID di un tag esistente.",
    "jcrUUIDOrigin": "ID di origine opzionale del modello nuovo; non autorizza accessi.",
    "textOrigin": "Testo di origine opzionale; non è un riferimento autenticato.",
    "x-tenant-id": "Tenant del login; nel logout deve coincidere con il realm del JWT.",
    "limit": "Numero richiesto di elementi; String nel controller, valore numerico testuale a valle.",
    "offset": "Offset numerico testuale; non è un cursore searchId.",
    "orderBy": "Nome tecnico del campo ordinabile supportato a valle.",
    "type": "Direzione di ordinamento testuale (ASC nella configurazione demo); non è entityType.",
    "searchId": "ID di ricerca restituito dal motore legacy; non generarlo nel chiamante.",
    "entityTypes": "Nomi tecnici separati da virgole nel Core; esempio con un solo nome.",
    "propertyNameList": "Nomi tecnici separati da virgole nel controller Engine; esempio con un solo nome.",
    "itemJcrUUIDList": "Stringa-lista degli ID asset; esempio con un solo ID. Separatore da verificare.",
    "assetJcrUUIDList": "Stringa-lista di asset associati; esempio con un solo ID. Separatore da verificare.",
    "profileJcrUUIDList": "Stringa-lista di profili destinatari; separatore da verificare.",
    "containerJcrUUID": "Contesto workflow; non è il padre gerarchico. Non inventare un container operativo.",
    "actionName": "Nome esatto dell'azione già configurata e ammessa per il profilo/item.",
    "version": "Identificatore testuale di versione restituito dall'elenco versioni.",
    "increaseType": "Strategia di incremento delegata; nessun enum garantito al confine.",
    "permission": "Permesso di collaborazione ammesso dalla configurazione; non privilegio libero.",
    "search": "Filtro testuale facoltativo qui; sintassi definita dal servizio downstream.",
}