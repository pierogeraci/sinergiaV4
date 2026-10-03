package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Component2PermissionUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Permission;
import it.csa.sinergia.engine.infrastructure.mapper.Component2PermissionToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2PermissionDocument;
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
class SinergiaComponent2PermissionUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Component2Permission";
    private static final String TENANT_ID = "testTenant";
    private static final String CURRENT_USER = "testUser";

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Autowired
    private MongoDbOutputPort<Component2PermissionDocument> mongoDbOutputPort;
    @Autowired
    private Component2PermissionUseCase component2PermissionUseCase;
    @Autowired
    private Component2PermissionToDocumentMapper component2PermissionToDocumentMapper;

    @BeforeEach
    void setup() {
        Component2PermissionDocument document = new Component2PermissionDocument();
        document.setId(testId(1));
        document.setComponentId(testId(1));
        document.setChildrenIds(List.of(testId(2), testId(3)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);

        document = new Component2PermissionDocument();
        document.setId(testId(2));
        document.setComponentId(testId(2));
        document.setChildrenIds(List.of(testId(1), testId(3)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);

        document = new Component2PermissionDocument();
        document.setId(testId(3));
        document.setComponentId(testId(3));
        document.setChildrenIds(List.of(testId(1), testId(2), testId(4)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);
    }


    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createProperty2Permission_ShouldReturnOk() {
        Component2Permission component2Permission = new Component2Permission();
        component2Permission.setId(testId(4));
        component2Permission.setComponentId(testId(4));
        component2Permission.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Component2Permission saved = component2PermissionUseCase.save(component2Permission, TENANT_ID, CURRENT_USER);
        Component2Permission found = component2PermissionUseCase.findById(saved.getId(), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getComponentId()).isEqualTo(saved.getComponentId());
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrderElementsOf(saved.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Property2Permission - Should Throw IllegalArgumentException")
    void createProperty2Permission_Null_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.save(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null PropertyId - Should Throw IllegalArgumentException")
    void createProperty2Permission_NullPropertyId_ShouldThrowIllegalArgumentException() {
        Component2Permission component2Permission = new Component2Permission();
        component2Permission.setId(testId(5));
        component2Permission.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.save(component2Permission, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createProperty2Permission_NullDbName_ShouldThrowIllegalArgumentException() {
        Component2Permission component2Permission = new Component2Permission();
        component2Permission.setId(testId(6));
        component2Permission.setComponentId(testId(6));
        component2Permission.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.save(component2Permission, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createProperty2Permission_BlankDbName_ShouldThrowIllegalArgumentException() {
        Component2Permission component2Permission = new Component2Permission();
        component2Permission.setId(testId(7));
        component2Permission.setComponentId(testId(7));
        component2Permission.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.save(component2Permission, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        Component2Permission found = component2PermissionUseCase.findById(testId(1), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(1));
        assertThat(found.getComponentId()).isEqualTo(testId(1));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void findById_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            component2PermissionUseCase.findById(nonExistentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findById(testId, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findById(testId, "")
        );
    }

    @Test
    @DisplayName("Find By Property Id - Should Return Ok")
    void findByComponentId_ShouldReturnOk() {
        Component2Permission found = component2PermissionUseCase.findByComponentId(testId(1), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(1));
        assertThat(found.getComponentId()).isEqualTo(testId(1));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3));
    }

    @Test
    @DisplayName("Find By Property Id - Null Id - Should Throw IllegalArgumentException")
    void findByComponentId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByComponentId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void findByComponentId_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            component2PermissionUseCase.findByComponentId(nonExistentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByComponentId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByComponentId(testId, null)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByComponentId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByComponentId(testId, "")
        );
    }

    @Test
    @DisplayName("Add Permission To Property - Should Return Ok")
    void addPermissionToComponent_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(4);

        Component2Permission beforeAdd = component2PermissionUseCase.findById(propertyId, TENANT_ID);
        assertThat(beforeAdd).isNotNull();
        assertThat(beforeAdd.getChildrenIds()).doesNotContain(permissionId);
        Component2Permission updated = component2PermissionUseCase.addPermissionToComponent(propertyId, permissionId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getId()).isEqualTo(propertyId);
        assertThat(updated.getChildrenIds()).contains(permissionId);
    }

    @Test
    @DisplayName("Add Permission To Property - Null Id - Should Throw IllegalArgumentException")
    void addPermissionToComponent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.addPermissionToComponent(null, permissionId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Permission To Property - Null Permission Id - Should Throw IllegalArgumentException")
    void addPermissionToProperty_NullPermissionId_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.addPermissionToComponent(propertyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Permission To Property - Non-Existent Property Id - Should Throw ResourceNotFoundBusinessException")
    void addPermissionToProperty_NonExistentComponentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId permissionId = testId(4);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2PermissionUseCase.addPermissionToComponent(nonExistentPropertyId, permissionId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Permission To Property - Null Db Name - Should Throw IllegalArgumentException")
    void addPermissionToComponent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2PermissionUseCase.addPermissionToComponent(propertyId, permissionId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Permission To Property - Blank Db Name - Should Throw IllegalArgumentException")
    void addPermissionToComponent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2PermissionUseCase.addPermissionToComponent(propertyId, permissionId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Permission From Property - Should Return Ok")
    void removePermissionFromComponent_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(2);

        Component2Permission beforeRemove = component2PermissionUseCase.findById(propertyId, TENANT_ID);
        assertThat(beforeRemove).isNotNull();
        assertThat(beforeRemove.getChildrenIds()).contains(permissionId);

        Component2Permission updated = component2PermissionUseCase.removePermissionFromComponent(propertyId, permissionId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getId()).isEqualTo(propertyId);
        assertThat(updated.getChildrenIds()).doesNotContain(permissionId);
    }

    @Test
    @DisplayName("Remove Permission From Property - Null Id - Should Throw IllegalArgumentException")
    void removePermissionFromComponent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.removePermissionFromComponent(null, permissionId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Permission From Property - Null Permission Id - Should Throw IllegalArgumentException")
    void removePermissionFromProperty_NullPermissionId_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.removePermissionFromComponent(propertyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Permission From Property - Non-Existent Property Id - Should Throw ResourceNotFoundBusinessException")
    void removePermissionFromProperty_NonExistentComponentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            component2PermissionUseCase.removePermissionFromComponent(nonExistentPropertyId, permissionId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Permission From Property - Null Db Name - Should Throw IllegalArgumentException")
    void removePermissionFromComponent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.removePermissionFromComponent(propertyId, permissionId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Permission From Property - Blank Db Name - Should Throw IllegalArgumentException")
    void removePermissionFromComponent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.removePermissionFromComponent(propertyId, permissionId, "", CURRENT_USER)
        );
    }


    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId idToDelete = testId(1);
        Component2Permission toDelete = component2PermissionUseCase.findById(idToDelete, TENANT_ID);

        component2PermissionUseCase.deleteById(idToDelete, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            component2PermissionUseCase.findById(idToDelete, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            component2PermissionUseCase.deleteById(nonExistentId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId idToDelete = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.deleteById(idToDelete, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId idToDelete = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.deleteById(idToDelete, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should Return All Permissions")
    void findAll_ShouldReturnAllPermissions() {
        List<Component2Permission> allPermissions = component2PermissionUseCase.findAll(TENANT_ID);

        assertThat(allPermissions).isNotNull();
        assertThat(allPermissions).hasSize(3);
        assertThat(allPermissions.stream().map(Component2Permission::getId)).containsExactlyInAnyOrder(testId(1), testId(2), testId(3));
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Should Return Ok")
    void findByChildId_ShouldReturnOk() {
        ObjectId childId = testId(2);
        List<Component2Permission> found = component2PermissionUseCase.findByChildId(childId, TENANT_ID);

        assertThat(found).hasSize(2);
        assertThat(found.stream().map(Component2Permission::getId)).containsExactlyInAnyOrder(testId(1), testId(3));
    }

    @Test
    @DisplayName("Find By Child Id - Null Child Id - Should Throw IllegalArgumentException")
    void findByChildId_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByChildId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Non-Existent Child Id - Should Return Empty List")
    void findByChildId_NonExistentChildId_ShouldReturnEmptyList() {
        ObjectId nonExistentChildId = testId(999);
        List<Component2Permission> found = component2PermissionUseCase.findByChildId(nonExistentChildId, TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Find By Child Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByChildId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByChildId(childId, null)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByChildId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            component2PermissionUseCase.findByChildId(childId, "")
        );
    }
}
