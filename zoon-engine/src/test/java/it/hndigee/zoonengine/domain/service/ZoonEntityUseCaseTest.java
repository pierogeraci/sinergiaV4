package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.TestContainersManagerLight;
import it.hndigee.zoonengine.application.inputport.Workflow2EntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityHierarchyListUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.*;
import it.hndigee.zoonengine.domain.model.search.*;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbAdapter;
import it.hndigee.zoonengine.infrastructure.persistence.entity.*;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonEntityResponseDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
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
class ZoonEntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "ZoonEntityModel";
    private static final String P2E_COLLECTION_NAME = "Property2Entity";
    private static final String HIERARCHY_COLLECTION_NAME = "ZoonEntityHierarchy";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";

    private static final String MOCK_TENANT_ID = "mockTenantId";
    private static final String CURRENT_USER = "currentUser";

    @Autowired
    private MongoDbAdapter<ZoonEntityHierarchyListDocument> zoonEntityHierarchyListMongoDbAdapter;
    @Autowired
    private MongoDbAdapter<Property2EntityDocument> entity2PropertiesMongoDbAdapter;
    @Autowired
    private MongoDbAdapter<ZoonEntityDocument> mongoDbAdapter;
    @Autowired
    private MongoDbAdapter<Workflow2EntityDocument> workflow2EntityMongoDbAdapter;
    @Autowired
    private ZoonEntityUseCase zoonEntityUseCase;
    @Autowired
    private ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase;
    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    @BeforeEach
    void setUp() {
        List<ZoonPropertyDocument> properties = createMockPropertyDocuments();
        createMockEntities(properties);
        createMockHierarchies();
        createMockProperty2EntityRelations();
    }

    @AfterEach
    void dropDb() {
        mongoDbAdapter.dropCollection(MOCK_TENANT_ID, COLLECTION_NAME);
        entity2PropertiesMongoDbAdapter.dropCollection(MOCK_TENANT_ID, P2E_COLLECTION_NAME);
        zoonEntityHierarchyListMongoDbAdapter.dropCollection(MOCK_TENANT_ID, HIERARCHY_COLLECTION_NAME);
        workflow2EntityMongoDbAdapter.dropCollection(MOCK_TENANT_ID, W2E_COLLECTION_NAME);
    }

    private ZoonWorkflow createDummyWorkflow() {
        ZoonProcess zoonProcess = new ZoonProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));
        zoonProcess.setNodes(Collections.emptyList());

        ZoonWorkflow zoonWorkflow = new ZoonWorkflow();
        zoonWorkflow.setId(new ObjectId());
        zoonWorkflow.setName("Test Workflow");
        zoonWorkflow.setProcess(zoonProcess);
        zoonWorkflow.setLabel("Test Workflow Label");

        return zoonWorkflow;
    }

    private List<ZoonPropertyDocument> createMockPropertyDocuments() {
        List<ZoonPropertyDocument> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            ZoonPropertyDocument doc = new ZoonPropertyDocument();
            doc.setId(testId(i));
            doc.setPropertyName("Test Property " + i);
            doc.setLabelIT("Test Property");
            doc.setLabelEN("Test Property EN");
            doc.setPlaceholderIT("Inserisci valore");
            doc.setPlaceholderEN("Enter value");
            doc.setType(ZoonProperty.ZoonPropertyType.STRING.name());
            doc.setWidget(ZoonProperty.ZoonPropertyWidget.TEXTBOX.name());
            doc.setFilters("filter1, filter2");
            doc.setOption(ZoonProperty.ZoonPropertyOption.STRING.name());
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

    private void createMockEntities(List<ZoonPropertyDocument> properties) {
        for (int i = 0; i < 5; i++) {
            ZoonEntityDocument entity = new ZoonEntityDocument();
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
            entity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY.name());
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
                entity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);
            }
            else {
                entity.setStatus(ZoonEntity.ZoonEntityStatus.PUBLISHED);
            }
            mongoDbAdapter.save(entity, MOCK_TENANT_ID, COLLECTION_NAME);
        }

        ZoonEntityDocument entity = new ZoonEntityDocument();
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
        entity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY.name());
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
        entity.setZoonDoc(true);
        entity.setProperties(new ArrayList<>());
        entity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);
        entity.setLatestVersion(true);
        mongoDbAdapter.save(entity, "mockTenantId", COLLECTION_NAME);
    }

    private ArrayList<ZoonPropertyDocument> getPropertySubset(int index, List<ZoonPropertyDocument> props) {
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
        ZoonEntityHierarchyListDocument doc = new ZoonEntityHierarchyListDocument();
        doc.setId(new ObjectId());
        doc.setEntityId(entityId);
        doc.setChildrenIds(new ArrayList<>(children));
        zoonEntityHierarchyListMongoDbAdapter.save(doc, MOCK_TENANT_ID, HIERARCHY_COLLECTION_NAME);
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
    void createZoonEntityTest_rootEntity_shouldReturnOk() {

        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setEntityName("Test Entity target");
        zoonEntity.setId(testId(15)); // 24 char ok
        zoonEntity.setTenantId(MOCK_TENANT_ID);
        zoonEntity.setParentId(null);
        zoonEntity.setCustom(false);
        zoonEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        zoonEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        zoonEntity.setIcon("icon target");
        zoonEntity.setColor("color target");
        zoonEntity.setSearchable(true);
        zoonEntity.setValidationRuleId(testId(1));
        zoonEntity.setSecurityRuleId(testId(2));
        zoonEntity.setTitleRuleId(testId(3));
        zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setJsScript("jsScript");
        zoonEntity.setDefaultLayoutId(testId(5));
        zoonEntity.setDefaultWorkflowId(testId(6));
        zoonEntity.setProperties(new ArrayList<>());
        zoonEntity.setContents(new ArrayList<>());
        zoonEntity.setPermissions(new ArrayList<>());
        zoonEntity.setActions(new ArrayList<>());
        zoonEntity.setTasks(new ArrayList<>());
        zoonEntity.setPolicies(new ArrayList<>());
        zoonEntity.setWorkflows(new ArrayList<>());
        zoonEntity.setLayouts(new ArrayList<>());
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.PUBLISHED);

        ZoonWorkflow dummyWorkflow = createDummyWorkflow();
        zoonEntity.getWorkflows().add(dummyWorkflow);
        zoonEntity.setDefaultWorkflowId(dummyWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        // When
        ZoonEntity createdEntity = zoonEntityUseCase.create(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target");
        assertThat(createdEntity.getStatus()).isEqualTo(ZoonEntity.ZoonEntityStatus.PUBLISHED);

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<ZoonEntityHierarchyList> hierarchyListByChildId = zoonEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).isEmpty();
    }

    @Test
    @DisplayName("Create - leaf Entity - Should Return Ok")
    void createZoonEntityTest_leafEntity_shouldReturnOk() {

        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setId(testId(14)); // 24 char ok
        zoonEntity.setEntityName("Test Entity target number 2");
        zoonEntity.setTenantId(MOCK_TENANT_ID);
        zoonEntity.setParentId(testId(2));
        zoonEntity.setCustom(false);
        zoonEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        zoonEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        zoonEntity.setIcon("icon target");
        zoonEntity.setColor("color target");
        zoonEntity.setSearchable(true);
        zoonEntity.setValidationRuleId(testId(1));
        zoonEntity.setSecurityRuleId(testId(2));
        zoonEntity.setTitleRuleId(testId(3));
        zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setJsScript("jsScript");
        zoonEntity.setDefaultLayoutId(testId(5));
        zoonEntity.setDefaultWorkflowId(testId(6));
        zoonEntity.setProperties(new ArrayList<>());
        zoonEntity.setContents(new ArrayList<>());
        zoonEntity.setPermissions(new ArrayList<>());
        zoonEntity.setActions(new ArrayList<>());
        zoonEntity.setTasks(new ArrayList<>());
        zoonEntity.setPolicies(new ArrayList<>());
        zoonEntity.setWorkflows(new ArrayList<>());
        zoonEntity.setLayouts(new ArrayList<>());
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.PUBLISHED);

        ZoonWorkflow dummyWorkflow = createDummyWorkflow();
        zoonEntity.getWorkflows().add(dummyWorkflow);
        zoonEntity.setDefaultWorkflowId(dummyWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        // When
        ZoonEntity createdEntity = zoonEntityUseCase.create(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target number 2");

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<ZoonEntityHierarchyList> hierarchyListByChildId = zoonEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).hasSize(3);
    }

    @Test
    @DisplayName("Create - Draft Entity - Should Return Ok")
    void createZoonEntityTest_DraftEntity_ShouldReturnOk() {
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setEntityName("Test Entity target");
        zoonEntity.setId(testId(14)); // 24 char ok
        zoonEntity.setTenantId(MOCK_TENANT_ID);
        zoonEntity.setParentId(null);
        zoonEntity.setCustom(false);
        zoonEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        zoonEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        zoonEntity.setIcon("icon target");
        zoonEntity.setColor("color target");
        zoonEntity.setSearchable(true);
        zoonEntity.setValidationRuleId(testId(1));
        zoonEntity.setSecurityRuleId(testId(2));
        zoonEntity.setTitleRuleId(testId(3));
        zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setJsScript("jsScript");
        zoonEntity.setDefaultLayoutId(testId(5));
        zoonEntity.setDefaultWorkflowId(testId(6));
        zoonEntity.setProperties(new ArrayList<>());
        zoonEntity.setContents(new ArrayList<>());
        zoonEntity.setPermissions(new ArrayList<>());
        zoonEntity.setActions(new ArrayList<>());
        zoonEntity.setTasks(new ArrayList<>());
        zoonEntity.setPolicies(new ArrayList<>());
        zoonEntity.setWorkflows(new ArrayList<>());
        zoonEntity.setLayouts(new ArrayList<>());
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);

        // When
        ZoonEntity createdEntity = zoonEntityUseCase.create(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(createdEntity).isNotNull();
        assertThat(createdEntity.getId()).isNotNull();
        assertThat(createdEntity.getEntityName()).isEqualTo("Test Entity target");
        assertThat(createdEntity.getStatus()).isEqualTo(ZoonEntity.ZoonEntityStatus.DRAFT);

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(createdEntity.getId(), MOCK_TENANT_ID);
        List<ZoonEntityHierarchyList> hierarchyListByChildId = zoonEntityHierarchyListUseCase.findByChildId(createdEntity.getId(), MOCK_TENANT_ID);

        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        assertThat(hierarchyListByChildId).isEmpty();
    }

    @Test
    @DisplayName("Create - With Non Existing ParentId - Should Throw ResourceNotFoundBusinessException")
    void createZoonEntityTest_withNonExistingParentId_shouldThrowResourceNotFoundBusinessException() {

        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setEntityName("Test Entity target number 3");
        zoonEntity.setId(testId(14)); // 24 char ok
        zoonEntity.setTenantId(MOCK_TENANT_ID);
        zoonEntity.setParentId(testId(99));
        zoonEntity.setCustom(false);
        zoonEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        zoonEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        zoonEntity.setIcon("icon target");
        zoonEntity.setColor("color target");
        zoonEntity.setSearchable(true);
        zoonEntity.setValidationRuleId(testId(1));
        zoonEntity.setSecurityRuleId(testId(2));
        zoonEntity.setTitleRuleId(testId(3));
        zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setJsScript("jsScript");
        zoonEntity.setDefaultLayoutId(testId(5));
        zoonEntity.setDefaultWorkflowId(testId(6));
        zoonEntity.setProperties(new ArrayList<>());
        zoonEntity.setContents(new ArrayList<>());
        zoonEntity.setPermissions(new ArrayList<>());
        zoonEntity.setActions(new ArrayList<>());
        zoonEntity.setTasks(new ArrayList<>());
        zoonEntity.setPolicies(new ArrayList<>());
        zoonEntity.setWorkflows(new ArrayList<>());
        zoonEntity.setLayouts(new ArrayList<>());
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityUseCase.create(zoonEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - With Blank Collection Name Should Return IllegalArgumentException")
    void createZoonEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setEntityName("Test Entity target");
        zoonEntity.setId(testId(14)); // 24 char ok
        zoonEntity.setTenantId(MOCK_TENANT_ID);
        zoonEntity.setParentId(null);
        zoonEntity.setCustom(false);
        zoonEntity.setLabelSingle(new Multilingual("Test Entity IT target", "Test Entity EN target"));
        zoonEntity.setLabelMulti(new Multilingual("Test Entities IT target", "Test Entities EN target"));
        zoonEntity.setIcon("icon target");
        zoonEntity.setColor("color target");
        zoonEntity.setSearchable(true);
        zoonEntity.setValidationRuleId(testId(1));
        zoonEntity.setSecurityRuleId(testId(2));
        zoonEntity.setTitleRuleId(testId(3));
        zoonEntity.setTemplateHtml(ZoonEntity.ZoonEntityTemplate.ENTITY);
        zoonEntity.setJsScript("jsScript");
        zoonEntity.setDefaultLayoutId(testId(5));
        zoonEntity.setDefaultWorkflowId(testId(6));
        zoonEntity.setProperties(new ArrayList<>());
        zoonEntity.setContents(new ArrayList<>());
        zoonEntity.setPermissions(new ArrayList<>());
        zoonEntity.setActions(new ArrayList<>());
        zoonEntity.setTasks(new ArrayList<>());
        zoonEntity.setPolicies(new ArrayList<>());
        zoonEntity.setWorkflows(new ArrayList<>());
        zoonEntity.setLayouts(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            // When
            zoonEntityUseCase.create(zoonEntity, "", CURRENT_USER);
        });
    }

    @Test
    @DisplayName("Find - With Null ID Should Throw IllegalArgumentException")
    void findZoonEntityByIdTest_NullIdShouldReturnIllegalArgumentException() {

        ObjectId id = testId(0);
        ZoonEntity foundEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);

        // Then
        assertThat(foundEntity).isNotNull();
        assertThat(foundEntity.getId()).isEqualTo(id);
        assertThat(foundEntity.getEntityName()).isEqualTo("Test Entity 0");
    }

    @Test
    @DisplayName("Find - With Blank Collection Name Should Return IllegalArgumentException")
    void findZoonEntityByIdTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find - With Null ID Should Throw IllegalArgumentException")
    void findZoonEntityByIdTest_withNullIdShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.findById(null, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void findZoonEntityByIdTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(14);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityUseCase.findById(nonExistentId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - root Entity - Should Return Ok")
    void updateZoonEntityTest_rootEntity_shouldReturnOk() {

        ObjectId id = testId(0);
        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        ZoonEntity newZoonEntity = zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);
        ZoonEntity oldZoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldZoonEntity.getId();
        ObjectId newEntityId = newZoonEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newZoonEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newZoonEntity).isNotNull();
        assertThat(oldZoonEntity).isNotNull();
        assertThat(newZoonEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newZoonEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldZoonEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 0");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(newEntityId, MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(4);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - tree Entity - Should Return Ok")
    void updateZoonEntityTest_treeEntity_shouldReturnOk() {

        ObjectId id = testId(1);
        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        ZoonEntity newZoonEntity = zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);
        ZoonEntity oldZoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldZoonEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newZoonEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newZoonEntity).isNotNull();
        assertThat(oldZoonEntity).isNotNull();
        assertThat(newZoonEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newZoonEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldZoonEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 1");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(newZoonEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(3);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - leaf Entity - Should Return Ok")
    void updateZoonEntityTest_leafEntity_shouldReturnOk() {

        ObjectId id = testId(3);
        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        // When
        ZoonEntity newZoonEntity = zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);
        ZoonEntity oldZoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldZoonEntity.getId();

        int oldVersion = mongoDbAdapter.findById(oldEntityId, MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);
        int newVersion = mongoDbAdapter.findById(newZoonEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newZoonEntity).isNotNull();
        assertThat(oldZoonEntity).isNotNull();
        assertThat(newZoonEntity.getId()).isNotEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newZoonEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(oldZoonEntity.getLabelSingle().getIt()).isEqualTo("Test Entity IT 3");
        assertThat(oldVersion).isNotNegative();
        assertThat(newVersion).isNotNegative();
        assertThat(oldVersion).isLessThan(newVersion);

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(newZoonEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).isEmpty();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityHierarchyListUseCase.findByEntityId(oldEntityId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Update - Draft Entity - Should Return Ok")
    void updateZoonEntityTest_DraftEntity_ShouldReturnOk() {
        ObjectId id = testId(1);
        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);

        // When
        ZoonEntity newZoonEntity = zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);
        ZoonEntity oldZoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        ObjectId oldEntityId = oldZoonEntity.getId();

        int newVersion = mongoDbAdapter.findById(newZoonEntity.getId(), MOCK_TENANT_ID, COLLECTION_NAME, ZoonEntityDocument.class)
                .map(ZoonEntityDocument::getVersion)
                .orElse(-1);

        // Then
        assertThat(newZoonEntity).isNotNull();
        assertThat(oldZoonEntity).isNotNull();
        assertThat(newZoonEntity.getId()).isEqualTo(oldEntityId);
        assertThat(oldEntityId).isEqualTo(id);
        assertThat(newZoonEntity.getLabelSingle().getIt()).isEqualTo("Updated IT");
        assertThat(newVersion).isZero();

        ZoonEntityHierarchyList hierarchyList = zoonEntityHierarchyListUseCase.findByEntityId(newZoonEntity.getId(), MOCK_TENANT_ID);
        assertThat(hierarchyList.getChildrenIds()).hasSize(3);
    }

    @Test
    @DisplayName("Update - With Blank Collection Name Should Return IllegalArgumentException")
    void updateZoonEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            // When
            zoonEntityUseCase.update(zoonEntity, "", CURRENT_USER);
        });
    }

    @Test
    @DisplayName("Update - With Null ID Should Throw IllegalArgumentException")
    void updateZoonEntityTest_withNullIdShouldThrowIllegalArgumentException() {
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setId(null);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void updateZoonEntityTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(14);
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setId(nonExistentId);
        zoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - Should Return Ok")
    void logicalDeleteZoonEntityTest_shouldReturnOk() {

        ObjectId id = testId(0);

        // When

        zoonEntityUseCase.deleteById(id, MOCK_TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityHierarchyListUseCase.findByEntityId(id, MOCK_TENANT_ID)
        );
        assertThat(zoonEntityHierarchyListUseCase.findByChildId(id, MOCK_TENANT_ID)).isEmpty();
    }

    @Test
    @DisplayName("Logical Delete - With Blank Collection Name Should Return IllegalArgumentException")
    void logicalDeleteZoonEntityTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        ObjectId id = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.deleteById(id, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - With Null ID Should Throw IllegalArgumentException")
    void logicalDeleteZoonEntityTest_withNullIdShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.deleteById(null, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Logical Delete - With Non-Existent ID Should Throw ResourceNotFoundBusinessException")
    void logicalDeleteZoonEntityTest_withNonExistentIdShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(15);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityUseCase.deleteById(nonExistentId, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All - Should Return All Entities")
    void findAllZoonEntitiesTest_shouldReturnAllEntities() {

        // When
        List<ZoonEntityResponseDTO> allZoonEntities = zoonEntityUseCase.findAll(MOCK_TENANT_ID);

        // Then
        assertThat(allZoonEntities).hasSize(6);
    }

    @Test
    @DisplayName("Find All - With Blank Collection Name Should Return IllegalArgumentException")
    void findAllZoonEntitiesTest_withBlankCollectionNameShouldReturnIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.findAll("")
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
        SearchResults<ZoonEntity> entities = zoonEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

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
        SearchResults<ZoonEntity> entities = zoonEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

        // Then
        assertThat(entities.getItems()).isEmpty();
    }

    @Test
    @DisplayName("Find by Name - Should Return Entity by Name")
    void findZoonEntityByNameTest_shouldReturnOk() {
        // Given
        String entityName = "Test Entity 0";

        // When
        ZoonEntity zoonEntity = zoonEntityUseCase.findByNameAndVersion(entityName, 0, MOCK_TENANT_ID);

        // Then
        assertThat(zoonEntity.getEntityName()).isEqualTo(entityName);
    }

    @Test
    @DisplayName("Find by Name - With Non-Existent Name Should Return Empty Optional")
    void findZoonEntityByNameTest_withNonExistentName_shouldReturnEmptyOptional() {
        // Given
        String nonExistentName = "Non Existent Entity";
        // Then
        Assertions.assertThrows(
                ResourceNotFoundBusinessException.class,
                () ->
                        zoonEntityUseCase.findByNameAndVersion(nonExistentName, 0, MOCK_TENANT_ID)

        );
    }

    @Test
    @DisplayName("Search - Should Return Ok")
    void searchZoonEntitiesTest_shouldReturnOk() {

        ZoonEntity oldZoonEntity = zoonEntityUseCase.findById(testId(0), MOCK_TENANT_ID);
        oldZoonEntity.setLabelSingle(new Multilingual("Updated IT", "Updated EN"));
        zoonEntityUseCase.update(oldZoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        SearchCriteria searchCriteria = new SearchCriteria();
        SearchFilter searchFilter = new SearchFilter("entityName", SearchOperationType.EQ, SearchLogicalCondition.AND, "Test Entity 0");
        searchCriteria.setFilters(Collections.singletonList(searchFilter));
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);
        SearchResults<ZoonEntity> searchResults = zoonEntityUseCase.search(searchCriteria, MOCK_TENANT_ID);

        // Then
        assertThat(searchResults.getItems()).hasSize(1);
        assertThat(searchResults.getItems().get(0).getEntityName()).isEqualTo("Test Entity 0");
        assertThat(searchResults.getItems().get(0).getLabelSingle().getIt()).isEqualTo("Updated IT");
    }

    @Test
    @DisplayName("Get Components by Entity ID - Should Return Ok")
    void getComponentsByEntityIdTest_shouldReturnOk() {
        ObjectId entityId = testId(2);
        List<ComponentDTO> components = zoonEntityUseCase.getComponentsByEntityId(entityId, MOCK_TENANT_ID);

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
                zoonEntityUseCase.getComponentsByEntityId(nonExistentId, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Null ID - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withNullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.getComponentsByEntityId(null, MOCK_TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Null Db Name - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withNullDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.getComponentsByEntityId(entityId, null)
        );
    }

    @Test
    @DisplayName("Get Components by Entity ID - Blank Db Name - Should Throw IllegalArgumentException")
    void getComponentsByEntityIdTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.getComponentsByEntityId(entityId, "")
        );
    }

    @Test
    @DisplayName("Get Contents - Should Return Ok")
    void getContentsTest_shouldReturnOk() {

        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.getContents("mockTenantId");

        assertThat(entities).hasSize(1);
        assertThat(entities.stream().anyMatch(e -> e.getId().equals(testId(25).toHexString()))).isTrue();
    }

    @Test
    @DisplayName("Get Contents - With Blank Db Name - Should Throw IllegalArgumentException")
    void getContentsTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.getContents("")
        );
    }

    @Test
    @DisplayName("Get Contents - With Null Db Name - Should Throw IllegalArgumentException")
    void getContentsTest_withNullDbName_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.getContents(null)
        );
    }


    @Test
    @DisplayName("Update Status - Draft To Public - Should Return Ok")
    void  updateStatusTest_DraftToPublic_ShouldReturnOk() {
        ObjectId id = testId(1);

        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);

        ZoonWorkflow dummyWorkflow = createDummyWorkflow();
        dummyWorkflow.setEntityId(id);

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(dummyWorkflow.getId());
        workflow2Entity.setChildrenIds(List.of(id));
        workflow2EntityUseCase.create(workflow2Entity, MOCK_TENANT_ID, CURRENT_USER);

        zoonEntity.getWorkflows().add(dummyWorkflow);
        zoonEntity.setDefaultWorkflowId(dummyWorkflow.getId());
        ZoonEntity updated = zoonEntityUseCase.update(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        ObjectId updatedId = updated.getId();
        updated.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);
        zoonEntityUseCase.simpleUpdate(updated, MOCK_TENANT_ID, CURRENT_USER);

        // When
        ZoonEntity updatedEntity = zoonEntityUseCase.updateStatus(updatedId, ZoonEntity.ZoonEntityStatus.PUBLISHED.getValue(), MOCK_TENANT_ID, CURRENT_USER);

        // Then
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getId()).isEqualTo(updatedId);
        assertThat(updatedEntity.getStatus()).isEqualTo(ZoonEntity.ZoonEntityStatus.PUBLISHED);
    }


    @Test
    @DisplayName("Update Status - Draft To Public Without Workflow - Should Throw BusinessRuleViolationException")
    void  updateStatusTest_DraftToPublic_ShouldThrowBusinessRuleViolationException() {
        ObjectId id = testId(1);

        ZoonEntity zoonEntity = zoonEntityUseCase.findById(id, MOCK_TENANT_ID);
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);

        zoonEntityUseCase.simpleUpdate(zoonEntity, MOCK_TENANT_ID, CURRENT_USER);

        int publishedValue = ZoonEntity.ZoonEntityStatus.PUBLISHED.getValue();

        // When
        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonEntityUseCase.updateStatus(id, publishedValue, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Public To Draft - Should Throw BusinessRuleViolationException")
    void updateStatusZoonEntityTest_PublicToDraft_ShouldThrowBusinessRuleViolationException() {
        ObjectId id = testId(0);
        int status = ZoonEntity.ZoonEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonEntityUseCase.updateStatus(id, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - With Non-Existent ID - Should Throw ResourceNotFoundBusinessException")
    void  updateStatus_WithNonExistentId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(99);
        int status = ZoonEntity.ZoonEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonEntityUseCase.updateStatus(nonExistentId, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - With Null ID - Should Throw IllegalArgumentException")
    void updateStatusZoonEntityTest_withNullId_shouldThrowIllegalArgumentException() {
        int status = ZoonEntity.ZoonEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.updateStatus(null, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Same Status - Should Throw IllegalArgumentException")
    void updateStatusZoonEntityTest_SameStatus_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = ZoonEntity.ZoonEntityStatus.PUBLISHED.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.updateStatus(id, status, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Non-Existent Status - Should Throw IllegalArgumentException")
    void updateStatusZoonEntityTest_NonExistentStatus_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.updateStatus(id, 99, MOCK_TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Null Db Name - Should Throw IllegalArgumentException")
    void updateStatusZoonEntityTest_withNullDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = ZoonEntity.ZoonEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.updateStatus(id, status, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Status - Blank Db Name - Should Throw IllegalArgumentException")
    void updateStatusZoonEntityTest_withBlankDbName_shouldThrowIllegalArgumentException() {
        ObjectId id = testId(0);
        int status = ZoonEntity.ZoonEntityStatus.DRAFT.getValue();

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.updateStatus(id, status, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find All By Status - DRAFT Status - Should Return Ok")
    void findAllByStatusZoonEntityTest_DraftStatus_ShouldReturnOk() {
        // Given
        int[] status = { ZoonEntity.ZoonEntityStatus.DRAFT.getValue() };

        // When
        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(2);
        assertThat(entities.stream().allMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - PUBLISHED Status - Should Return Ok")
    void findAllByStatusZoonEntityTest_PublishedStatus_ShouldReturnOk() {
        // Given
        int[] status = { ZoonEntity.ZoonEntityStatus.PUBLISHED.getValue() };

        // When
        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(4);
        assertThat(entities.stream().allMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Empty Status List - Should Return All Entities")
    void findAllByStatusZoonEntityTest_withEmptyStatusList_ShouldReturnAllEntities() {
        // Given
        int[] status = {};

        // When
        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - All Status - Should Return All Entities")
    void findAllByStatusZoonEntityTest_AllStatus_ShouldReturnAllEntities() {
        // Given
        int[] status = { ZoonEntity.ZoonEntityStatus.DRAFT.getValue(),
                        ZoonEntity.ZoonEntityStatus.PUBLISHED.getValue() };

        // When
        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.findAllByStatus(status, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Null Status - Should Return All Entities")
    void findAllByStatusZoonEntityTest_withNullStatus_ShouldReturnAllEntities() {
        // When
        List<ZoonEntityResponseDTO> entities = zoonEntityUseCase.findAllByStatus(null, MOCK_TENANT_ID);

        // Then
        assertThat(entities).hasSize(6);
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 0)).isTrue();
        assertThat(entities.stream().anyMatch(e -> e.getDeliveryStatus() == 1)).isTrue();
    }

    @Test
    @DisplayName("Find All By Status - With Blank Db Name - Should Throw IllegalArgumentException")
    void findAllByStatusZoonEntityTest_withBlankDbName_ShouldThrowIllegalArgumentException() {
        // Given
        int[] status = { ZoonEntity.ZoonEntityStatus.DRAFT.getValue() };

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.findAllByStatus(status, "")
        );
    }

    @Test
    @DisplayName("Find All By Status - With Null Db Name - Should Throw IllegalArgumentException")
    void findAllByStatusZoonEntityTest_withNullDbName_ShouldThrowIllegalArgumentException() {
        // Given
        int[] status = { ZoonEntity.ZoonEntityStatus.DRAFT.getValue() };

        // Then
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonEntityUseCase.findAllByStatus(status, null)
        );
    }





}
