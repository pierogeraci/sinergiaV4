package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.Policy2EntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Policy2Entity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Il salvataggio di una policy richiede che Policy2Entity elenchi l'entità. Se la relazione è
 * vuota o assente ma la policy è nell'entità, il collegamento va ripristinato; se la policy non
 * appartiene all'entità non si ripara nulla.
 */
class SinergiaPolicyLinkRepairTest {

    private static final String TENANT = "tenant";
    private static final String USER = "user";

    private SinergiaEntityUseCase entities;
    private Policy2EntityUseCase relations;
    private SinergiaPolicyService service;
    private ObjectId policyId;
    private ObjectId entityId;
    private SinergiaPolicy policy;

    @BeforeEach
    void setUp() {
        entities = mock(SinergiaEntityUseCase.class);
        relations = mock(Policy2EntityUseCase.class);
        service = new SinergiaPolicyService(entities, null, relations, null, null, null, null, null, null, null, null);
        policyId = new ObjectId();
        entityId = new ObjectId();
        policy = new SinergiaPolicy();
        policy.setId(policyId);
    }

    private void entityOwning(ObjectId... policyIds) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(entityId);
        entity.setPolicies(new ArrayList<>());
        for (ObjectId id : policyIds) {
            SinergiaPolicy p = new SinergiaPolicy();
            p.setId(id);
            entity.getPolicies().add(p);
        }
        when(entities.findById(entityId, TENANT)).thenReturn(entity);
    }

    private void repair() throws Exception {
        Method m = SinergiaPolicyService.class.getDeclaredMethod("repairMissingPolicyEntityLink",
                SinergiaPolicy.class, ObjectId.class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(service, policy, entityId, TENANT, USER);
    }

    @Test
    void should_add_the_entity_when_the_relation_has_empty_children() throws Exception {
        entityOwning(policyId);
        Policy2Entity relation = new Policy2Entity(new ObjectId(), policyId, new ArrayList<>());
        when(relations.findByPolicyId(policyId, TENANT)).thenReturn(relation);

        repair();

        verify(relations).addChildToPolicy(relation.getId(), entityId, TENANT, USER);
    }

    @Test
    void should_create_the_relation_when_it_is_missing() throws Exception {
        entityOwning(policyId);
        when(relations.findByPolicyId(policyId, TENANT)).thenThrow(
                new ResourceNotFoundBusinessException("missing", "code"));

        repair();

        ArgumentCaptor<Policy2Entity> created = ArgumentCaptor.forClass(Policy2Entity.class);
        verify(relations).create(created.capture(), eq(TENANT), eq(USER));
        assertThat(created.getValue().getPolicyId()).isEqualTo(policyId);
        assertThat(created.getValue().getChildrenIds()).containsExactly(entityId);
    }

    @Test
    void should_not_touch_a_relation_that_already_lists_the_entity() throws Exception {
        entityOwning(policyId);
        List<ObjectId> children = new ArrayList<>(List.of(entityId));
        when(relations.findByPolicyId(policyId, TENANT))
                .thenReturn(new Policy2Entity(new ObjectId(), policyId, children));

        repair();

        verify(relations, never()).addChildToPolicy(any(), any(), any(), any());
        verify(relations, never()).create(any(), any(), any());
    }

    @Test
    void should_not_repair_when_the_policy_does_not_belong_to_the_entity() throws Exception {
        entityOwning(new ObjectId());

        repair();

        verify(relations, never()).findByPolicyId(any(), any());
        verify(relations, never()).addChildToPolicy(any(), any(), any(), any());
        verify(relations, never()).create(any(), any(), any());
    }
}
