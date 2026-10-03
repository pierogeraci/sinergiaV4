package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Policy2WorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Policy2Workflow;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2WorkflowDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class Policy2WorkflowUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Policy2Workflow";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Policy2WorkflowDocument> mongoDbOutputPort;
    @Autowired
    private Policy2WorkflowUseCase policy2WorkflowUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Policy2WorkflowDocument policy2WorkflowDocument = new Policy2WorkflowDocument();
        policy2WorkflowDocument.setPolicyId(testId(0));
        policy2WorkflowDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(policy2WorkflowDocument, "tenantId", COLLECTION_NAME);

        policy2WorkflowDocument = new Policy2WorkflowDocument();
        policy2WorkflowDocument.setPolicyId(testId(1));
        policy2WorkflowDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(policy2WorkflowDocument, "tenantId", COLLECTION_NAME);

        policy2WorkflowDocument = new Policy2WorkflowDocument();
        policy2WorkflowDocument.setPolicyId(testId(2));
        policy2WorkflowDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(policy2WorkflowDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Policy2Workflow")
    void create_ShouldCreateANewRelation() {
        Policy2Workflow newPolicy2Workflow = new Policy2Workflow();
        newPolicy2Workflow.setPolicyId(testId(3));
        newPolicy2Workflow.setChildrenIds(List.of(testId(6), testId(7)));

        Policy2Workflow created = policy2WorkflowUseCase.create(newPolicy2Workflow, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPolicyId()).isEqualTo(newPolicy2Workflow.getPolicyId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newPolicy2Workflow.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Policy2Workflow - Should throw IllegalArgumentException")
    void create_NullPolicy2Workflow_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Policy2Workflow newPolicy2Workflow = new Policy2Workflow();
        newPolicy2Workflow.setPolicyId(testId(4));
        newPolicy2Workflow.setChildrenIds(null);

        Policy2Workflow created = policy2WorkflowUseCase.create(newPolicy2Workflow, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPolicyId()).isEqualTo(newPolicy2Workflow.getPolicyId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Policy2Workflow newPolicy2Workflow = new Policy2Workflow();
        newPolicy2Workflow.setPolicyId(testId(5));
        newPolicy2Workflow.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.create(newPolicy2Workflow, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Policy2Workflow newPolicy2Workflow = new Policy2Workflow();
        newPolicy2Workflow.setPolicyId(testId(6));
        newPolicy2Workflow.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.create(newPolicy2Workflow, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Policy2Workflow")
    void update_ShouldUpdateExistingRelation() {
        ObjectId policyId = testId(0);
        Policy2Workflow existingPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);
        existingPolicy2Workflow.setPolicyId(testId(99));

        Policy2Workflow updated = policy2WorkflowUseCase.update(existingPolicy2Workflow, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getPolicyId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingPolicy2Workflow.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingPolicy2Workflow.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Policy2Workflow - Should throw IllegalArgumentException")
    void update_NullPolicy2Workflow_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Policy2Workflow Id - Should throw IllegalArgumentException")
    void update_NullPolicy2WorkflowId_ShouldThrowIllegalArgumentException() {
        Policy2Workflow policy2Workflow = new Policy2Workflow();
        policy2Workflow.setPolicyId(testId(7));
        policy2Workflow.setChildrenIds(List.of(testId(12), testId(13)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.update(policy2Workflow, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Policy2Workflow - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingPolicy2Workflow_ShouldThrowResourceNotFoundBusinessException() {
        Policy2Workflow policy2Workflow = new Policy2Workflow();
        policy2Workflow.setId(testId(999)); // Non-existing Id
        policy2Workflow.setPolicyId(testId(8));
        policy2Workflow.setChildrenIds(List.of(testId(14), testId(15)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.update(policy2Workflow, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Policy2Workflow policy2Workflow = new Policy2Workflow();
        policy2Workflow.setId(testId(1));
        policy2Workflow.setPolicyId(testId(9));
        policy2Workflow.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.update(policy2Workflow, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Policy2Workflow policy2Workflow = new Policy2Workflow();
        policy2Workflow.setId(testId(1));
        policy2Workflow.setPolicyId(testId(10));
        policy2Workflow.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.update(policy2Workflow, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Policy2Workflow")
    void findById_ShouldReturnExistingPolicy2Workflow() {
        ObjectId policyId = testId(1);
        Policy2Workflow foundPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = foundPolicy2Workflow.getId();

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findById(relationId, TENANT_ID);

        assertThat(policy2Workflow).isNotNull();
        assertThat(policy2Workflow.getPolicyId()).isEqualTo(policyId);
        assertThat(policy2Workflow.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findById(policyId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findById(policyId, "")
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Should return existing Policy2Workflow")
    void findByPolicyId_ShouldReturnExistingPolicy2Workflow() {
        ObjectId policyId = testId(1);
        Policy2Workflow foundPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        assertThat(foundPolicy2Workflow).isNotNull();
        assertThat(foundPolicy2Workflow.getPolicyId()).isEqualTo(policyId);
        assertThat(foundPolicy2Workflow.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Policy Id - Null Id - Should throw IllegalArgumentException")
    void findByPolicyId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findByPolicyId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByPolicyId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.findByPolicyId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Null Db Name - Should throw IllegalArgumentException")
    void findByPolicyId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findByPolicyId(policyId, null)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByPolicyId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findByPolicyId(policyId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Policy2Workflow")
    void deleteById_ShouldDeleteExistingPolicy2Workflow() {
        ObjectId policyId = testId(1);
        Policy2Workflow existingPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        policy2WorkflowUseCase.deleteById(existingPolicy2Workflow.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);
        Policy2Workflow existingPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = existingPolicy2Workflow.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);
        Policy2Workflow existingPolicy2Workflow = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = existingPolicy2Workflow.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Should add child to existing Policy2Workflow")
    void addChildToPolicy_ShouldAddChildToExistingPolicy2Workflow() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Policy2Workflow relation = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        Policy2Workflow updatedPolicy = policy2WorkflowUseCase.addChildToPolicy(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPolicy).isNotNull();
        assertThat(updatedPolicy.getPolicyId()).isEqualTo(policyId);
        assertThat(updatedPolicy.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Policy - Null Id - Should throw IllegalArgumentException")
    void addChildToPolicy_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.addChildToPolicy(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Null Child Id - Should throw IllegalArgumentException")
    void addChildToPolicy_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.addChildToPolicy(policyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Not Existing Policy - Should throw ResourceNotFoundBusinessException")
    void addChildToPolicy_NotExistingPolicy_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPolicyId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.addChildToPolicy(nonExistingPolicyId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Null Db Name - Should throw IllegalArgumentException")
    void addChildToPolicy_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.addChildToPolicy(policyId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToPolicy_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.addChildToPolicy(policyId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Should remove child from existing Policy2Workflow")
    void removeChildFromPolicy_ShouldRemoveChildFromExistingPolicy2Workflow() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Policy2Workflow relation = policy2WorkflowUseCase.findByPolicyId(policyId, TENANT_ID);

        Policy2Workflow updatedPolicy = policy2WorkflowUseCase.removeChildFromPolicy(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPolicy).isNotNull();
        assertThat(updatedPolicy.getPolicyId()).isEqualTo(policyId);
        assertThat(updatedPolicy.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Id - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.removeChildFromPolicy(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.removeChildFromPolicy(policyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Not Existing Policy - Should throw ResourceNotFoundBusinessException")
    void removeChildFromPolicy_NotExistingPolicy_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPolicyId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2WorkflowUseCase.removeChildFromPolicy(nonExistingPolicyId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.removeChildFromPolicy(policyId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromPolicy_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.removeChildFromPolicy(policyId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Policy2Workflow relations")
    void findAll_ShouldReturnAllPolicy2WorkflowRelations() {
        List<Policy2Workflow> allRelations = policy2WorkflowUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getPolicyId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getPolicyId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getPolicyId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Policy2Workflow> allRelations = policy2WorkflowUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2WorkflowUseCase.findAll("")
        );
    }
}