package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Action2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Action2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Action2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Action2EntityDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.lifecycle.Startables;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaAction2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Action2Entity";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Action2EntityDocument> mongoDbOutputPort;

    @Autowired
    private Action2EntityUseCase action2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        Action2EntityDocument action2EntityDocument = new Action2EntityDocument();
        action2EntityDocument.setId(testId(0));
        action2EntityDocument.setActionId(testId(0));
        action2EntityDocument.setEntityIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(action2EntityDocument, TENANT_ID, COLLECTION_NAME);

        action2EntityDocument = new Action2EntityDocument();
        action2EntityDocument.setId(testId(1));
        action2EntityDocument.setActionId(testId(1));
        action2EntityDocument.setEntityIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(action2EntityDocument, TENANT_ID, COLLECTION_NAME);

        action2EntityDocument = new Action2EntityDocument();
        action2EntityDocument.setId(testId(2));
        action2EntityDocument.setActionId(testId(2));
        action2EntityDocument.setEntityIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(action2EntityDocument, TENANT_ID, COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }


    @Test
    @DisplayName("Create - Should Return Ok")
    void createAction2Entity_shouldReturnOk() {
        Action2Entity action2Entity = new Action2Entity();
        action2Entity.setActionId(testId(3));
        action2Entity.setEntityIds(List.of(testId(6), testId(7)));

        Action2Entity savedAction2Entity = action2EntityUseCase.save(action2Entity, TENANT_ID, CURRENT_USER);

        assertThat(savedAction2Entity).isNotNull();
        assertThat(savedAction2Entity.getId()).isNotNull();
        assertThat(savedAction2Entity.getActionId()).isEqualTo(action2Entity.getActionId());
        assertThat(savedAction2Entity.getEntityIds()).containsExactlyInAnyOrder(testId(6), testId(7));
    }

    @Test
    @DisplayName("Create - Null Action2Entity - Should Throw IllegalArgumentException")
    void createAction2Entity_nullAction2Entity_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            action2EntityUseCase.save(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ActionId - Should Throw IllegalArgumentException")
    void createAction2Entity_nullActionId_shouldThrowIllegalArgumentException() {
        Action2Entity action2Entity = new Action2Entity();
        action2Entity.setActionId(null);
        action2Entity.setEntityIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            action2EntityUseCase.save(action2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createAction2Entity_nullDbName_shouldThrowIllegalArgumentException() {
        Action2Entity action2Entity = new Action2Entity();
        action2Entity.setActionId(testId(3));
        action2Entity.setEntityIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            action2EntityUseCase.save(action2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createAction2Entity_blankDbName_shouldThrowIllegalArgumentException() {
        Action2Entity action2Entity = new Action2Entity();
        action2Entity.setActionId(testId(3));
        action2Entity.setEntityIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            action2EntityUseCase.save(action2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findById_shouldReturnOk() {
        ObjectId id = testId(0);
        Action2Entity foundAction2Entity = action2EntityUseCase.findById(id, TENANT_ID);

        assertThat(foundAction2Entity).isNotNull();
        assertThat(foundAction2Entity.getId()).isNotNull();
        assertThat(foundAction2Entity.getActionId()).isEqualTo(id);
        assertThat(foundAction2Entity.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findById_nullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findById_notExistingId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find By ActionId - Should Return Ok")
    void findByActionId_shouldReturnOk() {
        ObjectId actionId = testId(1);
        Action2Entity foundAction2Entity = action2EntityUseCase.findByActionId(actionId, TENANT_ID);

        assertThat(foundAction2Entity).isNotNull();
        assertThat(foundAction2Entity.getId()).isNotNull();
        assertThat(foundAction2Entity.getActionId()).isEqualTo(actionId);
        assertThat(foundAction2Entity.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find By ActionId - Null ActionId - Should Throw IllegalArgumentException")
    void findByActionId_nullActionId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findByActionId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ActionId - Not Existing ActionId - Should Throw ResourceNotFoundBusinessException")
    void findByActionId_notExistingActionId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingActionId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.findByActionId(nonExistingActionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ActionId - Null Db Name - Should Throw IllegalArgumentException")
    void findByActionId_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findByActionId(actionId, null)
        );
    }

    @Test
    @DisplayName("Find By ActionId - Blank Db Name - Should Throw IllegalArgumentException")
    void findByActionId_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.findByActionId(actionId, "")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteById_shouldReturnOk() {
        ObjectId id = testId(0);
        action2EntityUseCase.deleteById(id, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.findById(id, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_nullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_notExistingId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.deleteById(id, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.deleteById(id, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Should Return Ok")
    void addEntityToAction_shouldReturnOk() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(5);

        Action2Entity updatedAction2Entity = action2EntityUseCase.addEntityToAction(id, entityId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction2Entity).isNotNull();
        assertThat(updatedAction2Entity.getId()).isNotNull();
        assertThat(updatedAction2Entity.getActionId()).isEqualTo(id);
        assertThat(updatedAction2Entity.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2), entityId);
    }

    @Test
    @DisplayName("Add Entity To Action - Null Id - Should Throw IllegalArgumentException")
    void addEntityToAction_nullId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.addEntityToAction(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Null EntityId - Should Throw IllegalArgumentException")
    void addEntityToAction_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.addEntityToAction(id, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void addEntityToAction_notExistingId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.addEntityToAction(nonExistingId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Entity Already Exists - Should Throw ResourceNotFoundBusinessException")
    void addEntityToAction_entityAlreadyExists_shouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(1);
        ObjectId entityId = testId(1); // This entity already exists in the action
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.addEntityToAction(id, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Null Db Name - Should Throw IllegalArgumentException")
    void addEntityToAction_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.addEntityToAction(id, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Action - Blank Db Name - Should Throw IllegalArgumentException")
    void addEntityToAction_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.addEntityToAction(id, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Should Return Ok")
    void removeEntityFromAction_shouldReturnOk() {
        ObjectId id = testId(1);
        ObjectId entityId = testId(2);

        Action2Entity updatedAction2Entity = action2EntityUseCase.removeEntityFromAction(id, entityId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction2Entity).isNotNull();
        assertThat(updatedAction2Entity.getId()).isNotNull();
        assertThat(updatedAction2Entity.getActionId()).isEqualTo(id);
        assertThat(updatedAction2Entity.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Entity From Action - Null Id - Should Throw IllegalArgumentException")
    void removeEntityFromAction_nullId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.removeEntityFromAction(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Null EntityId - Should Throw IllegalArgumentException")
    void removeEntityFromAction_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.removeEntityFromAction(id, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromAction_notExistingId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.removeEntityFromAction(nonExistingId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Entity Does Not Exist - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromAction_entityDoesNotExist_shouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(999); // This entity does not exist in the action
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                action2EntityUseCase.removeEntityFromAction(id, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Null Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromAction_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.removeEntityFromAction(id, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Action - Blank Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromAction_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId entityId = testId(5);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                action2EntityUseCase.removeEntityFromAction(id, entityId, "", CURRENT_USER)
        );
    }
}
