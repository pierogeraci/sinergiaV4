package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityHierarchyListUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaEntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Property2Entity";
    private static final String HIERARCHY_COLLECTION_NAME = "SinergiaEntityHierarchy";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";

    private static final String MOCK_TENANT_ID = "mockTenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbAdapter<SinergiaEntityHierarchyListDocument> sinergiaEntityHierarchyListMongoDbAdapter;
    @Autowired
    private MongoDbAdapter<Property2EntityDocument> entity2PropertiesMongoDbAdapter;
    @Autowired
    private MongoDbAdapter<SinergiaEntityDocument> mongoDbAdapter;
    @Autowired
    private MongoDbAdapter<Workflow2EntityDocument> workflow2EntityMongoDbAdapter;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    @BeforeEach
    void setUp() {
        List<SinergiaPropertyDocument> properties = createMockPropertyDocuments();
        createMockEntities(properties);
        createMockHierarchies();
        createMockProperty2EntityRelations();
    }

    @AfterEach
    void dropDb() {
        mongoDbAdapter.dropCollection(MOCK_TENANT_ID, COLLECTION_NAME);
        entity2PropertiesMongoDbAdapter.dropCollection(MOCK_TENANT_ID, P2E_COLLECTION_NAME);
        sinergiaEntityHierarchyListMongoDbAdapter.dropCollection(MOCK_TENANT_ID, HIERARCHY_COLLECTION_NAME);
        workflow2EntityMongoDbAdapter.dropCollection(MOCK_TENANT_ID, W2E_COLLECTION_NAME);
    }

    private SinergiaWorkflow createDummyWorkflow() {
        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));
        zoonProcess.setNodes(Collections.emptyList());

        SinergiaWorkflow zoonWorkflow = new SinergiaWorkflow();
        zoonWorkflow.setId(new ObjectId());
        zoonWorkflow.setName("Test Workflow");
        zoonWorkflow.setProcess(zoonProcess);
        zoonWorkflow.setLabel("Test Workflow Label");

        return zoonWorkflow;
    }

    private List<SinergiaPropertyDocument> createMockPropertyDocuments() {
        List<SinergiaPropertyDocument> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            SinergiaPropertyDocument doc = new SinergiaPropertyDocument();
            doc.setId(testId(i));
            doc.setPropertyName("Test Property " + i);
            doc.setLabelIT("Test Property");
            doc.setLabelEN("Test Property EN");
            doc.setPlaceholderIT("Inserisci valore");
            doc.setPlaceholderEN("Enter value");
            doc.setType(SinergiaProperty.ZoonPropertyType.STRING.name());
            doc.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX.name());
            doc.setFilters("filter1, filter2");
            doc.setOption(SinergiaProperty.ZoonPropertyOption.STRING.name());
            doc.setStringValue("value");
            doc.setValidator("validatorScript");
            doc.setListener("listenerScript");
            doc.setSearchable(true);
            doc.setSortable(true);
            doc.setTableColumn(true);
            doc.setLookupTableColumn(false);
            list.add(doc);
        }
        return list;
    }

    private void createMockEntities(List<SinergiaPropertyDocument> properties) {
        for (int i = 0; i < 5; i++) {
            SinergiaEntityDocument entity = new SinergiaEntityDocument();
            entity.setId(testId(i));
            entity.setEntityName("Test Entity " + i);
            entity.setTenantId(MOCK_TENANT_ID);
            entity.setParentId(i == 0 ? null : i % 2 == 0 ? testId(1) : testId(i - 1));
            entity.setLabelSingleIT("Test Entity IT " + i);
            entity.setLabelSingleEN("Test Entity EN " + i);
            entity.setLabelMultiIT("Test Entities IT " + i);
            entity.setLabelMultiEN("Test Entities EN " + i);
            entity.setIcon("icon" + i);
            entity.setColor("color" + i);
            entity.setSearchable(true);
            entity.setValidationRuleId(testId(1));
            entity.setSecurityRuleId(testId(2));
            entity.setTitleRuleId(testId(3));
            entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
            entity.setJsScript("jsScript" + i);
            entity.setDefaultLayoutId(testId(5));
            entity.setDefaultWorkflowId(testId(6));
            entity.setContents(new ArrayList<>());
            entity.setPermissions(new ArrayList<>());
            entity.setActions(new ArrayList<>());
            entity.setTasks(new ArrayList<>());
            entity.setPolicies(new ArrayList<>());
            entity.setWorkflows(new ArrayList<>());
            entity.setLayouts(new ArrayList<>());
            entity.setVersion(0);
            entity.setProperties(getPropertySubset(i, properties));
            entity.setLatestVersion(true);
            if (i > 3) {
                entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
            }
            else {
                entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
            }
            mongoDbAdapter.save(entity, MOCK_TENANT_ID, COLLECTION_NAME);
        }

        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(testId(25));
        entity.setEntityName("Test Entity " + 25);
        entity.setTenantId("mockTenantId");
        entity.setParentId(null);
        entity.setLabelSingleIT("Test Entity IT " + 25);
        entity.setLabelSingleEN("Test Entity EN " + 25);
        entity.setLabelMultiIT("Test Entities IT " + 25);
        entity.setLabelMultiEN("Test Entities EN " + 25);
        entity.setIcon("icon" + 25);
        entity.setColor("color" + 25);
        entity.setSearchable(true);
        entity.setValidationRuleId(testId(1));
        entity.setSecurityRuleId(testId(2));
        entity.setTitleRuleId(testId(3));
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJsScript("jsScript" + 25);
        entity.setDefaultLayoutId(testId(5));
        entity.setDefaultWorkflowId(testId(6));
        entity.setContents(new ArrayList<>());
        entity.setPermissions(new ArrayList<>());
        entity.setActions(new ArrayList<>());
        entity.setTasks(new ArrayList<>());
        entity.setPolicies(new ArrayList<>());
        entity.setWorkflows(new ArrayList<>());
        entity.setLayouts(new ArrayList<>());
        entity.setVersion(0);
        entity.setSinergiaDoc(true);
        entity.setProperties(new ArrayList<>());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setLatestVersion(true);
        mongoDbAdapter.save(entity, "mockTenantId", COLLECTION_NAME);
    }

    private ArrayList<SinergiaPropertyDocument> getPropertySubset(int index, List<SinergiaPropertyDocument> props) {
        return switch (index) {
            case 0 -> new ArrayList<>(List.of(props.get(0)));
            case 1 -> new ArrayList<>(List.of(props.get(0), props.get(1)));
            case 2 -> new ArrayList<>(List.of(props.get(0), props.get(1), props.get(2)));
            case 3 -> new ArrayList<>(List.of(props.get(0), props.get(1), props.get(2), props.get(3)));
            default -> new ArrayList<>(List.of(props.get(0), props.get(3)));
        };
    }

    private void createMockHierarchies() {
        saveHierarchy(testId(0), List.of(testId(1), testId(2), testId(3), testId(4)));
        saveHierarchy(testId(1), List.of(testId(2), testId(3), testId(4)));
        saveHierarchy(testId(2), List.of(testId(3)));
        saveHierarchy(testId(3), Collections.emptyList());
        saveHierarchy(testId(4), Collections.emptyList());
        saveHierarchy(testId(25), Collections.emptyList());
    }

    private void saveHierarchy(ObjectId entityId, List<ObjectId> children) {
        SinergiaEntityHierarchyListDocument doc = new SinergiaEntityHierarchyListDocument();
        doc.setId(new ObjectId());
        doc.setEntityId(entityId);
        doc.setChildrenIds(new ArrayList<>(children));
        sinergiaEntityHierarchyListMongoDbAdapter.save(doc, MOCK_TENANT_ID, HIERARCHY_COLLECTION_NAME);
    }

    private void createMockProperty2EntityRelations() {
        saveP2ERelation(testId(0), List.of(testId(1), testId(2), testId(3)));
        saveP2ERelation(testId(1), List.of(testId(1), testId(2), testId(3), testId(4)));
        saveP2ERelation(testId(2), List.of(testId(2), testId(3)));
        saveP2ERelation(testId(3), List.of(testId(3), testId(4)));
    }

    private void saveP2ERelation(ObjectId propertyId, List<ObjectId> entityIds) {
        Property2EntityDocument doc = new Property2EntityDocument(propertyId, entityIds);
        entity2PropertiesMongoDbAdapter.save(doc, MOCK_TENANT_ID, P2E_COLLECTION_NAME);
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Test
    @DisplayName("Create - root Entity - Should Return Ok")
    void createSinergiaEntityTest_rootEntity_shouldReturnOk() {

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName("Test Entity target");
        sinergiaEntity.setId(testId(15)); // 24 char ok
        sinergiaEntity.setTenantId(MOCK_TENANT_ID);
        sinergiaEntity.setParentId(null);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        sinergiaEntity.setIcon("icon target");
        sinergiaEntity.setColor("color target");
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setValidationRuleId(testId(1));
        sinergiaEntity.setSecurityRuleId(testId(2));
        sinergiaEntity.setTitleRuleId(testId(3));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setJsScript("jsScript");
        sinergiaEntity.setDefaultLayoutId(testId(5));
        sinergiaEntity.setDefaultWorkflowId(testId(6));
        sinergiaEntity.setProperties(new ArrayList<>());
        sinergiaEntity.setContents(new ArrayList<>());
        sinergiaEntity.setPermissions(new ArrayList<>());
        sinergiaEntity.setActions(new ArrayList<>());
        sinergiaEntity.setTasks(new ArrayList<>());
        sinergiaEntity.setPolicies(new ArrayList<>());
        sinergiaEntity.setWorkflows(new ArrayList<>());
        sinergiaEntity.setLayouts(new ArrayList<>());
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        SinergiaWorkflow dummyWorkflow = createDummyWorkflow();
        sinergiaEntity.getWorkflows().add(dummyWorkflow);
        sinergiaEntity.setDefaultWorkflowId(dummyWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        // When
        SinergiaEntity createdEntity = sinergiaEntityUseCase.create(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target");
        assertThat(createdEntity.getStatus()).isEqualTo(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<SinergiaEntityHierarchyList> hierarchyListByChildId = sinergiaEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).isEmpty();
    }

    @Test
    @DisplayName("Create - leaf Entity - Should Return Ok")
    void createSinergiaEntityTest_leafEntity_shouldReturnOk() {

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(testId(14)); // 24 char ok
        sinergiaEntity.setEntityName("Test Entity target number 2");
        sinergiaEntity.setTenantId(MOCK_TENANT_ID);
        sinergiaEntity.setParentId(testId(2));
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        sinergiaEntity.setIcon("icon target");
        sinergiaEntity.setColor("color target");
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setValidationRuleId(testId(1));
        sinergiaEntity.setSecurityRuleId(testId(2));
        sinergiaEntity.setTitleRuleId(testId(3));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setJsScript("jsScript");
        sinergiaEntity.setDefaultLayoutId(testId(5));
        sinergiaEntity.setDefaultWorkflowId(testId(6));
        sinergiaEntity.setProperties(new ArrayList<>());
        sinergiaEntity.setContents(new ArrayList<>());
        sinergiaEntity.setPermissions(new ArrayList<>());
        sinergiaEntity.setActions(new ArrayList<>());
        sinergiaEntity.setTasks(new ArrayList<>());
        sinergiaEntity.setPolicies(new ArrayList<>());
        sinergiaEntity.setWorkflows(new ArrayList<>());
        sinergiaEntity.setLayouts(new ArrayList<>());
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);

        SinergiaWorkflow dummyWorkflow = createDummyWorkflow();
        sinergiaEntity.getWorkflows().add(dummyWorkflow);
        sinergiaEntity.setDefaultWorkflowId(dummyWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        // When
        SinergiaEntity createdEntity = sinergiaEntityUseCase.create(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target number 2");

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<SinergiaEntityHierarchyList> hierarchyListByChildId = sinergiaEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).hasSize(3);
    }

    @Test
    @DisplayName("Create - Draft Entity - Should Return Ok")
    void createSinergiaEntityTest_DraftEntity_ShouldReturnOk() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName("Test Entity target");
        sinergiaEntity.setId(testId(14)); // 24 char ok
        sinergiaEntity.setTenantId(MOCK_TENANT_ID);
        sinergiaEntity.setParentId(null);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        sinergiaEntity.setIcon("icon target");
        sinergiaEntity.setColor("color target");
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setValidationRuleId(testId(1));
        sinergiaEntity.setSecurityRuleId(testId(2));
        sinergiaEntity.setTitleRuleId(testId(3));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setJsScript("jsScript");
        sinergiaEntity.setDefaultLayoutId(testId(5));
        sinergiaEntity.setDefaultWorkflowId(testId(6));
        sinergiaEntity.setProperties(new ArrayList<>());
        sinergiaEntity.setContents(new ArrayList<>());
        sinergiaEntity.setPermissions(new ArrayList<>());
        sinergiaEntity.setActions(new ArrayList<>());
        sinergiaEntity.setTasks(new ArrayList<>());
        sinergiaEntity.setPolicies(new ArrayList<>());
        sinergiaEntity.setWorkflows(new ArrayList<>());
        sinergiaEntity.setLayouts(new ArrayList<>());
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);

        // When
        SinergiaEntity createdEntity = sinergiaEntityUseCase.create(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target");
        assertThat(createdEntity.getStatus()).isEqualTo(SinergiaEntity.SinergiaEntityStatus.DRAFT);

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<SinergiaEntityHierarchyList> hierarchyListByChildId = sinergiaEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).isEmpty();
    }

    @Test
    @DisplayName("Create - With Non Existing ParentId - Should Throw ResourceNotFoundBusinessException")
    void createSinergiaEntityTest_withNonExistingParentId_shouldThrowResourceNotFoundBusinessException() {

        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName("Test Entity target number 3");
        sinergiaEntity.setId(testId(14)); // 24 char ok
        sinergiaEntity.setTenantId(MOCK_TENANT_ID);
        sinergiaEntity.setParentId(testId(99));
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        sinergiaEntity.setIcon("icon target");
        sinergiaEntity.setColor("color target");
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setValidationRuleId(testId(1));
        sinergiaEntity.setSecurityRuleId(testId(2));
        sinergiaEntity.setTitleRuleId(testId(3));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setJsScript("jsScript");
        sinergiaEntity.setDefaultLayoutId(testId(5));
        sinergiaEntity.setDefaultWorkflowId(testId(6));
        sinergiaEntity.setProperties(new ArrayList<>());
        sinergiaEntity.setContents(new ArrayList<>());
        sinergiaEntity.setPermissions(new ArrayList<>());
        sinergiaEntity.setActions(new ArrayList<>());
        sinergiaEntity.setTasks(new ArrayList<>());
        sinergiaEntity.setPolicies(new ArrayList<>());
        sinergiaEntity.setWorkflows(new ArrayList<>());
        sinergiaEntity.setLayouts(new ArrayList<>());
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.create(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - With Blank Collection Name Should Return IllegalArgumentException")
    void createSinergiaEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName("Test Entity target");
        sinergiaEntity.setId(testId(14)); // 24 char ok
        sinergiaEntity.setTenantId(MOCK_TENANT_ID);
        sinergiaEntity.setParentId(null);
        sinergiaEntity.setCustom(false);
        sinergiaEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        sinergiaEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        sinergiaEntity.setIcon("icon target");
        sinergiaEntity.setColor("color target");
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setValidationRuleId(testId(1));
        sinergiaEntity.setSecurityRuleId(testId(2));
        sinergiaEntity.setTitleRuleId(testId(3));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setJsScript("jsScript");
        sinergiaEntity.setDefaultLayoutId(testId(5));
        sinergiaEntity.setDefaultWorkflowId(testId(6));
        sinergiaEntity.setProperties(new ArrayList<>());
        sinergiaEntity.setContents(new ArrayList<>());
        sinergiaEntity.setPermissions(new ArrayList<>());
        sinergiaEntity.setActions(new ArrayList<>());
        sinergiaEntity.setTasks(new ArrayList<>());
        sinergiaEntity.setPolicies(new ArrayList<>());
        sinergiaEntity.setWorkflows(new ArrayList<>());
        sinergiaEntity.setLayouts(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            // When
            sinergiaEntityUseCase.create(sinergiaEntity, "", CURRENT_USER);
        });
    }

    @Test
    @DisplayName("Find - With Null ID Should Throw IllegalArgumentException")
    void findSinergiaEntityByIdTest_NullIdShouldReturnIllegalArgumentException() {

        ObjectId id = testId(0);
        SinergiaEntity foundEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);

        // Then
        assertThat(foundEntity).isNotNull();
        assertThat(foundEntity.getId()).isEqualTo(id);
        assertThat(foundEntity.getEntityName()).isEqualTo("Test Entity 0");
    }

    @Test
    @DisplayName("Find - With Blank Collection Name Should Return IllegalArgumentException")
    void findSinergiaEntityByIdTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find - With Null ID Should Throw IllegalArgumentException")
    void findSinergiaEntityByIdTest_withNullIdShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.findById(null, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void findSinergiaEntityByIdTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(14);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.findById(nonExistentId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - root Entity - Should Return Ok")
    void updateSinergiaEntityTest_rootEntity_shouldReturnOk() {

        ObjectId id = testId(0);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);
        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldSinergiaEntity.getId();
        ObjectId newEntityId = newSinergiaEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newSinergiaEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(oldSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 0");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(4);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - tree Entity - Should Return Ok")
    void updateSinergiaEntityTest_treeEntity_shouldReturnOk() {

        ObjectId id = testId(1);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);
        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldSinergiaEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newSinergiaEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(oldSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 1");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newSinergiaEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(3);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - leaf Entity - Should Return Ok")
    void updateSinergiaEntityTest_leafEntity_shouldReturnOk() {

        ObjectId id = testId(3);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);
        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldSinergiaEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newSinergiaEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(oldSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 3");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newSinergiaEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Draft Entity - Should Return Ok")
    void updateSinergiaEntityTest_DraftEntity_ShouldReturnOk() {
        ObjectId id = testId(1);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);

        // When
        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);
        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldSinergiaEntity.getId();

        int newVersion = mongoDbAdapter.findById(newSinergiaEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(oldSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getId()).isEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newSinergiaEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(newVersion).isZero();

        SinergiaEntityHierarchyList hierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newSinergiaEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(3);
    }

    @Test
    @DisplayName("Update - With Blank Collection Name Should Return IllegalArgumentException")
    void updateSinergiaEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            // When
            sinergiaEntityUseCase.update(sinergiaEntity, "", CURRENT_USER);
        });
    }

    @Test
    @DisplayName("Update - With Null ID Should Throw IllegalArgumentException")
    void updateSinergiaEntityTest_withNullIdShouldThrowIllegalArgumentException() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(null);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void updateSinergiaEntityTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(14);
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(nonExistentId);
        sinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - Should Return Ok")
    void logicalDeleteSinergiaEntityTest_shouldReturnOk() {

        ObjectId id = testId(0);

        // When

        sinergiaEntityUseCase.deleteById(id, MOCK_TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(id, MOCK_TENANT_ID)
        );
        assertThat(sinergiaEntityHierarchyListUseCase.findByChildId(id, MOCK_TENANT_ID)).isEmpty();
    }

    @Test
    @DisplayName("Logical Delete - With Blank Collection Name Should Return IllegalArgumentException")
    void logicalDeleteSinergiaEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.deleteById(id, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - With Null ID Should Throw IllegalArgumentException")
    void logicalDeleteSinergiaEntityTest_withNullIdShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.deleteById(null, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void logicalDeleteSinergiaEntityTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(15);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.deleteById(nonExistentId, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should Return All Entities")
    void findAllZoonEntitiesTest_shouldReturnAllEntities() {

        // When
        List<SinergiaEntityResponseDTO> allZoonEntities = sinergiaEntityUseCase.findAll(MOCK_TENANT_ID);

        // Then
        assertThat(allZoonEntities).hasSize(6);
    }

    @Test
    @DisplayName("Find All - With Blank Collection Name Should Return IllegalArgumentException")
    void findAllZoonEntitiesTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Find All Filtered - Should Return Filtered Entities")
    void findAllZoonEntitiesTest_withFilter_shouldReturnFilteredEntities() {
        // Given
        ArrayList<SearchFilter> searchFilters = new ArrayList<>();
        searchFilters.add(new SearchFilter("parentId", SearchOperationType.EQ, SearchLogicalCondition.AND, testId(1)));

        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(searchFilters);
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        // When
        SearchResults<SinergiaEntity> entities = sinergiaEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

        // Then
        assertThat(entities.getItems()).hasSize(2);
        assertThat(entities.getItems().stream().anyMatch(e -> e.getParentId().equals(testId(1)))).isTrue();
    }

    @Test
    @DisplayName("Find All Filtered - With Non-Existent Filter Should Return Empty List")
    void findAllZoonEntitiesTest_withNonExistentFilter_shouldReturnEmptyList() {
        // Given
        ArrayList<SearchFilter> searchFilters = new ArrayList<>();
        searchFilters.add(new SearchFilter("parentId", SearchOperationType.EQ, SearchLogicalCondition.AND, testId(999)));

        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(searchFilters);
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        // When
        SearchResults<SinergiaEntity> entities = sinergiaEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

        // Then
        assertThat(entities.getItems()).isEmpty();
    }

    @Test
    @DisplayName("Find by Name - Should Return Entity by Name")
    void findSinergiaEntityByNameTest_shouldReturnOk() {
        // Given
        String entityName = "Test Entity 0";

        // When
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameAndVersion(entityName, 0, MOCK_TENANT_ID);

        // Then
        assertThat(sinergiaEntity.getEntityName()).isEqualTo(entityName);
    }

    @Test
    @DisplayName("Find by Name - With Non-Existent Name Should Return Empty Optional")
    void findSinergiaEntityByNameTest_withNonExistentName_shouldReturnEmptyOptional() {
        // Given
        String nonExistentName = "Non Existent Entity";
        // Then
        Assertions.assertThrows(
                ResourceNotFoundBusinessException.class,
                () ->
                        sinergiaEntityUseCase.findByNameAndVersion(nonExistentName, 0, MOCK_TENANT_ID)

        );
    }

    @Test
    @DisplayName("Search - Should Return Ok")
    void searchZoonEntitiesTest_shouldReturnOk() {

        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(testId(0), MOCK_TENANT_ID);
        oldSinergiaEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));
        sinergiaEntityUseCase.update(oldSinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        SearchCriteria searchCriteria = new SearchCriteria();
        SearchFilter searchFilter = new SearchFilter("entityName", SearchOperationType.EQ, SearchLogicalCondition.AND, "Test Entity 0");
        searchCriteria.setFilters(Collections.singletonList(searchFilter));
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);
        SearchResults<SinergiaEntity> searchResults = sinergiaEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

        // Then
        assertThat(searchResults.getItems()).hasSize(1);
        assertThat(searchResults.getItems().get(0).getEntityName()).isEqualTo("Test Entity 0");
        assertThat(searchResults.getItems().get(0).getLabelSingle().getIt()).isEqualTo("Updated IT");
    }

    @Test
    @DisplayName("Get Components by Entity ID - Should Return Ok")
    void getComponentsByEntityIdTest_shouldReturnOk() {
        ObjectId entityId = testId(2);
        List<ComponentDTO> components = sinergiaEntityUseCase.getComponentsByEntityId(entityId, MOCK_TENANT_ID);

        // Then
        assertThat(components).hasSize(3);
        assertThat(components.stream().anyMatch(e -> e.getName().equals("Test Property 0"))).isTrue();
        assertThat(components.stream().allMatch(ComponentDTO::getProperties)).isTrue();
        assertThat(components.stream().allMatch(ComponentDTO::getContent)).isFalse();
        assertThat(components.stream().allMatch(ComponentDTO::getStructuredProperties)).isFalse();
    }

    @Test
    @DisplayName("Get Components by Entity ID - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void getComponentsByEntityIdTest_withNonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.getComponentsByEntityId(nonExistentId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Null ID - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withNullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.getComponentsByEntityId(null, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Null Db Name - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withNullDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.getComponentsByEntityId(entityId, null)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Blank Db Name - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.getComponentsByEntityId(entityId, "")
        );
    }

    @Test
    @DisplayName("Get Contents - Should Return Ok")
    void getContentsTest_shouldReturnOk() {

        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.getContents("mockTenantId");

        assertThat(entities).hasSize(1);
        assertThat(entities.stream().anyMatch(e -> e.getId().equals(testId(25).toHexString()))).isTrue();
    }

    @Test
    @DisplayName("Get Contents - With Blank Db Name - Should Throw IllegalArgumentException")
    void getContentsTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.getContents("")
        );
    }

    @Test
    @DisplayName("Get Contents - With Null Db Name - Should Throw IllegalArgumentException")
    void getContentsTest_withNullDbName_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.getContents(null)
        );
    }


    @Test
    @DisplayName("Update Status - Draft To Public - Should Return Ok")
    void  updateStatusTest_DraftToPublic_ShouldReturnOk() {
        ObjectId id = testId(1);

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);

        SinergiaWorkflow dummyWorkflow = createDummyWorkflow();
        dummyWorkflow.setEntityId(id);

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2Entity.setChildrenIds(List.of(id));
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        sinergiaEntity.getWorkflows().add(dummyWorkflow);
        sinergiaEntity.setDefaultWorkflowId(dummyWorkflow.getId());
        SinergiaEntity updated = sinergiaEntityUseCase.update(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        ObjectId updatedId = updated.getId();
        updated.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        sinergiaEntityUseCase.simpleUpdate(updated, MOCK_TENANT_ID, CURRENT_USER);

        // When
        SinergiaEntity updatedEntity = sinergiaEntityUseCase.updateStatus(updatedId, SinergiaEntity.SinergiaEntityStatus.PUBLISHED.getValue(), MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getId()).isEqualTo(updatedId);
        assertThat(updatedEntity.getStatus()).isEqualTo(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
    }


    @Test
    @DisplayName("Update Status - Draft To Public Without Workflow - Should Throw BusinessRuleViolationException")
    void  updateStatusTest_DraftToPublic_ShouldThrowBusinessRuleViolationException() {
        ObjectId id = testId(1);

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(id, MOCK_TENANT_ID);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);

        sinergiaEntityUseCase.simpleUpdate(sinergiaEntity, MOCK_TENANT_ID, CURRENT_USER);

        int publishedValue = SinergiaEntity.SinergiaEntityStatus.PUBLISHED.getValue();

        // When
        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, publishedValue, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Public To Draft - Should Throw BusinessRuleViolationException")
    void updateStatusSinergiaEntityTest_PublicToDraft_ShouldThrowBusinessRuleViolationException() {
        ObjectId id = testId(0);
        int status = SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - With Non-Existent ID - Should Throw ResourceNotFoundBusinessException")
    void  updateStatus_WithNonExistentId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        int status = SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityUseCase.updateStatus(nonExistentId, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - With Null ID - Should Throw IllegalArgumentException")
    void updateStatusSinergiaEntityTest_withNullId_shouldThrowIllegalArgumentException() {
        int status = SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.updateStatus(null, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Same Status - Should Throw IllegalArgumentException")
    void updateStatusSinergiaEntityTest_SameStatus_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = SinergiaEntity.SinergiaEntityStatus.PUBLISHED.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Non-Existent Status - Should Throw IllegalArgumentException")
    void updateStatusSinergiaEntityTest_NonExistentStatus_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, 99, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Null Db Name - Should Throw IllegalArgumentException")
    void updateStatusSinergiaEntityTest_withNullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, status, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Blank Db Name - Should Throw IllegalArgumentException")
    void updateStatusSinergiaEntityTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.updateStatus(id, status, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All By Status - DRAFT Status - Should Return Ok")
    void findAllByStatusSinergiaEntityTest_DraftStatus_ShouldReturnOk() {
        // Given
        int[] status = { SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue() };

        // When
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(2);
        assertThat(entities.stream().allMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - PUBLISHED Status - Should Return Ok")
    void findAllByStatusSinergiaEntityTest_PublishedStatus_ShouldReturnOk() {
        // Given
        int[] status = { SinergiaEntity.SinergiaEntityStatus.PUBLISHED.getValue() };

        // When
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(4);
        assertThat(entities.stream().allMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Empty Status List - Should Return All Entities")
    void findAllByStatusSinergiaEntityTest_withEmptyStatusList_ShouldReturnAllEntities() {
        // Given
        int[] status = {};

        // When
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - All Status - Should Return All Entities")
    void findAllByStatusSinergiaEntityTest_AllStatus_ShouldReturnAllEntities() {
        // Given
        int[] status = { SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue(),
                        SinergiaEntity.SinergiaEntityStatus.PUBLISHED.getValue() };

        // When
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Null Status - Should Return All Entities")
    void findAllByStatusSinergiaEntityTest_withNullStatus_ShouldReturnAllEntities() {
        // When
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAllByStatus(null, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Blank Db Name - Should Throw IllegalArgumentException")
    void findAllByStatusSinergiaEntityTest_withBlankDbName_ShouldThrowIllegalArgumentException() {
        // Given
        int[] status = { SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue() };

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.findAllByStatus(status, "")
        );
    }

    @Test
    @DisplayName("Find All By Status - With Null Db Name - Should Throw IllegalArgumentException")
    void findAllByStatusSinergiaEntityTest_withNullDbName_ShouldThrowIllegalArgumentException() {
        // Given
        int[] status = { SinergiaEntity.SinergiaEntityStatus.DRAFT.getValue() };

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                sinergiaEntityUseCase.findAllByStatus(status, null)
        );
    }





}
