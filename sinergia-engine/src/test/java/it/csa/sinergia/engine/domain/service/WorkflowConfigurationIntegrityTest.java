package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class WorkflowConfigurationIntegrityTest {
    @Test
    void bulk_entity_save_cannot_remove_or_replace_workflows_but_can_change_default() {
        SinergiaWorkflow old = new SinergiaWorkflow();
        old.setId(new ObjectId());
        old.setProcess(new SinergiaProcess("unique-container", new ObjectId(), "process", List.of()));
        SinergiaWorkflow copy = new SinergiaWorkflow();
        copy.setId(old.getId());
        copy.setProcess(old.getProcess());
        // Audit and entity-version enrichment are server-owned, not runtime configuration.
        copy.setCreationUser("not-used");
        WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of(copy));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of()))
                .isInstanceOf(WorkflowInUseException.class);
        copy.setProcess(new SinergiaProcess("replacement", new ObjectId(), "process", List.of()));
        assertThatThrownBy(() -> WorkflowConfigurationIntegrity.requireUnchanged(List.of(old), List.of(copy)))
                .isInstanceOf(WorkflowInUseException.class);
    }
}
