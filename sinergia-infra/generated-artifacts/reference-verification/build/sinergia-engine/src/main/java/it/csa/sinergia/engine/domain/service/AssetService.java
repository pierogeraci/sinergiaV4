package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.AssetUseCase;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.persistence.ConstFileMetadataField.CREATION_PROFILE;
import static it.csa.sinergia.engine.infrastructure.persistence.ConstFileMetadataField.MODIFICATION_PROFILE;

@RequiredArgsConstructor
@Slf4j
public class AssetService implements AssetUseCase {

    private final MongoDbFileManagementAdapter mongoDbFileManagementAdapter;

    private final FileService fileService;

    private final MongoDbAdapter<ItemDocument> mongoDbAdapter;

    private final SinergiaSDKUseCase sinergiaSDKUseCase;

    private final SinergiaEntityUseCase sinergiaEntityUseCase;

    private final SearchCriteriaMapper searchCriteria2QueryMapper;
    private final ProfileManagementInterface profileManagementInterface;

    @Value("${file.content-types}")
    private String contentTypes;

    /**
     * La scheda Documenti dipende dai contenuti configurati sull'entità, non dagli
     * asset già caricati nell'item. I riferimenti byReference sono item separati.
     */
    @Override
    public boolean hasEmbeddedSinergiaDocContent(String entityName, String tenantId) {
        SinergiaEntity parent;
        try {
            parent = sinergiaEntityUseCase.findByNameLastVersionAnyStatus(entityName, tenantId);
        } catch (ResourceNotFoundBusinessException e) {
            // Le entità legacy/JCR hanno una config Client ma non una definizione Mongo.
            log.debug("Nessuna definizione Mongo per '{}': tab Documenti non configurato.", entityName);
            return false;
        }
        if (parent.getContents() == null) {
            return false;
        }
        Map<String, Optional<SinergiaEntity>> assetEntityCache = new HashMap<>();
        for (SinergiaContent content : parent.getContents()) {
            if (content == null || Boolean.TRUE.equals(content.getByReference())
                    || content.getContent() == null) {
                continue;
            }
            String containedName = HierarchyContentResolver.name(
                    content.getContent(), tenantId, sinergiaEntityUseCase);
            if (resolveAssetEntity(containedName, tenantId, assetEntityCache) != null) {
                return true;
            }
        }
        return false;
    }


    /**
     * Carica una nuova versione dell'asset associato a un Item.
     * Se increaseType è "major" o "minor" nel FileModel, calcola la nuova versione partendo
     * dalla versione massima presente in GridFS per l'itemId indicato, aggiornando i metadati.
     * Successivamente salva il file tramite FileService e aggiorna il campo data.resources dell'Item.
     *
     * Validazioni: fileModel non nullo; esistenza del file precedente per il calcolo della versione.
     *
     * @param fileModel      modello contenente stream, metadati (itemId, tenantId, increaseType, ecc.)
     * @param collectionName nome della collezione Mongo in cui è salvato l'Item
     * @return               true se l'Item è stato aggiornato correttamente, altrimenti false
     * @throws IllegalArgumentException          se fileModel è nullo
     * @throws ResourceNotFoundBusinessException se non esiste alcun file per l'itemId indicato
     */
    @Override
    public Boolean uploadAssetNewVersion(FileModel fileModel, String collectionName) {
        if (fileModel == null) {
            throw new IllegalArgumentException(FILE_MODEL_NULL_ERROR_CODE);
        }
        String versionNumber = null;
        boolean isMajorVersion = "major".equalsIgnoreCase(fileModel.getIncreaseType());
        boolean isMinorVersion = "minor".equalsIgnoreCase(fileModel.getIncreaseType());
        if (isMajorVersion || isMinorVersion) {
            Optional<GridFsResource> maxVersionFile = getMaxVersionFile(fileModel.getItemId(), fileModel.getTenantId());
            if (maxVersionFile.isEmpty()) {
                throw new ResourceNotFoundBusinessException("FILE with ID " + fileModel.getItemId() + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
            }
            String currentVersion = maxVersionFile.get().getGridFSFile().getMetadata().getString(VERSION);
            if (currentVersion != null && !currentVersion.isBlank()) {
                String[] parts = currentVersion.split("\\."); // dividi in major.minor
                int major = Integer.parseInt(parts[0]);
                if (isMajorVersion) {
                    versionNumber = (major + 1) + ".0";
                } else {
                    int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                    versionNumber = major + "." + (minor + 1);
                }
            } else {
                // Gli asset creati prima del versionamento non hanno metadata.itemId/version.
                // La prima sostituzione li porta esplicitamente alla versione iniziale.
                versionNumber = "1.0";
            }
        }
        fileModel.setVersionNumber(versionNumber);
        LinkedHashMap<String, Object> response = fileService.uploadFile(fileModel);
        LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
        LinkedHashMap<String, Object> fileResources = (LinkedHashMap<String, Object>) response.get(RESOURCES);
        LinkedHashMap<String, Object> upload = (LinkedHashMap<String, Object>) response.get(UPLOAD);
        resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileResources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
        resources.put(PROPERTY_ORIGINAL_FILE_NAME, fileModel.getFileName());
        resources.put(PROPERTY_FILE_EXTENSION, fileResources.get(PROPERTY_FILE_EXTENSION));
        resources.put(MIME_TYPE, upload.get(MIME_TYPE));
        resources.put(PROPERTY_FILE_SIZE, fileResources.get(PROPERTY_FILE_SIZE));
        resources.put(PROPERTY_ENCODING, upload.get(CONTENT_TYPE));
        resources.put(PROPERTY_RESOURCES_ID, upload.get(ID));
        resources.put(VERSION, fileResources.get(VERSION));
        resources.put(PROPERTY_DESCRIPTION, null);
        resources.put(PROPERTY_EXTERNAL_LINK, null);

        UpdateResult resp = mongoDbAdapter.replaceFieldValue(new ObjectId(fileModel.getItemId()), DATA + RESOURCES, resources, null, null, fileModel.getTenantId(), collectionName, fileModel.getCreationProfile());

        if (resp != null && resp.getModifiedCount() > 0) {
            return Boolean.TRUE;
        }

        // Fallback per asset embedded: il jcrUUID non corrisponde a nessun documento di primo livello
        // nella collezione, ma l'asset è annidato in data.sinergiaFileAsset.<entityName>.assetList[].
        // Aggiorniamo il campo resources dell'elemento corretto tramite arrayFilters.
        log.info("uploadAssetNewVersion: nessun documento top-level aggiornato per assetId={}; provo fallback embedded.", fileModel.getItemId());
        UpdateResult embeddedResp = mongoDbAdapter.updateEmbeddedAssetResources(
                fileModel.getItemId(), resources, fileModel.getTenantId(), collectionName);
        if (embeddedResp != null && embeddedResp.getModifiedCount() > 0) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    /**
     * Gli asset embedded creati dalle versioni precedenti non hanno metadata.itemId:
     * in quel caso il loro jcrUUID coincide con l'identificativo GridFS.
     */
    private Optional<GridFsResource> getMaxVersionFile(String itemId, String tenantId) {
        Optional<GridFsResource> versionFile =
                mongoDbFileManagementAdapter.getMaxVersionFileByItemId(itemId, tenantId);
        if (versionFile.isEmpty() && ObjectId.isValid(itemId)) {
            return mongoDbFileManagementAdapter.getFileById(new ObjectId(itemId), tenantId);
        }
        return versionFile;
    }

    /**
     * Restituisce tutte le versioni del file associate a un item.
     * Per ciascuna versione popola informazioni di base e, se il content type è supportato,
     * anche una preview base64 (thumbnail).
     *
     * Validazioni: itemId, collectionName e tenantId non nulli.
     *
     * @param itemId         id dell'item a cui sono associati i file in GridFS
     * @param collectionName nome della collezione Mongo nella quale risiede l'item
     * @param tenantId       identificativo del tenant
     * @return               elenco ordinato di VersionDTO con metadati e, se applicabile, preview
     * @throws IllegalArgumentException          se uno dei parametri obbligatori è nullo
     * @throws ResourceNotFoundBusinessException se non esistono file per l'item indicato
     * @throws TechnicalException                se la generazione della thumbnail fallisce
     */
    @Override
    public List<VersionDTO> getItemVersions(String itemId, String collectionName, String tenantId) {
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");

        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        List<VersionDTO> itemVersions = new ArrayList<>();
        SearchFilter filterItemId = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, itemId);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterItemId));
        Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
        List<GridFsResource> itemFileList = mongoDbFileManagementAdapter.getFiles(query, tenantId);

        // Fallback per asset embedded legacy: metadata.itemId non valorizzato,
        // ma il loro jcrUUID coincide con l'ID GridFS del file originale.
        // Lo includiamo sempre in fondo alla lista (è la versione più vecchia / pre-versionamento),
        // evitando duplicati nel caso in cui fosse già presente (id GridFS corrisponde).
        try {
            Optional<GridFsResource> legacyOpt = mongoDbFileManagementAdapter.getFileById(new ObjectId(itemId), tenantId);
            if (legacyOpt.isPresent()) {
                ObjectId legacyId = legacyOpt.get().getGridFSFile().getObjectId();
                boolean alreadyInList = itemFileList.stream()
                        .anyMatch(r -> r.getGridFSFile().getObjectId().equals(legacyId));
                if (!alreadyInList) {
                    List<GridFsResource> merged = new ArrayList<>(itemFileList);
                    merged.add(legacyOpt.get()); // file originale in fondo (più vecchio)
                    itemFileList = merged;
                }
            }
        } catch (Exception e) {
            log.debug("getItemVersions: fallback legacy non ha trovato file per ID={}: {}", itemId, e.getMessage());
        }

        if (itemFileList.isEmpty()) {
            throw new ResourceNotFoundBusinessException("FILES with itemId " + itemId + " not founds", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }

        for (GridFsResource gridFsResource : itemFileList) {
            VersionDTO versionDTO = new VersionDTO();
            Document metadata = gridFsResource.getGridFSFile().getMetadata();
            populateVersionPreview(versionDTO, gridFsResource, metadata, tenantId);
            versionDTO.setVersion(metadata == null ? null : (String) metadata.get(VERSION));
            String lastUser = metadata == null
                    ? null
                    : metadata.get(MODIFICATION_PROFILE) == null
                    ? (String) metadata.get(CREATION_PROFILE)
                    : (String) metadata.get(MODIFICATION_PROFILE);
            versionDTO.setLastModifiedBy(getWeakReferenceMapProfileById(lastUser, tenantId));
            Date modificationDate = metadata == null ? null : (Date) metadata.get("modificationDate");
            versionDTO.setLastModified(modificationDate == null ? null : formatter.format(modificationDate));
            versionDTO.setOriginalFileName(gridFsResource.getFilename());
            versionDTO.setRestoredFrom(metadata == null ? null : (String) metadata.get("restoredFrom"));
            itemVersions.add(versionDTO);
        }


        return itemVersions;
    }

    /**
     * La thumbnail è un arricchimento della versione, non la versione stessa.
     * Un riferimento obsoleto, un formato inatteso o un errore di lettura non devono
     * rendere inutilizzabile l'intera cronologia.
     */
    private void populateVersionPreview(VersionDTO versionDTO,
                                        GridFsResource gridFsResource,
                                        Document metadata,
                                        String tenantId) {
        if (metadata == null
                || !List.of(contentTypes.split(",")).contains(gridFsResource.getContentType())) {
            return;
        }

        Object thumbnailReference = metadata.get("thumbnailId");
        if (thumbnailReference == null) {
            return;
        }

        ObjectId thumbnailId = toObjectId(thumbnailReference);
        if (thumbnailId == null) {
            log.debug("getItemVersions: riferimento thumbnail non valido per il file {}: {}",
                    gridFsResource.getFilename(), thumbnailReference);
            return;
        }

        try {
            versionDTO.setPreview(mongoDbFileManagementAdapter.getThumbnailAsBase64(thumbnailId, tenantId));
        } catch (IOException | ResourceNotFoundBusinessException e) {
            log.debug("getItemVersions: thumbnail {} non recuperabile per il file {}: {}",
                    thumbnailId, gridFsResource.getFilename(), e.getMessage());
        } catch (RuntimeException e) {
            // Anche un errore tecnico di una risorsa accessoria non deve bloccare
            // la visualizzazione dei metadati delle altre versioni.
            log.warn("getItemVersions: errore nel recupero della thumbnail {} per il file {}",
                    thumbnailId, gridFsResource.getFilename(), e);
        }
    }

    private ObjectId toObjectId(Object thumbnailReference) {
        if (thumbnailReference instanceof ObjectId objectId) {
            return objectId;
        }
        if (thumbnailReference instanceof String reference && ObjectId.isValid(reference)) {
            return new ObjectId(reference);
        }
        return null;
    }

    /**
     * Ripristina una versione precedente del file associato all'item e aggiorna l'Item a puntare a tale versione.
     * Dopo il ripristino, se specificato increaseType ("major"/"minor"), aggiorna anche il metadato VERSION
     * del file ripristinato incrementandolo di conseguenza e valorizza il campo "restoredFrom".
     *
     * Validazioni: itemId, version, collectionName, tenantId, currentUser non nulli; esistenza del file richiesto.
     *
     * @param itemId         id dell'item proprietario del file
     * @param version        versione da ripristinare (formato "x.y")
     * @param increaseType   tipo di incremento da applicare alla versione ripristinata (major/minor), opzionale
     * @param collectionName nome della collezione Mongo dell'item
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che effettua l'operazione (usato per audit)
     * @return               true se l'operazione ha modificato l'Item con successo
     * @throws IllegalArgumentException           se parametri obbligatori sono nulli
     * @throws ResourceNotFoundBusinessException  se la versione richiesta non esiste
     * @throws TechnicalException                 se l'update dell'Item o dei metadati fallisce
     */
    @Override
    public Boolean restoreVersionAsset(String itemId, String version, String increaseType, String collectionName, String tenantId, String currentUser) {
        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (version == null) {
            throw new IllegalArgumentException(VERSION_NULL_ERROR_CODE);
        }
        if (currentUser == null) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }
        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        SearchFilter filterItemId = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, itemId);
        SearchFilter filterVersionNumber = new SearchFilter("metadata." + VERSION, SearchOperationType.EQ, SearchLogicalCondition.AND, version);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterItemId, filterVersionNumber));
        Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
        List<GridFsResource> resultList = mongoDbFileManagementAdapter.getFiles(query, tenantId);
        if (resultList.isEmpty()) {
            throw new ResourceNotFoundBusinessException("FILE with itemId " + itemId + " and versionNumber " + version + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }
        GridFsResource fileToRestore = resultList.get(0);
        LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
        resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileToRestore.getGridFSFile().getLength());
        resources.put(PROPERTY_ORIGINAL_FILE_NAME, fileToRestore.getFilename());
        resources.put(PROPERTY_FILE_EXTENSION, fileToRestore.getGridFSFile().getMetadata().get("fileType"));
        resources.put(MIME_TYPE, fileToRestore.getGridFSFile().getMetadata().get(MIME_TYPE));
        resources.put(PROPERTY_FILE_SIZE, fileToRestore.getGridFSFile().getLength());
        resources.put(PROPERTY_ENCODING, fileToRestore.getContentType());
        resources.put(PROPERTY_RESOURCES_ID, fileToRestore.getGridFSFile().getObjectId());
        resources.put(PROPERTY_DESCRIPTION, null);
        resources.put(PROPERTY_EXTERNAL_LINK, null);
        UpdateResult resp = mongoDbAdapter.replaceFieldValue(item.getId(), DATA + RESOURCES, resources, null, null, tenantId, collectionName, currentUser);
        if (resp != null && resp.getModifiedCount() > 0)
            log.info("version file " + version + " restored for item " + itemId);
        else {
            throw new TechnicalException("Failed to restore version file " + version + " for item " + itemId, FAILED_RESTORE_VERSION_ENTITY_ERROR_CODE, new Exception("Restore version failed"));
        }
        String newVersionNumber = version;
        if ("major".equalsIgnoreCase(increaseType)) {
            String[] parts = version.split("\\."); // dividi in major.minor
            int major = Integer.parseInt(parts[0]);
            major += 1; // incrementa la major
            newVersionNumber = major + ".0"; // resetta la minor
        } else if ("minor".equalsIgnoreCase(increaseType)) {
            String[] parts = version.split("\\."); // dividi in major.minor
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            minor += 1; // incrementa la minor
            newVersionNumber = major + "." + minor;
        }
        mongoDbFileManagementAdapter.replaceMetadataFieldValue(fileToRestore.getGridFSFile().getObjectId(), VERSION, newVersionNumber, tenantId);
        mongoDbFileManagementAdapter.replaceMetadataFieldValue(fileToRestore.getGridFSFile().getObjectId(), "restoredFrom", version, tenantId);

        return Boolean.TRUE;
    }

    /**
     * Elimina logicamente una specifica versione del file associato all'item.
     * Se la versione eliminata coincide con quella attualmente referenziata dall'Item,
     * aggiorna l'Item puntando alla versione più recente disponibile; in caso di errore, annulla la cancellazione.
     *
     * Vincoli: è necessario che esistano almeno due versioni per poter eliminare una versione (altrimenti errore).
     *
     * @param itemId         id dell'item proprietario
     * @param version        versione da eliminare (formato "x.y")
     * @param collectionName nome della collezione Mongo dell'item
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che esegue l'operazione
     * @return               true se la versione è stata eliminata correttamente; false altrimenti
     * @throws IllegalArgumentException           se parametri obbligatori sono nulli
     * @throws ResourceNotFoundBusinessException  se la versione o l'item non esistono, o se esiste una sola versione
     * @throws TechnicalException                 se il riallineamento dell'Item fallisce dopo l'eliminazione
     */
    @Override
    public Boolean deleteItemVersion(String itemId, String version, String collectionName, String tenantId, String currentUser) {
        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (version == null) {
            throw new IllegalArgumentException(VERSION_NULL_ERROR_CODE);
        }
        if (currentUser == null) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }
        boolean deleted = false;
        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        ObjectId fileItemId = (ObjectId) ((LinkedHashMap<String, Object>) item.getItemDTO().getData().get(RESOURCES)).get(PROPERTY_RESOURCES_ID);
        SearchFilter filterItemId = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, itemId);
        SearchFilter filterVersionNumber = new SearchFilter("metadata." + VERSION, SearchOperationType.EQ, SearchLogicalCondition.AND, version);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterItemId, filterVersionNumber));
        Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
        List<GridFsResource> resultList = mongoDbFileManagementAdapter.getFiles(query, tenantId);
        if (resultList == null || resultList.isEmpty()) {
            throw new ResourceNotFoundBusinessException("FILE with itemId " + itemId + " and versionNumber " + version + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }
        GridFsResource file = resultList.get(0);
        SearchCriteria searchCriteriaControl = new SearchCriteria();
        searchCriteriaControl.setFilters(List.of(filterItemId));
        Query queryControl = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteriaControl);
        List<GridFsResource> resultListControl = mongoDbFileManagementAdapter.getFiles(queryControl, tenantId);
        if (resultListControl.size() < 2) {
            throw new ResourceNotFoundBusinessException("Found only just one file version for itemid " + itemId + " Impossible delete current version file", ONLY_ONE_FILE_FOUND_IMPOSSIBLE_DELETE_ERROR_CODE);
        }
        deleted = mongoDbFileManagementAdapter.logicalDeleteFileById(file.getGridFSFile().getObjectId(), tenantId, currentUser);
        if (deleted && fileItemId != null && file.getGridFSFile().getObjectId() != null && file.getGridFSFile().getObjectId().toString().equals(fileItemId.toString())) {
            Optional<GridFsResource> maxVersionFile = mongoDbFileManagementAdapter.getMaxVersionFileByItemId(itemId, tenantId);
            if (maxVersionFile.isEmpty()) {
                mongoDbFileManagementAdapter.restoreDeletedFileById(file.getGridFSFile().getObjectId(), tenantId, currentUser);
                throw new ResourceNotFoundBusinessException("FILE with item ID " + itemId + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
            }
            GridFsResource fileToRestore = maxVersionFile.get();
            LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
            resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, fileToRestore.getGridFSFile().getLength());
            resources.put(PROPERTY_ORIGINAL_FILE_NAME, fileToRestore.getFilename());
            resources.put(PROPERTY_FILE_EXTENSION, fileToRestore.getGridFSFile().getMetadata().get("fileType"));
            resources.put(MIME_TYPE, file.getGridFSFile().getMetadata().get(MIME_TYPE));
            resources.put(PROPERTY_FILE_SIZE, fileToRestore.getGridFSFile().getLength());
            resources.put(PROPERTY_ENCODING, file.getContentType());
            resources.put(PROPERTY_RESOURCES_ID, fileToRestore.getGridFSFile().getObjectId());
            resources.put(PROPERTY_DESCRIPTION, null);
            resources.put(PROPERTY_EXTERNAL_LINK, null);
            UpdateResult resp = mongoDbAdapter.replaceFieldValue(item.getId(), DATA + RESOURCES, resources, null, null, tenantId, collectionName, currentUser);
            if (resp != null && resp.getModifiedCount() > 0)
                log.info("version file " + file.getGridFSFile().getMetadata().get(VERSION) + " restored for item " + itemId);
            else {
                mongoDbFileManagementAdapter.restoreDeletedFileById(file.getGridFSFile().getObjectId(), tenantId, currentUser);
                throw new TechnicalException("Failed to restore version file " + file.getGridFSFile().getMetadata().get(VERSION) + " for item " + itemId, FAILED_RESTORE_VERSION_ENTITY_ERROR_CODE, new Exception("Restore version failed"));
            }
        }
        return deleted;

    }

    /** Imposta il documento principale dell'item: il principale è il primo documento della lista. */
    @Override
    public Boolean setPrincipalAsset(String itemId, String assetId, String collectionName, String tenantId) {
        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (!collectionName.endsWith("Instances")) {
            collectionName = collectionName + "Instances";
        }
        if (!mongoDbAdapter.moveAssetFirst(new ObjectId(itemId), assetId, tenantId, collectionName)) {
            throw new BusinessRuleViolationException(
                    "Asset not found among the item documents",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        return true;
    }

    /**
     * Imposta il lock dell'asset versione-bile associato all'item, impedendo modifiche concorrenti lato UI/servizi.
     * L'operazione aggiorna il campo data.locked dell'Item a true.
     *
     * @param itemId         id dell'item
     * @param collectionName collezione Mongo in cui risiede l'item
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che effettua l'operazione
     * @return               true se il campo locked è stato aggiornato correttamente
     * @throws IllegalArgumentException se parametri obbligatori sono nulli
     */
    @Override
    public Boolean lockVersionableAsset(String itemId, String collectionName, String tenantId, String currentUser) {
        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (currentUser == null || currentUser.isBlank()) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }

        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        Object lockOwner = item.getItemDTO().getData().get(PROPERTY_LOCK_OWNER_PROFILE_ID);
        boolean alreadyLocked = Boolean.TRUE.equals(item.getItemDTO().getData().get(PROPERTY_LOCKED));

        if (alreadyLocked && lockOwner != null && !currentUser.equals(String.valueOf(lockOwner))) {
            throw new BusinessRuleViolationException(
                    "Asset already locked by another profile",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        if (alreadyLocked && currentUser.equals(String.valueOf(lockOwner))) {
            return true;
        }

        UpdateResult lockResult = mongoDbAdapter.updateAssetLock(
                new ObjectId(itemId), true, currentUser, tenantId, collectionName);

        if (lockResult == null || lockResult.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException(
                    "Asset lock did not update the parent item",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        return true;
    }

    /**
     * Rimuove il lock dall'asset versione-bile associato all'item, consentendo nuovamente modifiche.
     * L'operazione aggiorna il campo data.locked dell'Item a false.
     *
     * @param itemId         id dell'item
     * @param collectionName collezione Mongo in cui risiede l'item
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che effettua l'operazione
     * @return               true se il campo locked è stato aggiornato correttamente
     * @throws IllegalArgumentException se parametri obbligatori sono nulli
     */
    @Override
    public Boolean unlockVersionableAsset(String itemId, String collectionName, String tenantId, String currentUser) {

        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (currentUser == null || currentUser.isBlank()) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }

        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        boolean locked = Boolean.TRUE.equals(item.getItemDTO().getData().get(PROPERTY_LOCKED));
        Object lockOwner = item.getItemDTO().getData().get(PROPERTY_LOCK_OWNER_PROFILE_ID);

        if (!locked) {
            throw new BusinessRuleViolationException(
                    "Asset is not locked",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        if (lockOwner != null && !currentUser.equals(String.valueOf(lockOwner))) {
            throw new BusinessRuleViolationException(
                    "Asset is locked by another profile",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }

        UpdateResult unlockResult = mongoDbAdapter.updateAssetLock(
                new ObjectId(itemId), false, currentUser, tenantId, collectionName);

        if (unlockResult == null || unlockResult.getModifiedCount() == 0) {
            throw new BusinessRuleViolationException(
                    "Asset unlock did not update the parent item",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
        return true;
    }

    /**
     * Costruisce la risposta "assets" per un Item, includendo la lista degli asset e i permessi sui componenti.
     * Recupera l'Item, ricava le proprietà dell'entità correlata e compone per ciascun asset
     * una mappa con i campi standard e i valori delle proprietà; aggiunge inoltre i permessi derivati dall'entità.
     *
     * @param itemId         id dell'item
     * @param collectionName nome della collezione Mongo in cui risiede l'item
     * @param tenantId       identificativo del tenant
     * @return               mappa con chiavi "assetList" e "permissions" pronte per il front-end
     * @throws IllegalArgumentException          se parametri obbligatori sono nulli
     */
    @Override
    public LinkedHashMap<String, Object> getAssets(
            String itemId,
            String collectionName,
            String tenantId,
            String currentProfileId) {

        if (itemId == null) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (collectionName == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        // Angular passes entityJcrName (e.g. "Documento") but MongoDB collections are named
        // entityJcrName + "Instances" (e.g. "DocumentoInstances"). Normalise here so both work.
        if (!collectionName.endsWith("Instances")) {
            collectionName = collectionName + "Instances";
        }

        LinkedHashMap<String, Object> assetsDTO = new LinkedHashMap<>();
        List<LinkedHashMap<String, Object>> itemAssetList = new ArrayList<>();
        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        LinkedHashMap<String, Object> sinergiaFileAsset = (LinkedHashMap<String, Object>) item.getItemDTO().getData().get(PROPERTY_ZOON_FILE_ASSET);
        boolean locked = Boolean.TRUE.equals(item.getItemDTO().getData().get(PROPERTY_LOCKED));
        Object rawLockOwnerProfileId = item.getItemDTO().getData().get(PROPERTY_LOCK_OWNER_PROFILE_ID);
        String lockOwnerProfileId = locked && rawLockOwnerProfileId != null
                && !String.valueOf(rawLockOwnerProfileId).isBlank()
                ? String.valueOf(rawLockOwnerProfileId)
                : null;

        // sinergiaEntityModelId is stored as a top-level ItemDocument field, not inside the data map.
        // Prefer looking up the entity by its JCR name (which IS in data) so we don't depend on
        // the runtime-injected ZOON_ENTITY_MODEL_ID key that is absent in documents loaded from MongoDB.
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(item.getItemDTO().getEntityName(), tenantId);

        // Collect the distinct asset-entity names found in sinergiaFileAsset to build correct permissions later.
        Set<String> foundAssetEntityNames = new LinkedHashSet<>();

        // sinergiaFileAsset also stores embedded contents that are not assets (for example the notes
        // written under the legacy "asset" key). The tab must list assets only, so each entry is
        // classified through its own entity definition and kept only when that definition carries
        // the asset flag (sinergiaDoc). Cached per name: the same definition also supplies the
        // fields of the row, which belong to the asset entity and not to the host item.
        Map<String, Optional<SinergiaEntity>> assetEntityCache = new HashMap<>();

        // Iterate all asset-type entries in sinergiaFileAsset (e.g. "documentoAsset", "invoiceAsset"),
        // not just the legacy hardcoded "asset" key.
        if (sinergiaFileAsset != null) {
            for (Map.Entry<String, Object> entry : sinergiaFileAsset.entrySet()) {
                String assetEntityJcrName = entry.getKey();
                if (!(entry.getValue() instanceof LinkedHashMap)) continue;
                LinkedHashMap<String, Object> assetProperty = (LinkedHashMap<String, Object>) entry.getValue();
                Object rawList = assetProperty.get(ASSET_LIST);
                if (!(rawList instanceof List)) continue;
                @SuppressWarnings("unchecked")
                List<LinkedHashMap<String, Object>> assetList = (List<LinkedHashMap<String, Object>>) rawList;
                Object entityLabel = assetProperty.get(PROPERTY_ENTITY_LABEL_MULTILINGUAL);
                Object bucketEntityName = assetProperty.get("entityJcrName");
                for (LinkedHashMap<String, Object> asset : assetList) {
                    // Skip uncommitted (pending-upload) assets — they have no jcrUUID/itemId yet
                    if (asset.get("jcrUUID") == null && asset.get(PROPERTY_ITEM_ID) == null) continue;
                    // The row itself declares the entity it belongs to in the legacy bucket, where
                    // the map key ("asset") says nothing about the content actually stored.
                    String rowEntityName = firstNonBlank(
                            asset.get(PROPERTY_ENTITY_NAME), bucketEntityName, assetEntityJcrName);
                    SinergiaEntity rowEntity = resolveAssetEntity(rowEntityName, tenantId, assetEntityCache);
                    if (rowEntity == null) {
                        log.debug("getAssets: escluso contenuto non asset '{}' nell'item {}.", rowEntityName, itemId);
                        continue;
                    }
                    // I valori della riga sono quelli delle proprietà dell'entità asset: le proprietà
                    // dell'item ospite hanno in generale nomi diversi e farebbero sparire i dati.
                    LinkedHashMap<String, Object> itemAsset = setItemAsset(
                            asset, propertyNamesOf(rowEntity), tenantId, lockOwnerProfileId, currentProfileId);
                    // La riga viene esposta e autorizzata con l'entità che la classifica, non con la
                    // chiave del bucket: in un bucket legacy misto le due cose possono divergere e
                    // i permessi finirebbero su un'entità diversa da quella del contenuto.
                    itemAsset.put("entityJcrName", rowEntityName);
                    Object rowLabel = asset.get(PROPERTY_ENTITY_LABEL_MULTILINGUAL);
                    Object labelToUse = rowLabel != null ? rowLabel
                            : (rowEntityName.equals(assetEntityJcrName) ? entityLabel : null);
                    if (labelToUse != null) itemAsset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, labelToUse);
                    itemAssetList.add(itemAsset);
                    // Track the entity name so permissions are built per asset-entity, not globally.
                    foundAssetEntityNames.add(rowEntityName);
                }
            }
        }

        assetsDTO.put(ASSET_LIST, itemAssetList);

        List<SinergiaPermission> entityPermissions = sinergiaEntity.getPermissions();

        // Build one permissions entry per asset-entity found in this item.
        // When an asset entity has no policies (empty list) we fall back to granting the entity name
        // in every permission list, consistent with injectContentEntityFieldPermissions() in ItemService.
        // This lets the parent item's own permissions remain the effective gate for access.
        LinkedHashMap<String, ItemPermissionsDTO> assetsPermissions = new LinkedHashMap<>();
        for (String entityName : foundAssetEntityNames) {
            // Use the ASSET entity's own policies to decide access, not the parent entity's.
            // When documentoAsset (or similar) has no policies configured, fall back to
            // granting full access so the UI buttons (download / preview / delete) are enabled.
            List<SinergiaPermission> assetEntityPermissions;
            try {
                SinergiaEntity assetEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
                assetEntityPermissions = assetEntity.getPermissions() != null ? assetEntity.getPermissions() : List.of();
            } catch (Exception e) {
                log.warn("getAssets: impossibile caricare entità asset '{}': {}", entityName, e.getMessage());
                assetEntityPermissions = List.of();
            }
            ItemPermissionsDTO dto = setPermissionsItemDTO(assetEntityPermissions);
            if (assetEntityPermissions.isEmpty()) {
                dto.addVisible(entityName);
                dto.addWritable(entityName);
                dto.addAddable(entityName);
                dto.addRemovable(entityName);
            }
            assetsPermissions.put(entityName, dto);
        }
        // Fallback for items with no committed assets: keep backward-compatible key so the
        // frontend receives a well-formed (empty) permissions object.
        if (assetsPermissions.isEmpty()) {
            assetsPermissions.put("entityType", setPermissionsItemDTO(entityPermissions));
        }
        assetsDTO.put(PERMISSIONS, assetsPermissions);

        return assetsDTO;
    }

    /**
     * Restituisce il primo valore valorizzato fra quelli indicati, come stringa non vuota.
     * Serve a risolvere il nome dell'entità di un asset quando la riga, il bucket o la chiave
     * della mappa lo dichiarano in punti diversi.
     */
    private String firstNonBlank(Object... candidates) {
        for (Object candidate : candidates) {
            if (candidate == null) continue;
            String value = String.valueOf(candidate).trim();
            if (!value.isEmpty()) return value;
        }
        return null;
    }

    /**
     * Un contenuto embedded appartiene alla lista asset solo se la sua definizione è marcata
     * come documento/asset (flag {@code sinergiaDoc}). La verifica è fail-closed: se la definizione
     * non è risolvibile il contenuto resta fuori, perché non è possibile dimostrare che sia un asset.
     */
    private SinergiaEntity resolveAssetEntity(String entityName, String tenantId,
            Map<String, Optional<SinergiaEntity>> cache) {
        if (entityName == null) return null;
        return cache.computeIfAbsent(entityName, name -> {
            try {
                // Lo stato di pubblicazione non cambia il tipo del contenuto già salvato:
                // una definizione in Bozza resta la fonte per classificarlo.
                SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersionAnyStatus(name, tenantId);
                return entity != null && entity.isSinergiaDoc() ? Optional.of(entity) : Optional.empty();
            } catch (Exception e) {
                log.warn("getAssets: definizione '{}' non risolvibile, contenuto escluso dalla lista asset: {}",
                        name, e.getMessage());
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** Nomi delle proprietà di primo livello dell'entità asset, nell'ordine della definizione. */
    private static List<String> propertyNamesOf(SinergiaEntity entity) {
        if (entity.getProperties() == null) return List.of();
        return entity.getProperties().stream()
                .filter(Objects::nonNull)
                .map(SinergiaProperty::getPropertyName)
                .filter(name -> name != null && !name.isBlank())
                .toList();
    }

    /**
     * Legacy overload retained for direct service callers. Without a request
     * profile, no owner is marked as belonging to the current profile.
     */
    public LinkedHashMap<String, Object> getAssets(
            String itemId,
            String collectionName,
            String tenantId) {
        return getAssets(itemId, collectionName, tenantId, null);
    }

    private LinkedHashMap<String, Object> getWeakReferenceMapProfileById(String profileId, String tenantId) {
        SinergiaProfileModel profile = profileManagementInterface.getProfileById(profileId, tenantId);
        LinkedHashMap<String, Object> weakReferenceMap = new LinkedHashMap();
        weakReferenceMap.put(PROPERTY_ITEM_ID, profileId);
        weakReferenceMap.put(PROPERTY_ENTITY_NAME, PROFILE_ENTITY_NAME);
        weakReferenceMap.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, PROFILE_ENTITY_NAME);
        weakReferenceMap.put(PROPERTY_REPR, new Multilingual(profile.getLabel()));
        return weakReferenceMap;
    }

    /**
     * Costruisce la rappresentazione di un singolo asset dell'Item arricchendolo con i campi standard,
     * le proprietà dell'entità e le informazioni sull'owner (profilo corrente) in forma di weak reference.
     *
     * @param asset         mappa dell'asset di partenza (contiene id, entityName, resources, version, ecc.)
     * @param propertyNames elenco dei nomi di proprietà da riversare nell'asset
     * @param tenantId      identificativo del tenant (per risolvere il profilo)
     * @param lockOwnerProfileId id del profilo che ha acquisito il lock, null se l'item è libero
     * @param currentProfileId   id del profilo corrente, usato per valorizzare myProfile
     * @return              mappa asset arricchita pronta per la serializzazione verso il client
     */
    public LinkedHashMap<String, Object> setItemAsset(
            LinkedHashMap<String, Object> asset,
            List<String> propertyNames,
            String tenantId,
            String lockOwnerProfileId,
            String currentProfileId) {
        LinkedHashMap<String, Object> itemAsset = new LinkedHashMap<>();
        // Prefer jcrUUID field; fall back to itemId for backwards compatibility
        Object id = asset.get("jcrUUID") != null ? asset.get("jcrUUID") : asset.get(PROPERTY_ITEM_ID);
        itemAsset.put(PROPERTY_ITEM_ID, id);
        itemAsset.put("jcrUUID", id);
        itemAsset.put(PROPERTY_ENTITY_NAME, asset.get(PROPERTY_ENTITY_NAME));
        itemAsset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, asset.get(PROPERTY_ENTITY_LABEL_MULTILINGUAL));
        itemAsset.put(PROPERTY_ZOON_ASSET_VERSION, asset.get(VERSION));
        for (String name : propertyNames) {
            itemAsset.put(name, asset.get(name));
        }
        itemAsset.put(RESOURCES, asset.get(RESOURCES));
        if (lockOwnerProfileId != null) {
            LinkedHashMap<String, Object> owner = getWeakReferenceMapProfileById(lockOwnerProfileId, tenantId);
            owner.put(MY_PROFILE, lockOwnerProfileId.equals(currentProfileId));
            itemAsset.put(PROPERTY_OWNER, owner);
        }

        return itemAsset;
    }

    /**
     * Aggrega i permessi a livello di componenti a partire dalla lista di SinergiaPermission
     * e costruisce un DTO con quattro insiemi: visible, writable, addable, removable.
     *
     * @param permissionList elenco dei permessi definiti sull'entità
     * @return               DTO con le liste di componenti per ciascuna capacità
     */
    public ItemPermissionsDTO setPermissionsItemDTO(List<SinergiaPermission> permissionList) {
        ItemPermissionsDTO itemPermissionsDTO = new ItemPermissionsDTO();
        for (SinergiaPermission zoonPermission : permissionList) {
            if (zoonPermission.getReadableComponent()  != null) zoonPermission.getReadableComponent().stream().map(Component::getName).toList().forEach(itemPermissionsDTO::addVisible);
            if (zoonPermission.getWritableComponent()  != null) zoonPermission.getWritableComponent().stream().map(Component::getName).toList().forEach(itemPermissionsDTO::addWritable);
            if (zoonPermission.getAddableComponent()   != null) zoonPermission.getAddableComponent().stream().map(Component::getName).toList().forEach(itemPermissionsDTO::addAddable);
            if (zoonPermission.getRemovableComponent() != null) zoonPermission.getRemovableComponent().stream().map(Component::getName).toList().forEach(itemPermissionsDTO::addRemovable);
        }
        return itemPermissionsDTO;
    }
}
