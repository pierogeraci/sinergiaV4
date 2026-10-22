---
name: Metodi SinergiaSDK per file, allegati, entità
description: scelte di design nei metodi aggiunti a SinergiaSDK per le regole Janino
---
SinergiaSDK espone uploadFile, addAttachment, getFileContent, deleteAttachment, listAttachments, getEntityDefinition,
getItemByField, updateItem. Delegano ai use case esistenti (FileUseCase, NoteAndAttachmentUseCase, SinergiaEntityUseCase,
ItemSaveUseCase), iniettati @Lazy con costruttore esplicito (niente @RequiredArgsConstructor: Lombok non copia @Lazy).

- deleteAttachment(itemId, collectionName, attachmentId, params): la collection serve, dal solo itemId non è risalibile.
- Nella mappa di uploadFile la chiave dell'id è `Id` (maiuscola) in `resources`/`upload`; la versione è null.
- getFileContent: versione vuota/null = ultima; id = id GridFS o itemId associato.
- updateItem passa da ItemSaveUseCase (validazione, titolo, audit); rifiuta campi di sistema e valori null.
- getItemByField: ambiguo (>1 risultato) = eccezione; prefisso `data.` aggiunto se assente.
- Ogni nuovo metodo dell'SDK è bloccato nel proxy di test read-only finché non è in READ_ONLY_METHODS.
- Il surefire non è scaricabile (repo bloccato): gli unit test non girano, verificare con una regola temporanea su /ws-impl/rules.

**Why:** la regola di protocollo chiamava gli endpoint HTTP /ws-impl a mano.
**How to apply:** nuovi metodi SDK = interfaccia + Impl + allow-list se di sola lettura + aggiornare i test che costruiscono SinergiaSDKImpl.

**Stato locale:** InsertProtocolApi usa ora l'SDK (niente HTTP). In questo DB locale non esiste l'entità/collection `protocolFolder`: la regola con il vincolo cartella fallisce ("Cartella ... non trovata"). Per collaudare in locale si carica nel RuleModel una copia con `String folderId = null;`, mai nel file consegnato.
