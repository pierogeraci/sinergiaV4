package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import org.springframework.context.annotation.Lazy;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Component
public class SinergiaSDKImpl implements SinergiaSDK {

    /** Campi che updateItem non accetta: di sistema o decisi dal server. */
    private static final java.util.Set<String> UPDATE_REJECTED_FIELDS = java.util.Set.of(
            "itemId", "jcrUUID", "entityName", "entityJcrName", "entityLabelMultilingual", "favorite",
            "title", "repr", "sinergiaFileAsset", "containerId", "containerJcrUUID", "tenantId", "workflow");

    private final SinergiaSDKUseCase sinergiaSDKUseCase;
    private final ItemSaveUseCase itemSaveUseCase;
    private final FileUseCase fileUseCase;
    private final NoteAndAttachmentUseCase noteAndAttachmentUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final ItemHierarchyMoveUseCase itemHierarchyMoveUseCase;
    private final ItemUseCase itemUseCase;
    private boolean readOnly;
    /** Contesto della richiesta sinergia-api; null fuori dall'uso API. */
    private ApiRuleContext apiContext;

    public SinergiaSDKImpl(SinergiaSDKUseCase sinergiaSDKUseCase,
                           ItemSaveUseCase itemSaveUseCase,
                           @Lazy FileUseCase fileUseCase,
                           @Lazy NoteAndAttachmentUseCase noteAndAttachmentUseCase,
                           @Lazy SinergiaEntityUseCase sinergiaEntityUseCase,
                           @Lazy ItemHierarchyMoveUseCase itemHierarchyMoveUseCase,
                           @Lazy ItemUseCase itemUseCase) {
        this.sinergiaSDKUseCase = sinergiaSDKUseCase;
        this.itemSaveUseCase = itemSaveUseCase;
        this.fileUseCase = fileUseCase;
        this.noteAndAttachmentUseCase = noteAndAttachmentUseCase;
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.itemHierarchyMoveUseCase = itemHierarchyMoveUseCase;
        this.itemUseCase = itemUseCase;
    }

    /**
     * Creates a copy that preserves read access to the SDK while rejecting
     * operations with persistent or external side effects.
     */
    public SinergiaSDKImpl readOnlyCopy() {
        SinergiaSDKImpl copy = new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, fileUseCase, noteAndAttachmentUseCase, sinergiaEntityUseCase, itemHierarchyMoveUseCase, itemUseCase);
        copy.readOnly = true;
        return copy;
    }

    /**
     * Copia vincolata a una richiesta sinergia-api: i metodi dell'uso API lavorano sul contesto
     * (identità della chiave). L'esecuzione la espone alla regola solo tramite l'allow-list
     * {@code ApiSinergiaSDKProxy}, che disattiva tutti gli altri metodi.
     */
    public SinergiaSDKImpl forApi(ApiRuleContext context) {
        if (context == null) {
            throw new IllegalArgumentException("Contesto API obbligatorio");
        }
        SinergiaSDKImpl copy = new SinergiaSDKImpl(sinergiaSDKUseCase, itemSaveUseCase, fileUseCase, noteAndAttachmentUseCase, sinergiaEntityUseCase, itemHierarchyMoveUseCase, itemUseCase);
        copy.apiContext = context;
        return copy;
    }

    private ApiRuleContext api(String operation) {
        if (apiContext == null) {
            throw new IllegalStateException("Metodo '" + operation
                    + "' disponibile solo nelle regole con uso API eseguite da sinergia-api");
        }
        return apiContext;
    }

    private void ensureWritable(String operation) {
        if (readOnly) {
            throw new IllegalStateException(String.format(READ_ONLY_TEST_ERROR_PREFIX, operation));
        }
    }

    @Override
    public Item save(Item item, Map<String, Object> parameters) {
        ensureWritable("save");
        if (item.getId() == null) {
            return sinergiaSDKUseCase.createItem(item, parameters);
        } else {
            return sinergiaSDKUseCase.updateItem(item);
        }
    }

    @Override
    public Item saveItem(Item item) {
        ensureWritable("saveItem");
        return itemSaveUseCase.save(item);
    }

    @Override
    public Item getItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        return sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID));
    }

    @Override
    public boolean deleteItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        ensureWritable("deleteItemById");
        return sinergiaSDKUseCase.deleteItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public boolean deleteItem(Item item) {
        ensureWritable("deleteItem");
        return sinergiaSDKUseCase.deleteItem(item, item.getCurrentUserInfo());
    }

    @Override
    public void deleteItems(List<Item> items, Map<String, Object> parameters) {
        ensureWritable("deleteItems");
        sinergiaSDKUseCase.deleteItems(items, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void deleteItemsByIds(List<String> listIds, String collectionName, Map<String, Object> parameters) {
        ensureWritable("deleteItemsByIds");
        sinergiaSDKUseCase.deleteItemByIdS(listIds.stream().map(ObjectId::new).collect(Collectors.toList()), collectionName,
                (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void signal(Item item) {
        ensureWritable("signal");

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        sinergiaSDKUseCase.signal(item, profileId, Map.of());
    }

    @Override
    public void signal(Item item, Map<String, Object> workflowParams) {
        ensureWritable("signal");

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        sinergiaSDKUseCase.signal(item, profileId, workflowParams);
        //sinergiaSDKUseCase.signal(item.getId(), item.getTenantId(), item.getCollectionName(), item.getContainerId(), item.getProcessId(), item.getWorkflowInstanceId(), item.getWorkflowTaskId(), USER_ADMIN_ID, workflowParams);
    }

    @Override
    public void sendSignal(Item item, String signalName, Map<String, Object> data) {
        ensureWritable("sendSignal");
        if (item.getCurrentUserInfo() == null || item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to send a signal");
        }
        sinergiaSDKUseCase.sendSignal(item, (String) item.getCurrentUserInfo().get(CURRENT_PROFILE), signalName, data);
    }

    @Override
    public void assignTask(Item item, String profileId) {
        ensureWritable("assignTask");
        sinergiaSDKUseCase.assignTask(item, profileId, item.getTenantId());
    }

    @Override
    public Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        if (!readOnly) {
            return sinergiaSDKUseCase.executeRule(name, params);
        }

        Map<String, Object> safeParameters = new LinkedHashMap<>(params);
        safeParameters.put(SINERGIA_SDK, this);
        return sinergiaSDKUseCase.executeRule(name, safeParameters);
    }

    @Override
    public Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        ensureWritable("executeAction");
        return sinergiaSDKUseCase.executeAction(name, item, parameters);
    }

    @Override
    public void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments) {
        ensureWritable("sendFullMail");
        sinergiaSDKUseCase.sendFullMail(emailAddress, language, templateName, mapTemplateMail, cc, bcc, subject, tpl_inv_cfz, attachments);
    }

    @Override
    public void notify(String userSenderId, String profileReceiverId, String text) {
        ensureWritable("notify");
        sinergiaSDKUseCase.notify(userSenderId, profileReceiverId, text);
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item) {
        ensureWritable("notifyLinkItem");
        sinergiaSDKUseCase.notifyLinkItem(userSenderId, profileReceiverId, text, item);
    }

    @Override
    public void sendGenericMail(UserModel userReciver, String testo) {
        ensureWritable("sendGenericMail");
        sinergiaSDKUseCase.sendGenericMail(userReciver, testo);
    }

    @Override
    public void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName) {
        ensureWritable("sendMailTextAndTemplate");
        sinergiaSDKUseCase.sendMailTextAndTemplate(userReciver, testo, templateName);
    }

    @Override
    public void sendMailTextAndTemplate(String emailReciver, String testo, String templateName) {
        ensureWritable("sendMailTextAndTemplate");
        sinergiaSDKUseCase.sendMailTextAndTemplate(emailReciver, testo, templateName);
    }

    @Override
    public void sendMailTemplate(UserModel userReciver, String templateName) {
        ensureWritable("sendMailTemplate");
        sinergiaSDKUseCase.sendMailTemplate(userReciver, templateName);
    }

    @Override
    public void sendMailTemplate(String emailReciver, String templateName) {
        ensureWritable("sendMailTemplate");
        sinergiaSDKUseCase.sendMailTemplate(emailReciver, templateName);
    }

    @Override
    public void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName) {
        ensureWritable("sendApprovalMail");
        sinergiaSDKUseCase.sendApprovalMail(userSender, userReciver, entityName);
    }

    @Override
    public void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate) {
        ensureWritable("sendMailMapTemplate");
        sinergiaSDKUseCase.sendMailMapTemplate(userReciver, templateName, mapTemplate);
    }

    @Override
    public UserModel getCurrentUser(Item item) {
        return sinergiaSDKUseCase.getUser(item.getTenantId(), item.getCurrentUserInfo());
    }

    @Override
    public SinergiaProfileModel getCurrentProfile(Item item) {
        return sinergiaSDKUseCase.getProfile(String.valueOf(item.getCurrentUserInfo().get(CURRENT_PROFILE)), item.getTenantId());
    }

    @Override
    public void setCurrentProfile(String profileId, Item item) {
        sinergiaSDKUseCase.setProfile(profileId, item.getCurrentUserInfo());
    }

    @Override
    public String getCurrentProfileName(Item item) {
        return getCurrentProfile(item).getLabel();
    }

    @Override
    public GroupModel getCurrentGroup(Item item) {
        return sinergiaSDKUseCase.getGroup(String.valueOf(item.getCurrentUserInfo().get(CURRENT_GROUP)), item.getTenantId());
    }

    @Override
    public RoleModel getCurrentRole(Item item) {
        return sinergiaSDKUseCase.getRole(String.valueOf(item.getCurrentUserInfo().get(CURRENT_ROLE)), item.getTenantId());
    }

    @Override
    public SinergiaApplicationRole getCurrentApplicationRole(Item item) {
        return sinergiaSDKUseCase.getApplicationRole(String.valueOf(item.getCurrentUserInfo().get(CURRENT_ROLE)), item.getTenantId());
    }

    @Override
    public void loggerStartRule(Map parameters, Logger logger, String ruleName) {
        sinergiaSDKUseCase.loggerStartRule(parameters, logger, ruleName);
    }

    @Override
    public List<Item> search(SearchCriteria criteria, String collectionName, Map parameters) {
        return sinergiaSDKUseCase.search(criteria, collectionName, parameters, (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }


    // ---------- File e allegati ----------

    private static String tenantOf(Map<String, Object> parameters) {
        Object tenant = parameters == null ? null : parameters.get(TENANT_ID);
        if (tenant == null || String.valueOf(tenant).isBlank()) {
            throw new IllegalArgumentException("Parametro '" + TENANT_ID + "' obbligatorio");
        }
        return String.valueOf(tenant);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> userInfoOf(Map<String, Object> parameters) {
        Object info = parameters == null ? null : parameters.get(CURRENT_USER_INFO);
        if (!(info instanceof Map) || ((Map<String, Object>) info).get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Parametro '" + CURRENT_USER_INFO + "' con il profilo corrente obbligatorio");
        }
        return (Map<String, Object>) info;
    }

    private static void requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " obbligatorio");
        }
    }

    private static void requireContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Contenuto del file vuoto");
        }
    }

    private static FileModel fileModelOf(String name, String extension, byte[] content, String tenantId, Map<String, Object> userInfo) {
        FileModel model = new FileModel();
        model.setFileName(name);
        model.setFileType(extension);
        model.setContent(new ByteArrayInputStream(content));
        model.setTenantId(tenantId);
        if (userInfo != null && userInfo.get(CURRENT_PROFILE) != null) {
            model.setCreationProfile(String.valueOf(userInfo.get(CURRENT_PROFILE)));
        }
        return model;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> uploadFile(String name, String extension, byte[] content, Map<String, Object> parameters) {
        ensureWritable("uploadFile");
        requireText(name, "name");
        requireContent(content);
        String tenantId = tenantOf(parameters);
        Object result = fileUseCase.uploadFile(fileModelOf(name, extension, content, tenantId, userInfoOf(parameters)));
        if (!(result instanceof Map)) {
            throw new IllegalStateException("Upload file: risposta inattesa");
        }
        return (Map<String, Object>) result;
    }

    @Override
    public boolean addAttachment(String itemId, String collectionName, String name, String extension, byte[] content, Map<String, Object> parameters) {
        ensureWritable("addAttachment");
        requireText(itemId, "itemId");
        requireText(collectionName, "collectionName");
        requireText(name, "name");
        requireContent(content);
        String tenantId = tenantOf(parameters);
        Map<String, Object> userInfo = userInfoOf(parameters);
        Boolean created = noteAndAttachmentUseCase.createAttachment(itemId,
                fileModelOf(name, extension, content, tenantId, userInfo), tenantId, userInfo, collectionName);
        return Boolean.TRUE.equals(created);
    }

    @Override
    public byte[] getFileContent(String fileId, String version, Map<String, Object> parameters) {
        requireText(fileId, "fileId");
        // Versione vuota o null = ultima versione disponibile (come il download del Client).
        FileDTO file = fileUseCase.downloadFile(fileId, version == null ? "" : version, tenantOf(parameters));
        if (file == null || file.getFileContent() == null) {
            throw new IllegalStateException("File non trovato: id=" + fileId + ", versione=" + version);
        }
        return file.getFileContent();
    }

    @Override
    public boolean deleteAttachment(String itemId, String collectionName, String attachmentId, Map<String, Object> parameters) {
        ensureWritable("deleteAttachment");
        requireText(itemId, "itemId");
        requireText(collectionName, "collectionName");
        requireText(attachmentId, "attachmentId");
        return Boolean.TRUE.equals(noteAndAttachmentUseCase.removeAttachment(itemId, attachmentId, tenantOf(parameters), collectionName));
    }

    @Override
    public List<Map<String, Object>> listAttachments(String itemId, String collectionName, Map<String, Object> parameters) {
        requireText(itemId, "itemId");
        requireText(collectionName, "collectionName");
        List<Map<String, Object>> result = new ArrayList<>();
        List<LinkedHashMap<String, Object>> rows = noteAndAttachmentUseCase.getNotesAndAttachments(itemId, false, true, tenantOf(parameters), collectionName);
        if (rows != null) {
            result.addAll(rows);
        }
        return result;
    }

    // ---------- Gerarchia a cartelle: collegamenti a più cartelle ----------

    @Override
    public Item linkItemToFolder(String itemId, String folderId, Map<String, Object> parameters) {
        ensureWritable("linkItemToFolder");
        requireText(itemId, "itemId");
        requireText(folderId, "folderId");
        return itemHierarchyMoveUseCase.linkItemToFolder(itemId, folderId, tenantOf(parameters), userInfoOf(parameters));
    }

    @Override
    public Item unlinkItemFromFolder(String itemId, String folderId, Map<String, Object> parameters) {
        ensureWritable("unlinkItemFromFolder");
        requireText(itemId, "itemId");
        requireText(folderId, "folderId");
        return itemHierarchyMoveUseCase.unlinkItemFromFolder(itemId, folderId, tenantOf(parameters), userInfoOf(parameters));
    }

    @Override
    public List<Map<String, Object>> getLinkedFolders(String itemId, Map<String, Object> parameters) {
        requireText(itemId, "itemId");
        List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyNodeDTO> folders;
        try {
            folders = itemUseCase.getLinkedFolders(itemId, tenantOf(parameters), userInfoOf(parameters));
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException("Lettura delle cartelle collegate non riuscita", e);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (var folder : folders == null ? List.<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyNodeDTO>of() : folders) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", folder.getId());
            row.put("entityName", folder.getEntityName());
            row.put("title", folder.getTitle());
            row.put("sinergiaFolder", folder.isSinergiaFolder());
            result.add(row);
        }
        return result;
    }

    // ---------- Definizione entità e lookup ----------

    @Override
    public Map<String, Object> getEntityDefinition(String entityName, Map<String, Object> parameters) {
        requireText(entityName, "entityName");
        SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantOf(parameters));
        if (entity == null) {
            throw new IllegalArgumentException("Entità non trovata: " + entityName);
        }
        Map<String, Object> definition = new LinkedHashMap<>();
        definition.put("entityName", entity.getEntityName());
        // Id in esadecimale: un ObjectId serializzato così com'è può diventare un timestamp.
        definition.put("sinergiaEntityModelId", entity.getId() == null ? null : entity.getId().toHexString());
        ObjectId baseId = entity.getParentId();
        definition.put("baseEntityId", baseId == null ? null : baseId.toHexString());
        definition.put("baseEntityName", baseId == null ? null : baseEntityNameOf(baseId, tenantOf(parameters)));
        definition.put("labelSingle", multilingualOf(entity.getLabelSingle()));
        definition.put("labelMulti", multilingualOf(entity.getLabelMulti()));
        List<Map<String, Object>> properties = new ArrayList<>();
        if (entity.getProperties() != null) {
            for (SinergiaProperty property : entity.getProperties()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("name", property.getPropertyName());
                p.put("label", multilingualOf(property.getLabel()));
                p.put("type", property.getType() == null ? null : property.getType().name());
                p.put("widget", property.getWidget() == null ? null : property.getWidget().name());
                p.put("multiple", Boolean.TRUE.equals(property.getMultiple()));
                SinergiaProperty.ZoonPropertyOption option = property.getOption();
                p.put("optionSource", option == null ? "NONE" : option.name());
                if (option == SinergiaProperty.ZoonPropertyOption.STRING) {
                    // Valori letterali nell'ordine configurato: sono quelli salvati sull'item.
                    p.put("options", it.csa.sinergia.engine.domain.utils.AvailableOptions.fromString(property.getStringValue()));
                } else if (option == SinergiaProperty.ZoonPropertyOption.RULE) {
                    p.put("optionsRule", property.getRuleValueDisplayName());
                }
                properties.add(p);
            }
        }
        definition.put("properties", properties);
        return definition;
    }

    /** Nome del tipo base; null se la definizione non esiste più (la regola riceve comunque l'id). */
    private String baseEntityNameOf(ObjectId baseId, String tenantId) {
        try {
            SinergiaEntity base = sinergiaEntityUseCase.findByIdNotDeleted(baseId, tenantId);
            return base == null ? null : base.getEntityName();
        } catch (it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException e) {
            return null;
        }
    }

    private static Map<String, Object> multilingualOf(Multilingual m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("it", m == null ? null : m.getIt());
        map.put("en", m == null ? null : m.getEn());
        return map;
    }

    @Override
    public Item getItemByField(String collectionName, String fieldName, Object value, Map<String, Object> parameters) {
        requireText(collectionName, "collectionName");
        requireText(fieldName, "fieldName");
        if (value == null) {
            throw new IllegalArgumentException("value obbligatorio");
        }
        SearchFilter filter = new SearchFilter();
        filter.setFieldName(fieldName.startsWith("data.") ? fieldName : "data." + fieldName);
        filter.setOperationType(SearchOperationType.EQ);
        filter.setLogicalCondition(SearchLogicalCondition.AND);
        filter.setValue(value);
        List<SearchFilter> filters = new ArrayList<>();
        filters.add(filter);
        SearchCriteria criteria = new SearchCriteria();
        criteria.setFilters(filters);
        criteria.setPageNumber(0);
        criteria.setPageSize(2);
        List<Item> found = search(criteria, collectionName, parameters);
        if (found == null || found.isEmpty()) {
            return null;
        }
        if (found.size() > 1) {
            throw new IllegalStateException("Lookup ambiguo: più item in " + collectionName + " con " + fieldName + "=" + value);
        }
        return found.get(0);
    }

    @Override
    public Item updateItem(String itemId, String collectionName, Map<String, Object> fields, Map<String, Object> parameters) {
        ensureWritable("updateItem");
        requireText(itemId, "itemId");
        requireText(collectionName, "collectionName");
        if (fields == null || fields.isEmpty()) {
            throw new IllegalArgumentException("fields obbligatorio (almeno un campo)");
        }
        String tenantId = tenantOf(parameters);
        Map<String, Object> userInfo = userInfoOf(parameters);
        for (Map.Entry<String, Object> field : fields.entrySet()) {
            if (UPDATE_REJECTED_FIELDS.contains(field.getKey())) {
                throw new IllegalArgumentException("Campo non modificabile con updateItem: " + field.getKey());
            }
            if (field.getValue() == null) {
                throw new IllegalArgumentException("Valore null non ammesso per il campo " + field.getKey());
            }
        }
        Item item = sinergiaSDKUseCase.getItemById(new ObjectId(itemId), collectionName, tenantId);
        item.setContexVariable(tenantId, item.getContainerId(), item.getProcessId(), userInfo);
        item.getData().putAll(fields);
        return itemSaveUseCase.save(item);
    }

    // ---------- Regole con uso API ----------

    @Override
    public Map<String, String> getCaller() {
        return api("getCaller").getCaller();
    }

    @Override
    public Map<String, Object> createItem(String entityName, String keyProperty, Map<String, Object> fields) {
        return api("createItem").createItem(entityName, keyProperty, fields);
    }

    @Override
    public Map<String, Object> attachFile(String fileId, String entityName, String keyProperty, String keyValue,
                                          String contentName, String sizeProperty, String hashProperty,
                                          String hashAlgorithmProperty, String titleProperty) {
        return api("attachFile").attachFile(fileId, entityName, keyProperty, keyValue, contentName, sizeProperty,
                hashProperty, hashAlgorithmProperty, titleProperty);
    }

    @Override
    public Map<String, Object> readItem(String entityName, String keyProperty, String keyValue, String contentName) {
        return api("readItem").readItem(entityName, keyProperty, keyValue, contentName);
    }

    @Override
    public Map<String, Object> downloadFile(String entityName, String keyProperty, String keyValue,
                                            String contentName, String assetId) {
        return api("downloadFile").downloadFile(entityName, keyProperty, keyValue, contentName, assetId);
    }

    @Override
    public String getUploadedFileName(String fileId) {
        return api("getUploadedFileName").getUploadedFileName(fileId);
    }

    @Override
    public long getUploadedFileSize(String fileId) {
        return api("getUploadedFileSize").getUploadedFileSize(fileId);
    }
}
