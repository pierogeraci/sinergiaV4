package it.csa.sinergia.engine.domain.service;


import io.micrometer.common.util.StringUtils;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.CommunicationOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.service.GroupServiceTXFacade;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.utils.PolicyReferences;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.codehaus.janino.SimpleCompiler;
import org.kie.server.api.model.definition.NodeDefinition;
import org.slf4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstSDK.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@RequiredArgsConstructor
@Slf4j
public class SinergiaSDKService implements SinergiaSDKUseCase {

    private final SinergiaWorkflowUseCase zoonWorkflowUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper itemDocumentMapper;
    private final CommunicationOutputPort communicationOutputPort;
    private final UserManagementInterface userManagementInterface;
    private final GroupServiceTXFacade groupManagementInterface;
    private final RoleManagementInterface roleManagementInterface;
    private final SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    private final RuleUseCase ruleUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final ProfileManagementInterface profileManagementInterface;
    private final SinergiaPolicyUseCase zoonPolicyUseCase;
    private final ItemValidationUseCase itemValidationUseCase;
    /**
     * Usato solo per calcolare i permessi effettivi (removable) del padre prima di una
     * cancellazione (Fase 8). Iniettato lazy: {@code ItemService} dipende da
     * {@code SinergiaSDKUseCase}, quindi iniettarlo diretto qui chiuderebbe un ciclo di dipendenze fra
     * bean, stesso motivo per cui {@code itemValidationUseCase}/{@code itemTitleUseCase} sono lazy
     * in {@code ItemSaveService}.
     */
    private final ItemUseCase itemUseCase;

    @Override
    public void signal(Item item, String profileId, Map<String, Object> params) {

        if (item == null) {
            throw new IllegalArgumentException(ITEM_NULL_ERROR_CODE);
        }

        if (item.getItemDTO() == null) {
            throw new IllegalArgumentException(ITEM_DTO__NULL_ERROR_CODE);
        }

        if (profileId == null) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }

        if (item.getEntityName() == null) {
            throw new IllegalArgumentException(ENTITY_NAME_NULL_ERROR_CODE);
        }

        if (item.getCollectionName() == null) {
            throw new IllegalArgumentException(COLLECTION_NAME_NULL_ERROR_CODE);
        }

        if (item.getContainerId() == null || item.getContainerId().isBlank()) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }

        if(item.getProcessId() == null || item.getProcessId().isBlank()){
            throw new IllegalArgumentException(PROCESS_ID_NULL_ERROR_CODE);
        }

        Long _wfTaskId = item.getWorkflowTaskId();
        if(_wfTaskId == null || _wfTaskId == 0L){
            throw new IllegalArgumentException(TASK_ID_NULL_ERROR_CODE);
        }


        ObjectId objectId = item.getId();
        String tenantId = item.getTenantId();
        String entityName = item.getEntityName();
        String itemCollectionName = item.getCollectionName();
        String containerId = item.getContainerId();
        String processId = item.getProcessId();
        Long processInstanceId = item.getWorkflowInstanceId();
        Long taskId = item.getWorkflowTaskId();

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        SinergiaWorkflow instanceWorkflow = WorkflowVersionResolver.forInstance(sinergiaEntity, containerId, processId);

        Map<String, Object> processVariables = processVariablesFor(objectId, sinergiaEntity, instanceWorkflow, itemCollectionName, tenantId);
        zoonWorkflowUseCase.signal(objectId, tenantId, itemCollectionName, containerId, processId, processInstanceId, taskId, instanceWorkflow.getProcess().getNodes(), profileId, params, processVariables);
    }

    /**
     * Variabili per KIE: correlazione item↔istanza, valori delle proprietà legate (letti dall'item
     * persistito, non dal payload) ed eventuale esito dell'azione in corso.
     */
    private Map<String, Object> processVariablesFor(ObjectId itemId, SinergiaEntity entity, SinergiaWorkflow workflow, String collection, String tenantId) {
        Map<String, Object> variables = new java.util.LinkedHashMap<>(
                WorkflowVariables.correlation(itemId, entity.getEntityName(), collection, tenantId));
        if (workflow.getDataBindings() != null && !workflow.getDataBindings().isEmpty() && itemId != null) {
            mongoDbOutputPort.findById(itemId, tenantId, collection, ItemDocument.class)
                    .map(ItemDocument::getData)
                    .ifPresent(data -> variables.putAll(WorkflowVariables.boundValues(workflow.getDataBindings(), data)));
        }
        String outcome = ActionOutcomeContext.get();
        if (outcome != null) {
            variables.put(WorkflowVariables.OUTCOME, outcome);
        }
        return variables;
    }

    @Override
    public void sendSignal(Item item, String profileId, String signalName, Map<String, Object> data) {
        if (item.getId() == null) {
            throw new IllegalArgumentException("Il segnale richiede un item già salvato");
        }
        Object payload = null;
        if (data != null && !data.isEmpty()) {
            Map<String, Object> scalars = new java.util.LinkedHashMap<>();
            for (Map.Entry<String, Object> e : data.entrySet()) {
                Object v = e.getValue();
                if (v != null && !(v instanceof String || v instanceof Number || v instanceof Boolean)) {
                    throw new IllegalArgumentException("Il dato '" + e.getKey() + "' del segnale non è scalare");
                }
                scalars.put(e.getKey(), v);
            }
            payload = scalars;
        }
        String tenantId = item.getTenantId();
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(item.getEntityName(), tenantId);
        SinergiaWorkflow instanceWorkflow = WorkflowVersionResolver.forInstance(
                sinergiaEntity, item.getContainerId(), item.getProcessId());
        zoonWorkflowUseCase.sendSignal(item.getId(), tenantId, item.getCollectionName(), signalName, payload, instanceWorkflow.getProcess().getNodes(), profileId);
    }

    @Override
    public void assignTask(Item item, String profileId, String tenantId) {

        String entityName = item.getEntityName();
        String itemCollectionName = item.getCollectionName();
        String containerId = item.getContainerId();
        Long taskId = item.getWorkflowTaskId();

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
        SinergiaWorkflow instanceWorkflow = WorkflowVersionResolver.forInstance(sinergiaEntity, containerId, item.getProcessId());

        NodeDefinition nodeDefinition = zoonWorkflowUseCase.getNodeDefinitionsByTaskId(tenantId, taskId);

        SinergiaNode zoonNode = instanceWorkflow.getProcess().getNodes().stream()
                .filter(n -> n.getUniqueId().equals(nodeDefinition.getUniqueId()))
                .findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("Node Definition for taskId " + taskId + " not found", RESOURCE_NODE_DEFINITION_NOT_FOUND_ERROR_CODE));

        zoonWorkflowUseCase.assignTask(item.getId(), itemCollectionName, containerId, taskId, zoonNode, profileId, tenantId);
    }

    @Override
    public Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        Rule rule = ruleUseCase.findByName(name, String.valueOf(params.get(TENANT_ID)));
        return executeRule(name, rule.getCode(), params);
    }

    private Object executeRule(String name, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        SimpleCompiler compiler = new SimpleCompiler();
        compiler.cook(code);
        Class<?> generatedClass = compiler.getClassLoader().loadClass(name);
        Object instance = generatedClass.getDeclaredConstructor().newInstance();
        Method runMethod = generatedClass.getMethod(RUN_METHOD, Map.class);
        return runMethod.invoke(instance, parameters);
    }

    @Override
    public Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        parameters.put(ITEM_LIST, List.of(item));
        parameters.put(PROPERTY_TASK_ID, item.getWorkflowTaskId());
        parameters.put(PROPERTY_INSTANCE_ID, item.getWorkflowInstanceId());
        Rule rule = ruleUseCase.findByName(name, String.valueOf(parameters.get(TENANT_ID)));
        return executeRule(name, rule.getCode(), parameters);
    }

    @Override
    public Item createItem(Item item, Map<String, Object> parameters) {
        String tenantId = item.getTenantId();
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(item.getEntityName(), tenantId);
        // La regola di validazione dell'entità deve girare prima di qualsiasi scrittura su MongoDB.
        itemValidationUseCase.validate(sinergiaEntity, item);
        item.getData().put(ZOON_ENTITY_MODEL_ID, sinergiaEntity.getId());

        ItemDocument document = itemDocumentMapper.domainObj2OutputObject(item);
        // Il modello va sul documento, non solo nella mappa dati: è lì che lo leggono le API.
        ItemSaveService.applyEntityModel(document, sinergiaEntity);
        String profileCreationUser = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        document.setCreationUser(profileCreationUser);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(profileCreationUser);
        document.setModificationDate(Date.from(Instant.now()));
        ItemDocument result = mongoDbOutputPort.save(document, tenantId, item.getCollectionName());

        document.setId(result.getId());
        LinkedHashMap<String, Object> data = item.getItemDTO().getData();
        SinergiaWorkflow defaultWorkflow = sinergiaEntity.getDefaultWorkflow().orElseThrow(() -> new ResourceNotFoundBusinessException("Default workflow not found for entity: " + sinergiaEntity.getId(), RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));

        Map<String, Object> processVariables = processVariablesFor(result.getId(), sinergiaEntity, defaultWorkflow, item.getCollectionName(), tenantId);
        Map<String, String> signal = zoonWorkflowUseCase.signal(result.getId(), tenantId, item.getCollectionName(), item.getContainerId(), item.getProcessId(), null, null, defaultWorkflow.getProcess().getNodes(), profileCreationUser, parameters, processVariables);

        result = mongoDbOutputPort.findById(result.getId(), tenantId, item.getCollectionName(), ItemDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("ItemDocument after signal not found with id: " + document.getId(), RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));
        Map<String, Object> workflowMap = Map.of(
                PROPERTY_WORKFLOW_PROPERTY_STATE, new LabelTranslationDTO("translations"),
                PROPERTY_INSTANCE_ID, signal.get(PROPERTY_INSTANCE_ID),
                PROPERTY_TASK_ID, signal.get(PROPERTY_TASK_ID)
        );

        data.put(PROPERTY_WORKFLOW, List.of(workflowMap));

        result = mongoDbOutputPort.save(result, tenantId, item.getCollectionName());

        if (result == null) {
            throw new TechnicalException("Failed to create SinergiaEntity", FAILED_CREATE_ZOON_ENTITY_ERROR_CODE, new Exception("InsertOneResult is null"));
        }

        return itemDocumentMapper.outputObj2DomainObj(result);

    }

    @Override
    public Item getItemById(ObjectId id, String collectionName, String tenantId) {
        Optional<ItemDocument> document = mongoDbOutputPort.findById(id, tenantId, collectionName, ItemDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + id, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        Item mapped = itemDocumentMapper.outputObj2DomainObj(document.get());
        populateJcrUUID(mapped, id);
        return mapped;
    }

    /**
     * Popola jcrUUID nel data map dell'item con l'hex dell'ObjectId MongoDB
     * se non è già presente. Necessario per le entità engine-native (es. Documento)
     * dove jcrUUID non viene persistito in MongoDB ma è usato dal Client UI per la navigazione.
     */
    private void populateJcrUUID(Item item, ObjectId mongoId) {
        if (item == null || item.getItemDTO() == null || item.getItemDTO().getData() == null || mongoId == null) {
            return;
        }
        Object existing = item.getItemDTO().getData().get("jcrUUID");
        if (existing == null) {
            item.getItemDTO().getData().put("jcrUUID", mongoId.toHexString());
        }
    }

    @Override
    public Item updateItem(Item item) {
        ItemDocument document = itemDocumentMapper.domainObj2OutputObject(item);

        String tenantId = item.getTenantId();
        Optional<ItemDocument> existingDocument = mongoDbOutputPort.findById(document.getId(), tenantId, item.getCollectionName(), ItemDocument.class);

        if (existingDocument.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + document.getId(), RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }

        // La regola di validazione dell'entità deve girare prima di qualsiasi scrittura su MongoDB.
        validateBeforeUpdate(item, existingDocument.get());

        String currentUser = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));

        // L'upsert riscrive il documento con quanto arriva dal chiamante: i preferiti, che sono
        // per-profilo e appartengono al server, vanno ripresi dal documento persistito. Senza
        // questo ripristino l'aggiornamento sostituirebbe la lista dei profili con il flag
        // scalare esposto al client, perdendo i preferiti di tutti gli utenti.
        preservePersistedFavorite(document, existingDocument.get());

        mongoDbOutputPort.upsert(document, document.getTenantId(), item.getCollectionName());
        return getItemById(document.getId(), item.getCollectionName(), tenantId);
    }

    /**
     * Applica la regola di validazione dell'entità prima di sovrascrivere un item esistente.
     *
     * <p>L'entità viene risolta dal documento già persistito, non dal payload: il chiamante
     * potrebbe omettere o alterare {@code entityName} e aggirare così la regola configurata
     * sull'entità reale dell'item.</p>
     *
     * <p>Gli item che non rappresentano un'entità (note, allegati, tag e altri nodi tecnici)
     * non hanno una definizione di entità e quindi nessuna regola applicabile.</p>
     */
    /**
     * Riporta sul documento in scrittura il valore di {@code data.favorite} già persistito.
     *
     * <p>I preferiti sono per-profilo: la lista dei riferimenti ai profili che hanno marcato
     * l'item vive sul documento condiviso, mentre al chiamante viene esposto solo il flag
     * scalare del proprio profilo. Solo le operazioni dedicate di aggiunta/rimozione possono
     * modificare quella lista, quindi qualunque altro aggiornamento deve conservarla.</p>
     */
    private void preservePersistedFavorite(ItemDocument document, ItemDocument existingDocument) {
        if (document.getData() == null || existingDocument.getData() == null) {
            return;
        }
        document.getData().put(PROPERTY_FAVORITE, existingDocument.getData().get(PROPERTY_FAVORITE));
        it.csa.sinergia.engine.domain.utils.ItemCollaborators.restoreServerOwned(
                document.getData(), existingDocument.getData());
    }

    private void validateBeforeUpdate(Item item, ItemDocument existingDocument) {
        if (!ENTITY.equals(existingDocument.getType())) {
            log.debug("Item {} has type '{}': no entity validation rule applies", existingDocument.getId(), existingDocument.getType());
            return;
        }
        Object persistedEntityName = existingDocument.getData() != null ? existingDocument.getData().get(PROPERTY_ENTITY_NAME) : null;
        String entityName = persistedEntityName instanceof String name && !name.isBlank() ? name : item.getEntityName();
        itemValidationUseCase.validateByEntityName(item, entityName);
    }


    @Override
    public boolean deleteItemById(ObjectId id, String collectionName, String tenantId, Map<String, Object> currentUserInfo) {
        Optional<ItemDocument> document = mongoDbOutputPort.findById(id, tenantId, collectionName, ItemDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + id, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        assertHierarchyContainerEmpty(id, tenantId);
        assertHierarchyDeleteRemovable(document.get(), tenantId, currentUserInfo);
        boolean deleted = mongoDbOutputPort.logicalDelete(id, tenantId, collectionName, (String) currentUserInfo.get(CURRENT_USER));
        if (deleted) {
            removeLinksToDeletedFolders(List.of(document.get()), tenantId);
        }
        return deleted;
    }

    @Override
    public boolean deleteItem(Item item, Map<String, Object> currentUserInfo) {
        ObjectId id = item.getId();
        String tenantId = item.getTenantId();
        String collectionName = item.getCollectionName();
        Optional<ItemDocument> document = mongoDbOutputPort.findById(id, tenantId, collectionName, ItemDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + id, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        assertHierarchyContainerEmpty(id, tenantId);
        assertHierarchyDeleteRemovable(document.get(), tenantId, currentUserInfo);
        boolean deleted = mongoDbOutputPort.logicalDelete(id, tenantId, collectionName, (String) currentUserInfo.get(CURRENT_USER));
        if (deleted) {
            removeLinksToDeletedFolders(List.of(document.get()), tenantId);
        }
        return deleted;
    }

    @Override
    public void deleteItemByIdS(List<ObjectId> ids, String collectionName, String tenantId, Map<String, Object> currentUserInfo) {
        List<ItemDocument> deletedDocuments = new ArrayList<>();
        try {
            deleteItemByIdS(ids, collectionName, tenantId, currentUserInfo, deletedDocuments);
        } finally {
            // Anche se una cancellazione successiva viene respinta, le cartelle già cancellate
            // non devono restare fra i collegamenti.
            removeLinksToDeletedFolders(deletedDocuments, tenantId);
        }
    }

    private void deleteItemByIdS(List<ObjectId> ids, String collectionName, String tenantId,
                                 Map<String, Object> currentUserInfo, List<ItemDocument> deletedDocuments) {
        for (ObjectId id : ids) {
            Optional<ItemDocument> document = mongoDbOutputPort.findById(id, tenantId, collectionName, ItemDocument.class);
            if (document.isEmpty()) log.error("ItemDocument not found with id: " + id);
            else {
                assertHierarchyContainerEmpty(id, tenantId);
                assertHierarchyDeleteRemovable(document.get(), tenantId, currentUserInfo);
                if (mongoDbOutputPort.logicalDelete(id, tenantId, collectionName, (String) currentUserInfo.get(CURRENT_USER))) {
                    deletedDocuments.add(document.get());
                }
            }
        }
    }

    @Override
    public void deleteItems(List<Item> items, String tenantId, Map<String, Object> currentUserInfo) {
        List<ItemDocument> deletedDocuments = new ArrayList<>();
        try {
            deleteItems(items, tenantId, currentUserInfo, deletedDocuments);
        } finally {
            removeLinksToDeletedFolders(deletedDocuments, tenantId);
        }
    }

    private void deleteItems(List<Item> items, String tenantId, Map<String, Object> currentUserInfo,
                             List<ItemDocument> deletedDocuments) {
        for (Item item : items) {
            Optional<ItemDocument> document = mongoDbOutputPort.findById(item.getId(), tenantId, item.getCollectionName(), ItemDocument.class);
            if (document.isEmpty())
                log.error("ItemDocument not found with id: " + item.getId());
            else {
                assertHierarchyContainerEmpty(item.getId(), tenantId);
                assertHierarchyDeleteRemovable(document.get(), tenantId, currentUserInfo);
                if (mongoDbOutputPort.logicalDelete(item.getId(), tenantId, item.getCollectionName(), (String) currentUserInfo.get(CURRENT_USER))) {
                    deletedDocuments.add(document.get());
                }
            }
        }
    }

    /**
     * Dopo la cancellazione: se fra gli item cancellati ci sono cartelle, il loro id viene tolto
     * dai collegamenti di tutti gli item. Si salta solo quando l'entità è nota e non è una
     * cartella; entità non risolvibile = si pulisce comunque (un aggiornamento senza
     * corrispondenze non costa nulla, un collegamento residuo sì).
     */
    private void removeLinksToDeletedFolders(List<ItemDocument> deletedDocuments, String tenantId) {
        List<ObjectId> folderIds = new ArrayList<>();
        Map<String, Boolean> notFolderByEntity = new HashMap<>();
        for (ItemDocument deleted : deletedDocuments) {
            Object rawName = deleted.getData() != null ? deleted.getData().get(PROPERTY_ENTITY_NAME) : null;
            String entityName = rawName != null ? String.valueOf(rawName) : null;
            boolean notFolder = entityName != null && notFolderByEntity.computeIfAbsent(entityName, name -> {
                try {
                    SinergiaEntity entity = sinergiaEntityUseCase.findByNameLastVersion(name, tenantId);
                    return entity != null && !entity.isSinergiaFolder();
                } catch (RuntimeException e) {
                    return false;
                }
            });
            if (!notFolder && deleted.getId() != null) {
                folderIds.add(deleted.getId());
            }
        }
        HierarchyLinkCleanup.removeLinksTo(folderIds, tenantId, sinergiaEntityUseCase, mongoDbOutputPort);
    }

    /**
     * Fase 8 gerarchia a cartelle: cancellare un item con padre richiede il permesso "removable"
     * su quel padre per il tipo dell'item, calcolato sulla stessa catena Policy/ACE della ricerca.
     * Fail-closed: item senza padre (radice) non sono soggetti a questo controllo, item con padre
     * non risolvibile o senza permesso removable bloccano la cancellazione.
     */
    private void assertHierarchyDeleteRemovable(ItemDocument document, String tenantId, Map<String, Object> currentUserInfo) {
        ObjectId parentId = document.getSinergiaParentId();
        if (parentId == null) {
            return;
        }
        ItemDocument parentDocument = findItemDocumentAcrossCollections(parentId, tenantId);
        if (parentDocument == null) {
            // Padre non risolvibile: coerente con la riparazione della Fase 5/6, non blocca qui
            // la cancellazione di un nodo già orfano (altrimenti diventerebbe inamovibile).
            return;
        }
        Object parentEntityNameObj = parentDocument.getData() != null
                ? parentDocument.getData().get(PROPERTY_ENTITY_NAME) : null;
        String parentEntityName = parentEntityNameObj != null ? String.valueOf(parentEntityNameObj) : null;
        if (parentEntityName == null) {
            return;
        }
        Object childEntityNameObj = document.getData() != null ? document.getData().get(PROPERTY_ENTITY_NAME) : null;
        String childEntityName = childEntityNameObj != null ? String.valueOf(childEntityNameObj) : null;
        ItemPermissionsDTO parentPermissions = itemUseCase.getEffectiveItemPermissions(
                parentId.toHexString(), tenantId, parentEntityName + INSTANCES, currentUserInfo);
        if (parentPermissions.getRemovable() == null || !parentPermissions.getRemovable().contains(childEntityName)) {
            throw new BusinessRuleViolationException(
                    "Content type '" + childEntityName + "' is not removable by the current user from its parent '"
                            + parentId + "'",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_REMOVABLE_ERROR_CODE);
        }
    }

    /**
     * Cerca un {@link ItemDocument} per {@code _id} nelle collection delle entità applicative non
     * di sistema (fan-out), stesso criterio usato da {@code ItemSaveService}/{@code
     * ItemHierarchyMoveService} per risolvere un item senza conoscerne a priori l'entità.
     */
    private ItemDocument findItemDocumentAcrossCollections(ObjectId id, String tenantId) {
        List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        if (entities == null) {
            return null;
        }
        for (SinergiaEntity entity : entities) {
            if (entity.isSystemEntity()) {
                continue;
            }
            String candidateCollectionName = entity.getEntityName() + INSTANCES;
            ItemDocument found = mongoDbOutputPort
                    .findByIdNotDeleted(id, tenantId, candidateCollectionName, ItemDocument.class)
                    .orElse(null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * Fase 6 gerarchia a cartelle: nessuna cancellazione (built-in ELIMINA, SDK, cancellazione
     * multipla) può nascondere contenuto. Verifica, senza filtro ACE e su tutte le collection delle
     * entità applicative, che nessun item abbia {@code sinergiaParentId == id}: chi non vede i figli per
     * ACE non deve comunque riuscire a cancellare il padre. La cancellazione a cascata dell'intero
     * sottoalbero è un'operazione esplicita separata (vedi {@code ItemHierarchyMoveUseCase}), mai un
     * effetto collaterale implicito di questi metodi generici.
     */
    private void assertHierarchyContainerEmpty(ObjectId id, String tenantId) {
        List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        if (entities == null) {
            return;
        }
        for (SinergiaEntity entity : entities) {
            if (entity.isSystemEntity()) {
                continue;
            }
            String candidateCollectionName = entity.getEntityName() + INSTANCES;
            SearchCriteria criteria = new SearchCriteria();
            criteria.setPageNumber(0);
            criteria.setPageSize(1);
            SearchFilter filter = new SearchFilter();
            filter.setFieldName(FIELD_ZOON_PARENT_ID);
            filter.setOperationType(it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ);
            filter.setLogicalCondition(it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND);
            filter.setValue(id);
            criteria.setFilters(new ArrayList<>(List.of(filter)));
            List<ItemDocument> found = mongoDbOutputPort
                    .search(criteria, tenantId, candidateCollectionName, ItemDocument.class).getItems();
            if (found != null && !found.isEmpty()) {
                throw new BusinessRuleViolationException(
                        "Cannot delete item " + id + ": it still has children (e.g. in " + candidateCollectionName + ")",
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CONTAINER_NOT_EMPTY_ERROR_CODE);
            }
        }
    }


    @Override
    public void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments) {
        List<MailAttachmentDTO> attachmentList = new ArrayList<>();
        if (attachments != null) {
            for (Asset fileAttachment : attachments) {
                MailAttachmentDTO itemAttachment = new MailAttachmentDTO();
                itemAttachment.setName(fileAttachment.getOriginalFileName());
                itemAttachment.setFile(fileAttachment.getFileDTO().getFileContent());
                attachmentList.add(itemAttachment);
            }
        }
        Map<String, Object> objectMap = new HashMap();
        objectMap.put(MAP_TEMPLATE_MAIL, mapTemplateMail);
        objectMap.put(ATTACHMENT_LIST, attachmentList);
        communicationOutputPort.sendFullMail(emailAddress, language, templateName, mapTemplateMail, cc, bcc, subject, tpl_inv_cfz, objectMap);
    }


    @Override
    public void sendGenericMail(UserModel userReciver, String testo) {
        String firstNameReciver = userReciver.getFirstName();
        String lastNameReciver = userReciver.getLastName();
        String userReciverName = firstNameReciver + " " + lastNameReciver;
        String emailRevicer = userReciver.getEmail();
        communicationOutputPort.sendGenericMail(firstNameReciver, lastNameReciver, userReciverName, emailRevicer);
    }

    @Override
    public void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName) {
        String firstNameReciver = userReciver.getFirstName();
        String lastNameReciver = userReciver.getLastName();
        String userReciverName = firstNameReciver + " " + lastNameReciver;
        String emailRevicer = userReciver.getEmail();
        communicationOutputPort.sendMailTextAndTemplate(userReciverName, emailRevicer, testo, templateName);
    }

    @Override
    public void sendMailTextAndTemplate(String emailReciver, String testo, String templateName) {
        communicationOutputPort.sendMailTextAndTemplate(emailReciver, testo, templateName);
    }


    @Override
    public void sendMailTemplate(UserModel userReciver, String templateName) {
        String firstNameReciver = userReciver.getFirstName();
        String lastNameReciver = userReciver.getLastName();
        String userReciverName = firstNameReciver + " " + lastNameReciver;
        String emailRevicer = userReciver.getEmail();
        communicationOutputPort.sendGenericMail(firstNameReciver, lastNameReciver, userReciverName, emailRevicer);
    }

    @Override
    public void sendMailTemplate(String emailReciver, String templateName) {
        communicationOutputPort.sendMailTemplate(emailReciver, templateName);
    }

    @Override
    public void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName) {
        String firstNameSender = userSender.getFirstName();
        String lastNameSender = userSender.getLastName();
        String userSenderName = firstNameSender + " " + lastNameSender;
        String firstNameReciver = userReciver.getFirstName();
        String lastNameReciver = userReciver.getLastName();
        String userReciverName = firstNameReciver + " " + lastNameReciver;
        String emailRevicer = userReciver.getEmail();
        communicationOutputPort.sendApprovalMail(userSenderName, userReciverName, entityName, emailRevicer);
    }

    @Override
    public void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate) {
        String firstNameReciver = userReciver.getFirstName();
        String lastNameReciver = userReciver.getLastName();
        String userReciverName = firstNameReciver + " " + lastNameReciver;
        String emailRevicer = userReciver.getEmail();
        communicationOutputPort.sendMailMapTemplate(userReciverName, emailRevicer, templateName, mapTemplate);
    }

    /*notifications utils*/

    @Override
    public void notify(String userSenderId, String profileReceiverId, String text) {
        communicationOutputPort.notify(userSenderId, profileReceiverId, text);
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item) {
        communicationOutputPort.notifyLinkItem(userSenderId, profileReceiverId, text, String.valueOf(item.getId()), item.getTitle(), item.getEntityName());
    }

    @Override
    public UserModel getUser(String tenantId, Map<String, Object> currentUserInfo) {
        String keycloakId = (String) currentUserInfo.get(CURRENT_USER);
        return userManagementInterface.getUserByKeycloakId(keycloakId, tenantId);
    }

    @Override
    public GroupModel getGroup(String groupId, String tenantId) {
        return groupManagementInterface.getGroupById(groupId, tenantId);
    }

    @Override
    public RoleModel getRole(String roleId, String tenantId) {
        return roleManagementInterface.getRoleById(roleId, tenantId);
    }

    @Override
    public SinergiaApplicationRole getApplicationRole(String roleId, String tenantId) {
        RoleModel role = getRole(roleId, tenantId);
        return zoonApplicationRoleUseCase.findById(new ObjectId(role.getApplicationRoleKey()), tenantId);
    }

    @Override
    public SinergiaProfileModel getProfile(String profileId, String tenantId) {
        return profileManagementInterface.getProfileById(profileId, tenantId);
    }

    @Override
    public void setProfile(String profileId, Map<String, Object> currentUserInfo) {
        currentUserInfo.put(CURRENT_PROFILE, profileId);
    }

    @Override
    public void loggerStartRule(Map parameters, Logger logger, String ruleName) {
        Item item = ((List<Item>) parameters.get(ITEM_LIST)).get(0);
        logger.info("|| EXECUTE RULE: " + ruleName);
        logger.info("|| ITEM ID " + item.getId() + " || Title: " + item.getPropertyValue("title"));
        Map currentUserInfo = (Map) parameters.get(CURRENT_USER_INFO);
        String tenantId = item.getTenantId();
        String profileId = (String) currentUserInfo.get(CURRENT_PROFILE);
        SinergiaProfileModel profileById = profileManagementInterface.getProfileById(profileId, tenantId);
        logger.info("|| PROFILE ID: " + profileId + " || description: " + profileById.getLabel());
        String userId = (String) currentUserInfo.get(CURRENT_USER);
        if (userId != null && org.bson.types.ObjectId.isValid(userId)) {
            UserModel userById = userManagementInterface.getUserById(userId, tenantId);
            logger.info("|| USER ID: " + userId + " || description: " + userById.getUsername());
        } else {
            // Dal Client CURRENT_USER contiene lo username, non l'ID: lo si scrive così com'è.
            logger.info("|| USER: " + userId);
        }
    }

    @Override
    public List<Item> search(SearchCriteria criteria, String collectionName, Map parameters, Map<String, Object> currentUserInfo) {
        List<Item> response = new ArrayList<>();

        String tenantId = (String) parameters.get(TENANT_ID);

        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        SearchResults<ItemDocument> searchResults = mongoDbOutputPort.search(criteria, tenantId, collectionName, ItemDocument.class);
        Map<String, Optional<SinergiaEntity>> currentEntityCache = new HashMap<>();

        for (ItemDocument item : searchResults.getItems()) {

            TaskSummaryDocument taskSummary = item.getTaskSummary();
            SinergiaNodeDocument zoonNode = taskSummary != null ? taskSummary.getZoonWorkflowNode() : null;
            if (zoonNode == null || zoonNode.getPolicyId() == null) {
                // Item chiuso senza policy End: fail-closed, mai trattato come pubblico.
                if (TaskSummaryDocument.isEndCard(taskSummary)) {
                    continue;
                }
                // No workflow state → item accessible without policy filtering
                Item mapped = itemDocumentMapper.outputObj2DomainObj(item);
                populateJcrUUID(mapped, item.getId());
                response.add(mapped);
                continue;
            }
            // L'id modello salvato sull'item è quello della versione con cui è nato: dopo un
            // versionamento può essere chiusa e la policy non risulta più collegata a lei. La policy
            // del nodo va risolta sull'entità corrente (come nella ricerca della lista); se non
            // risolvibile l'item resta escluso, senza far fallire l'intera ricerca.
            Optional<SinergiaPolicy> zoonPolicy = resolveCurrentEntity(item, collectionName, tenantId, currentEntityCache)
                    .flatMap(entity -> PolicyReferences.resolve(entity, zoonNode.getPolicyId(), zoonNode.getPolicyKey(),
                            zoonNode.getPolicyName(), tenantId, sinergiaEntityUseCase::findHistoricalPolicyIdentity));
            if (zoonPolicy.isEmpty()) {
                log.warn("Ricerca SDK: item {} in {} escluso, policy del nodo (id {}, chiave {}, nome {}) non risolvibile sull'entità corrente",
                        item.getId(), collectionName, zoonNode.getPolicyId(), zoonNode.getPolicyKey(), zoonNode.getPolicyName());
                continue;
            }
            List<SinergiaAce> aceListFromPolicyList = zoonPolicyUseCase.getAceListFromPolicyList(List.of(zoonPolicy.get()), currentUserInfo, tenantId);
            if (!aceListFromPolicyList.isEmpty()) {
                Item mapped = itemDocumentMapper.outputObj2DomainObj(item);
                populateJcrUUID(mapped, item.getId());
                response.add(mapped);
            }
        }

        return response;
    }

    /**
     * Entità corrente (ultima versione pubblicata) dell'item, risolta per nome: prima
     * {@code data.entityName}, poi il nome della collection senza il suffisso {@code Instances}.
     */
    private Optional<SinergiaEntity> resolveCurrentEntity(ItemDocument item, String collectionName, String tenantId,
            Map<String, Optional<SinergiaEntity>> cache) {
        Object nameValue = item.getData() != null ? item.getData().get(PROPERTY_ENTITY_NAME) : null;
        String entityName = nameValue instanceof String s && !s.isBlank() ? s : null;
        if (entityName == null && collectionName != null && collectionName.endsWith("Instances")) {
            entityName = collectionName.substring(0, collectionName.length() - "Instances".length());
        }
        if (entityName == null || entityName.isBlank()) {
            return Optional.empty();
        }
        return cache.computeIfAbsent(entityName, name -> {
            try {
                return Optional.ofNullable(sinergiaEntityUseCase.findByNameLastVersion(name, tenantId));
            } catch (RuntimeException e) {
                log.warn("Ricerca SDK: entità corrente '{}' non risolvibile: {}", name, e.getMessage());
                return Optional.empty();
            }
        });
    }

}
