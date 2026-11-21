package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ActionUseCase;
import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BaseSinergiaBusinessException;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemActionDTO;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.domain.utils.ConstResponse;
import it.csa.sinergia.engine.domain.utils.FileDigests;
import it.csa.sinergia.engine.domain.utils.KeyedLocks;
import it.csa.sinergia.engine.domain.utils.SystemProperties;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.gridfs.GridFsResource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ASSET_LIST;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_LABEL_MULTILINGUAL;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ITEM_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ZOON_FILE_ASSET;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;

/**
 * Acquisizione di item e file da sistemi esterni attraverso la pipeline standard del Client:
 * stessa bozza di creazione, stessa azione Salva, stessi controlli di Policy/ACE del profilo
 * chiamante. Non esistono scorciatoie amministrative: se il profilo del servizio non può creare o
 * scrivere, l'operazione viene rifiutata.
 *
 * <p>L'identificativo esterno è una proprietà dell'entità ({@code keyProperty}). La sua unicità è
 * garantita da un lock per chiave in questa JVM più una ricerca senza filtro ACE (un documento
 * invisibile al servizio esiste comunque e non va duplicato).</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ExternalIntakeService {

    public static final String OUTCOME_CREATED = "CREATED";
    public static final String OUTCOME_CREATED_WITHOUT_WORKFLOW = "CREATED_WITHOUT_WORKFLOW";
    public static final String OUTCOME_FILE_ATTACHED = "FILE_ATTACHED";

    private static final String SAVE_ACTION_TYPE = "Salva";
    private static final String MODIFY_FOR_SERVER = "modifyForServer";
    private static final String RESOURCES = "resources";
    private static final String UPLOAD = "upload";
    private static final String TEMP_FILE = "tempFile";
    private static final int MAX_FILE_NAME = 255;

    private final SinergiaEntityUseCase entities;
    private final ItemUseCase items;
    private final ActionUseCase actions;
    private final MongoDbOutputPort<ItemDocument> mongo;
    private final FileUseCase files;
    private final MongoDbFileManagementOutputPort<?> fileStore;
    private final KeyedLocks locks = new KeyedLocks();

    /** Proprietà dell'item che descrivono il file atteso, dichiarate dal sistema di origine. */
    public record FileExpectation(String sizeProperty, String hashProperty, String hashAlgorithmProperty) {}

    // ------------------------------------------------------------------------------------------
    // Creazione
    // ------------------------------------------------------------------------------------------

    public Map<String, Object> create(String entityName, String keyProperty, Map<String, Object> payload,
                                      String tenantId, Map<String, Object> userInfo) {
        requireText(entityName, "ENTITY_NAME_REQUIRED");
        requireText(keyProperty, "KEY_PROPERTY_REQUIRED");
        if (payload == null) throw new IntakeRejectedException(400, "JSON_OBJECT_REQUIRED");

        SinergiaEntity entity = resolveEntity(entityName, tenantId);
        Map<String, SinergiaProperty> properties = dataProperties(entity);
        if (!properties.containsKey(keyProperty)) {
            throw new IntakeRejectedException(409, "KEY_PROPERTY_NOT_CONFIGURED", Map.of("keyProperty", keyProperty));
        }

        LinkedHashMap<String, Object> accepted = new LinkedHashMap<>();
        List<String> discarded = new ArrayList<>();
        LinkedHashMap<String, String> invalid = new LinkedHashMap<>();
        for (Map.Entry<String, Object> field : payload.entrySet()) {
            SinergiaProperty property = properties.get(field.getKey());
            if (property == null) {
                discarded.add(field.getKey());
                continue;
            }
            if (property.getType() != null && property.getType() != SinergiaProperty.ZoonPropertyType.STRING) {
                invalid.put(field.getKey(), "UNSUPPORTED_PROPERTY_TYPE");
                continue;
            }
            Object value = field.getValue();
            if (value == null || value instanceof String) {
                accepted.put(field.getKey(), value);
            } else if (value instanceof BigDecimal decimal) {
                accepted.put(field.getKey(), decimal.toPlainString());
            } else if (value instanceof Number || value instanceof Boolean) {
                accepted.put(field.getKey(), String.valueOf(value));
            } else {
                invalid.put(field.getKey(), "SCALAR_VALUE_REQUIRED");
            }
        }
        if (!invalid.isEmpty()) {
            throw new IntakeRejectedException(400, "INVALID_FIELD_VALUES",
                    Map.of("fields", invalid, "discardedKeys", discarded));
        }
        Object rawKey = accepted.get(keyProperty);
        if (!(rawKey instanceof String key) || key.isBlank()) {
            throw new IntakeRejectedException(400, "KEY_VALUE_REQUIRED", Map.of("keyProperty", keyProperty));
        }
        if (!entity.isCreatable()) {
            throw new IntakeRejectedException(403, "ENTITY_NOT_CREATABLE", Map.of("entityName", entityName));
        }

        ItemDTO draft;
        try {
            draft = items.getNewEntityCustom(entityName, null, null, null, null, tenantId, userInfo);
        } catch (ResourceNotFoundBusinessException e) {
            log.warn("Intake: bozza di '{}' non disponibile: {}", entityName, e.getErrorCode());
            throw new IntakeRejectedException(409, "ENTITY_CONFIGURATION_INCOMPLETE", Map.of("entityName", entityName));
        }
        List<String> writable = draft.getPermissions() == null || draft.getPermissions().getWritable() == null
                ? List.of() : draft.getPermissions().getWritable();
        List<String> notWritable = accepted.keySet().stream().filter(name -> !writable.contains(name)).toList();
        if (!notWritable.isEmpty()) {
            throw new IntakeRejectedException(403, "FIELDS_NOT_WRITABLE", Map.of("fields", notWritable));
        }
        String saveAction = singleSaveAction(draft.getActions(), "CREATE_NOT_PERMITTED");

        return locks.withLock(lockKey(tenantId, entityName, keyProperty, key), () -> {
            List<ItemDocument> existing = findByKey(entityName, keyProperty, key, tenantId);
            if (!existing.isEmpty()) {
                throw new IntakeRejectedException(409, "ITEM_ALREADY_EXISTS",
                        Map.of("itemIds", existing.stream().map(d -> d.getId().toHexString()).toList()));
            }
            draft.getData().putAll(accepted);
            Item item = new Item(draft);
            item.setContexVariable(tenantId, "", "", userInfo);
            RuntimeException failure = null;
            try {
                actions.executeSingleAction(saveAction, item);
            } catch (RuntimeException e) {
                failure = e;
            } catch (Exception e) {
                failure = new IllegalStateException(e);
            }
            List<ItemDocument> created = findByKey(entityName, keyProperty, key, tenantId);
            if (created.isEmpty()) {
                if (failure != null) throw failure;
                throw new IntakeRejectedException(500, "CREATION_NOT_CONFIRMED");
            }
            if (created.size() > 1) {
                log.error("Intake: {} item con {}='{}' in '{}' dopo la creazione", created.size(), keyProperty, key, entityName);
            }
            ItemDocument document = created.stream()
                    .max(Comparator.comparing(d -> Optional.ofNullable(d.getCreationDate()).orElse(new Date(0))))
                    .orElseThrow();
            if (failure != null) {
                // L'item è stato salvato ma l'avvio del workflow è fallito: per scelta concordata
                // l'item resta e l'esito lo dichiara.
                log.error("Intake: item {} di '{}' creato senza workflow", document.getId(), entityName, failure);
            }
            return creationResult(document, entityName, keyProperty, key, discarded, failure);
        });
    }

    private Map<String, Object> creationResult(ItemDocument document, String entityName, String keyProperty,
                                               String key, List<String> discarded, RuntimeException failure) {
        TaskSummaryDocument summary = document.getTaskSummary();
        boolean started = failure == null && summary != null && summary.getProcessInstanceId() != null;
        LinkedHashMap<String, Object> workflow = new LinkedHashMap<>();
        workflow.put("started", started);
        workflow.put("processInstanceId", summary == null ? null : summary.getProcessInstanceId());
        workflow.put("status", summary == null ? null : summary.getStatus());
        workflow.put("node", summary == null ? null : summary.getName());
        if (!started) {
            workflow.put("error", failure == null ? "WORKFLOW_NOT_STARTED" : errorCodeOf(failure));
        }
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        result.put("outcome", started ? OUTCOME_CREATED : OUTCOME_CREATED_WITHOUT_WORKFLOW);
        result.put("itemId", document.getId().toHexString());
        result.put("entityName", entityName);
        result.put("keyProperty", keyProperty);
        result.put("keyValue", key);
        result.put("discardedKeys", discarded);
        result.put("workflow", workflow);
        return result;
    }

    // ------------------------------------------------------------------------------------------
    // File nel contenuto
    // ------------------------------------------------------------------------------------------

    public Map<String, Object> attachFile(String entityName, String keyProperty, String keyValue, String contentName,
                                          String titleProperty, FileExpectation expectation, String fileName,
                                          byte[] content, String tenantId, Map<String, Object> userInfo) {
        requireText(entityName, "ENTITY_NAME_REQUIRED");
        requireText(keyProperty, "KEY_PROPERTY_REQUIRED");
        requireText(contentName, "CONTENT_NAME_REQUIRED");
        if (keyValue == null || keyValue.isBlank()) throw new IntakeRejectedException(400, "KEY_VALUE_REQUIRED");
        if (content == null || content.length == 0) throw new IntakeRejectedException(400, "EMPTY_FILE");
        String name = safeFileName(fileName);
        if (expectation == null || isBlank(expectation.sizeProperty()) || isBlank(expectation.hashProperty())
                || isBlank(expectation.hashAlgorithmProperty())) {
            throw new IntakeRejectedException(400, "FILE_CHECK_PROPERTIES_REQUIRED");
        }

        SinergiaEntity entity = resolveEntity(entityName, tenantId);
        SinergiaContent contentDefinition = Optional.ofNullable(entity.getContents()).orElseGet(ArrayList::new).stream()
                .filter(c -> c.getContent() != null && contentName.equals(c.getContent().getName()))
                .findFirst()
                .orElseThrow(() -> new IntakeRejectedException(409, "CONTENT_NOT_CONFIGURED", Map.of("contentName", contentName)));
        // L'entità del contenuto descrive solo i campi della riga asset: come nel flusso standard
        // degli asset la si risolve in qualunque stato (le entità asset restano spesso in Bozza).
        SinergiaEntity contentEntity = resolveContentEntity(contentName, tenantId);
        boolean hasTitle = !isBlank(titleProperty) && dataProperties(contentEntity).containsKey(titleProperty);
        String saveAction = singleEntitySaveAction(entity);

        return locks.withLock(lockKey(tenantId, entityName, keyProperty, keyValue), () -> {
            List<ItemDocument> found = findByKey(entityName, keyProperty, keyValue, tenantId);
            if (found.isEmpty()) {
                throw new IntakeRejectedException(404, "ITEM_NOT_FOUND", Map.of("keyValue", keyValue));
            }
            if (found.size() > 1) {
                throw new IntakeRejectedException(409, "AMBIGUOUS_ITEM",
                        Map.of("itemIds", found.stream().map(d -> d.getId().toHexString()).toList()));
            }
            ItemDocument document = found.get(0);
            String algorithm = verifyAgainstItem(document.getData(), expectation, content);

            String collection = entityName + INSTANCES;
            String itemId = document.getId().toHexString();
            ItemPermissionsDTO permissions = items.getEffectiveItemPermissions(itemId, tenantId, collection, userInfo);
            if (permissions == null || permissions.getAddable() == null || !permissions.getAddable().contains(contentName)) {
                throw new IntakeRejectedException(403, "CONTENT_NOT_ADDABLE", Map.of("contentName", contentName));
            }

            LinkedHashMap<String, Object> data = deepCopy(document.getData());
            LinkedHashMap<String, Object> fileAssets = mapOrNew(data.get(PROPERTY_ZOON_FILE_ASSET));
            LinkedHashMap<String, Object> entry = mapOrNew(fileAssets.get(contentName));
            entry.putIfAbsent(PROPERTY_ENTITY_NAME, contentName);
            entry.putIfAbsent(PROPERTY_ENTITY_LABEL_MULTILINGUAL, label(contentDefinition));
            List<Object> assetList = entry.get(PROPERTY_ASSET_LIST) instanceof List<?> list
                    ? new ArrayList<>(list) : new ArrayList<>();
            if (!Boolean.TRUE.equals(contentDefinition.getMultiple()) && !assetList.isEmpty()) {
                throw new IntakeRejectedException(409, "CONTENT_ALREADY_PRESENT", Map.of("contentName", contentName));
            }
            String duplicate = findSameContent(assetList, content, algorithm, tenantId);
            if (duplicate != null) {
                throw new IntakeRejectedException(409, "FILE_ALREADY_ATTACHED", Map.of("assetId", duplicate));
            }

            Map<String, Object> uploaded = upload(name, content, tenantId, userInfo);
            String fileId = uploadedFileId(uploaded);
            try {
                LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
                if (hasTitle) asset.put(titleProperty, name);
                asset.put(RESOURCES, mapOrNew(uploaded.get(RESOURCES)));
                LinkedHashMap<String, Object> upload = mapOrNew(uploaded.get(UPLOAD));
                upload.remove(TEMP_FILE);
                LinkedHashMap<String, Object> modifyForServer = new LinkedHashMap<>();
                modifyForServer.put(UPLOAD, upload);
                asset.put(MODIFY_FOR_SERVER, modifyForServer);
                assetList.add(asset);
                entry.put(PROPERTY_ASSET_LIST, assetList);
                fileAssets.put(contentName, entry);
                data.put(PROPERTY_ZOON_FILE_ASSET, fileAssets);
                data.put(PROPERTY_ITEM_ID, itemId);
                data.put("jcrUUID", itemId);
                data.put(PROPERTY_ENTITY_NAME, entityName);

                ItemDTO dto = new ItemDTO();
                dto.setData(data);
                Item item = new Item(dto);
                item.setContexVariable(tenantId, document.getContainerId(), document.getProcessId(), userInfo);
                actions.executeSingleAction(saveAction, item);
            } catch (RuntimeException e) {
                discardUpload(fileId, tenantId);
                throw e;
            } catch (Exception e) {
                discardUpload(fileId, tenantId);
                throw new IllegalStateException(e);
            }

            LinkedHashMap<String, Object> result = new LinkedHashMap<>();
            result.put("outcome", OUTCOME_FILE_ATTACHED);
            result.put("itemId", itemId);
            result.put("assetId", fileId);
            result.put("contentName", contentName);
            result.put("fileName", name);
            result.put("size", content.length);
            result.put("hashAlgorithm", algorithm);
            return result;
        });
    }

    /** Verifica dimensione e impronta dichiarate sull'item; restituisce l'algoritmo normalizzato. */
    static String verifyAgainstItem(Map<String, Object> data, FileExpectation expectation, byte[] content) {
        Map<String, Object> values = data == null ? Map.of() : data;
        String declaredSize = text(values.get(expectation.sizeProperty()));
        if (declaredSize == null) throw new IntakeRejectedException(422, "ITEM_FILE_SIZE_MISSING");
        long size;
        try {
            size = Long.parseLong(declaredSize.trim());
        } catch (NumberFormatException e) {
            throw new IntakeRejectedException(422, "ITEM_FILE_SIZE_INVALID");
        }
        if (size != content.length) {
            throw new IntakeRejectedException(422, "FILE_SIZE_MISMATCH",
                    Map.of("expected", size, "actual", content.length));
        }
        String declaredHash = text(values.get(expectation.hashProperty()));
        if (declaredHash == null) throw new IntakeRejectedException(422, "ITEM_FILE_HASH_MISSING");
        String declaredAlgorithm = text(values.get(expectation.hashAlgorithmProperty()));
        if (declaredAlgorithm == null) throw new IntakeRejectedException(422, "ITEM_HASH_ALGORITHM_MISSING");
        String algorithm = FileDigests.normalizeAlgorithm(declaredAlgorithm)
                .orElseThrow(() -> new IntakeRejectedException(422, "UNSUPPORTED_HASH_ALGORITHM"));
        if (FileDigests.decodeDigest(declaredHash, algorithm).isEmpty()) {
            throw new IntakeRejectedException(422, "ITEM_FILE_HASH_INVALID", Map.of("hashAlgorithm", algorithm));
        }
        if (!FileDigests.matches(content, declaredHash, algorithm)) {
            throw new IntakeRejectedException(422, "FILE_HASH_MISMATCH", Map.of("hashAlgorithm", algorithm));
        }
        return algorithm;
    }

    private String findSameContent(List<Object> assetList, byte[] content, String algorithm, String tenantId) {
        byte[] digest = FileDigests.digest(content, algorithm);
        for (Object raw : assetList) {
            if (!(raw instanceof Map<?, ?> asset)) continue;
            String id = assetFileId(asset);
            if (id == null || !ObjectId.isValid(id)) continue;
            Optional<GridFsResource> stored = fileStore.getFileById(new ObjectId(id), tenantId);
            if (stored.isEmpty() || stored.get().getGridFSFile().getLength() != content.length) continue;
            try (InputStream input = stored.get().getInputStream()) {
                if (MessageDigest.isEqual(digest, FileDigests.digest(input.readAllBytes(), algorithm))) return id;
            } catch (IOException e) {
                throw new IntakeRejectedException(503, "FILE_STORE_UNAVAILABLE");
            }
        }
        return null;
    }

    private static String assetFileId(Map<?, ?> asset) {
        for (Object candidate : new Object[]{asset.get("jcrUUID"), asset.get(PROPERTY_ITEM_ID)}) {
            if (candidate instanceof String value && !value.isBlank()) return value;
        }
        if (asset.get(RESOURCES) instanceof Map<?, ?> resources) {
            Object id = resources.get("id") != null ? resources.get("id") : resources.get("Id");
            if (id instanceof String value && !value.isBlank()) return value;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> upload(String name, byte[] content, String tenantId, Map<String, Object> userInfo) {
        FileModel model = new FileModel();
        model.setFileName(name);
        int dot = name.lastIndexOf('.');
        model.setFileType(dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1) : "");
        model.setContent(new ByteArrayInputStream(content));
        model.setTenantId(tenantId);
        Object profile = userInfo == null ? null : userInfo.get(CURRENT_PROFILE);
        if (profile != null) model.setCreationProfile(String.valueOf(profile));
        Object result = files.uploadFile(model);
        if (!(result instanceof Map)) throw new IllegalStateException("Upload: risposta inattesa");
        return (Map<String, Object>) result;
    }

    private static String uploadedFileId(Map<String, Object> uploaded) {
        // FileService pubblica l'identificativo con la chiave ConstResponse.ID ("Id").
        if (uploaded.get(UPLOAD) instanceof Map<?, ?> upload && upload.get(ConstResponse.ID) instanceof String id
                && !id.isBlank()) return id;
        throw new IllegalStateException("Upload: identificativo del file assente");
    }

    private void discardUpload(String fileId, String tenantId) {
        try {
            fileStore.deleteFileById(new ObjectId(fileId), tenantId);
        } catch (RuntimeException cleanup) {
            log.error("Intake: file {} caricato ma non collegato e non rimosso", fileId, cleanup);
        }
    }


    // ------------------------------------------------------------------------------------------
    // Lettura
    // ------------------------------------------------------------------------------------------

    /** File scaricato: nome e contenuto. */
    public record DownloadedFile(String fileName, byte[] content) {}

    /**
     * Metadati dell'item e allegati del contenuto indicato, con la stessa lettura del Client: ricerca
     * per id con Policy/ACE del profilo chiamante. Un item non visibile è indistinguibile da uno
     * inesistente (404). I campi restituiti sono solo quelli visibili al profilo.
     */
    public Map<String, Object> read(String entityName, String keyProperty, String keyValue, String contentName,
                                    String tenantId, Map<String, Object> userInfo) {
        VisibleItem visible = visibleItem(entityName, keyProperty, keyValue, contentName, tenantId, userInfo);
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        result.put("outcome", "DOCUMENT");
        result.put("itemId", visible.itemId());
        result.put("entityName", entityName);
        result.put("data", visible.metadata());
        result.put("assets", visible.assets());
        return result;
    }

    /**
     * Scarica un allegato del contenuto: l'id deve appartenere agli allegati visibili dell'item. Come
     * il download standard del Client si serve l'ultima versione del file; oltre {@code maxBytes} il
     * file non viene letto (413), perché passa intero in memoria nei due servizi.
     */
    public DownloadedFile download(String entityName, String keyProperty, String keyValue, String contentName,
                                   String assetId, long maxBytes, String tenantId, Map<String, Object> userInfo) {
        requireText(assetId, "ASSET_ID_REQUIRED");
        VisibleItem visible = visibleItem(entityName, keyProperty, keyValue, contentName, tenantId, userInfo);
        Map<String, Object> row = visible.assets().stream().filter(a -> assetId.equals(a.get("assetId")))
                .findFirst().orElseThrow(() -> new IntakeRejectedException(404, "ASSET_NOT_FOUND"));
        GridFsResource stored = latestFile(assetId, tenantId)
                .orElseThrow(() -> new IntakeRejectedException(404, "ASSET_NOT_FOUND"));
        long length = stored.getGridFSFile().getLength();
        if (length > maxBytes) {
            throw new IntakeRejectedException(413, "FILE_TOO_LARGE", Map.of("size", length, "limit", maxBytes));
        }
        try (InputStream input = stored.getInputStream()) {
            Object name = row.get("fileName");
            return new DownloadedFile(name instanceof String n && !n.isBlank() ? n : stored.getFilename(),
                    input.readAllBytes());
        } catch (IOException e) {
            throw new IntakeRejectedException(503, "FILE_STORE_UNAVAILABLE");
        }
    }

    /**
     * Stessa risoluzione del download standard: ultima versione non cancellata per
     * {@code metadata.itemId}; per gli asset legacy senza quel metadato, il file con id uguale
     * all'asset, purché non cancellato logicamente.
     */
    private Optional<GridFsResource> latestFile(String assetId, String tenantId) {
        Optional<GridFsResource> latest;
        try {
            latest = fileStore.getMaxVersionFileByItemId(assetId, tenantId);
        } catch (RuntimeException e) {
            // Più versioni con numerazione non leggibile: meglio un errore esplicito che un file a caso.
            log.error("Intake: versioni del file {} non risolvibili", assetId, e);
            throw new IntakeRejectedException(409, "ASSET_VERSION_UNRESOLVABLE");
        }
        if (latest != null && latest.isPresent()) return latest;
        if (!ObjectId.isValid(assetId)) return Optional.empty();
        Optional<GridFsResource> legacy = fileStore.getFileById(new ObjectId(assetId), tenantId);
        if (legacy == null || legacy.isEmpty()) return Optional.empty();
        org.bson.Document metadata = legacy.get().getGridFSFile().getMetadata();
        return metadata != null && metadata.get("endDate") != null ? Optional.empty() : legacy;
    }

    private record VisibleItem(String itemId, Map<String, Object> metadata, List<Map<String, Object>> assets) {}

    @SuppressWarnings("unchecked")
    private VisibleItem visibleItem(String entityName, String keyProperty, String keyValue, String contentName,
                                    String tenantId, Map<String, Object> userInfo) {
        requireText(entityName, "ENTITY_NAME_REQUIRED");
        requireText(keyProperty, "KEY_PROPERTY_REQUIRED");
        requireText(contentName, "CONTENT_NAME_REQUIRED");
        if (isBlank(keyValue)) throw new IntakeRejectedException(400, "KEY_VALUE_REQUIRED");
        SinergiaEntity entity = resolveEntity(entityName, tenantId);
        Map<String, SinergiaProperty> properties = dataProperties(entity);
        if (!properties.containsKey(keyProperty)) {
            throw new IntakeRejectedException(409, "KEY_PROPERTY_NOT_CONFIGURED", Map.of("keyProperty", keyProperty));
        }
        // Senza filtro ACE: serve solo a trovare l'id e a rifiutare i duplicati.
        List<ItemDocument> found = findByKey(entityName, keyProperty, keyValue.trim(), tenantId);
        if (found.isEmpty()) throw new IntakeRejectedException(404, "ITEM_NOT_FOUND");
        if (found.size() > 1) throw new IntakeRejectedException(409, "AMBIGUOUS_ITEM");
        String itemId = found.get(0).getId().toHexString();

        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(new ArrayList<>(List.of(entityName)));
        criteria.setPageNumber(0);
        criteria.setPageSize(1);
        SearchFilter idFilter = new SearchFilter();
        idFilter.setFieldName("_id");
        idFilter.setOperationType(SearchOperationType.EQ);
        idFilter.setLogicalCondition(SearchLogicalCondition.AND);
        idFilter.setValue(found.get(0).getId());
        criteria.setFilters(new ArrayList<>(List.of(idFilter)));
        List<ItemDTO> visibleItems;
        try {
            visibleItems = items.search(criteria, tenantId, userInfo);
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
        if (visibleItems == null || visibleItems.isEmpty()) throw new IntakeRejectedException(404, "ITEM_NOT_FOUND");
        ItemDTO dto = visibleItems.get(0);
        List<String> visibleNames = dto.getPermissions() == null || dto.getPermissions().getVisible() == null
                ? List.of() : dto.getPermissions().getVisible();
        // Un item che l'ACE lascia trovare ma su cui le policy del profilo non rendono visibile
        // nessun campo né il contenuto è trattato come invisibile: altrimenti la risposta
        // rivelerebbe la sua esistenza e il suo id.
        if (properties.keySet().stream().noneMatch(visibleNames::contains) && !visibleNames.contains(contentName)) {
            throw new IntakeRejectedException(404, "ITEM_NOT_FOUND");
        }
        Map<String, Object> data = dto.getData() == null ? Map.of() : dto.getData();

        LinkedHashMap<String, Object> metadata = new LinkedHashMap<>();
        for (String name : properties.keySet()) {
            if (visibleNames.contains(name) && data.containsKey(name)) metadata.put(name, data.get(name));
        }
        List<Map<String, Object>> assets = new ArrayList<>();
        if (visibleNames.contains(contentName) && data.get(PROPERTY_ZOON_FILE_ASSET) instanceof Map<?, ?> fileAssets
                && fileAssets.get(contentName) instanceof Map<?, ?> entry
                && entry.get(PROPERTY_ASSET_LIST) instanceof List<?> list) {
            for (Object raw : list) {
                if (!(raw instanceof Map<?, ?> asset)) continue;
                String id = assetFileId(asset);
                if (id == null) continue;
                LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                row.put("assetId", id);
                Map<?, ?> resources = asset.get(RESOURCES) instanceof Map<?, ?> r ? r : Map.of();
                Object original = resources.get("originalFilename");
                row.put("fileName", original != null ? original : asset.get("titolo"));
                row.put("size", resources.get("fileSize"));
                row.put("extension", resources.get("fileExtension"));
                row.put("version", null);
                // Nome e dimensione dell'ultima versione, la stessa che viene scaricata: i dati
                // della riga asset restano quelli del primo caricamento.
                Optional<GridFsResource> latest = latestFile(id, tenantId);
                if (latest.isPresent()) {
                    if (!isBlank(latest.get().getFilename())) row.put("fileName", latest.get().getFilename());
                    row.put("size", latest.get().getGridFSFile().getLength());
                    org.bson.Document fileMetadata = latest.get().getGridFSFile().getMetadata();
                    row.put("version", fileMetadata == null ? null : fileMetadata.get("version"));
                }
                assets.add(row);
            }
        }
        return new VisibleItem(itemId, metadata, assets);
    }

    // ------------------------------------------------------------------------------------------
    // Supporto
    // ------------------------------------------------------------------------------------------

    private SinergiaEntity resolveContentEntity(String contentName, String tenantId) {
        try {
            SinergiaEntity entity = entities.findByNameLastVersionAnyStatus(contentName, tenantId);
            if (entity == null) throw new ResourceNotFoundBusinessException("entity", "ENTITY");
            return entity;
        } catch (ResourceNotFoundBusinessException e) {
            throw new IntakeRejectedException(409, "CONTENT_ENTITY_NOT_CONFIGURED", Map.of("contentName", contentName));
        }
    }

    private SinergiaEntity resolveEntity(String entityName, String tenantId) {
        try {
            SinergiaEntity entity = entities.findByNameLastVersion(entityName, tenantId);
            if (entity == null) throw new ResourceNotFoundBusinessException("entity", "ENTITY");
            return entity;
        } catch (ResourceNotFoundBusinessException e) {
            throw new IntakeRejectedException(409, "ENTITY_NOT_CONFIGURED", Map.of("entityName", entityName));
        }
    }

    /** Proprietà dati dell'entità; i campi di audit virtuali sono decisi dal server. */
    static Map<String, SinergiaProperty> dataProperties(SinergiaEntity entity) {
        LinkedHashMap<String, SinergiaProperty> result = new LinkedHashMap<>();
        for (SinergiaProperty property : Optional.ofNullable(entity.getProperties()).orElseGet(ArrayList::new)) {
            if (property != null && property.getPropertyName() != null
                    && !SystemProperties.isSystemName(property.getPropertyName())) {
                result.put(property.getPropertyName(), property);
            }
        }
        return result;
    }

    private static String singleSaveAction(List<ItemActionDTO> available, String noneCode) {
        List<String> names = Optional.ofNullable(available).orElseGet(List::of).stream()
                .filter(a -> a != null && SAVE_ACTION_TYPE.equalsIgnoreCase(a.getActionType()))
                .map(ItemActionDTO::getName).filter(Objects::nonNull).distinct().toList();
        if (names.isEmpty()) throw new IntakeRejectedException(403, noneCode);
        if (names.size() > 1) throw new IntakeRejectedException(409, "AMBIGUOUS_SAVE_ACTION", Map.of("actions", names));
        return names.get(0);
    }

    private static String singleEntitySaveAction(SinergiaEntity entity) {
        List<String> names = Optional.ofNullable(entity.getActions()).orElseGet(ArrayList::new).stream()
                .filter(a -> a != null && a.getType() == SinergiaAction.ZoonActionType.SALVA)
                .map(SinergiaAction::getName).filter(Objects::nonNull).distinct().toList();
        if (names.isEmpty()) throw new IntakeRejectedException(409, "SAVE_ACTION_NOT_CONFIGURED");
        if (names.size() > 1) throw new IntakeRejectedException(409, "AMBIGUOUS_SAVE_ACTION", Map.of("actions", names));
        return names.get(0);
    }

    private List<ItemDocument> findByKey(String entityName, String keyProperty, String key, String tenantId) {
        return mongo.findDocumentListByFieldEqualsTo("data." + keyProperty, key, tenantId,
                entityName + INSTANCES, ItemDocument.class);
    }

    private static String lockKey(String tenantId, String entityName, String keyProperty, String key) {
        return String.join("\u0000", tenantId, entityName, keyProperty, key);
    }

    static String safeFileName(String fileName) {
        if (fileName == null) throw new IntakeRejectedException(400, "FILE_NAME_REQUIRED");
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..") || name.length() > MAX_FILE_NAME
                || name.chars().anyMatch(ch -> ch < 0x20 || ch == 0x7f)) {
            throw new IntakeRejectedException(400, "INVALID_FILE_NAME");
        }
        return name;
    }

    private static LinkedHashMap<String, Object> label(SinergiaContent content) {
        LinkedHashMap<String, Object> label = new LinkedHashMap<>();
        label.put("it", content.getLabel() == null ? null : content.getLabel().getIt());
        label.put("en", content.getLabel() == null ? null : content.getLabel().getEn());
        return label;
    }

    /** Copia profonda in LinkedHashMap/ArrayList: il commit degli asset riconosce solo questi tipi. */
    static LinkedHashMap<String, Object> deepCopy(Map<?, ?> source) {
        LinkedHashMap<String, Object> copy = new LinkedHashMap<>();
        if (source == null) return copy;
        source.forEach((k, v) -> copy.put(String.valueOf(k), copyValue(v)));
        return copy;
    }

    private static Object copyValue(Object value) {
        if (value instanceof Map<?, ?> map) return deepCopy(map);
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            list.forEach(v -> copy.add(copyValue(v)));
            return copy;
        }
        return value;
    }

    private static LinkedHashMap<String, Object> mapOrNew(Object value) {
        return value instanceof Map<?, ?> map ? deepCopy(map) : new LinkedHashMap<>();
    }

    private static String errorCodeOf(RuntimeException failure) {
        if (failure instanceof BaseSinergiaBusinessException business && business.getErrorCode() != null) {
            return business.getErrorCode();
        }
        return "WORKFLOW_START_FAILED";
    }

    private static String text(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value);
        return text.isBlank() ? null : text;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void requireText(String value, String code) {
        if (isBlank(value)) throw new IntakeRejectedException(400, code);
    }
}
