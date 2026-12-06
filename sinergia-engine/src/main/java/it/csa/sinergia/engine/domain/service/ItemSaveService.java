package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemTitleUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.ItemValidationUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_ADDABLE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_TYPE_NOT_ADMITTED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_MAX_DEPTH_EXCEEDED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ASSET_LIST;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_FAVORITE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ITEM_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ZOON_FILE_ASSET;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;

/**
 * Implementazione della persistenza built-in dell'azione SALVA.
 *
 * <p>I passi eseguiti, nell'ordine, sono:</p>
 * <ol>
 *     <li>calcolo del titolo generico dell'item ({@code data.title}), così che la regola di
 *         validazione veda lo stesso titolo che verrà salvato;</li>
 *     <li>regola di validazione dell'entità (blocca la scrittura se produce errori);</li>
 *     <li>per un item esistente, merge dei soli campi dati provenienti dalla richiesta nel documento
 *         già persistito, così da preservare {@code taskSummary}, metadati di creazione e ogni altro
 *         campo di competenza del server che il DTO del client non trasporta;</li>
 *     <li>per un item nuovo, creazione del documento con utente e data di creazione;</li>
 *     <li>utente e data di modifica;</li>
 *     <li>conferma degli asset caricati ma non ancora committati;</li>
 *     <li>scrittura su MongoDB e allineamento di {@code itemId} / {@code jcrUUID}.</li>
 * </ol>
 */
@Slf4j
@RequiredArgsConstructor
public class ItemSaveService implements ItemSaveUseCase {

    private static final String PROPERTY_JCR_UUID = "jcrUUID";

    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper itemDocumentMapper;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final ItemValidationUseCase itemValidationUseCase;
    private final ItemTitleUseCase itemTitleUseCase;
    /** Usato per allineare metadata.itemId in GridFS dopo il commit di asset pending. */
    @SuppressWarnings("rawtypes")
    private final MongoDbFileManagementOutputPort fileManagementPort;
    /**
     * Usato solo per calcolare i permessi effettivi (addable) del padre in
     * {@link #applyHierarchyOnCreate}. Iniettato lazy: {@code ItemService} non dipende da
     * {@code ItemSaveUseCase}, quindi non c'è un ciclo, ma resta coerente con lo stile già usato
     * per {@code itemValidationUseCase}/{@code itemTitleUseCase} in questa classe.
     */
    private final ItemUseCase itemUseCase;

    /**
     * Profondità massima ammessa nella gerarchia a cartelle (Fase 4 del piano):
     * {@code sinergiaAncestors.size()} di un item non può superarla. Configurabile perché il limite
     * dipende dal caso d'uso del tenant, non è un vincolo tecnico fisso.
     */
    @Value("${sinergia.engine.config.hierarchy.max-depth}")
    private int hierarchyMaxDepth;

    @Override
    public Item save(Item item) {
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(item.getEntityName(), item.getTenantId());
        return save(sinergiaEntity, item);
    }

    @Override
    public Item save(SinergiaEntity sinergiaEntity, Item item) {
        String tenantId = item.getTenantId();

        // Il titolo generico viene calcolato prima della validazione, così che una regola che lo
        // legge veda esattamente il valore che verrà persistito.
        applyResolvedTitle(sinergiaEntity, item);

        // La regola di validazione configurata sull'entità viene eseguita prima di qualunque
        // scrittura: se produce messaggi di errore il salvataggio non avviene affatto.
        itemValidationUseCase.validate(sinergiaEntity, item);

        String currentUser = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        // I campi di audit sono calcolati dal server: ignorare quelli rimandati dal client.
        final java.util.Set<String> auditNames =
                it.csa.sinergia.engine.domain.utils.SystemProperties.effectiveNames(sinergiaEntity);
        final ItemDocument document;
        if (item.getId() != null) {
            // Item esistente: si fondono nel documento persistito i soli campi dati della richiesta.
            ItemDocument persisted = mongoDbOutputPort
                    .findByIdNotDeleted(item.getId(), tenantId, item.getCollectionName(), ItemDocument.class)
                    .orElseThrow(() -> new ResourceNotFoundBusinessException(
                            "Persisted item not found: " + item.getId(),
                            RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
            ItemDocument fromRequest = itemDocumentMapper.domainObj2OutputObject(item);
            if (fromRequest.getData() != null) fromRequest.getData().keySet().removeAll(auditNames);
            // I preferiti sono di proprietà del server: il documento è condiviso fra tutti i
            // profili e data.favorite contiene la lista di chi lo ha marcato, mentre al client
            // viene esposto il solo flag "0"/"1" del profilo chiamante. Fondere il payload senza
            // questa protezione riscriverebbe quel flag sopra la lista, cancellando i preferiti
            // di tutti gli altri utenti a ogni salvataggio di un campo qualsiasi.
            Object persistedFavorite = persisted.getData().get(PROPERTY_FAVORITE);
            java.util.Map<String, Object> persistedSharing = new java.util.HashMap<>();
            persistedSharing.put(it.csa.sinergia.engine.domain.utils.ItemCollaborators.PROPERTY_COLLABORATORS,
                    persisted.getData().get(it.csa.sinergia.engine.domain.utils.ItemCollaborators.PROPERTY_COLLABORATORS));
            // Notes/attachments are persisted by their own endpoints. A parent
            // form can still hold the snapshot from before those operations.
            preserveTechnicalReferences(persisted.getData(), fromRequest.getData());
            persisted.getData().putAll(fromRequest.getData());
            persisted.getData().put(PROPERTY_FAVORITE, persistedFavorite);
            // Anche le condivisioni sono di proprietà del server (endpoint dedicati).
            it.csa.sinergia.engine.domain.utils.ItemCollaborators.restoreServerOwned(
                    persisted.getData(), persistedSharing);
            document = persisted;
        } else {
            document = itemDocumentMapper.domainObj2OutputObject(item);
            // I collegamenti a cartelle sono stato server-owned; un item nuovo non può
            // introdurli tramite il normale endpoint di salvataggio.
            document.setSinergiaLinkedFolderIds(new ArrayList<>());
            if (document.getData() != null) document.getData().keySet().removeAll(auditNames);
            // Un item nuovo non ha condivisioni: il payload non può crearle.
            it.csa.sinergia.engine.domain.utils.ItemCollaborators.restoreServerOwned(document.getData(), null);
            // Il legame con la definizione dell'entità è deciso dal server: è la stessa versione
            // usata per titolo e validazione. Copiarlo dal payload lasciava item senza modello
            // quando il client non lo rimandava, rendendoli poi non risolvibili.
            applyEntityModel(document, sinergiaEntity);
            document.setCreationUser(currentUser);
            document.setCreationDate(Date.from(Instant.now()));
            // Fase 4 gerarchia a cartelle: il padre indicato dal client è solo sinergiaParentId (un
            // riferimento diretto). La catena sinergiaAncestors non arriva mai dal client — qui viene
            // sempre ricalcolata dal padre risolto server-side, fail-closed se non risolvibile o
            // non ammesso.
            applyHierarchyOnCreate(sinergiaEntity, document, tenantId, item.getCurrentUserInfo());
        }
        // Il percorso non è un dato dell'item, anche quando una vecchia richiesta
        // lo aveva lasciato nel documento. Nessuna bonifica massiva o campo reale omonimo.
        if (auditNames.contains(it.csa.sinergia.engine.domain.utils.SystemProperties.FOLDERS)
                && document.getData() != null) {
            document.getData().remove(it.csa.sinergia.engine.domain.utils.SystemProperties.FOLDERS);
        }
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));
        commitPendingSinergiaFileAssets(document.getData(), tenantId);

        ItemDocument saved = mongoDbOutputPort.save(document, tenantId, item.getCollectionName());
        Item savedItem = itemDocumentMapper.outputObj2DomainObj(saved);
        if (saved.getId() != null) {
            String savedIdHex = saved.getId().toHexString();
            putIdentifiers(savedItem, savedIdHex);
            // Gli identificativi vengono riportati anche sull'item passato dal chiamante: una regola
            // di creazione/salvataggio riceve l'item nei parametri e la risposta dell'azione viene
            // costruita a partire da quell'istanza, che altrimenti resterebbe senza itemId.
            putIdentifiers(item, savedIdHex);
        }
        savedItem.setContexVariable(tenantId, item.getContainerId(), item.getProcessId(), item.getCurrentUserInfo());
        return savedItem;
    }

    /** Lega un item appena creato alla versione dell'entità con cui è stato validato. */
    static void applyEntityModel(ItemDocument document, SinergiaEntity sinergiaEntity) {
        if (sinergiaEntity == null || sinergiaEntity.getId() == null) {
            throw new ResourceNotFoundBusinessException("Entity definition not resolved for new item",
                    RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        document.setSinergiaEntityModelId(sinergiaEntity.getId());
        document.setType(it.csa.sinergia.engine.domain.utils.ConstEntityProperty.ZOON_NOTE
                .equals(sinergiaEntity.getEntityName())
                ? it.csa.sinergia.engine.domain.utils.ConstEntityProperty.NOTE
                : it.csa.sinergia.engine.domain.utils.ConstEntityProperty.ENTITY);
    }

    /** Technical associations belong to their dedicated endpoints, not the parent form. */
    private void preserveTechnicalReferences(Map<String, Object> persistedData, Map<String, Object> requestData) {
        String assetKey = "asset";
        if (!requestData.containsKey(PROPERTY_ZOON_FILE_ASSET)) {
            return;
        }
        LinkedHashMap<String, Object> persistedAssets = copyMap(persistedData.get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> requestedAssets = copyMap(requestData.get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> persistedAsset = copyMap(persistedAssets.get(assetKey));
        LinkedHashMap<String, Object> requestedAsset = copyMap(
                requestedAssets.containsKey(assetKey) ? requestedAssets.get(assetKey) : persistedAssets.get(assetKey));
        List<Object> references = new ArrayList<>();
        if (requestedAsset.get(PROPERTY_ASSET_LIST) instanceof List<?> requestedList) {
            for (Object reference : requestedList) {
                if (!isTechnicalReference(reference)) {
                    references.add(reference);
                }
            }
        }
        if (persistedAsset.get(PROPERTY_ASSET_LIST) instanceof List<?> persistedList) {
            for (Object reference : persistedList) {
                if (isTechnicalReference(reference)) {
                    references.add(reference);
                }
            }
        }
        if (!requestedAsset.isEmpty() || !references.isEmpty()) {
            if (requestedAsset.isEmpty()) {
                requestedAsset.putAll(persistedAsset);
            }
            requestedAsset.put(PROPERTY_ASSET_LIST, references);
            requestedAssets.put(assetKey, requestedAsset);
        }
        requestData.put(PROPERTY_ZOON_FILE_ASSET, requestedAssets);
    }

    private boolean isTechnicalReference(Object value) {
        if (!(value instanceof Map<?, ?> reference)) {
            return false;
        }
        Object entityName = reference.get(PROPERTY_ENTITY_NAME);
        return "sinergiaNote".equals(entityName) || "sinergiaAttachment".equals(entityName);
    }

    private LinkedHashMap<String, Object> copyMap(Object value) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, entry) -> {
                if (key instanceof String name) {
                    result.put(name, entry);
                }
            });
        }
        return result;
    }

    /**
     * Resolve the requested hierarchy parent and recompute ancestors server-side.
     * An unresolved or inadmissible parent blocks creation before any write.
     */
    private void applyHierarchyOnCreate(SinergiaEntity sinergiaEntity, ItemDocument document, String tenantId,
            Map<String, Object> currentUserInfo) {
        ObjectId requestedParentId = document.getSinergiaParentId();
        if (requestedParentId == null) {
            document.setSinergiaParentId(null);
            document.setSinergiaAncestors(new ArrayList<>());
            return;
        }

        ItemDocument parentDocument = findItemDocumentById(requestedParentId, tenantId);
        if (parentDocument == null) {
            throw new BusinessRuleViolationException(
                    "Hierarchy parent not found: " + requestedParentId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE);
        }

        Object parentEntityNameObj = parentDocument.getData() != null
                ? parentDocument.getData().get(PROPERTY_ENTITY_NAME) : null;
        String parentEntityName = parentEntityNameObj != null ? String.valueOf(parentEntityNameObj) : null;
        SinergiaEntity parentEntity = parentEntityName != null
                ? sinergiaEntityUseCase.findByNameLastVersion(parentEntityName, tenantId) : null;
        if (parentEntity == null) {
            throw new BusinessRuleViolationException(
                    "Hierarchy parent entity not resolvable for item: " + requestedParentId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE);
        }

        boolean admitted = parentEntity.getContents() != null && parentEntity.getContents().stream()
                .filter(content -> Boolean.TRUE.equals(content.getByReference()))
                .map(SinergiaContent::getContent)
                .filter(java.util.Objects::nonNull)
                .anyMatch(content -> sinergiaEntity.getEntityName().equals(
                        HierarchyContentResolver.name(content, tenantId, sinergiaEntityUseCase)));
        if (!admitted) {
            throw new BusinessRuleViolationException(
                    "Entity '" + sinergiaEntity.getEntityName() + "' is not an admitted byReference content of parent entity '"
                            + parentEntityName + "'",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_TYPE_NOT_ADMITTED_ERROR_CODE);
        }

        // Il tipo è strutturalmente ammesso, ma questo da solo non autorizza QUESTO utente a
        // creare QUESTO tipo di contenuto in QUESTO padre: serve verificare i permessi effettivi
        // (addable) calcolati sulla stessa catena Policy/ACE della ricerca. Fail-closed: nessuna
        // policy che lo conceda esplicitamente equivale a permesso negato, mai a un fallback
        // permissivo come accade invece per gli asset embedded senza policy.
        ItemPermissionsDTO parentPermissions = itemUseCase.getEffectiveItemPermissions(
                requestedParentId.toHexString(), tenantId, parentEntityName + INSTANCES, currentUserInfo);
        if (parentPermissions.getAddable() == null || !parentPermissions.getAddable().contains(sinergiaEntity.getEntityName())) {
            throw new BusinessRuleViolationException(
                    "Content type '" + sinergiaEntity.getEntityName() + "' is not addable by the current user on parent '"
                            + requestedParentId + "'",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_ADDABLE_ERROR_CODE);
        }

        List<ObjectId> parentAncestors = parentDocument.getSinergiaAncestors() != null
                ? parentDocument.getSinergiaAncestors() : new ArrayList<>();
        List<ObjectId> ancestors = new ArrayList<>(parentAncestors);
        ancestors.add(requestedParentId);
        if (ancestors.size() > hierarchyMaxDepth) {
            throw new BusinessRuleViolationException(
                    "Hierarchy max depth (" + hierarchyMaxDepth + ") exceeded for parent: " + requestedParentId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_MAX_DEPTH_EXCEEDED_ERROR_CODE);
        }

        document.setSinergiaParentId(requestedParentId);
        document.setSinergiaAncestors(ancestors);
    }

    /**
     * Cerca un {@link ItemDocument} per {@code _id} nelle collection delle entità applicative non
     * di sistema (fan-out), senza sapere a priori a quale entità appartenga — stesso criterio usato
     * dalle letture della gerarchia in {@code ItemService} (Fase 3).
     */
    private ItemDocument findItemDocumentById(ObjectId id, String tenantId) {
        List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        if (entities == null) {
            return null;
        }
        for (SinergiaEntity entity : entities) {
            if (entity.isSystemEntity()) {
                continue;
            }
            String collectionName = entity.getEntityName() + INSTANCES;
            ItemDocument found = mongoDbOutputPort
                    .findByIdNotDeleted(id, tenantId, collectionName, ItemDocument.class)
                    .orElse(null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * Scrive nei dati dell'item il titolo generico ({@code data.title}) che verrà persistito.
     *
     * <p>Il valore viene sempre ricalcolato e sovrascrive quello in arrivo dalla richiesta: il
     * client rimanda indietro il titolo che ha ricevuto in lettura, quindi fidarsene lascerebbe
     * il vecchio titolo dopo un rename.</p>
     *
     * <p>Quando non è possibile ricavare un titolo la chiave viene messa a {@code null} invece di
     * essere lasciata com'era: un titolo precedente rimasto lì punterebbe a un valore che l'item
     * non ha più, facendolo comparire nelle ricerche sbagliate.</p>
     */
    private void applyResolvedTitle(SinergiaEntity sinergiaEntity, Item item) {
        if (item.getItemDTO() == null || item.getItemDTO().getData() == null) {
            return;
        }
        String resolvedTitle = itemTitleUseCase.resolveTitle(sinergiaEntity, item);
        item.getItemDTO().getData().put(PROPERTY_TITLE, resolvedTitle);
    }

    private void putIdentifiers(Item item, String idHex) {
        if (item == null || item.getItemDTO() == null || item.getItemDTO().getData() == null) {
            return;
        }
        item.getItemDTO().getData().put(PROPERTY_ITEM_ID, idHex);
        item.getItemDTO().getData().put(PROPERTY_JCR_UUID, idHex);
    }

    /**
     * Processa le voci di {@code sinergiaFileAsset} presenti nel documento prima del salvataggio.
     * Per ogni asset con {@code modifyForServer.upload} estrae l'ID del file GridFS (hex string),
     * lo imposta come {@code jcrUUID} e {@code itemId} sul documento, rimuove {@code modifyForServer},
     * e aggiorna anche il campo {@code metadata.itemId} del file in GridFS così che non resti orfano.
     * Le voci con {@code modifyForServer.delete=true} vengono eliminate dalla lista.
     * Gli asset già committati (senza {@code modifyForServer}) sono lasciati invariati.
     *
     * @param data     mappa {@code data} del documento item
     * @param tenantId usato come nome del database MongoDB per il file management
     */
    @SuppressWarnings("unchecked")
    private void commitPendingSinergiaFileAssets(Map<String, Object> data, String tenantId) {
        if (data == null) return;
        Object rawFileAsset = data.get(PROPERTY_ZOON_FILE_ASSET);
        if (!(rawFileAsset instanceof LinkedHashMap)) return;
        LinkedHashMap<String, Object> sinergiaFileAsset = (LinkedHashMap<String, Object>) rawFileAsset;
        for (Map.Entry<String, Object> entry : sinergiaFileAsset.entrySet()) {
            if (!(entry.getValue() instanceof LinkedHashMap)) continue;
            LinkedHashMap<String, Object> assetEntry = (LinkedHashMap<String, Object>) entry.getValue();
            Object rawList = assetEntry.get(PROPERTY_ASSET_LIST);
            if (!(rawList instanceof List)) continue;
            List<Object> assetList = (List<Object>) rawList;
            List<Object> committed = new ArrayList<>();
            for (Object rawItem : assetList) {
                if (!(rawItem instanceof LinkedHashMap)) {
                    committed.add(rawItem);
                    continue;
                }
                LinkedHashMap<String, Object> asset = (LinkedHashMap<String, Object>) rawItem;
                Object modifyForServer = asset.get("modifyForServer");
                if (!(modifyForServer instanceof LinkedHashMap)) {
                    // Already committed or no modifyForServer — keep as-is
                    committed.add(asset);
                    continue;
                }
                LinkedHashMap<String, Object> mfs = (LinkedHashMap<String, Object>) modifyForServer;
                // Delete request: remove from list
                if (Boolean.TRUE.equals(mfs.get("delete"))) continue;
                // Upload request: commit the temp file
                String fileIdHex = extractAssetFileIdHex(asset);
                if (fileIdHex == null) {
                    log.warn("commitPendingSinergiaFileAssets: impossibile estrarre fileId per entry '{}', asset conservato invariato", entry.getKey());
                    committed.add(asset);
                    continue;
                }
                LinkedHashMap<String, Object> committedAsset = new LinkedHashMap<>(asset);
                committedAsset.put(PROPERTY_JCR_UUID, fileIdHex);
                committedAsset.put(PROPERTY_ITEM_ID, fileIdHex);
                committedAsset.remove("modifyForServer");
                log.debug("commitPendingSinergiaFileAssets: asset '{}' committed con jcrUUID={}", entry.getKey(), fileIdHex);
                committed.add(committedAsset);
                // Allinea metadata.itemId nel file GridFS: senza questo aggiornamento il file
                // resta orfano (metadata.itemId = null) e il versionamento non lo trova tramite
                // la query primaria per itemId.
                if (ObjectId.isValid(fileIdHex)) {
                    try {
                        fileManagementPort.replaceMetadataFieldValue(
                                new ObjectId(fileIdHex), "itemId", fileIdHex, tenantId);
                        log.debug("commitPendingSinergiaFileAssets: metadata.itemId aggiornato su GridFS per file {}", fileIdHex);
                    } catch (Exception e) {
                        // Non-fatal: il fallback per ObjectId in AssetService garantisce il funzionamento
                        // anche senza metadata.itemId, ma logghiamo l'anomalia per diagnostica.
                        log.warn("commitPendingSinergiaFileAssets: impossibile aggiornare metadata.itemId su GridFS per file {}: {}",
                                fileIdHex, e.getMessage());
                    }
                }
            }
            assetEntry.put(PROPERTY_ASSET_LIST, committed);
        }
    }

    /**
     * Estrae l'ID GridFS (hex string) dall'asset. Supporta sia il nuovo formato (String) sia
     * il formato legacy (ObjectId serializzato come Map con campo 'timestamp').
     * Restituisce {@code null} se l'ID non può essere determinato.
     */
    private String extractAssetFileIdHex(LinkedHashMap<String, Object> asset) {
        Object rawResources = asset.get("resources");
        if (rawResources instanceof LinkedHashMap) {
            LinkedHashMap<?, ?> resources = (LinkedHashMap<?, ?>) rawResources;
            Object idObj = resources.get("Id");
            if (idObj == null) idObj = resources.get("id");
            if (idObj instanceof String && !((String) idObj).isBlank()) return (String) idObj;
        }
        // Fallback: cerca un jcrUUID già presente sull'asset (upload precedente non ancora committato)
        Object jcrUUID = asset.get(PROPERTY_JCR_UUID);
        if (jcrUUID instanceof String && !((String) jcrUUID).isBlank()) return (String) jcrUUID;
        return null;
    }
}
