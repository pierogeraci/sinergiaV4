package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Permission2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Permission2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Permission2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2EntityDocument;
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
class SinergiaPermission2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Permission2Entity";
    private static final String TENANT_ID = "testTenant";
    private static final String CURRENT_USER = "testUser";

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Autowired
    private MongoDbOutputPort<Permission2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Permission2EntityUseCase permission2EntityUseCase;
    @Autowired
    private Permission2EntityToDocumentMapper permission2EntityToDocumentMapper;

    @BeforeEach
    void setup() {
        Permission2EntityDocument document = new Permission2EntityDocument();
        document.setId(testId(0));
        document.setPermissionId(testId(0));
        document.setChildrenIds(List.of(testId(0), testId(1)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);

        document = new Permission2EntityDocument();
        document.setId(testId(1));
        document.setPermissionId(testId(1));
        document.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3)));

        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);
        document = new Permission2EntityDocument();
        document.setId(testId(2));
        document.setPermissionId(testId(2));
        document.setChildrenIds(List.of(testId(0), testId(1), testId(3), testId(4)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createPermission2Entity_ShouldReturnOk() {
        Permission2Entity permission2Entity = new Permission2Entity();
        permission2Entity.setId(testId(3));
        permission2Entity.setPermissionId(testId(3));
        permission2Entity.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));

        Permission2Entity saved = permission2EntityUseCase.save(permission2Entity, TENANT_ID, CURRENT_USER);

        Permission2Entity found = permission2EntityUseCase.findById(saved.getId(), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getPermissionId()).isEqualTo(saved.getPermissionId());
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrderElementsOf(saved.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Permission2Entity - Should Throw IllegalArgumentException")
    void createPermission2Entity_NullObject_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.save(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createPermission2Entity_BlankDbName_ShouldThrowIllegalArgumentException() {
        Permission2Entity permission2Entity = new Permission2Entity();
        permission2Entity.setId(testId(3));
        permission2Entity.setPermissionId(testId(3));
        permission2Entity.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.save(permission2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By ID - Should Return Ok")
    void findById_ShouldReturnOk() {
        Permission2Entity found = permission2EntityUseCase.findById(testId(0), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(0));
        assertThat(found.getPermissionId()).isEqualTo(testId(0));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1));
    }

    @Test
    @DisplayName("Find By ID - Null ID - Should Throw IllegalArgumentException")
    void findById_Null_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Not Found - Should Throw ResourceNotFoundBusinessException")
    void findById_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.findById(nonExistentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("Find By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findById(id, " ")
        );
    }

    @Test
    @DisplayName("Find By Permission ID - Should Return Ok")
    void findByPermissionId_ShouldReturnOk() {
        Permission2Entity found = permission2EntityUseCase.findByPermissionId(testId(0), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(0));
        assertThat(found.getPermissionId()).isEqualTo(testId(0));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1));
    }

    @Test
    @DisplayName("Find By Permission ID - Null Permission ID - Should Throw IllegalArgumentException")
    void findByPermissionId_Null_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findByPermissionId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Permission ID - Non-Existent Permission ID - Should Throw ResourceNotFoundBusinessException")
    void findByPermissionId_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPermissionId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.findByPermissionId(nonExistentPermissionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Permission ID - Null Db Name - Should Throw IllegalArgumentException")
    void findByPermissionId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findByPermissionId(permissionId, null)
        );
    }

    @Test
    @DisplayName("Find By Permission ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findByPermissionId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findByPermissionId(permissionId, " ")
        );
    }

    @Test
    @DisplayName("Delete By ID - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId idToDelete = testId(0);

        Permission2Entity foundBeforeDelete = permission2EntityUseCase.findById(idToDelete, TENANT_ID);
        assertThat(foundBeforeDelete).isNotNull();

        permission2EntityUseCase.deleteById(idToDelete, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.findById(idToDelete, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By ID - Null ID - Should Throw IllegalArgumentException")
    void deleteById_Null_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By ID - Not Found - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.deleteById(nonExistentId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By ID - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.deleteById(id, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.deleteById(id, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Permission - Should Return Ok")
    void addEntityToPermission_ShouldReturnOk() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        Permission2Entity beforeAdd = permission2EntityUseCase.findById(permissionId, TENANT_ID);
        assertThat(beforeAdd).isNotNull();
        assertThat(beforeAdd.getChildrenIds()).doesNotContain(entityId);
        Permission2Entity updated = permission2EntityUseCase.addEntityToPermission(permissionId, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getChildrenIds()).contains(entityId);
    }

    @Test
    @DisplayName("Add Entity To Permission - Null ID - Should Throw IllegalArgumentException")
    void addEntityToPermission_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.addEntityToPermission(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Permission - Null Entity ID - Should Throw IllegalArgumentException")
    void addEntityToPermission_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.addEntityToPermission(permissionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Permission - Not Found - Should Throw ResourceNotFoundBusinessException")
    void addEntityToPermission_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPermissionId = testId(999);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.addEntityToPermission(nonExistentPermissionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Permission - Null Db Name - Should Throw IllegalArgumentException")
    void addEntityToPermission_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.addEntityToPermission(permissionId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Entity To Permission - Blank Db Name - Should Throw IllegalArgumentException")
    void addEntityToPermission_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.addEntityToPermission(permissionId, entityId, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Permission - Should Return Ok")
    void removeEntityFromPermission_ShouldReturnOk() {
        ObjectId permissionId = testId(1);
        ObjectId entityId = testId(2);

        Permission2Entity beforeRemove = permission2EntityUseCase.findById(permissionId, TENANT_ID);
        assertThat(beforeRemove.getChildrenIds()).contains(entityId);

        Permission2Entity updated = permission2EntityUseCase.removeEntityFromPermission(permissionId, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getChildrenIds()).doesNotContain(entityId);
    }

    @Test
    @DisplayName("Remove Entity From Permission - Null ID - Should Throw IllegalArgumentException")
    void removeEntityFromPermission_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.removeEntityFromPermission(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Permission - Null Entity ID - Should Throw IllegalArgumentException")
    void removeEntityFromPermission_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.removeEntityFromPermission(permissionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Permission - Not Found - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromPermission_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPermissionId = testId(999);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            permission2EntityUseCase.removeEntityFromPermission(nonExistentPermissionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Permission - Null Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromPermission_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.removeEntityFromPermission(permissionId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Entity From Permission - Blank Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromPermission_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.removeEntityFromPermission(permissionId, entityId, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should Return Ok")
    void findAll_ShouldReturnOk() {
        List<Permission2Entity> allPermissions = permission2EntityUseCase.findAll(TENANT_ID);

        assertThat(allPermissions).isNotNull();
        assertThat(allPermissions).hasSize(3);
        assertThat(allPermissions).extracting(Permission2Entity::getId)
                .containsExactlyInAnyOrder(testId(0), testId(1), testId(2));
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            permission2EntityUseCase.findAll(" ")
        );
    }
}
