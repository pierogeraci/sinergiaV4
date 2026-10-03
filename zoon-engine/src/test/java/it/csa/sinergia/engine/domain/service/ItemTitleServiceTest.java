package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Verifica il calcolo del titolo persistito sull'item: risoluzione dalle proprietà dell'entità
 * ed esecuzione della regola del titolo configurata sull'entità.
 */
class ItemTitleServiceTest {

    private static final String TENANT_ID = "mockTenantId";
    private static final String ENTITY_NAME = "Documento";
    private static final String RULE_NAME = "TitoloTest";

    private RuleUseCase ruleUseCase;
    private CodeEngineOutPort codeEngineOutPort;
    private ItemTitleService service;

    @BeforeEach
    void setUp() {
        ruleUseCase = mock(RuleUseCase.class);
        codeEngineOutPort = mock(CodeEngineOutPort.class);
        service = new ItemTitleService(ruleUseCase, codeEngineOutPort);
    }

    private SinergiaEntity entityWithTitleRule(ObjectId titleRuleId) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName(ENTITY_NAME);
        sinergiaEntity.setTenantId(TENANT_ID);
        sinergiaEntity.setTitleRuleId(titleRuleId);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(searchableStringProperty("titolo"))));
        return sinergiaEntity;
    }

    private SinergiaProperty searchableStringProperty(String propertyName) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(propertyName);
        property.setSearchable(true);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        return property;
    }

    private Item itemWithData(LinkedHashMap<String, Object> data) {
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(data);
        Item item = mock(Item.class);
        when(item.getTenantId()).thenReturn(TENANT_ID);
        when(item.getCurrentUserInfo()).thenReturn(Map.of());
        when(item.getItemDTO()).thenReturn(itemDTO);
        return item;
    }

    private LinkedHashMap<String, Object> dataWithTitolo(String value) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("titolo", value);
        return data;
    }

    private Rule rule() {
        Rule rule = new Rule();
        rule.setId(new ObjectId());
        rule.setName(RULE_NAME);
        rule.setCode("public class " + RULE_NAME + " { }");
        rule.setUsage(Rule.ZoonRuleUsage.TITLE);
        return rule;
    }

    @Test
    @DisplayName("Nessuna regola configurata: titolo dalla prima proprietà stringa ricercabile")
    void should_resolve_from_properties_when_no_rule_is_configured() {
        String title = service.resolveTitle(entityWithTitleRule(null), itemWithData(dataWithTitolo("Contratto 2026")));

        assertThat(title).isEqualTo("Contratto 2026");
        verifyNoInteractions(ruleUseCase);
        verifyNoInteractions(codeEngineOutPort);
    }

    @Test
    @DisplayName("Titolo già presente nei dati: viene comunque ricalcolato, altrimenti il rename non avrebbe effetto")
    void should_ignore_the_incoming_title() {
        LinkedHashMap<String, Object> data = dataWithTitolo("Contratto rinominato");
        data.put("title", "Contratto vecchio");

        String title = service.resolveTitle(entityWithTitleRule(null), itemWithData(data));

        assertThat(title).isEqualTo("Contratto rinominato");
    }

    @Test
    @DisplayName("Nessuna proprietà da cui ricavarlo: nessun titolo")
    void should_return_null_when_nothing_is_resolvable() {
        SinergiaEntity sinergiaEntity = entityWithTitleRule(null);
        sinergiaEntity.setProperties(new ArrayList<>());

        assertThat(service.resolveTitle(sinergiaEntity, itemWithData(dataWithTitolo("Contratto 2026")))).isNull();
    }

    @Test
    @DisplayName("Regola configurata: il titolo è quello restituito dalla regola")
    void should_use_the_title_returned_by_the_rule() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn("DOC-001 Contratto");

        String title = service.resolveTitle(entityWithTitleRule(ruleId), itemWithData(dataWithTitolo("Contratto 2026")));

        assertThat(title).isEqualTo("DOC-001 Contratto");
    }

    @Test
    @DisplayName("Regola che non produce un titolo: si ricade sulle proprietà, l'item non resta senza titolo")
    void should_fall_back_to_properties_when_the_rule_returns_nothing() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());

        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(null);
        assertThat(service.resolveTitle(entityWithTitleRule(ruleId), itemWithData(dataWithTitolo("Contratto 2026"))))
                .isEqualTo("Contratto 2026");

        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn("   ");
        assertThat(service.resolveTitle(entityWithTitleRule(ruleId), itemWithData(dataWithTitolo("Contratto 2026"))))
                .isEqualTo("Contratto 2026");
    }

    @Test
    @DisplayName("Regola che restituisce un valore non testuale: errore tecnico, niente titolo inventato")
    void should_fail_when_the_rule_returns_a_non_string() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap())).thenReturn(List.of("Contratto"));

        SinergiaEntity sinergiaEntity = entityWithTitleRule(ruleId);
        Item item = itemWithData(dataWithTitolo("Contratto 2026"));

        assertThatThrownBy(() -> service.resolveTitle(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    @DisplayName("Regola che esplode: errore tecnico, il salvataggio non prosegue")
    void should_fail_when_the_rule_throws() throws Exception {
        ObjectId ruleId = new ObjectId();
        when(ruleUseCase.findById(eq(ruleId), eq(TENANT_ID))).thenReturn(rule());
        when(codeEngineOutPort.executeRule(anyString(), anyString(), anyMap()))
                .thenThrow(new IllegalStateException("regola esplosa"));

        SinergiaEntity sinergiaEntity = entityWithTitleRule(ruleId);
        Item item = itemWithData(dataWithTitolo("Contratto 2026"));

        assertThatThrownBy(() -> service.resolveTitle(sinergiaEntity, item))
                .isInstanceOf(TechnicalException.class);
    }
}
