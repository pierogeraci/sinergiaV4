package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.StartNodePolicyResolver;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * La policy del nodo Start appartiene all'entità richiesta. Una relazione Policy2Entity che
 * elenca altre entità, o versioni ritirate/cancellate, non deve né bloccare la creazione né
 * far valutare i permessi sulla copia della policy di un'altra entità.
 */
class StartNodePolicyResolutionTest {

    private static final String TENANT = "tenant";
    private final ObjectId startPolicyId = new ObjectId();

    private static SinergiaPolicy policy(ObjectId id, String marker) {
        SinergiaPolicy p = new SinergiaPolicy();
        p.setId(id);
        p.setName(marker);
        SinergiaAce ace = new SinergiaAce();
        p.setAces(List.of(ace));
        return p;
    }

    private SinergiaEntity entity(String name, SinergiaPolicy... policies) {
        SinergiaNode start = new SinergiaNode();
        start.setType("StartNode");
        start.setPolicyId(startPolicyId);
        SinergiaProcess process = new SinergiaProcess();
        process.setNodes(List.of(start));
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setProcess(process);
        SinergiaEntity e = new SinergiaEntity();
        e.setId(new ObjectId());
        e.setEntityName(name);
        e.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        e.setWorkflows(new ArrayList<>(List.of(workflow)));
        e.setDefaultWorkflowId(workflow.getId());
        e.setPolicies(new ArrayList<>(List.of(policies)));
        return e;
    }

    @Test
    void start_policy_is_the_copy_defined_on_the_requested_entity() {
        SinergiaEntity document = entity("document", policy(new ObjectId(), "other"), policy(startPolicyId, "document-copy"));

        assertThat(StartNodePolicyResolver.resolve(document).getName()).isEqualTo("document-copy");
    }

    @Test
    void start_policy_missing_from_the_entity_is_denied() {
        SinergiaEntity document = entity("document", policy(new ObjectId(), "unrelated"));

        assertThatThrownBy(() -> StartNodePolicyResolver.resolve(document))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void start_node_without_policy_or_without_default_workflow_is_denied() {
        SinergiaEntity noPolicyOnNode = entity("document", policy(startPolicyId, "copy"));
        noPolicyOnNode.getWorkflows().get(0).getProcess().getNodes().get(0).setPolicyId(null);
        assertThatThrownBy(() -> StartNodePolicyResolver.resolve(noPolicyOnNode))
                .isInstanceOf(ResourceNotFoundBusinessException.class);

        SinergiaEntity noDefault = entity("document", policy(startPolicyId, "copy"));
        noDefault.setDefaultWorkflowId(new ObjectId());
        assertThatThrownBy(() -> StartNodePolicyResolver.resolve(noDefault))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void relation_lookup_skips_retired_entities_and_keeps_current_ones() {
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        Policy2EntityUseCase relations = mock(Policy2EntityUseCase.class);
        SinergiaPolicyService service = new SinergiaPolicyService(entities, null, relations, null, null, null, null, null, null, null, null);
        ObjectId retired = new ObjectId();
        SinergiaEntity current = entity("document", policy(startPolicyId, "document-copy"));
        Policy2Entity relation = new Policy2Entity();
        relation.setId(new ObjectId());
        relation.setPolicyId(startPolicyId);
        relation.setChildrenIds(List.of(retired, current.getId()));
        when(relations.findByPolicyId(startPolicyId, TENANT)).thenReturn(relation);
        when(entities.findById(retired, TENANT)).thenThrow(
                new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + retired, "404"));
        when(entities.findById(current.getId(), TENANT)).thenReturn(current);

        List<SinergiaPolicy> resolved = service.findByPolicyId(startPolicyId, TENANT);

        assertThat(resolved).extracting(SinergiaPolicy::getName).containsExactly("document-copy");
        assertThat(resolved.get(0).getEntityId()).isEqualTo(current.getId());
    }

    @Test
    void relation_lookup_with_only_retired_entities_returns_nothing() {
        SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
        Policy2EntityUseCase relations = mock(Policy2EntityUseCase.class);
        SinergiaPolicyService service = new SinergiaPolicyService(entities, null, relations, null, null, null, null, null, null, null, null);
        ObjectId retired = new ObjectId();
        Policy2Entity relation = new Policy2Entity();
        relation.setChildrenIds(List.of(retired));
        when(relations.findByPolicyId(startPolicyId, TENANT)).thenReturn(relation);
        when(entities.findById(retired, TENANT)).thenThrow(new ResourceNotFoundBusinessException("closed", "404"));

        assertThat(service.findByPolicyId(startPolicyId, TENANT)).isEmpty();
    }

    @Test
    void new_item_save_does_not_use_the_global_relation() throws Exception {
        SinergiaAction save = saveAction();
        Fixture f = new Fixture(entity("document", policy(startPolicyId, "document-copy")), save);
        when(f.policies.getActionListFromJobList(any())).thenReturn(List.of(save));

        f.service.executeSingleAction("Salva", f.newItem());

        verify(f.policies, never()).findByPolicyId(any(), anyString());
        verify(f.saves).save(any(), any());
    }

    @Test
    void new_item_save_without_salva_in_the_start_policy_is_denied() {
        SinergiaAction save = saveAction();
        Fixture f = new Fixture(entity("document", policy(startPolicyId, "document-copy")), save);
        when(f.policies.getActionListFromJobList(any())).thenReturn(List.of());

        assertThatThrownBy(() -> f.service.executeSingleAction("Salva", f.newItem()))
                .isInstanceOf(BusinessRuleViolationException.class);
        verifyNoInteractions(f.saves);
    }

    @Test
    void new_item_save_with_start_policy_missing_from_the_entity_is_denied() {
        SinergiaAction save = saveAction();
        Fixture f = new Fixture(entity("document", policy(new ObjectId(), "unrelated")), save);
        when(f.policies.getActionListFromJobList(any())).thenReturn(List.of(save));

        assertThatThrownBy(() -> f.service.executeSingleAction("Salva", f.newItem()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
        verifyNoInteractions(f.saves);
    }

    @Test
    void deleting_an_entity_detaches_it_from_its_policy_relations() throws Exception {
        Policy2EntityUseCase relations = mock(Policy2EntityUseCase.class);
        SinergiaEntityService service = new SinergiaEntityService(null, null, null, null, null, null,
                null, null, null, null, null, relations, null);
        ObjectId missingRelationPolicy = new ObjectId();
        SinergiaEntity deleted = entity("purchase", policy(startPolicyId, "copy"), policy(missingRelationPolicy, "orphan"));
        Policy2Entity relation = new Policy2Entity();
        relation.setId(new ObjectId());
        relation.setChildrenIds(List.of(deleted.getId(), new ObjectId()));
        when(relations.findByPolicyId(startPolicyId, TENANT)).thenReturn(relation);
        when(relations.findByPolicyId(missingRelationPolicy, TENANT))
                .thenThrow(new ResourceNotFoundBusinessException("no relation", "404"));

        Method m = SinergiaEntityService.class.getDeclaredMethod("removeEntityFromPolicies",
                SinergiaEntity.class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(service, deleted, TENANT, "user");

        verify(relations).removeChildFromPolicy(relation.getId(), deleted.getId(), TENANT, "user");
        verify(relations, times(1)).removeChildFromPolicy(any(), any(), any(), any());
    }

    private static SinergiaAction saveAction() {
        SinergiaAction save = new SinergiaAction();
        save.setName("Salva");
        save.setType(SinergiaAction.ZoonActionType.SALVA);
        return save;
    }

    private static final class Fixture {
        final SinergiaPolicyUseCase policies = mock(SinergiaPolicyUseCase.class);
        final ItemSaveUseCase saves = mock(ItemSaveUseCase.class);
        final ActionService service;

        @SuppressWarnings("unchecked")
        Fixture(SinergiaEntity entity, SinergiaAction save) {
            SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
            SinergiaActionUseCase actions = mock(SinergiaActionUseCase.class);
            when(entities.findByNameLastVersion("document", TENANT)).thenReturn(entity);
            when(actions.findByName("Salva", entity.getId(), TENANT)).thenReturn(save);
            when(saves.save(any(), any())).thenAnswer(call -> call.getArgument(1));
            ItemWorkflowStartService starter = mock(ItemWorkflowStartService.class);
            when(starter.startCreatedItem(any(), any())).thenAnswer(call -> call.getArgument(1));
            service = new ActionService(mock(CodeEngineOutPort.class), mock(MongoDbOutputPort.class),
                    new ItemDocumentMapper(), mock(RuleUseCase.class), actions, entities, policies,
                    saves, mock(ItemDeleteUseCase.class), starter);
        }

        Item newItem() {
            ItemDTO dto = new ItemDTO();
            dto.setData(new LinkedHashMap<>());
            dto.getData().put("entityName", "document");
            Item item = new Item(dto);
            item.setContexVariable(TENANT, null, null, Map.of("currentProfile", "profile", "currentUser", "user"));
            return item;
        }
    }
}
