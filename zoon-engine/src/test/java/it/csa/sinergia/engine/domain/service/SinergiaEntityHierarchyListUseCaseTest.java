package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityHierarchyListUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityHierarchyListToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityHierarchyListDocument;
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
class SinergiaEntityHierarchyListUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityHierarchy";

    @Autowired
    private MongoDbOutputPort<SinergiaEntityHierarchyListDocument> mongoDbOutputPort;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    @Autowired
    private SinergiaEntityHierarchyListToDocumentMapper sinergiaEntityHierarchyListToDocumentMapper;

    @BeforeEach
    void setup() {

        SinergiaEntityHierarchyListDocument document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(0));
        document.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(1));
        document.setChildrenIds(List.of(testId(2), testId(3)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(2));
        document.setChildrenIds(List.of(testId(3)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(3));
        document.setChildrenIds(List.of(testId(4)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createSinergiaEntityHierarchyList_ShouldReturnOk() {
        SinergiaEntityHierarchyListDocument document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(5));
        document.setChildrenIds(List.of(testId(6), testId(7)));

        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.save(sinergiaEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document), "tenantId", COLLECTION_NAME);

        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getEntityId()).isEqualTo(testId(5));
        assertThat(sinergiaEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(6), testId(7));
    }

    @Test
    @DisplayName("Find By ID - Should Return Ok")
    void findById_ShouldReturnOk() {
        SinergiaEntityHierarchyListDocument document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(5));
        document.setChildrenIds(List.of(testId(6), testId(7)));

        SinergiaEntityHierarchyList saved = sinergiaEntityHierarchyListUseCase.save(sinergiaEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document), "tenantId", COLLECTION_NAME);
        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findById(saved.getId(), "tenantId");

        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getEntityId()).isEqualTo(testId(5));
    }

    @Test
    @DisplayName("Find By ID - Null ID - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void findById_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findById(nonExistentId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Entity ID - Should Return Ok")
    void findByEntityId_ShouldReturnOk() {
        SinergiaEntityHierarchyListDocument document = new SinergiaEntityHierarchyListDocument();
        document.setEntityId(testId(6));
        document.setChildrenIds(List.of(testId(6), testId(7)));
        sinergiaEntityHierarchyListUseCase.save(sinergiaEntityHierarchyListToDocumentMapper.outputObj2DomainObj(document), "tenantId", COLLECTION_NAME);

        ObjectId entityId = testId(6);
        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, "tenantId");

        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getEntityId()).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Find By Entity ID - Null Entity ID - Should Throw IllegalArgumentException")
    void findByEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Entity ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void findByEntityId_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentEntityId = testId(99);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(nonExistentEntityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Add Child - Should Return Ok")
    void addChild_ShouldReturnOk() {
        ObjectId id = testId(3);
        ObjectId childId = testId(5);

        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(id, "tenantId");
        SinergiaEntityHierarchyList updatedHierarchy = sinergiaEntityHierarchyListUseCase.addChild(sinergiaEntityHierarchyList.getId(), childId, "tenantId", "currentUser");

        assertThat(updatedHierarchy).isNotNull();
        assertThat(updatedHierarchy.getChildrenIds()).contains(childId);
    }

    @Test
    @DisplayName("Add Child - Null ID - Should Throw IllegalArgumentException")
    void addChild_NullIdOrChildId_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(5);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.addChild(null, childId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Child - Null Child ID - Should Throw IllegalArgumentException")
    void addChild_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.addChild(id, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Child - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void addChild_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        ObjectId childId = testId(5);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.addChild(nonExistentId, childId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Child - Should Return Ok")
    void removeChild_ShouldReturnOk() {
        ObjectId id = testId(0);
        ObjectId childId = testId(1);

        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(id, "tenantId");
        SinergiaEntityHierarchyList updatedHierarchy = sinergiaEntityHierarchyListUseCase.removeChild(sinergiaEntityHierarchyList.getId(), childId, "tenantId", "currentUser");

        assertThat(updatedHierarchy).isNotNull();
        assertThat(updatedHierarchy.getChildrenIds()).doesNotContain(childId);
    }

    @Test
    @DisplayName("Remove Child - Null ID - Should Throw IllegalArgumentException")
    void removeChild_NullIdOrChildId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.removeChild(null, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Child - Null Child ID - Should Throw IllegalArgumentException")
    void removeChild_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.removeChild(id, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Child - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void removeChild_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        ObjectId childId = testId(1);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.removeChild(nonExistentId, childId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Entity ID - Should Return Ok")
    void updateEntityId_ShouldReturnOk() {
        ObjectId id = testId(0);
        ObjectId newEntityId = testId(5);

        SinergiaEntityHierarchyList found = sinergiaEntityHierarchyListUseCase.findByEntityId(id, "tenantId");
        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.updateEntityId(found.getId(), newEntityId, "tenantId", "currentUser");

        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getEntityId()).isEqualTo(newEntityId);
    }

    @Test
    @DisplayName("Update Entity ID - Null ID - Should Throw IllegalArgumentException")
    void updateEntityId_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId newId = testId(5);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.updateEntityId(null, newId, "tenantId", "currentUser")
        );

    }

    @Test
    @DisplayName("Update Entity ID - Null New Entity ID - Should Throw IllegalArgumentException")
    void updateEntityId_NullNewEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.updateEntityId(testId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Entity ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void updateEntityId_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        ObjectId newEntityId = testId(5);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.updateEntityId(nonExistentId, newEntityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Find By Child ID - Should Return Ok")
    void findByChildId_ShouldReturnOk() {
        ObjectId childId = testId(2);
        List<SinergiaEntityHierarchyList> sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByChildId(childId, "tenantId");

        assertThat(sinergiaEntityHierarchyList).hasSize(2);
        for (SinergiaEntityHierarchyList hierarchy : sinergiaEntityHierarchyList) {
            assertThat(hierarchy.getChildrenIds()).contains(childId);
        }
    }

    @Test
    @DisplayName("Find By Child ID - Null Child ID - Should Throw IllegalArgumentException")
    void findByChildId_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByChildId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Child ID - Not Exist - Should Return Ok")
    void findByChildId_NotExist_ShouldReturnOk() {
        ObjectId nonExistentChildId = testId(99);
        List<SinergiaEntityHierarchyList> hierarchyListUseCaseByChildId = sinergiaEntityHierarchyListUseCase.findByChildId(nonExistentChildId, "tenantId");
        assertThat(hierarchyListUseCaseByChildId).isEmpty();
    }

    @Test
    @DisplayName("Delete By ID - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId id = testId(2);
        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(id, "tenantId");

        sinergiaEntityHierarchyListUseCase.deleteById(sinergiaEntityHierarchyList.getId(), "tenantId", "currentUser");

        ObjectId hierarchyListId = sinergiaEntityHierarchyList.getId();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findById(hierarchyListId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete By ID - Null ID - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityHierarchyListUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.deleteById(nonExistentId, "tenantId", "currentUser")
        );
    }
}
