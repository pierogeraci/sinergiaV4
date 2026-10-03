package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Permission2JobUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Permission2Job;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2JobDocument;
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
class SinergiaPermission2JobUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Permission2Job";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Permission2JobDocument> mongoDbOutputPort;
    @Autowired
    private Permission2JobUseCase permission2JobUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Permission2JobDocument permission2JobDocument = new Permission2JobDocument();
        permission2JobDocument.setPermissionId(testId(0));
        permission2JobDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(permission2JobDocument, "tenantId", COLLECTION_NAME);

        permission2JobDocument = new Permission2JobDocument();
        permission2JobDocument.setPermissionId(testId(1));
        permission2JobDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(permission2JobDocument, "tenantId", COLLECTION_NAME);

        permission2JobDocument = new Permission2JobDocument();
        permission2JobDocument.setPermissionId(testId(2));
        permission2JobDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(permission2JobDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Permission2Job")
    void create_ShouldCreateANewRelation() {
        Permission2Job newPermission2Job = new Permission2Job();
        newPermission2Job.setPermissionId(testId(3));
        newPermission2Job.setChildrenIds(List.of(testId(6), testId(7)));

        Permission2Job created = permission2JobUseCase.create(newPermission2Job, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPermissionId()).isEqualTo(newPermission2Job.getPermissionId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newPermission2Job.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Permission2Job - Should throw IllegalArgumentException")
    void create_NullPermission2Job_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Permission2Job newPermission2Job = new Permission2Job();
        newPermission2Job.setPermissionId(testId(4));
        newPermission2Job.setChildrenIds(null);

        Permission2Job created = permission2JobUseCase.create(newPermission2Job, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getPermissionId()).isEqualTo(newPermission2Job.getPermissionId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Permission2Job newPermission2Job = new Permission2Job();
        newPermission2Job.setPermissionId(testId(5));
        newPermission2Job.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.create(newPermission2Job, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Permission2Job newPermission2Job = new Permission2Job();
        newPermission2Job.setPermissionId(testId(6));
        newPermission2Job.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.create(newPermission2Job, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Permission2Job")
    void update_ShouldUpdateExistingRelation() {
        ObjectId permissionId = testId(0);
        Permission2Job existingPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);
        existingPermission2Job.setPermissionId(testId(99));

        Permission2Job updated = permission2JobUseCase.update(existingPermission2Job, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getPermissionId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingPermission2Job.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingPermission2Job.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Permission2Job - Should throw IllegalArgumentException")
    void update_NullPermission2Job_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Permission2Job Id - Should throw IllegalArgumentException")
    void update_NullPermission2JobId_ShouldThrowIllegalArgumentException() {
        Permission2Job permission2Job = new Permission2Job();
        permission2Job.setPermissionId(testId(7));
        permission2Job.setChildrenIds(List.of(testId(12), testId(13)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.update(permission2Job, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Permission2Job - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingPermission2Job_ShouldThrowResourceNotFoundBusinessException() {
        Permission2Job permission2Job = new Permission2Job();
        permission2Job.setId(testId(999)); // Non-existing Id
        permission2Job.setPermissionId(testId(8));
        permission2Job.setChildrenIds(List.of(testId(14), testId(15)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.update(permission2Job, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Permission2Job permission2Job = new Permission2Job();
        permission2Job.setId(testId(1));
        permission2Job.setPermissionId(testId(9));
        permission2Job.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.update(permission2Job, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Permission2Job permission2Job = new Permission2Job();
        permission2Job.setId(testId(1));
        permission2Job.setPermissionId(testId(10));
        permission2Job.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.update(permission2Job, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Permission2Job")
    void findById_ShouldReturnExistingPermission2Job() {
        ObjectId permissionId = testId(1);
        Permission2Job foundPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        ObjectId relationId = foundPermission2Job.getId();

        Permission2Job permission2Job = permission2JobUseCase.findById(relationId, TENANT_ID);

        assertThat(permission2Job).isNotNull();
        assertThat(permission2Job.getPermissionId()).isEqualTo(permissionId);
        assertThat(permission2Job.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findById(permissionId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findById(permissionId, "")
        );
    }

    @Test
    @DisplayName("Find by Permission Id - Should return existing Permission2Job")
    void findByPermissionId_ShouldReturnExistingPermission2Job() {
        ObjectId permissionId = testId(1);
        Permission2Job foundPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        assertThat(foundPermission2Job).isNotNull();
        assertThat(foundPermission2Job.getPermissionId()).isEqualTo(permissionId);
        assertThat(foundPermission2Job.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Permission Id - Null Id - Should throw IllegalArgumentException")
    void findByPermissionId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findByPermissionId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Permission Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByPermissionId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.findByPermissionId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Permission Id - Null Db Name - Should throw IllegalArgumentException")
    void findByPermissionId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findByPermissionId(permissionId, null)
        );
    }

    @Test
    @DisplayName("Find by Permission Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByPermissionId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findByPermissionId(permissionId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Permission2Job")
    void deleteById_ShouldDeleteExistingPermission2Job() {
        ObjectId permissionId = testId(1);
        Permission2Job existingPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        permission2JobUseCase.deleteById(existingPermission2Job.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);
        Permission2Job existingPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        ObjectId relationId = existingPermission2Job.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(2);
        Permission2Job existingPermission2Job = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        ObjectId relationId = existingPermission2Job.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Permission - Should add child to existing Permission2Job")
    void addChildToPermission_ShouldAddChildToExistingPermission2Job() {
        ObjectId permissionId = testId(0);
        ObjectId childId = testId(3);

        Permission2Job relation = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        Permission2Job updatedPermission = permission2JobUseCase.addChildToPermission(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getPermissionId()).isEqualTo(permissionId);
        assertThat(updatedPermission.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Permission - Null Id - Should throw IllegalArgumentException")
    void addChildToPermission_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.addChildToPermission(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Permission - Null Child Id - Should throw IllegalArgumentException")
    void addChildToPermission_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.addChildToPermission(permissionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Permission - Not Existing Permission - Should throw ResourceNotFoundBusinessException")
    void addChildToPermission_NotExistingPermission_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPermissionId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.addChildToPermission(nonExistingPermissionId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Permission - Null Db Name - Should throw IllegalArgumentException")
    void addChildToPermission_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.addChildToPermission(permissionId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Permission - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToPermission_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.addChildToPermission(permissionId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Permission - Should remove child from existing Permission2Job")
    void removeChildFromPermission_ShouldRemoveChildFromExistingPermission2Job() {
        ObjectId permissionId = testId(1);
        ObjectId childId = testId(2);

        Permission2Job relation = permission2JobUseCase.findByPermissionId(permissionId, TENANT_ID);

        Permission2Job updatedPermission = permission2JobUseCase.removeChildFromPermission(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getPermissionId()).isEqualTo(permissionId);
        assertThat(updatedPermission.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Permission - Null Id - Should throw IllegalArgumentException")
    void removeChildFromPermission_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.removeChildFromPermission(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Permission - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromPermission_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.removeChildFromPermission(permissionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Permission - Not Existing Permission - Should throw ResourceNotFoundBusinessException")
    void removeChildFromPermission_NotExistingPermission_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingPermissionId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2JobUseCase.removeChildFromPermission(nonExistingPermissionId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Permission - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromPermission_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.removeChildFromPermission(permissionId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Permission - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromPermission_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.removeChildFromPermission(permissionId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Permission2Job relations")
    void findAll_ShouldReturnAllPermission2JobRelations() {
        List<Permission2Job> allRelations = permission2JobUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getPermissionId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getPermissionId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getPermissionId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Permission2Job> allRelations = permission2JobUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                permission2JobUseCase.findAll("")
        );
    }
}
