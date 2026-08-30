package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ItemTitleUseCase;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.outputport.CodeEngineOutPort;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.Rule;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.utils.ItemTitleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ITEM_TITLE_RULE_ERROR_CODE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_INSTANCE_ID;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_TASK_ID;
import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * Calcola il titolo generico dell'item ({@code data.title}) che viene persistito ad ogni
 * salvataggio.
 *
 * <p>Il titolo viene ricavato dalla prima proprietà stringa ricercabile dell'entità. Se
 * sull'entità è configurata una regola del titolo ({@code titleRuleId}, selezionabile in
 * Admin UI), è la regola a decidere: riceve gli stessi parametri delle altre regole e deve
 * restituire una stringa.</p>
 *
 * <p>Se la regola non restituisce nulla (null o stringa vuota) si ricade sul titolo ricavato
 * dalle proprietà: una regola che copre solo alcuni casi non deve lasciare l'item senza titolo
 * e quindi fuori dagli ordinamenti e dalle ricerche. Un risultato di tipo diverso da stringa o
 * una regola che esplode sono invece errori tecnici e bloccano il salvataggio, come per la
 * regola di validazione.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ItemTitleService implements ItemTitleUseCase {

    private final RuleUseCase ruleUseCase;
    private final CodeEngineOutPort codeEngineOutPort;

    @Override
    public String resolveTitle(ZoonEntity zoonEntity, Item item) {
        if (item == null || item.getItemDTO() == null) {
            return null;
        }
        Map<String, Object> data = item.getItemDTO().getData();
        String titleFromProperties = ItemTitleResolver.resolveFromProperties(data, zoonEntity);

        ObjectId titleRuleId = zoonEntity != null ? zoonEntity.getTitleRuleId() : null;
        if (titleRuleId == null) {
            return titleFromProperties;
        }

        String tenantId = item.getTenantId() != null ? item.getTenantId() : zoonEntity.getTenantId();
        Rule rule = ruleUseCase.findById(titleRuleId, tenantId);

        Object ruleResponse;
        try {
            ruleResponse = codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), buildParameters(item, tenantId));
        } catch (Exception e) {
            throw new TechnicalException(
                    "Title rule '" + rule.getName() + "' failed to execute for entity '" + zoonEntity.getEntityName() + "'",
                    TECHNICAL_ERROR_ITEM_TITLE_RULE_ERROR_CODE, e);
        }

        if (ruleResponse == null) {
            return titleFromProperties;
        }
        if (!(ruleResponse instanceof String titleFromRule)) {
            throw new TechnicalException(
                    "Title rule '" + rule.getName() + "' returned " + ruleResponse.getClass().getName() + " instead of a string",
                    TECHNICAL_ERROR_ITEM_TITLE_RULE_ERROR_CODE, null);
        }
        if (titleFromRule.isBlank()) {
            log.debug("Title rule '{}' returned no title for entity '{}': fallback sulle proprietà dell'entità",
                    rule.getName(), zoonEntity.getEntityName());
            return titleFromProperties;
        }
        return titleFromRule;
    }

    private Map<String, Object> buildParameters(Item item, String tenantId) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(ITEM_LIST, List.of(item));
        parameters.put(PROPERTY_TASK_ID, item.getWorkflowTaskId());
        parameters.put(PROPERTY_INSTANCE_ID, item.getWorkflowInstanceId());
        parameters.put(TENANT_ID, tenantId);
        parameters.put(CONTAINER_ID, item.getContainerId());
        parameters.put(PROCESS_ID, item.getProcessId());
        parameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
        return parameters;
    }
}
