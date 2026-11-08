package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.SinergiaDataBinding;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowVariablesTest {

    private static SinergiaEntity entityWith(String... names) {
        SinergiaEntity entity = new SinergiaEntity();
        ArrayList<SinergiaProperty> props = new ArrayList<>();
        for (String name : names) {
            SinergiaProperty p = new SinergiaProperty();
            p.setPropertyName(name);
            props.add(p);
        }
        entity.setProperties(props);
        return entity;
    }

    @Test
    void correlationUsesFullHexAndSkipsNulls() {
        ObjectId id = new ObjectId();
        Map<String, Object> v = WorkflowVariables.correlation(id, "pratica", "praticaInstances", "master");
        assertThat(v).containsEntry("sinergiaItemId", id.toHexString())
                .containsEntry("sinergiaEntityName", "pratica")
                .containsEntry("sinergiaCollection", "praticaInstances")
                .containsEntry("sinergiaTenantId", "master");
        assertThat(WorkflowVariables.correlation(null, null, null, "t")).containsOnlyKeys("sinergiaTenantId");
    }

    @Test
    void boundValuesCopiesOnlyDeclaredScalarsAndConvertsExplicitly() {
        Date date = new Date(0);
        ObjectId ref = new ObjectId();
        Map<String, Object> data = Map.of("importo", 12000, "scadenza", date, "rif", ref,
                "tags", List.of("a", "b"), "nested", Map.of("x", 1), "segreto", "no");
        List<SinergiaDataBinding> bindings = List.of(
                new SinergiaDataBinding("importo", "importo"),
                new SinergiaDataBinding("scadenza", "scadenza"),
                new SinergiaDataBinding("rif", "rif"),
                new SinergiaDataBinding("tags", "tags"),
                new SinergiaDataBinding("nested", "nested"),
                new SinergiaDataBinding("assente", "assente"));
        Map<String, Object> v = WorkflowVariables.boundValues(bindings, data);
        assertThat(v).containsEntry("importo", 12000)
                .containsEntry("scadenza", "1970-01-01T00:00:00Z")
                .containsEntry("rif", ref.toHexString())
                .containsEntry("tags", List.of("a", "b"));
        assertThat(v).doesNotContainKeys("nested", "assente", "segreto");
    }

    @Test
    void validateRejectsReservedDuplicateInvalidAndUnknown() {
        SinergiaEntity e = entityWith("importo", "altro");
        WorkflowVariables.validate(List.of(new SinergiaDataBinding("importo", "importo")), e);
        for (SinergiaDataBinding bad : List.of(
                new SinergiaDataBinding("importo", "sinergiaX"),
                new SinergiaDataBinding("importo", "esito"),
                new SinergiaDataBinding("importo", "1abc"),
                new SinergiaDataBinding("importo", "a b"),
                new SinergiaDataBinding("inesistente", "v"),
                new SinergiaDataBinding("", "v"))) {
            assertThatThrownBy(() -> WorkflowVariables.validate(List.of(bad), e))
                    .isInstanceOf(BusinessRuleViolationException.class);
        }
        assertThatThrownBy(() -> WorkflowVariables.validate(List.of(
                new SinergiaDataBinding("importo", "v"), new SinergiaDataBinding("altro", "v")), e))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void outcomeContextIsThreadLocalAndClearable() {
        ActionOutcomeContext.set("  APPROVATO ");
        assertThat(ActionOutcomeContext.get()).isEqualTo("APPROVATO");
        ActionOutcomeContext.set("  ");
        assertThat(ActionOutcomeContext.get()).isNull();
        ActionOutcomeContext.set("X");
        ActionOutcomeContext.clear();
        assertThat(ActionOutcomeContext.get()).isNull();
    }
}
