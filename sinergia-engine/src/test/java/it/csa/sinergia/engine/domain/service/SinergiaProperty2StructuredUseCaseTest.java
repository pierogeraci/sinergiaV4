package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Property2StructuredUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Property2Structured;
import it.csa.sinergia.engine.infrastructure.mapper.Property2StructuredToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Property2StructuredDocument;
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
class SinergiaProperty2StructuredUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Property2Structured";
    private static final String TENANT_ID = "testTenant";
    private static final String CURRENT_USER = "testUser";

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Autowired
    private MongoDbOutputPort<Property2StructuredDocument> mongoDbOutputPort;
    @Autowired
    private Property2StructuredUseCase property2StructuredUseCase;
    @Autowired
    private Property2StructuredToDocumentMapper property2StructuredToDocumentMapper;

    @BeforeEach
    void setup() {
        Property2StructuredDocument p2s = new Property2StructuredDocument();
        p2s.setId(testId(0));
        p2s.setPropertyId(testId(0));
        p2s.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(5)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);

        p2s = new Property2StructuredDocument();
        p2s.setId(testId(1));
        p2s.setPropertyId(testId(1));
        p2s.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);

        p2s = new Property2StructuredDocument();
        p2s.setId(testId(5));
        p2s.setPropertyId(testId(1));
        p2s.setChildrenIds(List.of(testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);

        p2s = new Property2StructuredDocument();
        p2s.setId(testId(2));
        p2s.setPropertyId(testId(2));
        p2s.setChildrenIds(List.of(testId(2), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);

        p2s = new Property2StructuredDocument();
        p2s.setId(testId(3));
        p2s.setPropertyId(testId(3));
        p2s.setChildrenIds(List.of(testId(4), testId(5)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);

        p2s = new Property2StructuredDocument();
        p2s.setId(testId(4));
        p2s.setPropertyId(testId(4));
        p2s.setChildrenIds(List.of(testId(5)));
        mongoDbOutputPort.save(p2s, TENANT_ID, COLLECTION_NAME);
    }


    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createProperty2Structured_ShouldReturnOk() {
        Property2Structured p2s = new Property2Structured();
        p2s.setPropertyId(testId(5));
        p2s.setChildrenIds(List.of(testId(6), testId(7)));

        Property2Structured saved = property2StructuredUseCase.save(p2s, TENANT_ID, COLLECTION_NAME);

        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getPropertyId()).isEqualTo(testId(5));
        assertThat(saved.getChildrenIds()).containsExactlyInAnyOrder(testId(6), testId(7));
    }

    @Test
    @DisplayName("Create - Null Property2Structured - Should Throw IllegalArgumentException")
    void createProperty2Structured_NullProperty2Structured_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.save(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null PropertyId - Should Throw IllegalArgumentException")
    void createProperty2Structured_NullPropertyId_ShouldThrowIllegalArgumentException() {
        Property2Structured p2s = new Property2Structured();
        p2s.setChildrenIds(List.of(testId(6), testId(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2StructuredUseCase.save(p2s, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createProperty2Structured_NullDbName_ShouldThrowIllegalArgumentException() {
        Property2Structured p2s = new Property2Structured();
        p2s.setPropertyId(testId(5));
        p2s.setChildrenIds(List.of(testId(6), testId(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2StructuredUseCase.save(p2s, TENANT_ID, null)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createProperty2Structured_BlankDbName_ShouldThrowIllegalArgumentException() {
        Property2Structured p2s = new Property2Structured();
        p2s.setPropertyId(testId(5));
        p2s.setChildrenIds(List.of(testId(6), testId(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2StructuredUseCase.save(p2s, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        ObjectId id = testId(0);
        Property2Structured found = property2StructuredUseCase.findById(id, TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getPropertyId()).isEqualTo(testId(0));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1), testId(2), testId(3), testId(5));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Not Found - Should Throw ResourceNotFoundBusinessException")
    void findById_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.findById(id, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findById(id, " ")
        );
    }

    @Test
    @DisplayName("Find By PropertyId and EntityId - Should Return Ok")
    void findByPropertyId_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(1);
        Property2Structured found = property2StructuredUseCase.findByPropertyId(propertyId, TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getPropertyId()).isEqualTo(propertyId);
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(2));
    }

    @Test
    @DisplayName("Find By PropertyId - Null PropertyId - Should Throw IllegalArgumentException")
    void findByPropertyId_NullPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByPropertyId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By PropertyId and EntityId - Not Found - Should Throw ResourceNotFoundBusinessException")
    void findByPropertyId_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2StructuredUseCase.findByPropertyId(propertyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By PropertyId and EntityId - Null Db Name - Should Throw IllegalArgumentException")
    void findByPropertyId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByPropertyId(propertyId, null)
        );
    }

    @Test
    @DisplayName("Find By PropertyId and EntityId - Blank Db Name - Should Throw IllegalArgumentException")
    void findByPropertyId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByPropertyId(propertyId, " ")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId id = testId(0);
        property2StructuredUseCase.deleteById(id, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.findById(id, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not Found - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.deleteById(id, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.deleteById(id, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.deleteById(id, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Structured Property To Id - Should Return Ok")
    void addStructuredPropertyToId_ShouldReturnOk() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(6);
        Property2Structured updated = property2StructuredUseCase.addStructuredPropertyToId(id, structuredPropertyId, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1), testId(2), testId(3), testId(5), structuredPropertyId);
    }

    @Test
    @DisplayName("Add Structured Property To Id - Null Id - Should Throw IllegalArgumentException")
    void addStructuredPropertyToId_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(6);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.addStructuredPropertyToId(null, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Structured Property To Id - Null Structured Property Id - Should Throw IllegalArgumentException")
    void addStructuredPropertyToId_NullStructuredPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.addStructuredPropertyToId(id, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Structured Property To Id - Not Found - Should Throw ResourceNotFoundBusinessException")
    void addStructuredPropertyToId_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        ObjectId structuredPropertyId = testId(6);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.addStructuredPropertyToId(id, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Structured Property To Id - Null Db Name - Should Throw IllegalArgumentException")
    void addStructuredPropertyToId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(6);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.addStructuredPropertyToId(id, structuredPropertyId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Structured Property To Id - Blank Db Name - Should Throw IllegalArgumentException")
    void addStructuredPropertyToId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(6);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.addStructuredPropertyToId(id, structuredPropertyId, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Should Return Ok")
    void removeStructuredPropertyFromId_ShouldReturnOk() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(1);
        Property2Structured updated = property2StructuredUseCase.removeStructuredPropertyFromId(id, structuredPropertyId, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(2), testId(3), testId(5));
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Null Id - Should Throw IllegalArgumentException")
    void removeStructuredPropertyFromId_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.removeStructuredPropertyFromId(null, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Null Structured Property Id - Should Throw IllegalArgumentException")
    void removeStructuredPropertyFromId_NullStructuredPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.removeStructuredPropertyFromId(id, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Not Found - Should Throw ResourceNotFoundBusinessException")
    void removeStructuredPropertyFromId_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        ObjectId structuredPropertyId = testId(1);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.removeStructuredPropertyFromId(id, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Null Db Name - Should Throw IllegalArgumentException")
    void removeStructuredPropertyFromId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.removeStructuredPropertyFromId(id, structuredPropertyId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Structured Property From Id - Blank Db Name - Should Throw IllegalArgumentException")
    void removeStructuredPropertyFromId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        ObjectId structuredPropertyId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.removeStructuredPropertyFromId(id, structuredPropertyId, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should Return Ok")
    void updateProperty2Structured_ShouldReturnOk() {
        ObjectId id = testId(0);
        Property2Structured p2s = property2StructuredUseCase.findById(id, TENANT_ID);
        p2s.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5)));

        Property2Structured updated = property2StructuredUseCase.update(p2s, TENANT_ID, CURRENT_USER);

        assertThat(updated).isNotNull();
        assertThat(updated.getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Update - Null Property2Structured - Should Throw IllegalArgumentException")
    void updateProperty2Structured_NullProperty2Structured_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Id - Should Throw IllegalArgumentException")
    void updateProperty2Structured_NullId_ShouldThrowIllegalArgumentException() {
        Property2Structured p2s = new Property2Structured();
        p2s.setPropertyId(testId(5));
        p2s.setChildrenIds(List.of(testId(6), testId(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.update(p2s, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Found - Should Throw ResourceNotFoundBusinessException")
    void updateProperty2Structured_NotFound_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Property2Structured p2s = new Property2Structured();
        p2s.setId(id);
        p2s.setPropertyId(testId(5));
        p2s.setChildrenIds(List.of(testId(6), testId(7)));
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            property2StructuredUseCase.update(p2s, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void updateProperty2Structured_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Property2Structured p2s = property2StructuredUseCase.findById(id, TENANT_ID);
        p2s.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.update(p2s, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void updateProperty2Structured_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        Property2Structured p2s = property2StructuredUseCase.findById(id, TENANT_ID);
        p2s.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.update(p2s, " ", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Should Return Ok")
    void findByChildId_ShouldReturnOk() {
        ObjectId childId = testId(0);
        List<Property2Structured> results = property2StructuredUseCase.findByChildId(childId, TENANT_ID);

        assertThat(results).isNotNull();
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getPropertyId()).isEqualTo(testId(0));
        assertThat(results.get(0).getChildrenIds()).containsExactlyInAnyOrder(testId(0), testId(1), testId(2), testId(3), testId(5));
    }

    @Test
    @DisplayName("Find By Child Id - Null Child Id - Should Throw IllegalArgumentException")
    void findByChildId_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByChildId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Not Found - Should Return Empty List")
    void findByChildId_NotFound_ShouldReturnEmptyList() {
        ObjectId childId = testId(999);
        List<Property2Structured> results = property2StructuredUseCase.findByChildId(childId, TENANT_ID);

        assertThat(results).isNotNull();
        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("Find By Child Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByChildId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByChildId(childId, null)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByChildId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.findByChildId(childId, " ")
        );
    }

    @Test
    @DisplayName("Check PropertyId and EntityId Exists - Should Return True")
    void checkPropertyIdExists_ShouldReturnTrue() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(1);
        boolean exists = property2StructuredUseCase.checkPropertyIdExists(propertyId, TENANT_ID);

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Check PropertyId and EntityId Exists - Should Return False")
    void checkPropertyIdExists_ShouldReturnFalse() {
        ObjectId propertyId = testId(999);
        boolean exists = property2StructuredUseCase.checkPropertyIdExists(propertyId, TENANT_ID);

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Check PropertyId and EntityId Exists - Null PropertyId - Should Throw IllegalArgumentException")
    void checkPropertyIdAndEntityIdExists_NullPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.checkPropertyIdExists(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Check PropertyId and EntityId Exists - Null Db Name - Should Throw IllegalArgumentException")
    void checkPropertyIdExists_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.checkPropertyIdExists(propertyId, null)
        );
    }

    @Test
    @DisplayName("Check PropertyId and EntityId Exists - Blank Db Name - Should Throw IllegalArgumentException")
    void checkPropertyIdExists_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            property2StructuredUseCase.checkPropertyIdExists(propertyId, " ")
        );
    }
}
