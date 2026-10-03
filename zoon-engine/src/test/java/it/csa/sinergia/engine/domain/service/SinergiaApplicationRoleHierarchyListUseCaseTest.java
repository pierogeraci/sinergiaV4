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

    private static final String COLLECTION_NAME = "ZoonApplicationRoleHierarchy";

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
    void createZoonApplicationRoleHierarchyList_ShouldReturnOk() {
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
    void createZoonApplicationRoleHierarchyList_EmptyChildrenIds_ShouldReturnOk() {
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
    void createZoonApplicationRoleHierarchyList_NullChildrenIds_ShouldReturnOk() {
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
    void createZoonApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(null);
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Null ZoonApplicationRoleHierarchyList - Should Throw IllegalArgumentException")
    void createZoonApplicationRoleHierarchyList_NullZoonApplicationRoleHierarchyList_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(null, "tenantId", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "", COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, null, COLLECTION_NAME)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findByIdZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        SinergiaApplicationRoleHierarchyList insertedZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser");
        SinergiaApplicationRoleHierarchyList foundZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findById(insertedZoonEntityHierarchyList.getId(), "tenantId");

        assertThat(foundZoonEntityHierarchyList).isNotNull();
        assertThat(foundZoonEntityHierarchyList.getId()).isEqualTo(insertedZoonEntityHierarchyList.getId());
        assertThat(foundZoonEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(6));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findByIdZoonApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdZoonApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Should Return Ok")
    void findByApplicationRoleIdZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList foundZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");

        assertThat(foundZoonEntityHierarchyList).isNotNull();
        assertThat(foundZoonEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(foundZoonEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find By Application Role Id - Null Id - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdZoonApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findByApplicationRoleIdZoonApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, "")
        );
    }

    @Test
    @DisplayName("Find By Application Role Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByApplicationRoleIdZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(id, null)
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Should Return Ok")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId newApplicationRoleId = testId(6);

        SinergiaApplicationRoleHierarchyList updatedZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyList.getId(), newApplicationRoleId, "tenantId", "currentUser");

        assertThat(updatedZoonEntityHierarchyList).isNotNull();
        assertThat(updatedZoonEntityHierarchyList.getApplicationRoleId()).isEqualTo(newApplicationRoleId);
        assertThat(updatedZoonEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Update Application Role Id - Null Id - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(null, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Null New Application Role Id - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_NullNewApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(notExistingId, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Blank Db Name - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, newApplicationRoleId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Update Application Role Id - Null Db Name - Should Throw IllegalArgumentException")
    void updateApplicationRoleIdZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(6);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.updateApplicationRoleId(zoonApplicationRoleHierarchyListId, newApplicationRoleId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteByIdZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();
        zoonApplicationRoleHierarchyList.setApplicationRoleId(testId(6));
        zoonApplicationRoleHierarchyList.setChildrenIds(List.of(testId(7), testId(8)));

        ObjectId insertedZoonEntityHierarchyListId = zoonApplicationRoleHierarchyListUseCase.save(zoonApplicationRoleHierarchyList, "tenantId", "currentUser").getId();
        zoonApplicationRoleHierarchyListUseCase.deleteById(insertedZoonEntityHierarchyListId, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findById(insertedZoonEntityHierarchyListId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteByIdZoonApplicationRoleHierarchyList_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteByIdZoonApplicationRoleHierarchyList_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteByIdZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteByIdZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.deleteById(id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Should Return Ok")
    void addChildrenZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId id = testId(9);

        SinergiaApplicationRoleHierarchyList updatedZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyList.getId(), id, "tenantId", "currentUser");

        assertThat(updatedZoonEntityHierarchyList).isNotNull();
        assertThat(updatedZoonEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(updatedZoonEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3), testId(4), testId(5), id);
    }

    @Test
    @DisplayName("Add Children - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void addChildrenZoonApplicationRoleHierarchyList_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(null, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Null Child Id - Should Throw IllegalArgumentException")
    void addChildrenZoonApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Not Existing ApplicationRole Id - Should Throw ResourceNotFoundBusinessException")
    void addChildrenZoonApplicationRoleHierarchyList_NotExistingApplicationRoleId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(9);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(notExistingId, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Blank Db Name - Should Throw IllegalArgumentException")
    void addChildrenZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Children - Null Db Name - Should Throw IllegalArgumentException")
    void addChildrenZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(9);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.addChild(zoonApplicationRoleHierarchyListId, id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Should Return Ok")
    void removeChildrenZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId");
        ObjectId id = testId(2);

        SinergiaApplicationRoleHierarchyList updatedZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyList.getId(), id, "tenantId", "currentUser");

        assertThat(updatedZoonEntityHierarchyList).isNotNull();
        assertThat(updatedZoonEntityHierarchyList.getApplicationRoleId()).isEqualTo(testId(1));
        assertThat(updatedZoonEntityHierarchyList.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Remove Children - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void removeChildrenZoonApplicationRoleHierarchyList_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(null, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Null Child Id - Should Throw IllegalArgumentException")
    void removeChildrenZoonApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Not Existing ApplicationRole Id - Should Throw ResourceNotFoundBusinessException")
    void removeChildrenZoonApplicationRoleHierarchyList_NotExistingApplicationRoleId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(2);
        ObjectId notExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(notExistingId, id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Blank Db Name - Should Throw IllegalArgumentException")
    void removeChildrenZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Children - Null Db Name - Should Throw IllegalArgumentException")
    void removeChildrenZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(2);
        ObjectId zoonApplicationRoleHierarchyListId = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(testId(1), "tenantId").getId();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.removeChild(zoonApplicationRoleHierarchyListId, id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Should Return Ok")
    void findByChildIdZoonApplicationRoleHierarchyList_ShouldReturnOk() {
        ObjectId childId = testId(2);
        List<SinergiaApplicationRoleHierarchyList> foundZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "tenantId");

        assertThat(foundZoonEntityHierarchyList).isNotNull();
        for (SinergiaApplicationRoleHierarchyList hierarchyList : foundZoonEntityHierarchyList) {
            assertThat(hierarchyList.getChildrenIds()).contains(childId);
        }
    }

    @Test
    @DisplayName("Find By Child Id - Null Child Id - Should Throw IllegalArgumentException")
    void findByChildIdZoonApplicationRoleHierarchyList_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Not Existing Child Id - Should Return Empty List")
    void findByChildIdZoonApplicationRoleHierarchyList_NotExistingChildId_ShouldReturnEmptyList() {
        ObjectId childId = testId(999);
        List<SinergiaApplicationRoleHierarchyList> foundZoonEntityHierarchyList = zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "tenantId");

        assertThat(foundZoonEntityHierarchyList).isEmpty();
    }

    @Test
    @DisplayName("Find By Child Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByChildIdZoonApplicationRoleHierarchyList_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, "")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByChildIdZoonApplicationRoleHierarchyList_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByChildId(childId, null)
        );
    }



}
