package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Content2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Content2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Content2EntityDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaContent2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Content2Entity";
    private static final String TENANT_ID = "tenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbOutputPort<Content2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Content2EntityUseCase content2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Content2EntityDocument content2EntityDocument = new Content2EntityDocument();
        content2EntityDocument.setContentId(testId(0));
        content2EntityDocument.setReferenceId(testId(9));
        content2EntityDocument.setChildrenIds(new ArrayList<>(List.of(testId(1), testId(2))));
        mongoDbOutputPort.save(content2EntityDocument, "tenantId", COLLECTION_NAME);

        content2EntityDocument = new Content2EntityDocument();
        content2EntityDocument.setContentId(testId(1));
        content2EntityDocument.setReferenceId(testId(8));
        content2EntityDocument.setChildrenIds(new ArrayList<>(List.of(testId(1), testId(2), testId(3), testId(4))));
        mongoDbOutputPort.save(content2EntityDocument, "tenantId", COLLECTION_NAME);

        content2EntityDocument = new Content2EntityDocument();
        content2EntityDocument.setContentId(testId(2));
        content2EntityDocument.setReferenceId(testId(9));
        content2EntityDocument.setChildrenIds(new ArrayList<>(List.of(testId(1), testId(3), testId(4), testId(5))));
        mongoDbOutputPort.save(content2EntityDocument, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void cleanup() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new Content2Entity")
    void create_ShouldCreateANewRelation() {
        Content2Entity newContent2Entity = new Content2Entity();
        newContent2Entity.setContentId(testId(3));
        newContent2Entity.setChildrenIds(new ArrayList<>(List.of(testId(6), testId(7))));

        Content2Entity created = content2EntityUseCase.create(newContent2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getContentId()).isEqualTo(newContent2Entity.getContentId());
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrderElementsOf(newContent2Entity.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Content2Entity - Should throw IllegalArgumentException")
    void create_NullContent2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should initialize to empty list")
    void create_NullChildrenIds_ShouldInitializeToEmptyList() {
        Content2Entity newContent2Entity = new Content2Entity();
        newContent2Entity.setContentId(testId(4));
        newContent2Entity.setChildrenIds(null);

        Content2Entity created = content2EntityUseCase.create(newContent2Entity, TENANT_ID, CURRENT_USER);

        assertThat(created).isNotNull();
        assertThat(created.getContentId()).isEqualTo(newContent2Entity.getContentId());
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        Content2Entity newContent2Entity = new Content2Entity();
        newContent2Entity.setContentId(testId(5));
        newContent2Entity.setChildrenIds(new ArrayList<>(List.of(testId(8), testId(9))));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.create(newContent2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        Content2Entity newContent2Entity = new Content2Entity();
        newContent2Entity.setContentId(testId(6));
        newContent2Entity.setChildrenIds(new ArrayList<>(List.of(testId(10), testId(11))));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.create(newContent2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should update an existing Content2Entity")
    void update_ShouldUpdateExistingRelation() {
        ObjectId contentId = testId(0);
        Content2Entity existingContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);
        existingContent2Entity.setContentId(testId(99));

        Content2Entity updated = content2EntityUseCase.update(existingContent2Entity, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getContentId()).isEqualTo(testId(99));
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrderElementsOf(existingContent2Entity.getChildrenIds());
        assertThat(updated.getId()).isEqualTo(existingContent2Entity.getId());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class,
                () -> content2EntityUseCase.findByContentId(contentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Null Content2Entity - Should throw IllegalArgumentException")
    void update_NullContent2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Content2Entity Id - Should throw IllegalArgumentException")
    void update_NullContent2EntityId_ShouldThrowIllegalArgumentException() {
        Content2Entity content2Entity = new Content2Entity();
        content2Entity.setContentId(testId(7));
        content2Entity.setChildrenIds(new ArrayList<>(List.of(testId(12), testId(13))));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.update(content2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Content2Entity - Should throw ResourceNotFoundBusinessException")
    void update_NotExistingContent2Entity_ShouldThrowResourceNotFoundBusinessException() {
        Content2Entity content2Entity = new Content2Entity();
        content2Entity.setId(testId(999)); // Non-existing Id
        content2Entity.setContentId(testId(8));
        content2Entity.setChildrenIds(new ArrayList<>(List.of(testId(14), testId(15))));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.update(content2Entity, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        Content2Entity content2Entity = new Content2Entity();
        content2Entity.setId(testId(1));
        content2Entity.setContentId(testId(9));
        content2Entity.setChildrenIds(new ArrayList<>(List.of(testId(16), testId(17))));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.update(content2Entity, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        Content2Entity content2Entity = new Content2Entity();
        content2Entity.setId(testId(1));
        content2Entity.setContentId(testId(10));
        content2Entity.setChildrenIds(new ArrayList<>(List.of(testId(18), testId(19))));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.update(content2Entity, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find by Id - Should return existing Content2Entity")
    void findById_ShouldReturnExistingContent2Entity() {
        ObjectId contentId = testId(1);
        Content2Entity foundContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        ObjectId relationId = foundContent2Entity.getId();

        Content2Entity content2Entity = content2EntityUseCase.findById(relationId, TENANT_ID);

        assertThat(content2Entity).isNotNull();
        assertThat(content2Entity.getContentId()).isEqualTo(contentId);
        assertThat(content2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.findById(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findById(contentId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findById(contentId, "")
        );
    }

    @Test
    @DisplayName("Find by Content Id - Should return existing Content2Entity")
    void findByContentId_ShouldReturnExistingContent2Entity() {
        ObjectId contentId = testId(1);
        Content2Entity foundContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        assertThat(foundContent2Entity).isNotNull();
        assertThat(foundContent2Entity.getContentId()).isEqualTo(contentId);
        assertThat(foundContent2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Content Id - Null Id - Should throw IllegalArgumentException")
    void findByContentId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByContentId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Content Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void findByContentId_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.findByContentId(nonExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Content Id - Null Db Name - Should throw IllegalArgumentException")
    void findByContentId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByContentId(contentId, null)
        );
    }

    @Test
    @DisplayName("Find by Content Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByContentId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByContentId(contentId, "")
        );
    }

    @Test
    @DisplayName("Find By Reference Id - Should return existing Content2Entity list")
    void findByReferenceId_ShouldReturnExistingContent2EntityList() {
        ObjectId referenceId = testId(9);
        List<Content2Entity> foundContent2Entities = content2EntityUseCase.findByReferenceId(referenceId, TENANT_ID);

        assertThat(foundContent2Entities).isNotNull();
        assertThat(foundContent2Entities).hasSize(2);

        Content2Entity first = foundContent2Entities.get(0);
        Content2Entity second = foundContent2Entities.get(1);

        assertThat(first.getReferenceId()).isEqualTo(referenceId);
        assertThat(second.getReferenceId()).isEqualTo(referenceId);
    }

    @Test
    @DisplayName("Find by Reference Id - Null Id - Should throw IllegalArgumentException")
    void findByReferenceId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByReferenceId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find by Reference Id - Not Existing Id - Should Return Empty List")
    void findByReferenceId_NotExistingId_ShouldReturnEmptyList() {
        ObjectId nonExistingId = testId(999);

        List<Content2Entity> foundContent2Entities = content2EntityUseCase.findByReferenceId(nonExistingId, TENANT_ID);

        assertThat(foundContent2Entities).isNotNull();
        assertThat(foundContent2Entities).isEmpty();
    }

    @Test
    @DisplayName("Find by Reference Id - Null Db Name - Should throw IllegalArgumentException")
    void findByReferenceId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId referenceId = testId(9);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByReferenceId(referenceId, null)
        );
    }

    @Test
    @DisplayName("Find by Reference Id - Blank Db Name - Should throw IllegalArgumentException")
    void findByReferenceId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId referenceId = testId(9);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findByReferenceId(referenceId, "")
        );
    }


    @Test
    @DisplayName("Delete by Id - Should delete existing Content2Entity")
    void deleteById_ShouldDeleteExistingContent2Entity() {
        ObjectId contentId = testId(1);
        Content2Entity existingContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        content2EntityUseCase.deleteById(existingContent2Entity.getId(), TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.findByContentId(contentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);
        Content2Entity existingContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        ObjectId relationId = existingContent2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.deleteById(relationId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(2);
        Content2Entity existingContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        ObjectId relationId = existingContent2Entity.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.deleteById(relationId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Content - Should add child to existing Content2Entity")
    void addChildToContent_ShouldAddChildToExistingContent2Entity() {
        ObjectId contentId = testId(0);
        ObjectId childId = testId(3);

        Content2Entity relation = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        Content2Entity updatedContent = content2EntityUseCase.addChildToContent(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedContent).isNotNull();
        assertThat(updatedContent.getContentId()).isEqualTo(contentId);
        assertThat(updatedContent.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), childId);
    }

    @Test
    @DisplayName("Add Child to Content - Null Id - Should throw IllegalArgumentException")
    void addChildToContent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.addChildToContent(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Content - Null Child Id - Should throw IllegalArgumentException")
    void addChildToContent_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.addChildToContent(contentId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Content - Not Existing Content - Should throw ResourceNotFoundBusinessException")
    void addChildToContent_NotExistingContent_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingContentId = testId(999);
        ObjectId childId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.addChildToContent(nonExistingContentId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Content - Null Db Name - Should throw IllegalArgumentException")
    void addChildToContent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.addChildToContent(contentId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Child to Content - Blank Db Name - Should throw IllegalArgumentException")
    void addChildToContent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(0);
        ObjectId childId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.addChildToContent(contentId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Content - Should remove child from existing Content2Entity")
    void removeChildFromContent_ShouldRemoveChildFromExistingContent2Entity() {
        ObjectId contentId = testId(1);
        ObjectId childId = testId(2);

        Content2Entity relation = content2EntityUseCase.findByContentId(contentId, TENANT_ID);

        Content2Entity updatedContent = content2EntityUseCase.removeChildFromContent(relation.getId(), childId, TENANT_ID, CURRENT_USER);

        assertThat(updatedContent).isNotNull();
        assertThat(updatedContent.getContentId()).isEqualTo(contentId);
        assertThat(updatedContent.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Child from Content - Null Id - Should throw IllegalArgumentException")
    void removeChildFromContent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.removeChildFromContent(null, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Content - Null Child Id - Should throw IllegalArgumentException")
    void removeChildFromContent_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.removeChildFromContent(contentId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Content - Not Existing Content - Should throw ResourceNotFoundBusinessException")
    void removeChildFromContent_NotExistingContent_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingContentId = testId(999);
        ObjectId childId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                content2EntityUseCase.removeChildFromContent(nonExistingContentId, childId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Content - Null Db Name - Should throw IllegalArgumentException")
    void removeChildFromContent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.removeChildFromContent(contentId, childId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Child from Content - Blank Db Name - Should throw IllegalArgumentException")
    void removeChildFromContent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(1);
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.removeChildFromContent(contentId, childId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should return all Content2Entity relations")
    void findAll_ShouldReturnAllContent2EntityRelations() {
        List<Content2Entity> allRelations = content2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).hasSize(3);

        assertThat(allRelations.get(0).getContentId()).isEqualTo(testId(0));
        assertThat(allRelations.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));

        assertThat(allRelations.get(1).getContentId()).isEqualTo(testId(1));
        assertThat(allRelations.get(1).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));

        assertThat(allRelations.get(2).getContentId()).isEqualTo(testId(2));
        assertThat(allRelations.get(2).getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find All - Empty Collection - Should return empty list")
    void findAll_EmptyCollection_ShouldReturnEmptyList() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);

        List<Content2Entity> allRelations = content2EntityUseCase.findAll(TENANT_ID);

        assertThat(allRelations).isEmpty();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                content2EntityUseCase.findAll("")
        );
    }
}
