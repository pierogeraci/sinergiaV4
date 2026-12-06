package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ActionUseCase;
import it.csa.sinergia.engine.application.inputport.ItemDeleteUseCase;
import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaActionUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPolicyUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.ItemTitleResolver;
import it.csa.sinergia.engine.domain.utils.PolicyReferences;
import it.csa.sinergia.engine.domain.utils.StartNodePolicyResolver;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.RuleBean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.*;

import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.model.Rule.ZoonRuleUsage.ENTITYACTION;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Slf4j
@RequiredArgsConstructor
public class ActionService implements ActionUseCase {

    private final CodeEngineOutPort codeEngineOutPort;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper itemDocumentMapper;
    private final RuleUseCase ruleUseCase;
    private final SinergiaActionUseCase actionUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaPolicyUseCase zoonPolicyUseCase;
    private final ItemSaveUseCase itemSaveUseCase;
    private final ItemDeleteUseCase itemDeleteUseCase;
    private final ItemWorkflowStartService itemWorkflowStartService;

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
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(item.getEntityName(), tenantId);
        SinergiaAction action = actionUseCase.findByName(actionName, sinergiaEntity.getId(), tenantId);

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
        List<SinergiaAction> permittedActions;
        if (item.getId() == null) {
            // New item (not yet persisted in MongoDB): use start-node policy — same scope as getNewEntityCustom
            permittedActions = resolveStartNodeActions(sinergiaEntity, item.getCurrentUserInfo(), tenantId);
        } else {
            // Existing item: load the persisted document to obtain a trusted taskSummary.
            // The request DTO never carries a populated taskSummary, so reading it from the DTO
            // would silently fall back to entity-level policies — a broken access-control regression.
            cachedPersistedDocument = mongoDbOutputPort
                    .findByIdNotDeleted(item.getId(), tenantId, item.getCollectionName(), ItemDocument.class)
                    .orElseThrow(() -> new ResourceNotFoundBusinessException(
                            "Persisted item not found: " + item.getId(),
                            RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
            // Il Client può inviare header vuoti (o una configurazione aggiornata), ma
            // l'istanza appartiene al container/versione con cui è stata creata.
            // Anche le regole e i salvataggi successivi devono usare quel contesto:
            // non quello della richiesta né il workflow predefinito corrente.
            item.setContainerId(cachedPersistedDocument.getContainerId());
            item.setProcessId(cachedPersistedDocument.getProcessId());
            TaskSummaryDocument persistedSummary = cachedPersistedDocument.getTaskSummary();
            SinergiaNodeDocument workflowNode = persistedSummary != null ? persistedSummary.getZoonWorkflowNode() : null;
            if (workflowNode != null && workflowNode.getPolicyId() != null) {
                // Item is in a JBpm workflow: authorize via the current workflow-node policy.
                // L'id della policy cambia a ogni modifica dei permessi: il riferimento del nodo
                // si risolve sulla policy corrente (id, chiave stabile, nome, storico). Se non
                // risolvibile nessuna azione è consentita.
                Optional<SinergiaPolicy> nodePolicy = PolicyReferences.resolve(sinergiaEntity,
                        workflowNode.getPolicyId(), workflowNode.getPolicyKey(), workflowNode.getPolicyName(),
                        tenantId, sinergiaEntityUseCase::findHistoricalPolicyIdentity);
                if (nodePolicy.isEmpty()) {
                    log.warn("Item '{}': policy del nodo (id {}, chiave {}, nome {}) non risolvibile sull'entità '{}', nessuna azione consentita",
                            item.getId(), workflowNode.getPolicyId(), workflowNode.getPolicyKey(),
                            workflowNode.getPolicyName(), sinergiaEntity.getEntityName());
                    permittedActions = List.of();
                } else {
                    List<SinergiaJob> nodeJobList = zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                            zoonPolicyUseCase.getJobListFromAceList(
                                    nodePolicy.get().getAces(), item.getCurrentUserInfo(), tenantId),
                            sinergiaEntity);
                    permittedActions = zoonPolicyUseCase.getActionListFromJobList(nodeJobList);
                }
            } else if (TaskSummaryDocument.isEndCard(persistedSummary)) {
                // Processo concluso senza policy End risolvibile: fail-closed. Ricadere sulla policy
                // del nodo iniziale concederebbe a un item chiuso i permessi della creazione.
                log.warn("Item '{}' chiuso senza policy End: nessuna azione consentita", item.getId());
                permittedActions = List.of();
            } else {
                // Item was persisted via SALVA (no JBpm workflow state): re-authorize via start-node policy,
                // which is the scope that originally governed its creation and any subsequent SALVA operations.
                log.debug("No workflow-node policy for item '{}'; using start-node policy", item.getId());
                permittedActions = resolveStartNodeActions(sinergiaEntity, item.getCurrentUserInfo(), tenantId);
            }
        }
        boolean isPermitted = permittedActions.stream().anyMatch(a -> a.getName().equals(actionName));
        if (!isPermitted && action.getType() == SinergiaAction.ZoonActionType.SALVA
                && cachedPersistedDocument != null
                && it.csa.sinergia.engine.domain.utils.ItemCollaborators.MODIFY.equals(
                        it.csa.sinergia.engine.domain.utils.ItemCollaborators.accessOf(
                                cachedPersistedDocument.getData(),
                                java.util.Objects.toString(item.getCurrentUserInfo().get(CURRENT_PROFILE), null)))) {
            // Item condiviso in modifica: è ammesso il solo salvataggio, non le transizioni.
            isPermitted = true;
        }
        if (!isPermitted) {
            log.warn("Action '{}' not permitted for current user on entity '{}'", actionName, item.getEntityName());
            throw new BusinessRuleViolationException(
                    "Action '" + actionName + "' is not permitted for the current user on entity '" + item.getEntityName() + "'",
                    RESOURCE_ACTION_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        if (action.getType() == SinergiaAction.ZoonActionType.SALVA) {
            // La regola scelta sull'azione ha la precedenza: è la configurazione più specifica,
            // ed è quella che l'utente vede nel form dell'azione. In sua assenza vale ancora la
            // regola di creazione/salvataggio configurata sull'entità, che sostituisce
            // integralmente la persistenza built-in. L'autorizzazione (policy/ACE del nodo di
            // workflow) resta quella verificata sopra: la regola decide come salvare, non se
            // l'utente è abilitato all'azione.
            // Nota: il campo persistito sull'entità si chiama ancora securityRuleId; il nome è
            // storico e non viene rinominato per non invalidare le configurazioni già salvate.
            if (action.getRuleId() != null) {
                return executeSaveRule(ruleUseCase.findById(action.getRuleId(), tenantId), sinergiaEntity, action, item);
            }
            if (sinergiaEntity.getSecurityRuleId() != null) {
                return executeSaveRule(ruleUseCase.findById(sinergiaEntity.getSecurityRuleId(), tenantId), sinergiaEntity, action, item);
            }
            log.debug("Action '{}' is SALVA type — using built-in save path", actionName);
            boolean creation = item.getId() == null;
            if (creation) {
                itemWorkflowStartService.prepareCreatedItem(sinergiaEntity, item);
            }
            Item savedItem = itemSaveUseCase.save(sinergiaEntity, item);
            if (creation) {
                savedItem = itemWorkflowStartService.startCreatedItem(sinergiaEntity, savedItem);
            }
            return getActionResponse(savedItem, sinergiaEntity, action.getLabel(), false, Collections.emptyMap());
        }

        if (action.getType() == SinergiaAction.ZoonActionType.ELIMINA && action.getRuleId() == null) {
            // Cancellazione built-in: l'item e le risorse tecniche che vivono solo insieme a lui
            // (versioni dei file, asset embedded, allegati e note). I controlli di ammissibilità
            // sono quelli standard della cancellazione, eseguiti dentro il percorso built-in.
            log.debug("Action '{}' is ELIMINA type without rule — using built-in delete path", actionName);
            // Il flag inviato al client segue l'esito reale: dichiarare cancellato un item
            // ancora presente farebbe uscire il Client dal dettaglio senza motivo.
            boolean deleted = itemDeleteUseCase.deleteItemWithLinkedResources(item, item.getCurrentUserInfo());
            if (!deleted) {
                log.warn("Built-in delete of item '{}' did not remove it", item.getId());
            }
            return getActionResponse(item, sinergiaEntity, action.getLabel(), deleted, Collections.emptyMap());
        }

        Rule rule = ruleUseCase.findById(action.getRuleId(), tenantId);
        // L'esito dell'azione (se configurato) accompagna il signal che la regola eseguirà.
        ActionOutcomeContext.set(action.getWorkflowOutcome());
        Object ruleResponse;
        try {
            ruleResponse = codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), getParametersFromItem(item));
        } finally {
            ActionOutcomeContext.clear();
        }
        // Un'azione ELIMINA con regola cancella solo se la regola lo fa davvero: il flag inviato al
        // client viene dedotto dallo stato dell'item, non dal tipo dichiarato dell'azione.
        boolean deleted = action.getType() == SinergiaAction.ZoonActionType.ELIMINA && isNoLongerPersisted(item);
        return getActionResponse(item, sinergiaEntity, action.getLabel(), deleted, ruleResponse);
    }

    /**
     * Verifica se l'item non è più leggibile dal percorso standard (cancellato logicamente o
     * rimosso). Un item mai persistito non è considerato cancellato: non c'era nulla da eliminare.
     */
    private boolean isNoLongerPersisted(Item item) {
        if (item.getId() == null) {
            return false;
        }
        return mongoDbOutputPort
                .findByIdNotDeleted(item.getId(), item.getTenantId(), item.getCollectionName(), ItemDocument.class)
                .isEmpty();
    }

    /**
     * Esegue la regola di creazione/salvataggio dell'entità al posto della persistenza built-in.
     *
     * <p>Contratto atteso dalla regola:</p>
     * <ul>
     *     <li>riceve gli stessi parametri di una qualunque regola di azione, quindi l'item da salvare
     *         in {@code itemList};</li>
     *     <li>per salvare invoca {@code sinergiaSDK.saveItem(item)}, che esegue esattamente i passi del
     *         percorso built-in (validazione, merge dei soli campi editabili, conferma degli asset in
     *         sospeso, metadati, allineamento degli identificativi);</li>
     *     <li>può restituire l'{@link Item} salvato — che diventa allora l'item della risposta — oppure
     *         un valore qualsiasi, che finisce nel campo {@code RESPONSE} come per le altre azioni.</li>
     * </ul>
     *
     * <p>La regola può legittimamente decidere di non salvare (ad esempio per bloccare l'operazione):
     * in quel caso l'assenza di identificativi sull'item viene solo segnalata a log, perché la
     * risposta di rifiuto è responsabilità della regola stessa.</p>
     */
    private Object executeSaveRule(Rule saveRule, SinergiaEntity sinergiaEntity, SinergiaAction action, Item item)
            throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        log.debug("Action '{}' is SALVA type — built-in save replaced by rule '{}'", action.getName(), saveRule.getName());
        ActionOutcomeContext.set(action.getWorkflowOutcome());
        Object ruleResponse;
        try {
            ruleResponse = codeEngineOutPort.executeRule(saveRule.getName(), saveRule.getCode(), getParametersFromItem(item));
        } finally {
            ActionOutcomeContext.clear();
        }

        if (ruleResponse instanceof Item savedItem) {
            warnIfNotPersisted(savedItem, saveRule, sinergiaEntity);
            return getActionResponse(savedItem, sinergiaEntity, action.getLabel(), false, Collections.emptyMap());
        }
        warnIfNotPersisted(item, saveRule, sinergiaEntity);
        return getActionResponse(item, sinergiaEntity, action.getLabel(), false, ruleResponse);
    }

    /**
     * Segnala a log quando, al termine di una regola di creazione/salvataggio, l'item non risulta
     * persistito. Il controllo vale anche quando la regola restituisce un {@link Item}: restituirlo
     * non implica averlo salvato, e senza identificativi la risposta risulterebbe priva di
     * {@code itemId} senza alcuna traccia del motivo.
     */
    private void warnIfNotPersisted(Item item, Rule saveRule, SinergiaEntity sinergiaEntity) {
        boolean hasId = item.getId() != null
                || (item.getItemDTO() != null && item.getItemDTO().getData() != null
                && item.getItemDTO().getData().get(PROPERTY_ITEM_ID) != null);
        if (!hasId) {
            log.warn("Save rule '{}' on entity '{}' did not persist the item: no itemId available for the response",
                    saveRule.getName(), sinergiaEntity.getEntityName());
        }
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
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);
        SinergiaAction action = actionUseCase.findByName(actionName, sinergiaEntity.getId(), tenantId);
        Rule rule = ruleUseCase.findById(action.getRuleId(), tenantId);
        return codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), parameters);
    }

    /**
     * Risolve le azioni permesse dall'utente corrente tramite la policy del nodo Start del workflow
     * dell'entità (stessa scope di ItemService.getNewEntityCustom). Se il nodo Start non ha ACE
     * configurate, cade back sulle policy a livello di entità (workflow non ancora configurato).
     */
    private List<SinergiaAction> resolveStartNodeActions(SinergiaEntity sinergiaEntity, Map<String, Object> currentUserInfo, String tenantId) {
        // Stessa risoluzione di getNewEntityCustom: la policy appartiene all'entità richiesta (fail-closed).
        SinergiaPolicy policyStart = StartNodePolicyResolver.resolve(sinergiaEntity);
        List<SinergiaJob> startJobList = zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                zoonPolicyUseCase.getJobListFromAceList(policyStart.getAces(), currentUserInfo, tenantId),
                sinergiaEntity);
        List<SinergiaAction> actions = zoonPolicyUseCase.getActionListFromJobList(startJobList);
        // Fallback only when start node has no ACEs at all (workflow not yet configured)
        if (actions.isEmpty() && policyStart.getAces().isEmpty()) {
            actions = zoonPolicyUseCase.getActionListFromJobList(
                    zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(
                            zoonPolicyUseCase.getJobListFromPolicyList(
                                    sinergiaEntity.getPolicies(), currentUserInfo, tenantId),
                            sinergiaEntity));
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
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityType, tenantId);
        ArrayList<SinergiaAction> actionList = sinergiaEntity.getActions();
        List<LinkedHashMap<String, Object>> actionMapList = new ArrayList<>();
        for (SinergiaAction action : actionList) {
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
                // Senza questo campo un'azione distruttiva configurata con richiesta di
                // conferma verrebbe eseguita senza chiederla dalle azioni di entità.
                actionMap.put(PROPERTY_CONFIRMATION_MESSAGE, action.getConfirmationMessage());
                actionMapList.add(actionMap);
            }
        }
        return actionMapList;
    }

    /**
     * Esegue un'azione su più item caricandoli dal database e invocando la regola associata.
     * Gli errori sui singoli item non interrompono l'elaborazione degli altri: vengono
     * conteggiati e riportati nel riepilogo, insieme all'id dell'item e al motivo.
     *
     * @param actionName      nome dell'azione da eseguire
     * @param itemIdList      lista di id item su cui eseguire l'azione
     * @param tenantId        identificativo del tenant
     * @param collectionName  nome della collezione Mongo dalla quale leggere gli item
     * @param currentUserInfo identità dell'utente che richiede l'azione (gruppo, ruolo, profilo, utente)
     * @return                riepilogo con stato COMPLETED/PARTIAL/FAILED, conteggi, risposte ed errori
     */
    @Override
    public Object executeMultiAction(String actionName, List<String> itemIdList, String tenantId, String collectionName,
                                     Map<String, Object> currentUserInfo) {
        List<Object> results = new ArrayList<>();
        List<Map<String, Object>> failures = new ArrayList<>();
        int requestedCount = itemIdList != null ? itemIdList.size() : 0;
        for (String itemId : itemIdList != null ? itemIdList : Collections.<String>emptyList()) {
            try {
                if (itemId == null || !ObjectId.isValid(itemId)) {
                    throw new IllegalArgumentException("Invalid item id: " + itemId);
                }
                Optional<ItemDocument> document = mongoDbOutputPort.findById(new ObjectId(itemId), tenantId, collectionName, ItemDocument.class);
                if (document.isEmpty()) {
                    throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId
                            + " in collection " + collectionName, RESOURCE_ACTION_NOT_FOUND_ERROR_CODE);
                }
                Item item = itemDocumentMapper.outputObj2DomainObj(document.get());
                // L'identità persistita sul documento appartiene all'ultimo utente che lo ha
                // salvato: autorizzare con quella concederebbe i suoi permessi al chiamante.
                item.setCurrentUserInfo(currentUserInfo);
                Object ruleResponse = executeSingleAction(actionName, item);
                results.add(ruleResponse);
            } catch (Exception e) {
                log.error("executeMultiAction: action '{}' failed on item '{}' (collection '{}')",
                        actionName, itemId, collectionName, e);
                LinkedHashMap<String, Object> failure = new LinkedHashMap<>();
                failure.put("itemId", itemId);
                failure.put("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                failures.add(failure);
            }
        }
        int succeededCount = results.size();
        int failedCount = failures.size();
        String status = failedCount == 0 && succeededCount > 0 ? "COMPLETED"
                : succeededCount == 0 ? "FAILED" : "PARTIAL";

        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put("status", status);
        response.put("requestedCount", requestedCount);
        response.put("succeededCount", succeededCount);
        response.put("failedCount", failedCount);
        response.put("results", results);
        response.put("failures", failures);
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

    private LinkedHashMap<String, Object> getActionResponse(Item item, SinergiaEntity sinergiaEntity, Multilingual actionMultilingualLabel, boolean deleteAction, Object ruleResponse) {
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
        // Il titolo va risolto come in lettura: le azioni che non passano dal salvataggio built-in
        // lavorano sui dati inviati dal client, dove il titolo derivato può non essere presente,
        // e la voce finirebbe nella Storia senza titolo.
        log.put(PROPERTY_TITLE, ItemTitleResolver.resolve(dataItem, sinergiaEntity));
        log.put(PROPERTY_ENTITY_NAME, dataItem.get(PROPERTY_ENTITY_NAME));
        log.put(ENTITY_COLOR, sinergiaEntity != null ? sinergiaEntity.getColor() : null);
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


}
