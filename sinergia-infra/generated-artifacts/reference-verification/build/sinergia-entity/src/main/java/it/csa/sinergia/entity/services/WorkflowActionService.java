package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.dto.RuleDTO;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ACTION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface WorkflowActionService {

    /**
     * {@value ConstantsDoc#DOC_RUN_ACTION}
     *
     * @param actionName      {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param jcrItemUUIDList {@value ConstantsDoc#DOC_USED_ITEM_JCR_UUID_LIST}
     * @param collectionName collezione Mongo degli item
     * @return riepilogo con status (COMPLETED/PARTIAL/FAILED), conteggi, risultati ed errori per item
     */
    LinkedHashMap<String, Object> runActionOnItems(String actionName, List<String> jcrItemUUIDList, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_RUN_ACTION_DETAIL}
     *
     * @param actionName       {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param item             {@value ConstantsDoc#DOC_USED_ITEM}
     * @param containerId {@value ConstantsDoc#DOC_USED_CONTAINER_ID}
     * @param processId
     * @return LinkedHashMap
     */
    LinkedHashMap<String, Object> runActionOnItemDetail(String actionName, Object item, String containerId, String processId);

    /**
     * {@value ConstantsDoc#DOC_RUN_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#DOC_USED_RULE_DTO}
     * @return Object
     */
    Object executeRule(RuleDTO ruleDTO);

}
