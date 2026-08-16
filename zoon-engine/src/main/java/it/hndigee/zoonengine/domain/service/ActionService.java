package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ActionUseCase;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonActionUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.outputport.CodeEngineOutPort;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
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
import java.util.*;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ACTION_NOT_FOUND_ERROR_CODE;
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
        Rule rule = ruleUseCase.findById(action.getRuleId(), tenantId);
        Object ruleResponse = codeEngineOutPort.executeRule(actionName, rule.getCode(), getParametersFromItem(item));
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
        return codeEngineOutPort.executeRule(actionName, rule.getCode(), parameters);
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
        response.put(PROPERTY_ITEM_ID, itemId);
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

}
