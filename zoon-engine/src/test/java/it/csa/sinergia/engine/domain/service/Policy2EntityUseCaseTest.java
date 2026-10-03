package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Policy2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Policy2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2EntityDocument;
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
class Policy2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Policy2Entity";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Policy2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Policy2EntityUseCase policy2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Policy2EntityDocument policy2EntityDocument = new Policy2EntityDocument();
        policy2EntityDocument.setPolicyId(testId(0));
        policy2EntityDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(policy2EntityDocument, "tenantId", COLLECTION_NAME);

        policy2EntityDocument = new Policy2EntityDocument();
        policy2EntityDocument.setPolicyId(testId(1));
        policy2EntityDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(policy2EntityDocument, "tenantId", COLLECTION_NAME);

        policy2EntityDocument = new Policy2EntityDocument();
        policy2EntityDocument.setPolicyId(testId(2));
        policy2EntityDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(policy2EntityDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Policy2Entity")
    void create_ShouldCreateANewRelation() {
        Policy2Entity newPolicy2Entity = new Policy2Entity();
        newPolicy2Entity.setPolicyId(testId(3));
        newPolicy2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Policy2Entity created = policy2EntityUseCase.create(newPolicy2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPolicyId()).isEqualTo(newPolicy2Entity.getPolicyId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newPolicy2Entity.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Policy2Entity - Should throw IllegalArgumentException")
    void create_NullPolicy2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Policy2Entity newPolicy2Entity = new Policy2Entity();
        newPolicy2Entity.setPolicyId(testId(4));
        newPolicy2Entity.setChildrenIds(null);

        Policy2Entity created = policy2EntityUseCase.create(newPolicy2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPolicyId()).isEqualTo(newPolicy2Entity.getPolicyId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Policy2Entity newPolicy2Entity = new Policy2Entity();
        newPolicy2Entity.setPolicyId(testId(5));
        newPolicy2Entity.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.create(newPolicy2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Policy2Entity newPolicy2Entity = new Policy2Entity();
        newPolicy2Entity.setPolicyId(testId(6));
        newPolicy2Entity.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.create(newPolicy2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Policy2Entity")
    void update_ShouldUpdateExistingRelation() {
        ObjectId policyId = testId(0);
        Policy2Entity existingPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);
        existingPolicy2Entity.setPolicyId(testId(99));

        Policy2Entity updated = policy2EntityUseCase.update(existingPolicy2Entity, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getPolicyId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingPolicy2Entity.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingPolicy2Entity.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Policy2Entity - Should throw IllegalArgumentException")
    void update_NullPolicy2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Policy2Entity Id - Should throw IllegalArgumentException")
    void update_NullPolicy2EntityId_ShouldThrowIllegalArgumentException() {
        Policy2Entity policy2Entity = new Policy2Entity();
        policy2Entity.setPolicyId(testId(7));
        policy2Entity.setChildrenIds(List.of(testId(12), testId(13)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.update(policy2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Policy2Entity - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingPolicy2Entity_ShouldThrowResourceNotFoundBusinessException() {
        Policy2Entity policy2Entity = new Policy2Entity();
        policy2Entity.setId(testId(999)); // Non-existing Id
        policy2Entity.setPolicyId(testId(8));
        policy2Entity.setChildrenIds(List.of(testId(14), testId(15)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.update(policy2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Policy2Entity policy2Entity = new Policy2Entity();
        policy2Entity.setId(testId(1));
        policy2Entity.setPolicyId(testId(9));
        policy2Entity.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.update(policy2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Policy2Entity policy2Entity = new Policy2Entity();
        policy2Entity.setId(testId(1));
        policy2Entity.setPolicyId(testId(10));
        policy2Entity.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.update(policy2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Policy2Entity")
    void findById_ShouldReturnExistingPolicy2Entity() {
        ObjectId policyId = testId(1);
        Policy2Entity foundPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = foundPolicy2Entity.getId();

        Policy2Entity policy2Entity = policy2EntityUseCase.findById(relationId, TENANT_ID);

        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getPolicyId()).isEqualTo(policyId);
        assertThat(policy2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findById(policyId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findById(policyId, "")
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Should return existing Policy2Entity")
    void findByPolicyId_ShouldReturnExistingPolicy2Entity() {
        ObjectId policyId = testId(1);
        Policy2Entity foundPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        assertThat(foundPolicy2Entity).isNotNull();
        assertThat(foundPolicy2Entity.getPolicyId()).isEqualTo(policyId);
        assertThat(foundPolicy2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Policy Id - Null Id - Should throw IllegalArgumentException")
    void findByPolicyId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findByPolicyId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByPolicyId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.findByPolicyId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Null Db Name - Should throw IllegalArgumentException")
    void findByPolicyId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findByPolicyId(policyId, null)
        );
    }

    @Test
    @DisplayName("Find by Policy Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByPolicyId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findByPolicyId(policyId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Policy2Entity")
    void deleteById_ShouldDeleteExistingPolicy2Entity() {
        ObjectId policyId = testId(1);
        Policy2Entity existingPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        policy2EntityUseCase.deleteById(existingPolicy2Entity.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);
        Policy2Entity existingPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = existingPolicy2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(2);
        Policy2Entity existingPolicy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        ObjectId relationId = existingPolicy2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Should add child to existing Policy2Entity")
    void addChildToPolicy_ShouldAddChildToExistingPolicy2Entity() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Policy2Entity relation = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        Policy2Entity updatedPolicy = policy2EntityUseCase.addChildToPolicy(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPolicy).isNotNull();
        assertThat(updatedPolicy.getPolicyId()).isEqualTo(policyId);
        assertThat(updatedPolicy.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Policy - Null Id - Should throw IllegalArgumentException")
    void addChildToPolicy_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.addChildToPolicy(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Null Child Id - Should throw IllegalArgumentException")
    void addChildToPolicy_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.addChildToPolicy(policyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Not Existing Policy - Should throw ResourceNotFoundBusinessException")
    void addChildToPolicy_NotExistingPolicy_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPolicyId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.addChildToPolicy(nonExistingPolicyId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Null Db Name - Should throw IllegalArgumentException")
    void addChildToPolicy_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.addChildToPolicy(policyId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Policy - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToPolicy_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.addChildToPolicy(policyId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Should remove child from existing Policy2Entity")
    void removeChildFromPolicy_ShouldRemoveChildFromExistingPolicy2Entity() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Policy2Entity relation = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);

        Policy2Entity updatedPolicy = policy2EntityUseCase.removeChildFromPolicy(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPolicy).isNotNull();
        assertThat(updatedPolicy.getPolicyId()).isEqualTo(policyId);
        assertThat(updatedPolicy.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Id - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.removeChildFromPolicy(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.removeChildFromPolicy(policyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Not Existing Policy - Should throw ResourceNotFoundBusinessException")
    void removeChildFromPolicy_NotExistingPolicy_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPolicyId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                policy2EntityUseCase.removeChildFromPolicy(nonExistingPolicyId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromPolicy_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.removeChildFromPolicy(policyId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Policy - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromPolicy_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.removeChildFromPolicy(policyId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Policy2Entity relations")
    void findAll_ShouldReturnAllPolicy2EntityRelations() {
        List<Policy2Entity> allRelations = policy2EntityUseCase.findAll(TENANT_ID);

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

        List<Policy2Entity> allRelations = policy2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                policy2EntityUseCase.findAll("")
        );
    }
}
