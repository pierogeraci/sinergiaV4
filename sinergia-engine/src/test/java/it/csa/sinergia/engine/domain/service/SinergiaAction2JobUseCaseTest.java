package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Action2JobUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Action2Job;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2JobDocument;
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
class SinergiaAction2JobUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Action2Job";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Action2JobDocument> mongoDbOutputPort;
    @Autowired
    private Action2JobUseCase action2JobUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Action2JobDocument action2JobDocument = new Action2JobDocument();
        action2JobDocument.setActionId(testId(0));
        action2JobDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(action2JobDocument, "tenantId", COLLECTION_NAME);

        action2JobDocument = new Action2JobDocument();
        action2JobDocument.setActionId(testId(1));
        action2JobDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(action2JobDocument, "tenantId", COLLECTION_NAME);

        action2JobDocument = new Action2JobDocument();
        action2JobDocument.setActionId(testId(2));
        action2JobDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(action2JobDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Action2Job")
    void create_ShouldCreateANewRelation() {
        Action2Job newAction2Job = new Action2Job();
        newAction2Job.setActionId(testId(3));
        newAction2Job.setChildrenIds(List.of(testId(6), testId(7)));

        Action2Job created = action2JobUseCase.create(newAction2Job, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getActionId()).isEqualTo(newAction2Job.getActionId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newAction2Job.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Action2Job - Should throw IllegalArgumentException")
    void create_NullAction2Job_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Action2Job newAction2Job = new Action2Job();
        newAction2Job.setActionId(testId(4));
        newAction2Job.setChildrenIds(null);

        Action2Job created = action2JobUseCase.create(newAction2Job, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getActionId()).isEqualTo(newAction2Job.getActionId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Action2Job newAction2Job = new Action2Job();
        newAction2Job.setActionId(testId(5));
        newAction2Job.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.create(newAction2Job, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Action2Job newAction2Job = new Action2Job();
        newAction2Job.setActionId(testId(6));
        newAction2Job.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.create(newAction2Job, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Action2Job")
    void update_ShouldUpdateExistingRelation() {
        ObjectId actionId = testId(0);
        Action2Job existingAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);
        existingAction2Job.setActionId(testId(99));

        Action2Job updated = action2JobUseCase.update(existingAction2Job, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getActionId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingAction2Job.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingAction2Job.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> action2JobUseCase.findByActionId(actionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Action2Job - Should throw IllegalArgumentException")
    void update_NullAction2Job_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Action2Job Id - Should throw IllegalArgumentException")
    void update_NullAction2JobId_ShouldThrowIllegalArgumentException() {
        Action2Job action2Job = new Action2Job();
        action2Job.setActionId(testId(7));
        action2Job.setChildrenIds(List.of(testId(12), testId(13)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.update(action2Job, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Action2Job - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingAction2Job_ShouldThrowResourceNotFoundBusinessException() {
        Action2Job action2Job = new Action2Job();
        action2Job.setId(testId(999)); // Non-existing Id
        action2Job.setActionId(testId(8));
        action2Job.setChildrenIds(List.of(testId(14), testId(15)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.update(action2Job, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Action2Job action2Job = new Action2Job();
        action2Job.setId(testId(1));
        action2Job.setActionId(testId(9));
        action2Job.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.update(action2Job, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Action2Job action2Job = new Action2Job();
        action2Job.setId(testId(1));
        action2Job.setActionId(testId(10));
        action2Job.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.update(action2Job, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Action2Job")
    void findById_ShouldReturnExistingAction2Job() {
        ObjectId actionId = testId(1);
        Action2Job foundAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        ObjectId relationId = foundAction2Job.getId();

        Action2Job action2Job = action2JobUseCase.findById(relationId, TENANT_ID);

        assertThat(action2Job).isNotNull();
        assertThat(action2Job.getActionId()).isEqualTo(actionId);
        assertThat(action2Job.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findById(actionId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findById(actionId, "")
        );
    }

    @Test
    @DisplayName("Find by Action Id - Should return existing Action2Job")
    void findByActionId_ShouldReturnExistingAction2Job() {
        ObjectId actionId = testId(1);
        Action2Job foundAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        assertThat(foundAction2Job).isNotNull();
        assertThat(foundAction2Job.getActionId()).isEqualTo(actionId);
        assertThat(foundAction2Job.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Action Id - Null Id - Should throw IllegalArgumentException")
    void findByActionId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findByActionId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Action Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByActionId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.findByActionId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Action Id - Null Db Name - Should throw IllegalArgumentException")
    void findByActionId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findByActionId(actionId, null)
        );
    }

    @Test
    @DisplayName("Find by Action Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByActionId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findByActionId(actionId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Action2Job")
    void deleteById_ShouldDeleteExistingAction2Job() {
        ObjectId actionId = testId(1);
        Action2Job existingAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        action2JobUseCase.deleteById(existingAction2Job.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.findByActionId(actionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);
        Action2Job existingAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        ObjectId relationId = existingAction2Job.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(2);
        Action2Job existingAction2Job = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        ObjectId relationId = existingAction2Job.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Action - Should add child to existing Action2Job")
    void addChildToAction_ShouldAddChildToExistingAction2Job() {
        ObjectId actionId = testId(0);
        ObjectId childId = testId(3);

        Action2Job relation = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        Action2Job updatedAction = action2JobUseCase.addChildToAction(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction).isNotNull();
        assertThat(updatedAction.getActionId()).isEqualTo(actionId);
        assertThat(updatedAction.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Action - Null Id - Should throw IllegalArgumentException")
    void addChildToAction_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.addChildToAction(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Action - Null Child Id - Should throw IllegalArgumentException")
    void addChildToAction_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.addChildToAction(actionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Action - Not Existing Action - Should throw ResourceNotFoundBusinessException")
    void addChildToAction_NotExistingAction_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingActionId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.addChildToAction(nonExistingActionId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Action - Null Db Name - Should throw IllegalArgumentException")
    void addChildToAction_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.addChildToAction(actionId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Action - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToAction_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.addChildToAction(actionId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Action - Should remove child from existing Action2Job")
    void removeChildFromAction_ShouldRemoveChildFromExistingAction2Job() {
        ObjectId actionId = testId(1);
        ObjectId childId = testId(2);

        Action2Job relation = action2JobUseCase.findByActionId(actionId, TENANT_ID);

        Action2Job updatedAction = action2JobUseCase.removeChildFromAction(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction).isNotNull();
        assertThat(updatedAction.getActionId()).isEqualTo(actionId);
        assertThat(updatedAction.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Action - Null Id - Should throw IllegalArgumentException")
    void removeChildFromAction_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.removeChildFromAction(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Action - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromAction_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.removeChildFromAction(actionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Action - Not Existing Action - Should throw ResourceNotFoundBusinessException")
    void removeChildFromAction_NotExistingAction_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingActionId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2JobUseCase.removeChildFromAction(nonExistingActionId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Action - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromAction_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.removeChildFromAction(actionId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Action - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromAction_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.removeChildFromAction(actionId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Action2Job relations")
    void findAll_ShouldReturnAllAction2JobRelations() {
        List<Action2Job> allRelations = action2JobUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getActionId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getActionId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getActionId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Action2Job> allRelations = action2JobUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2JobUseCase.findAll("")
        );
    }
}
