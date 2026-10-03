package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Layout2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Layout2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Layout2EntityDocument;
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
class SinergiaLayout2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Layout2Entity";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Layout2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Layout2EntityUseCase layout2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Layout2EntityDocument layout2EntityDocument = new Layout2EntityDocument();
        layout2EntityDocument.setLayoutId(testId(0));
        layout2EntityDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(layout2EntityDocument, "tenantId", COLLECTION_NAME);

        layout2EntityDocument = new Layout2EntityDocument();
        layout2EntityDocument.setLayoutId(testId(1));
        layout2EntityDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(layout2EntityDocument, "tenantId", COLLECTION_NAME);

        layout2EntityDocument = new Layout2EntityDocument();
        layout2EntityDocument.setLayoutId(testId(2));
        layout2EntityDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(layout2EntityDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Layout2Entity")
    void create_ShouldCreateANewRelation() {
        Layout2Entity newLayout2Entity = new Layout2Entity();
        newLayout2Entity.setLayoutId(testId(3));
        newLayout2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Layout2Entity created = layout2EntityUseCase.create(newLayout2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getLayoutId()).isEqualTo(newLayout2Entity.getLayoutId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newLayout2Entity.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Layout2Entity - Should throw IllegalArgumentException")
    void create_NullLayout2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Layout2Entity newLayout2Entity = new Layout2Entity();
        newLayout2Entity.setLayoutId(testId(4));
        newLayout2Entity.setChildrenIds(null);

        Layout2Entity created = layout2EntityUseCase.create(newLayout2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getLayoutId()).isEqualTo(newLayout2Entity.getLayoutId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Layout2Entity newLayout2Entity = new Layout2Entity();
        newLayout2Entity.setLayoutId(testId(5));
        newLayout2Entity.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.create(newLayout2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Layout2Entity newLayout2Entity = new Layout2Entity();
        newLayout2Entity.setLayoutId(testId(6));
        newLayout2Entity.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.create(newLayout2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Layout2Entity")
    void update_ShouldUpdateExistingRelation() {
        ObjectId layoutId = testId(0);
        Layout2Entity existingLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);
        existingLayout2Entity.setLayoutId(testId(99));

        Layout2Entity updated = layout2EntityUseCase.update(existingLayout2Entity, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getLayoutId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingLayout2Entity.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingLayout2Entity.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Layout2Entity - Should throw IllegalArgumentException")
    void update_NullLayout2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Layout2Entity Id - Should throw IllegalArgumentException")
    void update_NullLayout2EntityId_ShouldThrowIllegalArgumentException() {
        Layout2Entity layout2Entity = new Layout2Entity();
        layout2Entity.setLayoutId(testId(7));
        layout2Entity.setChildrenIds(List.of(testId(12), testId(13)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.update(layout2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Layout2Entity - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingLayout2Entity_ShouldThrowResourceNotFoundBusinessException() {
        Layout2Entity layout2Entity = new Layout2Entity();
        layout2Entity.setId(testId(999)); // Non-existing Id
        layout2Entity.setLayoutId(testId(8));
        layout2Entity.setChildrenIds(List.of(testId(14), testId(15)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.update(layout2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Layout2Entity layout2Entity = new Layout2Entity();
        layout2Entity.setId(testId(1));
        layout2Entity.setLayoutId(testId(9));
        layout2Entity.setChildrenIds(List.of(testId(16), testId(17)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.update(layout2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Layout2Entity layout2Entity = new Layout2Entity();
        layout2Entity.setId(testId(1));
        layout2Entity.setLayoutId(testId(10));
        layout2Entity.setChildrenIds(List.of(testId(18), testId(19)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.update(layout2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Layout2Entity")
    void findById_ShouldReturnExistingLayout2Entity() {
        ObjectId layoutId = testId(1);
        Layout2Entity foundLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        ObjectId relationId = foundLayout2Entity.getId();

        Layout2Entity layout2Entity = layout2EntityUseCase.findById(relationId, TENANT_ID);

        assertThat(layout2Entity).isNotNull();
        assertThat(layout2Entity.getLayoutId()).isEqualTo(layoutId);
        assertThat(layout2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findById(layoutId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findById(layoutId, "")
        );
    }

    @Test
    @DisplayName("Find by Layout Id - Should return existing Layout2Entity")
    void findByLayoutId_ShouldReturnExistingLayout2Entity() {
        ObjectId layoutId = testId(1);
        Layout2Entity foundLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        assertThat(foundLayout2Entity).isNotNull();
        assertThat(foundLayout2Entity.getLayoutId()).isEqualTo(layoutId);
        assertThat(foundLayout2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Layout Id - Null Id - Should throw IllegalArgumentException")
    void findByLayoutId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findByLayoutId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Layout Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByLayoutId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.findByLayoutId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Layout Id - Null Db Name - Should throw IllegalArgumentException")
    void findByLayoutId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findByLayoutId(layoutId, null)
        );
    }

    @Test
    @DisplayName("Find by Layout Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByLayoutId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findByLayoutId(layoutId, "")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should delete existing Layout2Entity")
    void deleteById_ShouldDeleteExistingLayout2Entity() {
        ObjectId layoutId = testId(1);
        Layout2Entity existingLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        layout2EntityUseCase.deleteById(existingLayout2Entity.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);
        Layout2Entity existingLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        ObjectId relationId = existingLayout2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);
        Layout2Entity existingLayout2Entity = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        ObjectId relationId = existingLayout2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Layout - Should add child to existing Layout2Entity")
    void addChildToLayout_ShouldAddChildToExistingLayout2Entity() {
        ObjectId layoutId = testId(0);
        ObjectId childId = testId(3);

        Layout2Entity relation = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        Layout2Entity updatedLayout = layout2EntityUseCase.addChildToLayout(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedLayout).isNotNull();
        assertThat(updatedLayout.getLayoutId()).isEqualTo(layoutId);
        assertThat(updatedLayout.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Layout - Null Id - Should throw IllegalArgumentException")
    void addChildToLayout_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.addChildToLayout(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Layout - Null Child Id - Should throw IllegalArgumentException")
    void addChildToLayout_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.addChildToLayout(layoutId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Layout - Not Existing Layout - Should throw ResourceNotFoundBusinessException")
    void addChildToLayout_NotExistingLayout_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingLayoutId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.addChildToLayout(nonExistingLayoutId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Layout - Null Db Name - Should throw IllegalArgumentException")
    void addChildToLayout_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.addChildToLayout(layoutId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Layout - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToLayout_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.addChildToLayout(layoutId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Layout - Should remove child from existing Layout2Entity")
    void removeChildFromLayout_ShouldRemoveChildFromExistingLayout2Entity() {
        ObjectId layoutId = testId(1);
        ObjectId childId = testId(2);

        Layout2Entity relation = layout2EntityUseCase.findByLayoutId(layoutId, TENANT_ID);

        Layout2Entity updatedLayout = layout2EntityUseCase.removeChildFromLayout(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedLayout).isNotNull();
        assertThat(updatedLayout.getLayoutId()).isEqualTo(layoutId);
        assertThat(updatedLayout.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Layout - Null Id - Should throw IllegalArgumentException")
    void removeChildFromLayout_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.removeChildFromLayout(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Layout - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromLayout_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.removeChildFromLayout(layoutId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Layout - Not Existing Layout - Should throw ResourceNotFoundBusinessException")
    void removeChildFromLayout_NotExistingLayout_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingLayoutId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                layout2EntityUseCase.removeChildFromLayout(nonExistingLayoutId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Layout - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromLayout_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.removeChildFromLayout(layoutId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Layout - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromLayout_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.removeChildFromLayout(layoutId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Layout2Entity relations")
    void findAll_ShouldReturnAllLayout2EntityRelations() {
        List<Layout2Entity> allRelations = layout2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getLayoutId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getLayoutId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getLayoutId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Layout2Entity> allRelations = layout2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                layout2EntityUseCase.findAll("")
        );
    }
}
