package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Una relazione Workflow2Entity può puntare soltanto a una versione ritirata dell'entità (caso reale:
 * workflow eliminato da exitProtocol, relazione rimasta sulla versione 4). Il controllo del nome alla
 * creazione elenca tutti i workflow del tenant e non deve fallire con un 404 per quella relazione.
 */
class WorkflowRetiredEntityRelationTest {
    private static final String TENANT = "master";

    private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
    private final Workflow2EntityUseCase relations = mock(Workflow2EntityUseCase.class);
    private final EventHandler events = mock(EventHandler.class);
    private final WorkflowService service = new WorkflowService(entities, relations, mock(Policy2WorkflowUseCase.class),
            events, mock(SinergiaWorkflowUseCase.class), mock(BpmnContainerPort.class), mock(WorkflowItemUsagePort.class));

    private final ObjectId retiredEntityId = new ObjectId();
    private final ObjectId currentEntityId = new ObjectId();
    private final SinergiaWorkflow current = workflow("wfExitProtocol1", "container-1");
    private final ObjectId deletedWorkflowId = new ObjectId();
    private final Workflow2Entity retiredRelation =
            new Workflow2Entity(new ObjectId(), deletedWorkflowId, new ArrayList<>(List.of(retiredEntityId)));
    private final Workflow2Entity currentRelation =
            new Workflow2Entity(new ObjectId(), current.getId(), new ArrayList<>(List.of(currentEntityId)));
    private final SinergiaEntity entity = new SinergiaEntity();

    WorkflowRetiredEntityRelationTest() {
        entity.setId(currentEntityId);
        entity.setEntityName("exitProtocol");
        entity.setWorkflows(new ArrayList<>(List.of(current)));
        entity.setDefaultWorkflowId(current.getId());
        when(entities.findById(currentEntityId, TENANT)).thenReturn(entity);
        // Stesso comportamento del repository: le versioni con endDate non vengono restituite.
        when(entities.findById(retiredEntityId, TENANT)).thenThrow(
                new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + retiredEntityId,
                        "RESOURCE_ZOON_ENTITY_NOT_FOUND"));
        when(relations.findAll(TENANT)).thenReturn(List.of(retiredRelation, currentRelation));
        when(relations.findByWorkflowId(any(), eq(TENANT))).thenAnswer(call -> {
            ObjectId id = call.getArgument(0);
            if (id.equals(deletedWorkflowId)) return retiredRelation;
            if (id.equals(current.getId())) return currentRelation;
            return new Workflow2Entity(new ObjectId(), id, new ArrayList<>(List.of(currentEntityId)));
        });
    }

    private static SinergiaWorkflow workflow(String name, String container) {
        SinergiaWorkflow w = new SinergiaWorkflow();
        w.setId(new ObjectId());
        w.setName(name);
        w.setProcess(new SinergiaProcess(container, new ObjectId(), "process", new ArrayList<>()));
        return w;
    }

    @Test
    void relation_to_retired_entity_version_does_not_block_listing() {
        assertThat(service.findAll(TENANT)).extracting(SinergiaWorkflow::getName).containsExactly("wfExitProtocol1");
    }

    @Test
    void relation_listing_retired_and_current_versions_resolves_through_current_one() {
        currentRelation.getChildrenIds().add(0, retiredEntityId);
        assertThat(service.findByName("wfExitProtocol1", TENANT)).isPresent();
    }

    @Test
    void creation_succeeds_when_tenant_contains_relation_to_retired_entity_version() {
        when(entities.update(entity, TENANT, "admin")).thenReturn(entity);
        SinergiaWorkflow created = service.create(workflow("wfExitProtocol2", "container-2"), currentEntityId, TENANT, "admin");
        assertThat(created.getName()).isEqualTo("wfExitProtocol2");
        assertThat(entity.getWorkflows()).extracting(SinergiaWorkflow::getName)
                .containsExactly("wfExitProtocol1", "wfExitProtocol2");
        verify(relations).create(any(), eq(TENANT), eq("admin"));
    }

    @Test
    void name_of_a_current_workflow_is_still_rejected() {
        assertThatThrownBy(() -> service.create(workflow("wfExitProtocol1", "container-2"), currentEntityId, TENANT, "admin"))
                .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("already exists");
        verify(entities, never()).update(any(), anyString(), anyString());
        verify(relations, never()).create(any(), anyString(), anyString());
    }

    @Test
    void deleting_a_workflow_detaches_its_relation_from_the_retired_entity_version() {
        SinergiaWorkflow removed = workflow("wfExitProtocolOld", "container-old");
        entity.getWorkflows().add(removed);
        Workflow2Entity removedRelation =
                new Workflow2Entity(new ObjectId(), removed.getId(), new ArrayList<>(List.of(currentEntityId)));
        when(relations.findByWorkflowId(removed.getId(), TENANT)).thenReturn(removedRelation);
        SinergiaEntity nextVersion = new SinergiaEntity();
        nextVersion.setId(new ObjectId());
        when(entities.update(entity, TENANT, "admin")).thenReturn(nextVersion);

        assertThat(service.deleteById(removed.getId(), currentEntityId, TENANT, "admin")).isEqualTo(nextVersion.getId());

        verify(relations).removeChildFromWorkflow(removedRelation.getId(), currentEntityId, TENANT, "admin");
        verify(relations, never()).removeChildFromWorkflow(eq(currentRelation.getId()), any(), anyString(), anyString());
    }
}
