package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.ItemValidationUseCase;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPolicyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.outputport.CommunicationOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.service.GroupServiceTXFacade;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.TENANT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La ricerca usata dalle regole ({@code SinergiaSDK.search}) deve sopravvivere agli item nati su una
 * versione dell'entità poi chiusa: la policy del nodo si risolve sull'entità corrente, e un item non
 * risolvibile viene escluso senza far fallire l'intera ricerca (prima: "Policy2Entity relation not
 * found" e regola del workflow interrotta).
 */
class SinergiaSDKServiceSearchTest {

    private static final String TENANT = "master";
    private static final String ENTITY_NAME = "exitProtocol";
    private static final String COLLECTION = ENTITY_NAME + "Instances";
    private static final ObjectId RETIRED_ENTITY_ID = new ObjectId("6af316291633c909b8526ad9");
    private static final ObjectId CURRENT_ENTITY_ID = new ObjectId("6b0067126f13e131bf0d93e5");

    private MongoDbOutputPort<ItemDocument> mongo;
    private SinergiaEntityUseCase entityUseCase;
    private SinergiaPolicyUseCase policyUseCase;
    private SinergiaSDKService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        mongo = mock(MongoDbOutputPort.class);
        entityUseCase = mock(SinergiaEntityUseCase.class);
        policyUseCase = mock(SinergiaPolicyUseCase.class);
        service = new SinergiaSDKService(
                mock(SinergiaWorkflowUseCase.class), mongo, new ItemDocumentMapper(),
                mock(CommunicationOutputPort.class), mock(UserManagementInterface.class),
                mock(GroupServiceTXFacade.class), mock(RoleManagementInterface.class),
                mock(SinergiaApplicationRoleUseCase.class), mock(RuleUseCase.class), entityUseCase,
                mock(ProfileManagementInterface.class), policyUseCase, mock(ItemValidationUseCase.class),
                mock(ItemUseCase.class));
        // L'utente è autorizzato da qualunque policy gli venga passata: qui conta quale policy arriva.
        when(policyUseCase.getAceListFromPolicyList(any(), any(), anyString())).thenReturn(List.of(new SinergiaAce()));
    }

    private static SinergiaPolicy policy(ObjectId id, String name) {
        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setId(id);
        policy.setName(name);
        return policy;
    }

    private static ItemDocument item(String entityName, ObjectId policyId, String policyName) {
        ItemDocument doc = new ItemDocument();
        doc.setId(new ObjectId());
        doc.setSinergiaEntityModelId(RETIRED_ENTITY_ID);
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        if (entityName != null) {
            data.put("entityName", entityName);
        }
        data.put("protocolNumber", "1");
        doc.setData(data);
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setPolicyId(policyId);
        node.setPolicyName(policyName);
        TaskSummaryDocument summary = new TaskSummaryDocument();
        summary.setStatus("Ready");
        summary.setProcessInstanceId(50L);
        summary.setTaskId(55L);
        summary.setZoonWorkflowNode(node);
        doc.setTaskSummary(summary);
        return doc;
    }

    private void currentEntityWith(SinergiaPolicy... policies) {
        SinergiaEntity current = new SinergiaEntity();
        current.setId(CURRENT_ENTITY_ID);
        current.setPolicies(new ArrayList<>(List.of(policies)));
        when(entityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT)).thenReturn(current);
    }

    private List<Item> search(ItemDocument... docs) {
        SearchResults<ItemDocument> results = new SearchResults<>();
        results.setItems(new ArrayList<>(List.of(docs)));
        when(mongo.search(any(SearchCriteria.class), eq(TENANT), eq(COLLECTION), eq(ItemDocument.class))).thenReturn(results);
        return service.search(new SearchCriteria(), COLLECTION, Map.of(TENANT_ID, TENANT), Map.of());
    }

    @Test
    void itemOnRetiredEntityVersionIsAuthorizedOnTheCurrentEntityPolicy() {
        ObjectId policyId = new ObjectId("6ad0d44c57136e48d5f95003");
        currentEntityWith(policy(policyId, "plUpdate"));

        List<Item> found = search(item(ENTITY_NAME, policyId, "plUpdate"));

        assertThat(found).hasSize(1);
        verify(policyUseCase).getAceListFromPolicyList(argThat(l -> l.size() == 1 && policyId.equals(l.get(0).getId())), any(), eq(TENANT));
        verify(policyUseCase, never()).findByIdAndEntityId(any(), any(), anyString());
    }

    @Test
    void policyIdChangedByVersioningIsResolvedByNodePolicyName() {
        ObjectId newPolicyId = new ObjectId();
        currentEntityWith(policy(new ObjectId(), "plEnd"), policy(newPolicyId, "plUpdate"));

        List<Item> found = search(item(ENTITY_NAME, new ObjectId(), "plUpdate"));

        assertThat(found).hasSize(1);
        verify(policyUseCase).getAceListFromPolicyList(argThat(l -> newPolicyId.equals(l.get(0).getId())), any(), eq(TENANT));
    }

    @Test
    void unresolvablePolicyExcludesOnlyThatItemWithoutFailingTheSearch() {
        ObjectId policyId = new ObjectId();
        currentEntityWith(policy(policyId, "plUpdate"));
        ItemDocument orphan = item(ENTITY_NAME, new ObjectId(), "plSparita");
        ItemDocument valid = item(ENTITY_NAME, policyId, "plUpdate");

        List<Item> found = search(orphan, valid);

        assertThat(found).extracting(i -> i.getItemDTO().getData().get("jcrUUID"))
                .containsExactly(valid.getId().toHexString());
    }

    @Test
    void entityNameFallsBackToCollectionAndUnknownEntityExcludesItems() {
        ObjectId policyId = new ObjectId();
        currentEntityWith(policy(policyId, "plUpdate"));
        assertThat(search(item(null, policyId, "plUpdate"))).hasSize(1);

        when(entityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT))
                .thenThrow(new ResourceNotFoundBusinessException("assente", "RNF"));
        assertThat(search(item(ENTITY_NAME, policyId, "plUpdate"))).isEmpty();
    }

    @Test
    void userWithoutAcesOnTheNodePolicyIsStillDenied() {
        ObjectId policyId = new ObjectId();
        currentEntityWith(policy(policyId, "plUpdate"));
        when(policyUseCase.getAceListFromPolicyList(any(), any(), anyString())).thenReturn(List.of());

        assertThat(search(item(ENTITY_NAME, policyId, "plUpdate"))).isEmpty();
    }
}
