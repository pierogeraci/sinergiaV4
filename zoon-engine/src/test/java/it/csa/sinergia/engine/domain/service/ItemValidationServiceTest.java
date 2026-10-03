package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.domain.exception.ItemValidationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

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
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    private CodeEngineOutPort codeEngineOutPort;
    private ItemValidationService service;

    @BeforeEach
    void setUp() {
        ruleUseCase = mock(RuleUseCase.class);
        sinergiaEntityUseCase = mock(SinergiaEntityUseCase.class);
        codeEngineOutPort = mock(CodeEngineOutPort.class);
        service = new ItemValidationService(ruleUseCase, sinergiaEntityUseCase, codeEngineOutPort);
    }

    private SinergiaEntity entityWithRule(ObjectId validationRuleId) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName(ENTITY_NAME);
        sinergiaEntity.setTenantId(TENANT_ID);
        sinergiaEntity.setValidationRuleId(validationRuleId);
        return sinergiaEntity;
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

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(ItemValidationException.class)
                .satisfies(thrown -> assertThat(((ItemValidationException) thrown).getValidationMessages())
                        .containsExactly(ERROR_MESSAGE));
    }

    @Test
    @DisplayName("Messaggio vuoto o null: errore tecnico, l'item non viene considerato valido")
    void should_fail_closed_on_blank_messages() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);

        java.util.List<Object> withNull = new java.util.ArrayList<>();
        withNull.add(null);
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(withNull);
        assertThatThrownBy(() -> service.validate(sinergiaEntity, item()))
                .isInstanceOf(TechnicalException.class);

        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of("   "));
        assertThatThrownBy(() -> service.validate(sinergiaEntity, item()))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Il messaggio della regola arriva all'utente alla lettera, senza riformattazioni")
    void should_keep_rule_message_verbatim() throws Exception {
        ObjectId ruleId = new ObjectId();
        String paddedMessage = "  Titolo non valido.  ";
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(paddedMessage));

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(ItemValidationException.class)
                .satisfies(thrown -> assertThat(((ItemValidationException) thrown).getValidationMessages())
                        .containsExactly(paddedMessage));
    }

    @Test
    @DisplayName("Regola non compilabile: errore tecnico esplicito, nessun salvataggio silenzioso")
    void should_throw_technical_exception_when_rule_execution_fails() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap()))
                .thenThrow(new ClassNotFoundException(RULE_NAME));

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Regola con risultato non interpretabile: errore tecnico esplicito")
    void should_throw_technical_exception_when_rule_returns_unexpected_type() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn("non una lista");

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Regola non trovata: l'errore risale al chiamante")
    void should_propagate_missing_rule() {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID)))
                .thenThrow(new ResourceNotFoundBusinessException("Rule not found", "RESOURCE_RULE_NOT_FOUND"));

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    @DisplayName("Regola che restituisce elementi non testuali: errore tecnico esplicito")
    void should_throw_technical_exception_when_messages_are_not_strings() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(42));

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        Item item = item();

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Validazione per nome entità: risolve l'entità corrente e applica la regola")
    void should_resolve_entity_by_name() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(sinergiaEntityUseCase.findByNameLastVersion(eq(ENTITY_NAME), eq(TENANT_ID))).thenReturn(entityWithRule(ruleId));
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of(ERROR_MESSAGE));

        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, ENTITY_NAME))
                .isInstanceOf(ItemValidationException.class);
    }

    @Test
    @DisplayName("Entità non risolvibile: scrittura bloccata, mai considerata valida")
    void should_fail_closed_when_entity_not_resolvable() {
        when(sinergiaEntityUseCase.findByNameLastVersion(anyString(), any()))
                .thenThrow(new ResourceNotFoundBusinessException("Entity not found", "RESOURCE_ZOON_ENTITY_NOT_FOUND"));

        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, ENTITY_NAME))
                .isInstanceOf(TechnicalException.class);
        verifyNoInteractions(codeEngineOutPort);
    }

    @Test
    @DisplayName("Titolo: la regola lo legge risolto dalle proprietà, ma non finisce nei dati salvati")
    void should_expose_resolved_title_to_the_rule_without_persisting_it() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("title", null);
        data.put("titolo", "VAL test conforme");
        Item item = itemWithData(data);

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(searchableStringProperty("titolo"))));

        AtomicReference<Object> titleSeenByRule = new AtomicReference<>();
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenAnswer(invocation -> {
            titleSeenByRule.set(data.get("title"));
            return List.of();
        });

        service.validate(sinergiaEntity, item);

        assertThat(titleSeenByRule.get()).isEqualTo("VAL test conforme");
        // il titolo risolto non deve restare nella mappa che viene poi persistita
        assertThat(data.get("title")).isNull();
    }

    @Test
    @DisplayName("Titolo: se la chiave non c'era non viene aggiunta, nemmeno quando la regola fallisce")
    void should_not_add_the_title_key_when_it_was_absent() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("titolo", "VAL test conforme");
        Item item = itemWithData(data);

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(searchableStringProperty("titolo"))));

        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap()))
                .thenThrow(new IllegalStateException("regola esplosa"));

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);

        // nemmeno con "title" a null: sarebbe un campo mai inviato dal chiamante che finirebbe salvato
        assertThat(data).doesNotContainKey("title");
    }

    @Test
    @DisplayName("Titolo vecchio nei dati: la regola valida quello appena scritto, non il residuo")
    void should_prefer_the_title_typed_by_the_user_over_the_stale_one() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("title", "titolo del salvataggio precedente");
        data.put("titolo", "titolo appena scritto");
        Item item = itemWithData(data);

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(searchableStringProperty("titolo"))));

        AtomicReference<Object> titleSeenByRule = new AtomicReference<>();
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenAnswer(invocation -> {
            titleSeenByRule.set(data.get("title"));
            return List.of(ERROR_MESSAGE);
        });

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(ItemValidationException.class);

        assertThat(titleSeenByRule.get()).isEqualTo("titolo appena scritto");
        // il valore preesistente non viene comunque riscritto dalla validazione
        assertThat(data.get("title")).isEqualTo("titolo del salvataggio precedente");
    }

    @Test
    @DisplayName("Titolo svuotato dall'utente: la regola lo vede vuoto e può rifiutarlo")
    void should_show_an_empty_title_to_the_rule_when_the_user_cleared_it() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("title", "titolo del salvataggio precedente");
        data.put("titolo", "   ");
        Item item = itemWithData(data);

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(searchableStringProperty("titolo"))));

        AtomicReference<Object> titleSeenByRule = new AtomicReference<>("non invocata");
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenAnswer(invocation -> {
            titleSeenByRule.set(data.get("title"));
            return List.of(ERROR_MESSAGE);
        });

        assertThatThrownBy(() -> service.validate(sinergiaEntity, item))
                .isInstanceOf(ItemValidationException.class);

        // il residuo non deve mascherare un titolo che l'utente ha cancellato
        assertThat(titleSeenByRule.get()).isNull();
        assertThat(data.get("title")).isEqualTo("titolo del salvataggio precedente");
    }

    @Test
    @DisplayName("Entità senza proprietà da cui ricavare il titolo: i dati restano intatti")
    void should_leave_data_untouched_when_the_entity_has_no_title_property() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("title", "unico titolo disponibile");
        Item item = itemWithData(data);

        SinergiaEntity sinergiaEntity = entityWithRule(ruleId);
        sinergiaEntity.setProperties(new ArrayList<>());

        AtomicReference<Object> titleSeenByRule = new AtomicReference<>();
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenAnswer(invocation -> {
            titleSeenByRule.set(data.get("title"));
            return List.of();
        });

        service.validate(sinergiaEntity, item);

        assertThat(titleSeenByRule.get()).isEqualTo("unico titolo disponibile");
        assertThat(data.get("title")).isEqualTo("unico titolo disponibile");
    }

    private Item itemWithData(LinkedHashMap<String, Object> data) {
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(data);
        Item item = item();
        when(item.getItemDTO()).thenReturn(itemDTO);
        return item;
    }

    private SinergiaProperty searchableStringProperty(String propertyName) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(propertyName);
        property.setSearchable(true);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        return property;
    }

    @Test
    @DisplayName("Nome entità mancante nel payload: scrittura bloccata, nessun bypass della regola")
    void should_fail_closed_when_entity_name_is_missing() {
        Item item = item();

        assertThatThrownBy(() -> service.validateByEntityName(item, null))
                .isInstanceOf(TechnicalException.class);
        assertThatThrownBy(() -> service.validateByEntityName(item, "   "))
                .isInstanceOf(TechnicalException.class);
        verifyNoInteractions(sinergiaEntityUseCase);
        verifyNoInteractions(codeEngineOutPort);
    }
}
