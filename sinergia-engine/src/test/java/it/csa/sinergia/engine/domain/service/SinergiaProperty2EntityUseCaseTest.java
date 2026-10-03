package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Property2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Property2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Property2EntityDocument;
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
class SinergiaProperty2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Property2Entity";

    @Autowired
    private MongoDbOutputPort<Property2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Property2EntityUseCase property2EntityUseCase;

    @BeforeAll
    void setup() {

        Property2EntityDocument property2EntityDocument = new Property2EntityDocument();
        property2EntityDocument.setPropertyId(testId(0));
        property2EntityDocument.setEntityIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(property2EntityDocument, "tenantId", COLLECTION_NAME);

        property2EntityDocument = new Property2EntityDocument();
        property2EntityDocument.setPropertyId(testId(1));
        property2EntityDocument.setEntityIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(property2EntityDocument, "tenantId", COLLECTION_NAME);

        property2EntityDocument = new Property2EntityDocument();
        property2EntityDocument.setPropertyId(testId(2));
        property2EntityDocument.setEntityIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(property2EntityDocument, "tenantId", COLLECTION_NAME);

    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createProperty2EntityTest_ShouldReturnOk() {
        Property2Entity property2Entity = new Property2Entity();
        property2Entity.setPropertyId(testId(3));
        property2Entity.setEntityIds(List.of(testId(1), testId(2), testId(3)));

        Property2Entity savedProperty = property2EntityUseCase.save(property2Entity, "tenantId", "currentUser");

        assertThat(savedProperty).isNotNull();
        assertThat(savedProperty.getPropertyId()).isEqualTo(property2Entity.getPropertyId());
        assertThat(savedProperty.getEntityIds()).containsExactlyInAnyOrderElementsOf(property2Entity.getEntityIds());
    }

    @Test
    @DisplayName("Find by ID - Should Return Ok")
    void findByIdTest_ShouldReturnOk() {
        Property2Entity property2Entity = new Property2Entity();
        property2Entity.setPropertyId(testId(3));
        property2Entity.setEntityIds(List.of(testId(1), testId(2), testId(3)));

        Property2Entity savedProperty = property2EntityUseCase.save(property2Entity, "tenantId", "currentUser");

        Property2Entity foundProperty = property2EntityUseCase.findById(savedProperty.getId(), "tenantId");

        assertThat(foundProperty).isNotNull();
        assertThat(foundProperty.getPropertyId()).isEqualTo(testId(3));
        assertThat(foundProperty.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3));
    }

    @Test
    @DisplayName("Find by ID - Null ID - Should Throw IllegalArgumentException")
    void findByIdTest_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2EntityUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by Property ID - Should Return Ok")
    void findByPropertyIdTest_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        Property2Entity foundProperty = property2EntityUseCase.findByPropertyId(propertyId, "tenantId");

        assertThat(foundProperty).isNotNull();
        assertThat(foundProperty.getPropertyId()).isEqualTo(propertyId);
        assertThat(foundProperty.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2), testId(3), testId(4));
    }

    @Test
    @DisplayName("Find by Property ID - Null ID - Should Throw IllegalArgumentException")
    void findByPropertyIdTest_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2EntityUseCase.findByPropertyId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by Property ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void findByPropertyIdTest_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(99);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2EntityUseCase.findByPropertyId(propertyId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete by ID - Should Return Ok")
    void deleteByIdTest_ShouldReturnOk() {
        ObjectId propertyId = testId(2);
        property2EntityUseCase.deleteById(propertyId, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2EntityUseCase.findByPropertyId(propertyId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete by ID - Not Exist - Should Throw ResourceNotFoundBusinessException")
    void deleteByIdTest_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(99);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2EntityUseCase.deleteById(propertyId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by ID - Null ID - Should Throw IllegalArgumentException")
    void deleteByIdTest_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2EntityUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity to Property - Should Return Ok")
    void addEntityToPropertyTest_ShouldReturnOk() {
        ObjectId propertyId = testId(0);
        ObjectId entityId = testId(3);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(propertyId, "tenantId");
        Property2Entity updatedProperty = property2EntityUseCase.addEntityToProperty(property2Entity.getId(), entityId, "tenantId", "currentUser");

        assertThat(updatedProperty).isNotNull();
        assertThat(updatedProperty.getPropertyId()).isEqualTo(propertyId);
        assertThat(updatedProperty.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(2), entityId);
    }

    @Test
    @DisplayName("Add Entity to Property - Property Does Not Exist - Should Throw ResourceNotFoundBusinessException")
    void addEntityToPropertyTest_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(99);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2EntityUseCase.addEntityToProperty(propertyId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity to Property - Null Property ID - Should Throw IllegalArgumentException")
    void addEntityToPropertyTest_NullPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2EntityUseCase.addEntityToProperty(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity from Property - Should Return Ok")
    void removeEntityFromPropertyTest_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(2);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(propertyId, "tenantId");
        Property2Entity updatedProperty = property2EntityUseCase.removeEntityFromProperty(property2Entity.getId(), entityId, "tenantId", "currentUser");

        assertThat(updatedProperty).isNotNull();
        assertThat(updatedProperty.getPropertyId()).isEqualTo(propertyId);
        assertThat(updatedProperty.getEntityIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4));
    }

    @Test
    @DisplayName("Remove Entity from Property - Property Does Not Exist - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromPropertyTest_NotExist_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(99);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                property2EntityUseCase.removeEntityFromProperty(propertyId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity from Property - Null Property ID - Should Throw IllegalArgumentException")
    void removeEntityFromPropertyTest_NullPropertyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                property2EntityUseCase.removeEntityFromProperty(null, entityId, "tenantId", "currentUser")
        );
    }

}
