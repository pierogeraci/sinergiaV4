package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleHierarchyListUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleHierarchyList;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleHierarchyListDocument;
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
class SinergiaApplicationRoleHierarchyListUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaApplicationRoleHierarchy";

    @Autowired
    private MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> mongoDbOutputPort;

    @Autowired
    private SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {
        SinergiaApplicationRoleHierarchyListDocument document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(0));
        document.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(1));
        document.setChildrenIds((List.of(testId(2), testId(3), testId(4), testId(5))));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(2));
        document.setChildrenIds(List.of());
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(3));
        document.setChildrenIds(List.of(testId(4), testId(5)));
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(4));
        document.setChildrenIds(List.of());
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

        document = new SinergiaApplicationRoleHierarchyListDocument();
        document.setApplicationRoleId(testId(5));
        document.setChildrenIds(List.of());
        mongoDbOutputPort.save(document, "tenantId", COLLECTION_NAME);

    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        SinergiaApplicationRoleHierarchyList created = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser");

        assertThat(created).isNotNull();
        assertThat(created.getApplicationRoleId()).isEqualTo(testId(6));
        assertThat(created.getChildrenIds()).containsExactlyInAnyOrder(testId(7), testId(8));
    }

    @Test
    @DisplayName("Create - Empty ChildrenIds - Should Return Ok")
    void createSinergiaApplicationRoleHierarchyList_EmptyChildrenIds_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of());

        SinergiaApplicationRoleHierarchyList created = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser");

        assertThat(created).isNotNull();
        assertThat(created.getApplicationRoleId()).isEqualTo(testId(6));
        assertThat(created.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should Return Ok")
    void createSinergiaApplicationRoleHierarchyList_NullChildrenIds_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(null);

        SinergiaApplicationRoleHierarchyList created = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser");

        assertThat(created).isNotNull();
        assertThat(created.getApplicationRoleId()).isEqualTo(testId(6));
        assertThat(created.getChildrenIds()).isNull();
    }

    @Test
    @DisplayName("Create - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void createSinergiaApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(null);
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Null SinergiaApplicationRoleHierarchyList - Should Throw IllegalArgumentException")
    void createSinergiaApplicationRoleHierarchyList_NullSinergiaApplicationRoleHierarchyList_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(null, "tenantId", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, null, COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findByIdSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        SinergiaApplicationRoleHierarchyList insertedSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser");
        SinergiaApplicationRoleHierarchyList foundSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findById(insertedSinergiaEntityHierarchyList.getId(), "tenantId");

        assertThat(foundSinergiaEntityHierarchyList).isNotNull();
        assertThat(foundSinergiaEntityHierarchyList.getId()).isEqualTo(insertedSinergiaEntityHierarchyList.getId());
        assertThat(foundSinergiaEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(6));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findByIdSinergiaApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdSinergiaApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Should Return Ok")
    void findByApplicationRoleIdSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList foundSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");

        assertThat(foundSinergiaEntityHierarchyList).isNotNull();
        assertThat(foundSinergiaEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(foundSinergiaEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find By Application Role Id - Null Id - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdSinergiaApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findByApplicationRoleIdSinergiaApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, "")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, null)
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Should Return Ok")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId newApplicationRoleId = testId(6);

        SinergiaApplicationRoleHierarchyList updatedSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyList.getId(), newApplicationRoleId, "tenantId", "currentUser");

        assertThat(updatedSinergiaEntityHierarchyList).isNotNull();
        assertThat(updatedSinergiaEntityHierarchyList.getApplicationRoleId()).isEqualTo(newApplicationRoleId);
        assertThat(updatedSinergiaEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Update Application Role Id - Null Id - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(null, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Null New Application Role Id - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_NullNewApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(notExistingId, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Blank Db Name - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, newApplicationRoleId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Null Db Name - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, newApplicationRoleId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteByIdSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        ObjectId insertedSinergiaEntityHierarchyListId = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser").getId();
        zoonApplicationRoleHierarchyListUseCase.deleteById(insertedSinergiaEntityHierarchyListId, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(insertedSinergiaEntityHierarchyListId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteByIdSinergiaApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteByIdSinergiaApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteByIdSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteByIdSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Should Return Ok")
    void addChildrenSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId id = testId(9);

        SinergiaApplicationRoleHierarchyList updatedSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyList.getId(), id, "tenantId", "currentUser");

        assertThat(updatedSinergiaEntityHierarchyList).isNotNull();
        assertThat(updatedSinergiaEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(updatedSinergiaEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5), id);
    }

    @Test
    @DisplayName("Add Children - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void addChildrenSinergiaApplicationRoleHierarchyList_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(null, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Null Child Id - Should Throw IllegalArgumentException")
    void addChildrenSinergiaApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Not Existing ApplicationRole Id - Should Throw ResourceNotFoundBusinessException")
    void addChildrenSinergiaApplicationRoleHierarchyList_NotExistingApplicationRoleId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(9);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(notExistingId, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Blank Db Name - Should Throw IllegalArgumentException")
    void addChildrenSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Null Db Name - Should Throw IllegalArgumentException")
    void addChildrenSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Should Return Ok")
    void removeChildrenSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId id = testId(2);

        SinergiaApplicationRoleHierarchyList updatedSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyList.getId(), id, "tenantId", "currentUser");

        assertThat(updatedSinergiaEntityHierarchyList).isNotNull();
        assertThat(updatedSinergiaEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(updatedSinergiaEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Remove Children - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void removeChildrenSinergiaApplicationRoleHierarchyList_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(null, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Null Child Id - Should Throw IllegalArgumentException")
    void removeChildrenSinergiaApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Not Existing ApplicationRole Id - Should Throw ResourceNotFoundBusinessException")
    void removeChildrenSinergiaApplicationRoleHierarchyList_NotExistingApplicationRoleId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(2);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(notExistingId, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Blank Db Name - Should Throw IllegalArgumentException")
    void removeChildrenSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Null Db Name - Should Throw IllegalArgumentException")
    void removeChildrenSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Should Return Ok")
    void findByChildIdSinergiaApplicationRoleHierarchyList_ShouldReturnOk() {
        ObjectId childId = testId(2);
        List<SinergiaApplicationRoleHierarchyList> foundSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "tenantId");

        assertThat(foundSinergiaEntityHierarchyList).isNotNull();
        for (SinergiaApplicationRoleHierarchyList hierarchyList : foundSinergiaEntityHierarchyList) {
            assertThat(hierarchyList.getChildrenIds()).contains(childId);
        }
    }

    @Test
    @DisplayName("Find By Child Id - Null Child Id - Should Throw IllegalArgumentException")
    void findByChildIdSinergiaApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Not Existing Child Id - Should Return Empty List")
    void findByChildIdSinergiaApplicationRoleHierarchyList_NotExistingChildId_ShouldReturnEmptyList() {
        ObjectId childId = testId(999);
        List<SinergiaApplicationRoleHierarchyList> foundSinergiaEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "tenantId");

        assertThat(foundSinergiaEntityHierarchyList).isEmpty();
    }

    @Test
    @DisplayName("Find By Child Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByChildIdSinergiaApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByChildIdSinergiaApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, null)
        );
    }



}
