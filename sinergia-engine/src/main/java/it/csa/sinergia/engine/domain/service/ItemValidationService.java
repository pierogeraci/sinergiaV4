package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemValidationUseCase;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.utils.ItemTitleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ITEM_VALIDATION_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_INSTANCE_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TASK_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * Esegue la regola di validazione configurata sull'entità (campo {@code validationRuleId})
 * prima di qualunque scrittura dell'item su MongoDB.
 *
 * <p>La regola viene invocata con gli stessi parametri usati per le regole di azione
 * ({@code itemList}, {@code tenantId}, {@code containerId}, ...) e deve restituire una
 * lista di messaggi di errore: lista vuota o {@code null} significa item valido.</p>
 *
 * <p>Errori tecnici (regola inesistente, non compilabile, risultato di tipo inatteso) non
 * vengono mai degradati a "item valido": in quel caso il salvataggio fallisce esplicitamente.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ItemValidationService implements ItemValidationUseCase {

    private final RuleUseCase ruleUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final CodeEngineOutPort codeEngineOutPort;

    @Override
    public void validateByEntityName(Item item, String entityName) {
        if (item == null) {
            return;
        }
        if (entityName == null || entityName.isBlank()) {
            throw new TechnicalException(
                    "Cannot validate item " + item.getId() + ": entity name is missing",
                    TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, null);
        }
        SinergiaEntity sinergiaEntity;
        try {
            sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, item.getTenantId());
        } catch (ResourceNotFoundBusinessException e) {
            // fail-closed: senza definizione non si può escludere che una regola sia configurata
            throw new TechnicalException(
                    "Cannot validate item " + item.getId() + ": entity '" + entityName + "' is not resolvable",
                    TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, e);
        }
        validate(sinergiaEntity, item);
    }

    @Override
    public void validate(SinergiaEntity sinergiaEntity, Item item) {
        if (sinergiaEntity == null || item == null) {
            return;
        }
        ObjectId validationRuleId = sinergiaEntity.getValidationRuleId();
        if (validationRuleId == null) {
            return;
        }

        String tenantId = item.getTenantId() != null ? item.getTenantId() : sinergiaEntity.getTenantId();
        Rule rule = ruleUseCase.findById(validationRuleId, tenantId);

        Map<String, Object> data = item.getItemDTO() != null ? item.getItemDTO().getData() : null;
        boolean titleWasPresent = data != null && data.containsKey(PROPERTY_TITLE);
        Object previousTitle = data != null ? data.get(PROPERTY_TITLE) : null;
        boolean titleInjected = injectResolvedTitle(data, sinergiaEntity);

        Object ruleResponse;
        try {
            ruleResponse = codeEngineOutPort.executeRule(rule.getName(), rule.getCode(), buildParameters(item, tenantId));
        } catch (Exception e) {
            throw new TechnicalException(
                    "Validation rule '" + rule.getName() + "' failed to execute for entity '" + sinergiaEntity.getEntityName() + "'",
                    TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, e);
        } finally {
            if (titleInjected) {
                // se la chiave non c'era, va tolta: rimetterla a null aggiungerebbe ai dati
                // persistiti un campo che il chiamante non aveva inviato
                if (titleWasPresent) {
                    data.put(PROPERTY_TITLE, previousTitle);
                } else {
                    data.remove(PROPERTY_TITLE);
                }
            }
        }

        List<String> messages = toMessages(ruleResponse, rule.getName());
        if (!messages.isEmpty()) {
            log.info("Validation rule '{}' rejected item of entity '{}': {}", rule.getName(), sinergiaEntity.getEntityName(), messages);
            throw new ItemValidationException(messages, BUSINESS_RULE_VIOLATION_ITEM_VALIDATION_ERROR_CODE);
        }
    }

    /**
     * Valorizza temporaneamente {@code data.title} con il titolo risolto dalle proprietà
     * dell'entità, così che una regola possa leggere il titolo dell'item.
     *
     * <p>Il salvataggio built-in calcola il titolo prima di chiamare la validazione, quindi lì il
     * campo è già allineato. Serve per i percorsi che validano un item senza passarci
     * (create/update via SinergiaSDK): lì il campo sarebbe nullo o residuo di un salvataggio
     * precedente, e una regola che lo legge rifiuterebbe qualunque item o controllerebbe il titolo
     * vecchio invece di quello appena scritto dall'utente.</p>
     *
     * <p>Il titolo ricavato dalle proprietà ha la precedenza anche quando {@code data.title} è già
     * valorizzato, e viene iniettato anche quando risulta vuoto: se l'utente ha svuotato la
     * proprietà-titolo la regola deve vedere il vuoto e poterlo rifiutare, non ereditare il
     * residuo.</p>
     *
     * <p>Due eccezioni, in cui i dati restano come sono. Se l'entità non ha alcuna proprietà da cui
     * ricavare un titolo non c'è nulla da iniettare, e sopprimere il campo nasconderebbe alla
     * regola l'unico titolo disponibile. Se l'entità ha una regola del titolo, il titolo non si
     * deriva dalle proprietà: derivarlo qui mostrerebbe alla regola di validazione un titolo
     * diverso da quello che verrà salvato.</p>
     *
     * <p>Il valore iniettato qui NON deve essere persistito: {@code data} è la stessa mappa che
     * finisce su MongoDB e scriverci un titolo senza passare dal calcolo del salvataggio lo
     * renderebbe stantio al primo rename. Il chiamante ripristina il valore precedente in un
     * blocco {@code finally}.</p>
     *
     * @return true se il titolo è stato iniettato e va ripristinato dal chiamante
     */
    private boolean injectResolvedTitle(Map<String, Object> data, SinergiaEntity sinergiaEntity) {
        if (data == null || !ItemTitleResolver.hasTitleProperty(sinergiaEntity) || sinergiaEntity.getTitleRuleId() != null) {
            return false;
        }
        String resolvedTitle = ItemTitleResolver.resolveFromProperties(data, sinergiaEntity);
        if (Objects.equals(resolvedTitle, data.get(PROPERTY_TITLE))) {
            return false;
        }
        // resolvedTitle può essere null: l'utente ha svuotato il titolo e la regola deve vederlo vuoto
        data.put(PROPERTY_TITLE, resolvedTitle);
        return true;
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

    /**
     * Normalizza il valore restituito dalla regola in una lista di messaggi.
     *
     * <p>I messaggi vengono riportati alla lettera: sono testi scritti dall'autore della regola
     * e mostrati all'utente, quindi il servizio non li riformatta.</p>
     *
     * <p>Un risultato non interpretabile è un errore tecnico, non un item valido. Vale anche per
     * un elemento nullo o vuoto: la regola ha voluto segnalare qualcosa ma non ha detto cosa,
     * e scartarlo silenziosamente salverebbe un item che la regola intendeva rifiutare.</p>
     */
    private List<String> toMessages(Object ruleResponse, String ruleName) {
        List<String> messages = new ArrayList<>();
        if (ruleResponse == null) {
            return messages;
        }
        if (!(ruleResponse instanceof List<?> rawMessages)) {
            throw new TechnicalException(
                    "Validation rule '" + ruleName + "' returned " + ruleResponse.getClass().getName() + " instead of a list of messages",
                    TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, null);
        }
        for (Object rawMessage : rawMessages) {
            if (rawMessage == null) {
                throw new TechnicalException(
                        "Validation rule '" + ruleName + "' returned a null message",
                        TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, null);
            }
            if (!(rawMessage instanceof String rawText)) {
                // un elemento non testuale indica una regola scritta male: non trasformarlo
                // in un messaggio mostrato all'utente
                throw new TechnicalException(
                        "Validation rule '" + ruleName + "' returned a message of type " + rawMessage.getClass().getName()
                                + " instead of a string",
                        TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, null);
            }
            if (rawText.isBlank()) {
                throw new TechnicalException(
                        "Validation rule '" + ruleName + "' returned an empty message",
                        TECHNICAL_ERROR_ITEM_VALIDATION_RULE_ERROR_CODE, null);
            }
            messages.add(rawText);
        }
        return messages;
    }
}
