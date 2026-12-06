package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.domain.exception.WorkflowInUseException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkflowRemovalProtectionTest {
    private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
    private final Workflow2EntityUseCase relations = mock(Workflow2EntityUseCase.class);
    private final Policy2WorkflowUseCase policies = mock(Policy2WorkflowUseCase.class);
    private final EventHandler events = mock(EventHandler.class);
    private final BpmnContainerPort kie = mock(BpmnContainerPort.class);
    private final WorkflowItemUsagePort items = mock(WorkflowItemUsagePort.class);
    private final WorkflowService service = new WorkflowService(entities, relations, policies, events,
            mock(SinergiaWorkflowUseCase.class), kie, items);
    private final ObjectId entityId = new ObjectId();
    private final SinergiaWorkflow old = workflow("v1");
    private final SinergiaWorkflow current = workflow("v2");
    private final SinergiaEntity entity = new SinergiaEntity();

    WorkflowRemovalProtectionTest() {
        entity.setId(entityId);
        entity.setEntityName("Case");
        entity.setWorkflows(new ArrayList<>(List.of(old, current)));
        entity.setDefaultWorkflowId(current.getId());
        when(entities.findById(entityId, "tenant")).thenReturn(entity);
        when(relations.findByWorkflowId(any(), eq("tenant"))).thenAnswer(call ->
                new Workflow2Entity(new ObjectId(), call.getArgument(0), new ArrayList<>(List.of(entityId))));
    }

    private static SinergiaWorkflow workflow(String container) {
        SinergiaWorkflow w = new SinergiaWorkflow();
        w.setId(new ObjectId());
        w.setName(container);
        w.setProcess(new SinergiaProcess(container, new ObjectId(), "process", new ArrayList<>()));
        return w;
    }

    private void noWrites() {
        verifyNoInteractions(policies, events);
        verify(entities, never()).update(any(), anyString(), anyString());
        verify(entities, never()).simpleUpdate(any(), anyString(), anyString());
        verify(relations, never()).create(any(), anyString(), anyString());
        assertThat(entity.getWorkflows()).containsExactly(old, current);
    }

    @Test
    void same_process_update_ignores_unstarted_items_but_not_started_items() {
        SinergiaWorkflow replacement = workflow("v1");
        replacement.setId(old.getId());
        replacement.setName(old.getName());
        when(items.hasOpenItems("tenant", "Case", "v1", "process")).thenReturn(true);
        when(items.hasStartedOpenItems("tenant", "Case", "v1", "process")).thenReturn(true, false);
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", true))
                .isInstanceOf(WorkflowInUseException.class);
        noWrites();
        assertThat(service.update(replacement, entityId, "tenant", "admin", true)).isSameAs(replacement);
        verify(items, never()).hasOpenItems(anyString(), anyString(), anyString(), anyString());
        verify(items, times(2)).hasStartedOpenItems("tenant", "Case", "v1", "process");
    }

    @Test
    void changing_container_or_process_still_blocks_unstarted_items() {
        when(items.hasOpenItems("tenant", "Case", "v1", "process")).thenReturn(true);
        for (String container : List.of("v1", "v3")) {
            SinergiaWorkflow replacement = workflow(container);
            replacement.setId(old.getId());
            replacement.setName(old.getName());
            if ("v1".equals(container)) replacement.getProcess().setJbpmId("other-process");
            assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", true))
                    .isInstanceOf(WorkflowInUseException.class);
        }
        noWrites();
        verify(items, never()).hasStartedOpenItems(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void same_process_still_checks_kie_links_and_fails_closed_on_query_errors() {
        SinergiaWorkflow replacement = workflow("v1");
        replacement.setId(old.getId());
        replacement.setName(old.getName());
        linkedActiveInstances(true);
        assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", false))
                .isInstanceOf(WorkflowInUseException.class);
        when(items.hasStartedOpenItems("tenant", "Case", "v1", "process"))
                .thenThrow(new IllegalStateException("offline"));
        assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", false))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("verificare");
        noWrites();
    }

    @Test
    void default_change_does_not_allow_removing_old_configuration_used_by_open_items() {
        when(items.hasOpenItems("tenant", "Case", "v1", "process")).thenReturn(true);
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("pratiche aperte");
        noWrites();
    }

    @Test
    void active_kie_instances_linked_to_this_entity_block_removal_even_if_items_look_closed() {
        when(kie.listActiveInstanceIds("tenant", "v1")).thenReturn(List.of(7L, 8L));
        when(items.referencesProcessInstances("tenant", "Case", "v1", "process", List.of(7L, 8L))).thenReturn(true);
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("di questa entità");
        noWrites();
    }

    @Test
    void active_instances_of_other_entities_in_shared_container_do_not_block_removal() {
        when(kie.listActiveInstanceIds("tenant", "v1")).thenReturn(List.of(7L, 8L));
        when(items.referencesProcessInstances("tenant", "Case", "v1", "process", List.of(7L, 8L))).thenReturn(false);
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        assertThat(service.deleteById(old.getId(), entityId, "tenant", "admin")).isEqualTo(entityId);
        assertThat(entity.getWorkflows()).containsExactly(current);
    }

    private void linkedActiveInstances(Boolean... answers) {
        when(kie.listActiveInstanceIds("tenant", "v1")).thenReturn(List.of(7L));
        when(items.referencesProcessInstances(eq("tenant"), eq("Case"), eq("v1"), eq("process"), anyCollection()))
                .thenReturn(answers[0], java.util.Arrays.copyOfRange(answers, 1, answers.length));
    }

    @Test
    void both_versioned_and_in_place_replacement_are_blocked_before_mutating_ids_or_relations() {
        linkedActiveInstances(true);
        SinergiaWorkflow replacement = workflow("v3");
        replacement.setId(old.getId());
        replacement.setName(old.getName());
        ObjectId originalId = replacement.getId();
        for (boolean versioning : List.of(true, false)) {
            assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", versioning))
                    .isInstanceOf(WorkflowInUseException.class);
            assertThat(replacement.getId()).isEqualTo(originalId);
        }
        noWrites();
    }

    @Test
    void read_failures_do_not_allow_removal() {
        when(kie.listActiveInstanceIds("tenant", "v1")).thenThrow(new IllegalStateException("offline"));
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("verificare");
        noWrites();
        when(items.hasOpenItems(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("mongo offline"));
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class);
        noWrites();
    }

    @Test
    void closing_instances_releases_delete_without_migrating_items_or_changing_default() {
        linkedActiveInstances(true, false);
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        assertThatThrownBy(() -> service.deleteById(old.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class);
        assertThat(service.deleteById(old.getId(), entityId, "tenant", "admin")).isEqualTo(entityId);
        assertThat(entity.getWorkflows()).containsExactly(current);
        assertThat(entity.getDefaultWorkflowId()).isEqualTo(current.getId());
        verify(events).publishAndPersist(any());
        verify(items, times(2)).hasOpenItems("tenant", "Case", "v1", "process");
    }

    @Test
    void closing_instances_also_releases_replacement() {
        linkedActiveInstances(true, false);
        SinergiaWorkflow replacement = workflow("v3");
        replacement.setId(old.getId());
        replacement.setName(old.getName());
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        assertThatThrownBy(() -> service.update(replacement, entityId, "tenant", "admin", true))
                .isInstanceOf(WorkflowInUseException.class);
        assertThat(service.update(replacement, entityId, "tenant", "admin", true)).isSameAs(replacement);
        assertThat(entity.getWorkflows()).containsExactly(current, replacement);
        assertThat(entity.getDefaultWorkflowId()).isEqualTo(current.getId());
    }

    @Test
    void creation_and_update_cannot_introduce_ambiguous_container_process_pairs() {
        SinergiaWorkflow duplicate = workflow("v1");
        assertThatThrownBy(() -> service.create(duplicate, entityId, "tenant", "admin"))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("già una configurazione");
        duplicate.setId(current.getId());
        duplicate.setName(current.getName());
        assertThatThrownBy(() -> service.update(duplicate, entityId, "tenant", "admin", true))
                .isInstanceOf(WorkflowInUseException.class).hasMessageContaining("già una configurazione");
        noWrites();
    }

    @Test
    void different_entity_or_tenant_items_are_not_used_for_the_check() {
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        service.deleteById(old.getId(), entityId, "tenant", "admin");
        verify(items).hasOpenItems("tenant", "Case", "v1", "process");
        verify(kie).listActiveInstanceIds("tenant", "v1");
        verify(items).referencesProcessInstances("tenant", "Case", "v1", "process", List.of());
        verifyNoMoreInteractions(items, kie);
    }

    @Test
    void independent_new_workflow_can_be_created_while_old_instances_remain_active() {
        SinergiaWorkflow third = workflow("unique-v3");
        when(entities.update(entity, "tenant", "admin")).thenReturn(entity);
        assertThat(service.create(third, entityId, "tenant", "admin")).isSameAs(third);
        assertThat(entity.getWorkflows()).containsExactly(old, current, third);
        assertThat(entity.getDefaultWorkflowId()).isEqualTo(current.getId());
        verifyNoInteractions(kie, items);
    }

    @Test
    void default_cannot_be_deleted_even_after_all_instances_close() {
        assertThatThrownBy(() -> service.deleteById(current.getId(), entityId, "tenant", "admin"))
                .isInstanceOf(it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException.class);
        noWrites();
    }
}
