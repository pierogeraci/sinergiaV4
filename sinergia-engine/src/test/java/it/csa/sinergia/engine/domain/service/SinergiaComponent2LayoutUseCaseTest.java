package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Component2LayoutUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Layout;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2LayoutDocument;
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
class SinergiaComponent2LayoutUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Component2Layout";
    private static final String TENANT_ID = "testTenant";
    private static final String CURRENT_USER = "testUser";

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Autowired
    private MongoDbOutputPort<Component2LayoutDocument> mongoDbOutputPort;
    @Autowired
    private Component2LayoutUseCase component2LayoutUseCase;

    @BeforeEach
    void setup() {
        Component2LayoutDocument document = new Component2LayoutDocument();
        document.setId(testId(1));
        document.setComponentId(testId(1));
        document.setChildrenIds(List.of(testId(2), testId(3)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);

        document = new Component2LayoutDocument();
        document.setId(testId(2));
        document.setComponentId(testId(2));
        document.setChildrenIds(List.of(testId(1), testId(3)));
        mongoDbOutputPort.save(document, TENANT_ID, COLLECTION_NAME);

        document = new Component2LayoutDocument();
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
    void createProperty2Layout_ShouldReturnOk() {
        Component2Layout component2Layout = new Component2Layout();
        component2Layout.setId(testId(4));
        component2Layout.setComponentId(testId(4));
        component2Layout.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Component2Layout saved = component2LayoutUseCase.save(component2Layout, TENANT_ID, CURRENT_USER);
        Component2Layout found = component2LayoutUseCase.findById(saved.getId(), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getComponentId()).isEqualTo(saved.getComponentId());
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrderElementsOf(saved.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null Property2Layout - Should Throw IllegalArgumentException")
    void createProperty2Layout_Null_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.save(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null PropertyId - Should Throw IllegalArgumentException")
    void createProperty2Layout_NullPropertyId_ShouldThrowIllegalArgumentException() {
        Component2Layout component2Layout = new Component2Layout();
        component2Layout.setId(testId(5));
        component2Layout.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.save(component2Layout, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createProperty2Layout_NullDbName_ShouldThrowIllegalArgumentException() {
        Component2Layout component2Layout = new Component2Layout();
        component2Layout.setId(testId(6));
        component2Layout.setComponentId(testId(6));
        component2Layout.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.save(component2Layout, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createProperty2Layout_BlankDbName_ShouldThrowIllegalArgumentException() {
        Component2Layout component2Layout = new Component2Layout();
        component2Layout.setId(testId(7));
        component2Layout.setComponentId(testId(7));
        component2Layout.setChildrenIds(List.of(testId(1), testId(2), testId(3)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.save(component2Layout, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        Component2Layout found = component2LayoutUseCase.findById(testId(1), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(1));
        assertThat(found.getComponentId()).isEqualTo(testId(1));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3));
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void findById_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.findById(nonExistentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findById(testId, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findById(testId, "")
        );
    }

    @Test
    @DisplayName("Find By Property Id - Should Return Ok")
    void findByComponentId_ShouldReturnOk() {
        Component2Layout found = component2LayoutUseCase.findByComponentId(testId(1), TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(testId(1));
        assertThat(found.getComponentId()).isEqualTo(testId(1));
        assertThat(found.getChildrenIds()).containsExactlyInAnyOrder(testId(2), testId(3));
    }

    @Test
    @DisplayName("Find By Property Id - Null Id - Should Throw IllegalArgumentException")
    void findByComponentId_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByComponentId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void findByComponentId_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.findByComponentId(nonExistentId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByComponentId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByComponentId(testId, null)
        );
    }

    @Test
    @DisplayName("Find By Property Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByComponentId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByComponentId(testId, "")
        );
    }

    @Test
    @DisplayName("Add Layout To Property - Should Return Ok")
    void addLayoutToComponent_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(4);

        Component2Layout beforeAdd = component2LayoutUseCase.findById(propertyId, TENANT_ID);
        assertThat(beforeAdd).isNotNull();
        assertThat(beforeAdd.getChildrenIds()).doesNotContain(layoutId);
        Component2Layout updated = component2LayoutUseCase.addLayoutToComponent(propertyId, layoutId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getId()).isEqualTo(propertyId);
        assertThat(updated.getChildrenIds()).contains(layoutId);
    }

    @Test
    @DisplayName("Add Layout To Property - Null Id - Should Throw IllegalArgumentException")
    void addLayoutToComponent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.addLayoutToComponent(null, layoutId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Layout To Property - Null Layout Id - Should Throw IllegalArgumentException")
    void addLayoutToProperty_NullLayoutId_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.addLayoutToComponent(propertyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Layout To Property - Non-Existent Property Id - Should Throw ResourceNotFoundBusinessException")
    void addLayoutToProperty_NonExistentComponentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId layoutId = testId(4);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.addLayoutToComponent(nonExistentPropertyId, layoutId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Layout To Property - Null Db Name - Should Throw IllegalArgumentException")
    void addLayoutToComponent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.addLayoutToComponent(propertyId, layoutId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Layout To Property - Blank Db Name - Should Throw IllegalArgumentException")
    void addLayoutToComponent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.addLayoutToComponent(propertyId, layoutId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Layout From Property - Should Return Ok")
    void removeLayoutFromComponent_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(2);

        Component2Layout beforeRemove = component2LayoutUseCase.findById(propertyId, TENANT_ID);
        assertThat(beforeRemove).isNotNull();
        assertThat(beforeRemove.getChildrenIds()).contains(layoutId);

        Component2Layout updated = component2LayoutUseCase.removeLayoutFromComponent(propertyId, layoutId, TENANT_ID, CURRENT_USER);
        assertThat(updated).isNotNull();
        assertThat(updated.getId()).isEqualTo(propertyId);
        assertThat(updated.getChildrenIds()).doesNotContain(layoutId);
    }

    @Test
    @DisplayName("Remove Layout From Property - Null Id - Should Throw IllegalArgumentException")
    void removeLayoutFromComponent_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.removeLayoutFromComponent(null, layoutId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Layout From Property - Null Layout Id - Should Throw IllegalArgumentException")
    void removeLayoutFromProperty_NullLayoutId_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.removeLayoutFromComponent(propertyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Layout From Property - Non-Existent Property Id - Should Throw ResourceNotFoundBusinessException")
    void removeLayoutFromProperty_NonExistentComponentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.removeLayoutFromComponent(nonExistentPropertyId, layoutId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Layout From Property - Null Db Name - Should Throw IllegalArgumentException")
    void removeLayoutFromComponent_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.removeLayoutFromComponent(propertyId, layoutId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Layout From Property - Blank Db Name - Should Throw IllegalArgumentException")
    void removeLayoutFromComponent_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);
        ObjectId layoutId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.removeLayoutFromComponent(propertyId, layoutId, "", CURRENT_USER)
        );
    }


    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId idToDelete = testId(1);
        Component2Layout toDelete = component2LayoutUseCase.findById(idToDelete, TENANT_ID);

        component2LayoutUseCase.deleteById(idToDelete, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.findById(idToDelete, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non-Existent Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                component2LayoutUseCase.deleteById(nonExistentId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId idToDelete = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.deleteById(idToDelete, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId idToDelete = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.deleteById(idToDelete, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should Return All Layouts")
    void findAll_ShouldReturnAllLayouts() {
        List<Component2Layout> allLayouts = component2LayoutUseCase.findAll(TENANT_ID);

        assertThat(allLayouts).isNotNull();
        assertThat(allLayouts).hasSize(3);
        assertThat(allLayouts.stream().map(Component2Layout::getId)).containsExactlyInAnyOrder(testId(1), testId(2), testId(3));
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Find By Child Id - Should Return Ok")
    void findByChildId_ShouldReturnOk() {
        ObjectId childId = testId(2);
        List<Component2Layout> found = component2LayoutUseCase.findByChildId(childId, TENANT_ID);

        assertThat(found).hasSize(2);
        assertThat(found.stream().map(Component2Layout::getId)).containsExactlyInAnyOrder(testId(1), testId(3));
    }

    @Test
    @DisplayName("Find By Child Id - Null Child Id - Should Throw IllegalArgumentException")
    void findByChildId_NullChildId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByChildId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Non-Existent Child Id - Should Return Empty List")
    void findByChildId_NonExistentChildId_ShouldReturnEmptyList() {
        ObjectId nonExistentChildId = testId(999);
        List<Component2Layout> found = component2LayoutUseCase.findByChildId(nonExistentChildId, TENANT_ID);

        assertThat(found).isNotNull();
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Find By Child Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByChildId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByChildId(childId, null)
        );
    }

    @Test
    @DisplayName("Find By Child Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByChildId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId childId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                component2LayoutUseCase.findByChildId(childId, "")
        );
    }
}
