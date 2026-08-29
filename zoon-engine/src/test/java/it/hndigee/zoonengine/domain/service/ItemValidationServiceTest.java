package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.outputport.CodeEngineOutPort;
import it.hndigee.zoonengine.domain.exception.ItemValidationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.Rule;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Verifica l'esecuzione della regola di validazione configurata sull'entità:
 * regola assente, esito valido, esito con errori ed errori tecnici.
 */
class ItemValidationServiceTest {

    private static final String TENANT_ID = "mockTenantId";
    private static final String ENTITY_NAME = "Documento";
    private static final String RULE_NAME = "ValidazioneTitoloTest";
    private static final String ERROR_MESSAGE = "attenzione il titolo deve contenere almeno una parola test allinterno del titolo";

    private RuleUseCase ruleUseCase;
    private ZoonEntityUseCase zoonEntityUseCase;
    private CodeEngineOutPort codeEngineOutPort;
    private ItemValidationService service;

    @BeforeEach
    void setUp() {
        ruleUseCase = mock(RuleUseCase.class);
        zoonEntityUseCase = mock(ZoonEntityUseCase.class);
        codeEngineOutPort = mock(CodeEngineOutPort.class);
        service = new ItemValidationService(ruleUseCase, zoonEntityUseCase, codeEngineOutPort);
    }

    private ZoonEntity entityWithRule(ObjectId validationRuleId) {
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setEntityName(ENTITY_NAME);
        zoonEntity.setTenantId(TENANT_ID);
        zoonEntity.setValidationRuleId(validationRuleId);
        return zoonEntity;
    }

    private Item item() {
        Item item = mock(Item.class);
        when(item.getTenantId()).thenReturn(TENANT_ID);
        when(item.getEntityName()).thenReturn(ENTITY_NAME);
        when(item.getCurrentUserInfo()).thenReturn(Map.of());
        return item;
    }

    private Rule rule() {
        Rule rule = new Rule();
        rule.setId(new ObjectId());
        rule.setName(RULE_NAME);
        rule.setCode("public class " + RULE_NAME + " { }");
        rule.setUsage(Rule.ZoonRuleUsage.VALIDATION);
        return rule;
    }

    @Test
    @DisplayName("Entità senza regola di validazione: nessuna esecuzione, nessun errore")
    void should_skip_when_entity_has_no_validation_rule() {
        service.validate(entityWithRule(null), item());

        verifyNoInteractions(ruleUseCase);
        verifyNoInteractions(codeEngineOutPort);
    }

    @Test
    @DisplayName("Regola che non restituisce messaggi: item valido")
    void should_pass_when_rule_returns_no_messages() throws Exception {
        ObjectId ruleId = new ObjectId();
        Rule rule = rule();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule);
        when(codeEngineOutPort.executeRule(eq(RULE_NAME), anyString(), anyMap())).thenReturn(List.of());

        service.validate(entityWithRule(ruleId), item());

        verify(codeEngineOutPort).executeRule(eq(RULE_NAME), eq(rule.getCode()), anyMap());
    }

    @Test
    @DisplayName("Regola che restituisce null: item valido")
    void should_pass_when_rule_returns_null() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(null);

        service.validate(entityWithRule(ruleId), item());
    }

    @Test
    @DisplayName("Regola con messaggi di errore: salvataggio bloccato con il testo esatto della regola")
    void should_throw_with_exact_rule_message() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(ERROR_MESSAGE));

        ZoonEntity zoonEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(zoonEntity, item))
                .isInstanceOf(ItemValidationException.class)
                .satisfies(thrown -> assertThat(((ItemValidationException) thrown).getValidationMessages())
                        .containsExactly(ERROR_MESSAGE));
    }

    @Test
    @DisplayName("Messaggi vuoti o null vengono ignorati")
    void should_ignore_blank_messages() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        java.util.List<Object> messages = new java.util.ArrayList<>();
        messages.add(null);
        messages.add("   ");
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(messages);

        service.validate(entityWithRule(ruleId), item());
    }

    @Test
    @DisplayName("Regola non compilabile: errore tecnico esplicito, nessun salvataggio silenzioso")
    void should_throw_technical_exception_when_rule_execution_fails() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap()))
                .thenThrow(new ClassNotFoundException(RULE_NAME));

        ZoonEntity zoonEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(zoonEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Regola con risultato non interpretabile: errore tecnico esplicito")
    void should_throw_technical_exception_when_rule_returns_unexpected_type() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn("non una lista");

        ZoonEntity zoonEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(zoonEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Regola non trovata: l'errore risale al chiamante")
    void should_propagate_missing_rule() {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("Rule not found", "RESOURCE_RULE_NOT_FOUND"));

        ZoonEntity zoonEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(zoonEntity, item))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    @DisplayName("Regola che restituisce elementi non testuali: errore tecnico esplicito")
    void should_throw_technical_exception_when_messages_are_not_strings() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(42));

        ZoonEntity zoonEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(zoonEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Validazione per nome entità: risolve l'entità corrente e applica la regola")
    void should_resolve_entity_by_name() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(zoonEntityUseCase.findByNameLastVersion(eq(ENTITY_NAME), eq(TENANT_ID))).thenReturn(entityWithRule(ruleId));
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(ERROR_MESSAGE));

        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, ENTITY_NAME))
                .isInstanceOf(ItemValidationException.class);
    }

    @Test
    @DisplayName("Entità non risolvibile: scrittura bloccata, mai considerata valida")
    void should_fail_closed_when_entity_not_resolvable() {
        when(zoonEntityUseCase.findByNameLastVersion(anyString(), any()))
                .thenThrow(new ResourceNotFoundBusinessException("Entity not found", "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, ENTITY_NAME))
                .isInstanceOf(TechnicalException.class);
        verifyNoInteractions(codeEngineOutPort);
    }

    @Test
    @DisplayName("Nome entità mancante nel payload: scrittura bloccata, nessun bypass della regola")
    void should_fail_closed_when_entity_name_is_missing() {
        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, null))
                .isInstanceOf(TechnicalException.class);
        assertThatThrownBy(() -> service.validateByEntityName(item, "   "))
                .isInstanceOf(TechnicalException.class);
        verifyNoInteractions(zoonEntityUseCase);
        verifyNoInteractions(codeEngineOutPort);
    }
}
