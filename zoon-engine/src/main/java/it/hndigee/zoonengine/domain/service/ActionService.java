package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ActionUseCase;
import it.hndigee.zoonengine.application.inputport.ItemValidationUseCase;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonActionUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPolicyUseCase;
import it.hndigee.zoonengine.application.outputport.CodeEngineOutPort;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.*;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.wsimpl.RuleBean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.util.*;
import java.util.Date;

import it.hndigee.zoonengine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonNodeDocument;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_NOT_FOUND_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.hndigee.zoonengine.domain.model.Rule.ZoonRuleUsage.ENTITYACTION;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;
import static it.hndigee.zoonengine.domain.utils.ConstResponse.*;
import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Slf4j
@RequiredArgsConstructor
public class ActionService implements ActionUseCase {

    private final CodeEngineOutPort codeEngineOutPort;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper itemDocumentMapper;
    private final RuleUseCase ruleUseCase;
    private final ZoonActionUseCase actionUseCase;
    private final ZoonEntityUseCase zoonEntityUseCase;
    private final ZoonPolicyUseCase zoonPolicyUseCase;
    private final ItemValidationUseCase itemValidationUseCase;

    /**
     * Esegue una singola azione su un Item risolvendo la regola associata all'azione.
     *
     * @param actionName nome dell'azione da eseguire
     * @param item       item di dominio su cui eseguire l'azione (contiene tenantId e entityName)
     * @return           risposta dell'azione formattata per il front-end
     * @throws CompileException            se la regola non può essere compilata dal motore
     * @throws ClassNotFoundException      se le classi necessarie non sono disponibili
     * @throws InvocationTargetException   se l'invocazione del metodo di regola fallisce
     * @throws NoSuchMethodException       se il metodo atteso non è presente
     * @throws InstantiationException      se non è possibile istanziare la classe della regola
     * @throws IllegalAccessException      se manca l'accesso al metodo della regola
     */
    @Override
    public Object executeSingleAction(String actionName, Item item) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        String tenantId = item.getTenantId();
        ZoonEntity zoonEntity = zoonEntityUseCase.findByNameLastVersion(item.getEntityName(), tenantId);
        ZoonAction action = actionUseCase.findByName(actionName, zoonEntity.getId(), tenantId);

        // Enforce server-side authorization using the workflow-context policy that governs this item.
        // For a new item (no persisted MongoDB document yet, i.e. item.getId() == null) this is the
        // start-node policy — the same scope used by getNewEntityCustom when it resolves which
        // actions to display in the UI.  For an item that already exists in MongoDB (item.getId() != null),
        // the persisted document is loaded and its taskSummary provides the current workflow-node policy.
        // Entity-level policies are only consulted as a fallback when the start node has no ACEs at all.
        //
        // The persisted document is also cached here so the SALVA path can merge editable fields into
        // it rather than replacing it wholesale (preserving taskSummary, creation metadata, etc.).
        ItemDocument cachedPersistedDocument = null;
        List<ZoonAction> permittedActions;
        if (item.getId() == null) {
            // New item (not yet persisted in MongoDB): use start-node policy — same scope as getNewEntityCustom
            permittedActions = resolveStartNodeActions(zoonEntity, item.getCurrentUserInfo(), tenantId);
        } else {
            // Existing item: load the persisted document to obtain a trusted taskSummary.
            // The request DTO never carries a populated taskSummary, so reading it from the DTO
            // would silently fall back to entity-level policies — a broken access-control regression.
            cachedPersistedDocument = mongoDbOutputPort
                    .findByIdNotDeleted(item.getId(), tenantId, item.getCollectionName(), ItemDocument.class)
                    .orElseThrow(() -> new ResourceNotFoundBusinessException(
                            "Persisted item not found: " + item.getId(),
                            RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
            TaskSummaryDocument persistedSummary = cachedPersistedDocument.getTaskSummary();
            ZoonNodeDocument workflowNode = persistedSummary != null ? persistedSummary.getZoonWorkflowNode() : null;
            if (workflowNode != null && workflowNode.getPolicyId() != null) {
                // Item is in a JBpm workflow: authorize via the current workflow-node policy
                ZoonPolicy nodePolicy = zoonPolicyUseCase.findByIdAndEntityId(
                        workflowNode.getPolicyId(), item.getZoonEntityModelId(), tenantId);
                List<ZoonJob> nodeJobList = zoonPolicyUseCase.getJobListFromAceList(
                        nodePolicy.getAces(), item.getCurrentUserInfo(), tenantId);
                permittedActions = zoonPolicyUseCase.getActionListFromJobList(nodeJobList);
            } else {
                // Item was persisted via SALVA (no JBpm workflow state): re-authorize via start-node policy,
                // which is the scope that originally governed its creation and any subsequent SALVA operations.
                log.debug("No workflow-node policy for item '{}'; using start-node policy", item.getId());
                permittedActions = resolveStartNodeActions(zoonEntity, item.getCurrentUserInfo(), tenantId);
            }
        }
        boolean isPermitted = permittedActions.stream().anyMatch(a -> a.getName().equals(actionName));
        if (!isPermitted) {
            log.warn("Action '{}' not permitted for current user on entity '{}'", actionName, item.getEntityName());
            throw new BusinessRuleViolationException(
                    "Action '" + actionName + "' is not permitted for the current user on entity '" + item.getEntityName() + "'",
                    RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        // SALVA actions — always use built-in MongoDB persistence (bypass rule execution)
        if (action.getType() == ZoonAction.ZoonActionType.SALVA) {
            log.debug("Action '{}' is SALVA type — using built-in save path", actionName);
            // La regola di validazione configurata sull'entità viene eseguita prima di qualunque
            // scrittura: se produce messaggi di errore il salvataggio non avviene affatto.
            itemValidationUseCase.validate(zoonEntity, item);
            String currentUser = (String) item.getCurrentUserInfo().get(CURRENT_USER);
            final ItemDocument document;
            if (cachedPersistedDocument != null) {
                // Existing item: merge only the editable data fields from the request into the
                // persisted document to preserve taskSummary, creation metadata, and other
                // server-owned fields that the client DTO does not carry.
                ItemDocument fromRequest = itemDocumentMapper.domainObj2OutputObject(item);
                cachedPersistedDocument.getData().putAll(fromRequest.getData());
                document = cachedPersistedDocument;
            } else {
                // New item: build the document from the DTO and set creation metadata
                document = itemDocumentMapper.domainObj2OutputObject(item);
                document.setCreationUser(currentUser);
                document.setCreationDate(Date.from(Instant.now()));
            }
            document.setModificationUser(currentUser);
            document.setModificationDate(Date.from(Instant.now()));
            commitPendingZoonFileAssets(document.getData());
            ItemDocument saved = mongoDbOutputPort.save(document, tenantId, item.getCollectionName());
            // Rebuild item with saved id and populate jcrUUID/itemId aliases required by the client UI
            Item savedItem = itemDocumentMapper.outputObj2DomainObj(saved);
            if (saved.getId() != null) {
                String savedIdHex = saved.getId().toHexString();
                savedItem.getItemDTO().getData().put(PROPERTY_ITEM_ID, savedIdHex);
                savedItem.getItemDTO().getData().put("jcrUUID", savedIdHex);
            }
            savedItem.setContexVariable(tenantId, item.getContainerId(), item.getProcessId(), item.getCurrentUserInfo());
            return getActionResponse(savedItem, zoonEntity.getColor(), action.getLabel(), false, Collections.emptyMap());
        }

        Rule rule = ruleUseCase.findById(action.getRuleId(), tenantId);
        Object ruleResponse = codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), getParametersFromItem(item));
        return getActionResponse(item, zoonEntity.getColor(), action.getLabel(), false, ruleResponse);
    }

    /**
     * Esegue un'azione a livello di entità passando parametri espliciti al motore regole.
     *
     * @param actionName nome dell'azione da eseguire
     * @param entityType nome dell'entità su cui eseguire l'azione
     * @param parameters mappa di parametri da fornire alla regola
     * @param tenantId   identificativo del tenant
     * @return           risultato grezzo restituito dall'esecuzione della regola
     * @throws CompileException            se la regola non può essere compilata
     * @throws ClassNotFoundException      se dipendenze/classi della regola mancano
     * @throws InvocationTargetException   se l'invocazione della regola fallisce
     * @throws NoSuchMethodException       se non viene trovato il metodo di esecuzione
     * @throws InstantiationException      se fallisce l'istanziazione della classe di regola
     * @throws IllegalAccessException      se l'accesso al metodo non è consentito
     */
    @Override
    public Object executeEntityAction(String actionName, String entityType, LinkedHashMap<String, Object> parameters, String tenantId) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        ZoonEntity zoonEntity = zoonEntityUseCase.findByNameLastVersion(entityType, tenantId);
        ZoonAction action = actionUseCase.findByName(actionName, zoonEntity.getId(), tenantId);
        Rule rule = ruleUseCase.findById(action.getRuleId(), tenantId);
        return codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), parameters);
    }

    /**
     * Risolve le azioni permesse dall'utente corrente tramite la policy del nodo Start del workflow
     * dell'entità (stessa scope di ItemService.getNewEntityCustom). Se il nodo Start non ha ACE
     * configurate, cade back sulle policy a livello di entità (workflow non ancora configurato).
     */
    private List<ZoonAction> resolveStartNodeActions(ZoonEntity zoonEntity, Map<String, Object> currentUserInfo, String tenantId) {
        ZoonWorkflow defaultWorkflow = zoonEntity.getDefaultWorkflow()
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Default workflow not found for entity: " + zoonEntity.getEntityName(),
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
        ZoonNode startNode = defaultWorkflow.getProcess().getNodes().stream()
                .filter(n -> "StartNode".equals(n.getType()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Start node not found for entity: " + zoonEntity.getEntityName(),
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
        List<ZoonPolicy> startPolicies = zoonPolicyUseCase.findByPolicyId(startNode.getPolicyId(), tenantId);
        ZoonPolicy policyStart = startPolicies.get(0);
        List<ZoonJob> startJobList = zoonPolicyUseCase.getJobListFromAceList(
                policyStart.getAces(), currentUserInfo, tenantId);
        List<ZoonAction> actions = zoonPolicyUseCase.getActionListFromJobList(startJobList);
        // Fallback only when start node has no ACEs at all (workflow not yet configured)
        if (actions.isEmpty() && policyStart.getAces().isEmpty()) {
            actions = zoonPolicyUseCase.getActionListFromPolicyList(
                    zoonEntity.getPolicies(), currentUserInfo, tenantId);
        }
        return actions;
    }

    /**
     * Restituisce la lista di azioni di tipo ENTITYACTION configurate per una specifica entità.
     *
     * @param entityType nome dell'entità
     * @param tenantId   identificativo del tenant
     * @return           lista di mappe con i metadati delle azioni (nome, label, icona, condizioni)
     */
    @Override
    public List<LinkedHashMap<String, Object>> getEntityActions(String entityType, String tenantId) {
        ZoonEntity zoonEntity = zoonEntityUseCase.findByNameLastVersion(entityType, tenantId);
        ArrayList<ZoonAction> actionList = zoonEntity.getActions();
        List<LinkedHashMap<String, Object>> actionMapList = new ArrayList<>();
        for (ZoonAction action : actionList) {
            ObjectId ruleId = action.getRuleId();
            if (ruleId == null) {
                continue;  // azioni senza regola associata (es. tipo SALVA) non sono ENTITYACTION
            }
            Rule rule = ruleUseCase.findById(ruleId, tenantId);
            if (rule.getUsage().equals(ENTITYACTION)) {
                LinkedHashMap<String, Object> actionMap = new LinkedHashMap<>();
                actionMap.put(PROPERTY_NAME, action.getName());
                actionMap.put(PROPERTY_LABEL_MULTILINGUAL, action.getLabel());
                actionMap.put(PROPERTY_COLOR, action.getIconColor());
                actionMap.put(PROPERTY_ICON, action.getIcon());
                actionMap.put(PROPERTY_DISABLED_IF, action.getDisabledCondition());
                actionMap.put(PROPERTY_HIDDEN_IF, action.getHidingCondition());
                actionMap.put(PROPERTY_POST_ACTION, action.getPostExecutionScript());
                actionMap.put(PROPERTY_PRE_ACTION, action.getPreExecutionScript());
                actionMapList.add(actionMap);
            }
        }
        return actionMapList;
    }

    /**
     * Esegue un'azione su più item caricandoli dal database e invocando la regola associata.
     * Gli errori sui singoli item vengono loggati e non interrompono l'elaborazione degli altri.
     *
     * @param actionName     nome dell'azione da eseguire
     * @param itemIdList     lista di id item su cui eseguire l'azione
     * @param tenantId       identificativo del tenant
     * @param collectionName nome della collezione Mongo dalla quale leggere gli item
     * @return               lista delle risposte della regola per ciascun item elaborato
     */
    @Override
    public Object executeMultiAction(String actionName, List<String> itemIdList, String tenantId, String collectionName) {
        List<Object> response = new ArrayList<>();
        for (String itemId : itemIdList) {
            try {
                Optional<ItemDocument> document = mongoDbOutputPort.findById(new ObjectId(itemId), tenantId, collectionName, ItemDocument.class);
                if (document.isEmpty()) {
                    throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ACTION_NOT_FOUND_ERROR_CODE);
                }
                Item item = itemDocumentMapper.outputObj2DomainObj(document.get());
                Object ruleResponse = executeSingleAction(actionName, item);
                response.add(ruleResponse);
            } catch (Exception e) {
                //todo gestione exception e log
                log.error("executeMultiAction exception", e);
            }
        }
        return response;
    }

    /**
     * Esegue una regola ad-hoc specificata tramite RuleBean senza riferimento a un'azione.
     *
     * @param ruleBean  contenente nome, codice e parametri della regola da eseguire
     * @param tenantId  identificativo del tenant
     * @return          risultato dell'esecuzione della regola
     * @throws CompileException            se il codice della regola non compila
     * @throws ClassNotFoundException      se mancano classi necessarie
     * @throws NoSuchMethodException       se il metodo di esecuzione non è disponibile
     * @throws InvocationTargetException   se l'invocazione fallisce
     * @throws InstantiationException      se non è possibile istanziare la classe della regola
     * @throws IllegalAccessException      se l'accesso ai metodi richiesti non è consentito
     */
    @Override
    public Object executeRule(RuleBean ruleBean, String tenantId) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        Rule rule;
        try {
            rule = ruleUseCase.findByName(ruleBean.getName(), tenantId);
        } catch (ResourceNotFoundBusinessException e) {
            log.debug("Rule '{}' not found — returning empty result (rule not configured)", ruleBean.getName());
            return Collections.emptyMap();
        }
        return codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), ruleBean.getParameters());
    }

    private LinkedHashMap<String, Object> getActionResponse(Item item, String zoonEntityColor, Multilingual actionMultilingualLabel, boolean deleteAction, Object ruleResponse) {
        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        LinkedHashMap<String, Object> dataItem = item.getItemDTO().getData();
        String itemId = (String) dataItem.get(PROPERTY_ITEM_ID);
        // Expose jcrUUID at the top level: the Angular component reads response.jcrUUID directly
        String jcrUUID = (String) dataItem.get("jcrUUID");
        response.put(PROPERTY_ITEM_ID, itemId);
        response.put("jcrUUID", jcrUUID != null ? jcrUUID : itemId);
        response.put(ITEM, item.getItemDTO());
        response.put(DELETED, deleteAction);
        LinkedHashMap<String, Object> log = new LinkedHashMap<>();
        log.put(PROPERTY_ITEM_ID, itemId);
        log.put(PROPERTY_TITLE, dataItem.get(PROPERTY_TITLE));
        log.put(PROPERTY_ENTITY_NAME, dataItem.get(PROPERTY_ENTITY_NAME));
        log.put(ENTITY_COLOR, zoonEntityColor);
        log.put(ACTION_NAME_MULTILINGUAL, actionMultilingualLabel);
        log.put(STATE_MULTILINGUAL, item.getWorkflowStateMultilingualLabel());
        response.put(LOG, log);
        response.put(RESPONSE, ruleResponse);
        return response;
    }

    private Map<String, Object> getParametersFromItem(Item item) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(ITEM_LIST, List.of(item));
        parameters.put(PROPERTY_TASK_ID, item.getWorkflowTaskId());
        parameters.put(PROPERTY_INSTANCE_ID, item.getWorkflowInstanceId());
        parameters.put(TENANT_ID, item.getTenantId());
        parameters.put(CONTAINER_ID, item.getContainerId());
        parameters.put(PROCESS_ID, item.getProcessId());
        parameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
        return parameters;
    }

    /**
     * Processa le voci di {@code zoonFileAsset} presenti nel documento prima del salvataggio.
     * Per ogni asset con {@code modifyForServer.upload} estrae l'ID del file GridFS (hex string)
     * e lo imposta come {@code jcrUUID} e {@code itemId}, rimuovendo {@code modifyForServer}.
     * Le voci con {@code modifyForServer.delete=true} vengono eliminate dalla lista.
     * Gli asset già committati (senza {@code modifyForServer}) sono lasciati invariati.
     */
    @SuppressWarnings("unchecked")
    private void commitPendingZoonFileAssets(Map<String, Object> data) {
        if (data == null) return;
        Object rawFileAsset = data.get(PROPERTY_ZOON_FILE_ASSET);
        if (!(rawFileAsset instanceof LinkedHashMap)) return;
        LinkedHashMap<String, Object> zoonFileAsset = (LinkedHashMap<String, Object>) rawFileAsset;
        for (Map.Entry<String, Object> entry : zoonFileAsset.entrySet()) {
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
                    log.warn("commitPendingZoonFileAssets: impossibile estrarre fileId per entry '{}', asset conservato invariato", entry.getKey());
                    committed.add(asset);
                    continue;
                }
                LinkedHashMap<String, Object> committedAsset = new LinkedHashMap<>(asset);
                committedAsset.put("jcrUUID", fileIdHex);
                committedAsset.put(PROPERTY_ITEM_ID, fileIdHex);
                committedAsset.remove("modifyForServer");
                log.debug("commitPendingZoonFileAssets: asset '{}' committed con jcrUUID={}", entry.getKey(), fileIdHex);
                committed.add(committedAsset);
            }
            assetEntry.put(PROPERTY_ASSET_LIST, committed);
        }
    }

    /**
     * Estrae l'ID GridFS (hex string) dall'asset. Supporta sia il nuovo formato (String) sia
     * il formato legacy (ObjectId serializzato come Map con campo 'timestamp').
     * Restituisce {@code null} se l'ID non può essere determinato.
     */
    @SuppressWarnings("unchecked")
    private String extractAssetFileIdHex(LinkedHashMap<String, Object> asset) {
        Object rawResources = asset.get("resources");
        if (rawResources instanceof LinkedHashMap) {
            LinkedHashMap<?, ?> resources = (LinkedHashMap<?, ?>) rawResources;
            Object idObj = resources.get("Id");
            if (idObj == null) idObj = resources.get("id");
            if (idObj instanceof String && !((String) idObj).isBlank()) return (String) idObj;
        }
        // Fallback: cerca un jcrUUID già presente sull'asset (upload precedente non ancora committato)
        Object existing = asset.get("jcrUUID");
        if (existing instanceof String && !((String) existing).isBlank()) return (String) existing;
        return null;
    }

}
