package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaWorkflowUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Component2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";
    private static final String HIERARCHY_COLLECTION_NAME = "SinergiaEntityHierarchy";
    private static final String TENANT_ID = "mockTenantId";
    private static final String CURRENT_USER = "testUser";

    @Autowired
    private MongoDbOutputPort<SinergiaEntityHierarchyListDocument> sinergiaEntityHierarchyListOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaEntityDocument> sinergiaEntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Permission2EntityDocument> permission2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Component2PermissionDocument> property2PermissionDocumentMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Property2EntityDocument> property2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Action2EntityDocument> action2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Workflow2EntityDocument> workflow2EntityOutputPort;
    @Autowired
    private SinergiaPermissionUseCase zoonPermissionUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private SinergiaPropertyUseCase zoonPropertyUseCase;
    @Autowired
    private WorkflowUseCase workflowUseCase;
    @Autowired
    private Permission2EntityUseCase permission2EntityUseCase;
    @Autowired
    private SinergiaPermissionMapper zoonPermissionMapper;
    @Autowired
    private SinergiaPropertyMapper zoonPropertyMapper;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    @Autowired
    private Component2PermissionUseCase component2PermissionUseCase;
    @Autowired
    private Property2EntityUseCase property2EntityUseCase;
    @Autowired
    private Action2EntityUseCase action2EntityUseCase;
    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        createEntities();
        createHierarchyLists();
        createPermissionToEntityRelations();
        createPropertyToPermissionRelations();
        createPropertyToEntityRelations();
        createActionToEntityRelations();
        createWorkflowToEntityRelations();
    }

    @AfterEach
    void dropDb() {
        sinergiaEntityOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        permission2EntityOutputPort.dropCollection(TENANT_ID, P2E_COLLECTION_NAME);
        property2PermissionDocumentMongoDbOutputPort.dropCollection(TENANT_ID, P2P_COLLECTION_NAME);
        property2EntityOutputPort.dropCollection(TENANT_ID, PR2E_COLLECTION_NAME);
        sinergiaEntityHierarchyListOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        action2EntityOutputPort.dropCollection(TENANT_ID, A2E_COLLECTION_NAME);
        workflow2EntityOutputPort.dropCollection(TENANT_ID, W2E_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
        LinkedList<SinergiaWorkflowDocument> workflowList = createWorkflow();

        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(testId(1));
        entity.setEntityName("Test Entity 1");
        entity.setParentId(null);
        entity.setLabelSingleIT("Test Entity 1 IT");
        entity.setLabelSingleEN("Test Entity 1 EN");
        entity.setLabelMultiIT("Test Entity 1 Multi IT");
        entity.setLabelMultiEN("Test Entity 1 Multi EN");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setSearchable(true);
        entity.setCustom(false);
        entity.setProperties(new ArrayList<>(List.of(propertyList.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>());
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(2));
        entity.setEntityName("Test Entity 2");
        entity.setParentId(testId(1));
        entity.setLabelSingleIT("Test Entity 2 IT");
        entity.setLabelSingleEN("Test Entity 2 EN");
        entity.setLabelMultiIT("Test Entity 2 Multi IT");
        entity.setLabelMultiEN("Test Entity 2 Multi EN");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setSearchable(true);
        entity.setCustom(false);
        entity.setProperties(new ArrayList<>(List.of(propertyList.get(0), propertyList.get(2))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(3));
        entity.setEntityName("Test Entity 3");
        entity.setParentId(testId(1));
        entity.setLabelSingleIT("Test Entity 3 IT");
        entity.setLabelSingleEN("Test Entity 3 EN");
        entity.setLabelMultiIT("Test Entity 3 Multi IT");
        entity.setLabelMultiEN("Test Entity 3 Multi EN");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setSearchable(true);
        entity.setCustom(false);
        entity.setProperties(new ArrayList<>(List.of(propertyList.get(0), propertyList.get(1), propertyList.get(3))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(1))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(4));
        entity.setEntityName("Test Entity 4");
        entity.setParentId(testId(2));
        entity.setLabelSingleIT("Test Entity 4 IT");
        entity.setLabelSingleEN("Test Entity 4 EN");
        entity.setLabelMultiIT("Test Entity 4 Multi IT");
        entity.setLabelMultiEN("Test Entity 4 Multi EN");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setSearchable(true);
        entity.setCustom(false);
        entity.setProperties(new ArrayList<>(List.of(propertyList.get(0), propertyList.get(1), propertyList.get(2), propertyList.get(4))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
        entity.setWorkflows(new ArrayList<>());
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(5));
        entity.setEntityName("Test Entity 5");
        entity.setParentId(testId(3));
        entity.setLabelSingleIT("Test Entity 5 IT");
        entity.setLabelSingleEN("Test Entity 5 EN");
        entity.setLabelMultiIT("Test Entity 5 Multi IT");
        entity.setLabelMultiEN("Test Entity 5 Multi EN");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setSearchable(true);
        entity.setCustom(false);
        entity.setProperties(new ArrayList<>(List.of(propertyList.get(0), propertyList.get(1), propertyList.get(2), propertyList.get(4))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(3))));
        entity.setDefaultWorkflowId(workflowList.get(3).getId());
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);
    }

    private LinkedList<SinergiaPropertyDocument> createProperties() {
        LinkedList<SinergiaPropertyDocument> propertyList = new LinkedList<>();
        for (int i = 0; i < 5; i++) {
            SinergiaPropertyDocument property = new SinergiaPropertyDocument();
            property.setId(testId(i));
            property.setPropertyName("Test Property " + i);
            property.setLabelIT("Test Property " + i);
            property.setLabelEN("Test Property EN " + i);
            property.setType(SinergiaProperty.ZoonPropertyType.STRING.name());
            property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX.name());
            property.setOption(SinergiaProperty.ZoonPropertyOption.STRING.name());
            property.setSearchable(true);
            property.setSortable(true);
            property.setTableColumn(true);
            property.setLookupTableColumn(false);
            propertyList.add(property);
        }
        return propertyList;
    }

    private LinkedList<ComponentDocument> createPropertyRepresentations() {
        LinkedList<ComponentDocument> propertyRepresentationList = new LinkedList<>();

        ComponentDocument representation = new ComponentDocument();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEnLabel("Test Property " + 0);
        representation.setSubName("Test Property EN " + 0);
        representation.setEntityId(testId(1));
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(1));
        representation.setName("Test Property " + 1);
        representation.setEnLabel("Test Property " + 1);
        representation.setSubName("Test Property EN " + 1);
        representation.setEntityId(testId(2));
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(2));
        representation.setName("Test Property " + 2);
        representation.setEnLabel("Test Property " + 2);
        representation.setSubName("Test Property EN " + 2);
        representation.setEntityId(testId(3));
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(3));
        representation.setName("Test Property " + 3);
        representation.setEnLabel("Test Property " + 3);
        representation.setSubName("Test Property EN " + 3);
        representation.setEntityId(testId(4));
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(4));
        representation.setName("Test Property " + 4);
        representation.setEnLabel("Test Property " + 4);
        representation.setSubName("Test Property EN " + 4);
        representation.setEntityId(testId(3));
        propertyRepresentationList.add(representation);

        return propertyRepresentationList;
    }

    private LinkedList<SinergiaPermissionDocument> createPermissions() {
        LinkedList<ComponentDocument> zoonPropertyList = createPropertyRepresentations();

        LinkedList<SinergiaPermissionDocument> permissionList = new LinkedList<>();
        SinergiaPermissionDocument doc = new SinergiaPermissionDocument();
        doc.setId(testId(0));
        doc.setName("testPermission");
        doc.setLabel("Test Permission");
        doc.setReadableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3), zoonPropertyList.get(4)));
        doc.setWritableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3), zoonPropertyList.get(4)));
        doc.setAddableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3), zoonPropertyList.get(4)));
        doc.setRemovableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3), zoonPropertyList.get(4)));
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(1));
        doc.setName("testPermission2");
        doc.setLabel("Test Permission 2");
        doc.setReadableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3)));
        doc.setWritableComponent(List.of());
        doc.setAddableComponent(List.of());
        doc.setRemovableComponent(List.of());
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(2));
        doc.setName("testPermission3");
        doc.setLabel("Test Permission 3");
        doc.setReadableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(3)));
        doc.setWritableComponent(List.of());
        doc.setAddableComponent(List.of());
        doc.setRemovableComponent(List.of());
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(3));
        doc.setName("testPermission4");
        doc.setLabel("Test Permission 4");
        doc.setReadableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(1)));
        doc.setWritableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(4)));
        doc.setAddableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(4)));
        doc.setRemovableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(4)));
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(4));
        doc.setName("testPermission5");
        doc.setLabel("Test Permission 5");
        doc.setReadableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(1), zoonPropertyList.get(3)));
        doc.setWritableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(1), zoonPropertyList.get(3)));
        doc.setAddableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(1), zoonPropertyList.get(3)));
        doc.setRemovableComponent(List.of(zoonPropertyList.get(0), zoonPropertyList.get(1), zoonPropertyList.get(3)));
        permissionList.add(doc);

        return permissionList;
    }

    private LinkedList<SinergiaActionDocument> createAction() {
        LinkedList<SinergiaActionDocument> zoonActionDocumentList = new LinkedList<>();
        SinergiaActionDocument zoonActionDocument = new SinergiaActionDocument();
        zoonActionDocument.setId(testId(0));
        zoonActionDocument.setName("Test Action 0");
        zoonActionDocument.setLabelIT("Test Action IT 0");
        zoonActionDocument.setLabelEN("Test Action EN 0");
        zoonActionDocument.setRuleId(testId(0));
        zoonActionDocument.setType("Salva");
        zoonActionDocumentList.add(zoonActionDocument);

        zoonActionDocument = new SinergiaActionDocument();
        zoonActionDocument.setId(testId(1));
        zoonActionDocument.setName("Test Action 1");
        zoonActionDocument.setLabelIT("Test Action IT 1");
        zoonActionDocument.setLabelEN("Test Action EN 1");
        zoonActionDocument.setRuleId(testId(1));
        zoonActionDocument.setType("Salva");
        zoonActionDocumentList.add(zoonActionDocument);

        zoonActionDocument = new SinergiaActionDocument();
        zoonActionDocument.setId(testId(2));
        zoonActionDocument.setName("Test Action 2");
        zoonActionDocument.setLabelIT("Test Action IT 2");
        zoonActionDocument.setLabelEN("Test Action EN 2");
        zoonActionDocument.setRuleId(testId(2));
        zoonActionDocument.setType("Salva");
        zoonActionDocumentList.add(zoonActionDocument);

        zoonActionDocument = new SinergiaActionDocument();
        zoonActionDocument.setId(testId(3));
        zoonActionDocument.setName("Test Action 3");
        zoonActionDocument.setLabelIT("Test Action IT 3");
        zoonActionDocument.setLabelEN("Test Action EN 3");
        zoonActionDocument.setRuleId(testId(3));
        zoonActionDocumentList.add(zoonActionDocument);
        zoonActionDocument.setType("Salva");
        zoonActionDocument = new SinergiaActionDocument();

        zoonActionDocument.setId(testId(4));
        zoonActionDocument.setName("Test Action 4");
        zoonActionDocument.setLabelIT("Test Action IT 4");
        zoonActionDocument.setLabelEN("Test Action EN 4");
        zoonActionDocument.setRuleId(testId(4));
        zoonActionDocument.setType("Elimina");
        zoonActionDocumentList.add(zoonActionDocument);

        return zoonActionDocumentList;
    }

    private LinkedList<SinergiaWorkflowDocument> createWorkflow() {
        LinkedList<SinergiaWorkflowDocument> workflowList = new LinkedList<>();
        SinergiaWorkflowDocument workflow = new SinergiaWorkflowDocument();
        workflow.setId(testId(0));
        workflow.setName("Test Workflow 0");
        workflow.setLabel("Test Workflow IT 0");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcessDocument());
        workflow.getProcess().setId(testId(0));
        workflow.getProcess().setContainer("Test Container 0");
        workflow.getProcess().setNodes(new ArrayList<>(0));
        workflowList.add(workflow);

        workflow = new SinergiaWorkflowDocument();
        workflow.setId(testId(0));
        workflow.setName("Test Workflow 0");
        workflow.setLabel("Test Workflow IT 0");
        workflow.setEntityId(testId(3));
        workflow.setProcess(new SinergiaProcessDocument());
        workflow.getProcess().setId(testId(0));
        workflow.getProcess().setContainer("Test Container 0");
        workflow.getProcess().setNodes(new ArrayList<>(0));
        workflowList.add(workflow);

        workflow = new SinergiaWorkflowDocument();
        workflow.setId(testId(1));
        workflow.setName("Test Workflow 1");
        workflow.setLabel("Test Workflow IT 1");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcessDocument());
        workflow.getProcess().setId(testId(0));
        workflow.getProcess().setContainer("Test Container 1");
        workflow.getProcess().setNodes(new ArrayList<>(0));
        workflowList.add(workflow);

        workflow = new SinergiaWorkflowDocument();
        workflow.setId(testId(2));
        workflow.setName("Test Workflow 2");
        workflow.setLabel("Test Workflow IT 2");
        workflow.setEntityId(testId(5));
        workflow.setProcess(new SinergiaProcessDocument());
        workflow.getProcess().setId(testId(0));
        workflow.getProcess().setContainer("Test Container 2");
        workflow.getProcess().setNodes(new ArrayList<>(0));
        workflowList.add(workflow);

        return workflowList;
    }

    private void createHierarchyLists() {
        saveHierarchy(testId(1), List.of(testId(2), testId(3), testId(4), testId(5)));
        saveHierarchy(testId(2), List.of(testId(4), testId(5)));
        saveHierarchy(testId(3), new ArrayList<>());
        saveHierarchy(testId(4), List.of(testId(5)));
        saveHierarchy(testId(5), new ArrayList<>());
    }

    private void saveHierarchy(ObjectId entityId, List<ObjectId> children) {
        SinergiaEntityHierarchyListDocument hierarchy = new SinergiaEntityHierarchyListDocument();
        hierarchy.setId(new ObjectId());
        hierarchy.setEntityId(entityId);
        hierarchy.setChildrenIds(new ArrayList<>(children));
        sinergiaEntityHierarchyListOutputPort.save(hierarchy, TENANT_ID, HIERARCHY_COLLECTION_NAME);
    }

    private void createPermissionToEntityRelations() {
        savePermissionToEntity(testId(0), List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        savePermissionToEntity(testId(1), List.of(testId(2), testId(4), testId(5)));
        savePermissionToEntity(testId(2), List.of(testId(1), testId(3)));
        savePermissionToEntity(testId(3), List.of(testId(4), testId(5)));
        savePermissionToEntity(testId(4), List.of(testId(3)));
    }

    private void savePermissionToEntity(ObjectId permissionId, List<ObjectId> entityIds) {
        Permission2EntityDocument doc = new Permission2EntityDocument(permissionId, entityIds);
        permission2EntityOutputPort.save(doc, TENANT_ID, P2E_COLLECTION_NAME);
    }

    private void createPropertyToPermissionRelations() {
        savePropertyToPermission(testId(0), List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));
        savePropertyToPermission(testId(1), List.of(testId(3), testId(4)));
        savePropertyToPermission(testId(2), List.of(testId(1)));
        savePropertyToPermission(testId(3), List.of(testId(0), testId(2), testId(4)));
        savePropertyToPermission(testId(4), List.of(testId(0), testId(1), testId(3)));
    }

    private void savePropertyToPermission(ObjectId propertyId, List<ObjectId> permissionIds) {
        Component2PermissionDocument doc = new Component2PermissionDocument(propertyId, permissionIds);
        property2PermissionDocumentMongoDbOutputPort.save(doc, TENANT_ID, P2P_COLLECTION_NAME);
    }

    private void createPropertyToEntityRelations() {
        savePropertyToEntity(testId(0), List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(1), List.of(testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(2), List.of(testId(2), testId(4), testId(5)));
        savePropertyToEntity(testId(3), List.of(testId(3)));
        savePropertyToEntity(testId(4), List.of(testId(4), testId(5)));
    }

    private void savePropertyToEntity(ObjectId propertyId, List<ObjectId> entityIds) {
        Property2EntityDocument doc = new Property2EntityDocument(propertyId, entityIds);
        property2EntityOutputPort.save(doc, TENANT_ID, PR2E_COLLECTION_NAME);
    }

    private void createActionToEntityRelations() {
        saveActionToEntity(testId(0), List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        saveActionToEntity(testId(1), List.of(testId(3)));
        saveActionToEntity(testId(2), List.of(testId(4), testId(5)));
        saveActionToEntity(testId(3), List.of(testId(3)));
        saveActionToEntity(testId(4), List.of(testId(4), testId(5)));
    }

    private void saveActionToEntity(ObjectId actionId, List<ObjectId> entityIds) {
        Action2EntityDocument doc = new Action2EntityDocument(actionId, entityIds);
        action2EntityOutputPort.save(doc, TENANT_ID, A2E_COLLECTION_NAME);
    }

    private void createWorkflowToEntityRelations() {
        saveWorkflowToEntity(testId(0), List.of(testId(2), testId(3)));
        saveWorkflowToEntity(testId(1), List.of(testId(2)));
        saveWorkflowToEntity(testId(2), List.of(testId(5)));
    }

    private void saveWorkflowToEntity(ObjectId workflowId, List<ObjectId> entityIds) {
        Workflow2EntityDocument doc = new Workflow2EntityDocument(workflowId, entityIds);
        workflow2EntityOutputPort.save(doc, TENANT_ID, W2E_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new workflow")
    void createWorkflow_ShouldCreateNewWorkflow() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("New Workflow");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        SinergiaWorkflow createdWorkflow = workflowUseCase.create(workflow, testId(2), TENANT_ID, CURRENT_USER);

        assertThat(createdWorkflow).isNotNull();
        assertThat(createdWorkflow.getId()).isNotNull();
        assertThat(createdWorkflow.getName()).isEqualTo("New Workflow");
        assertThat(createdWorkflow.getLabel()).isEqualTo("New Workflow IT");

        Workflow2Entity workflow2Entity = workflow2EntityUseCase.findByWorkflowId(createdWorkflow.getId(), TENANT_ID);
        assertThat(workflow2Entity).isNotNull();
        assertThat(workflow2Entity.getChildrenIds()).hasSize(1);

        ObjectId newEntityId = workflow2Entity.getChildrenIds().get(0);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);

        assertThat(entity).isNotNull();
        assertThat(entity.getWorkflows()).hasSize(3);
        assertThat(entity.getWorkflows().stream().anyMatch(w -> w.getId().equals(createdWorkflow.getId()))).isTrue();
    }

    @Test
    @DisplayName("Create - Null Workflow - Should Throw IllegalArgumentException")
    void createWorkflow_NullWorkflow_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.create(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Workflow Name - Should Throw IllegalArgumentException")
    void createWorkflow_BlankName_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            workflowUseCase.create(workflow, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Workflow Name - Should Throw IllegalArgumentException")
    void createWorkflow_NullName_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName(null);
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            workflowUseCase.create(workflow, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Entity ID - Should Throw IllegalArgumentException")
    void createWorkflow_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("New Workflow");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(null);
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.create(workflow, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void createWorkflow_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("New Workflow");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(999)); // Non-existent entity ID
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.create(workflow, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Name Already Exists - Should Throw BusinessRuleViolationException")
    void createWorkflow_NameAlreadyExists_ShouldThrowBusinessRuleViolationException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("Test Workflow 0"); // This name already exists
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            workflowUseCase.create(workflow, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createWorkflow_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("New Workflow");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.create(workflow, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createWorkflow_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("New Workflow");
        workflow.setLabel("New Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("New Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.create(workflow, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Should Return Workflow")
    void findByIdAndEntityId_ShouldReturnWorkflow() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaWorkflow foundWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);

        assertThat(foundWorkflow).isNotNull();
        assertThat(foundWorkflow.getId()).isEqualTo(workflowId);
        assertThat(foundWorkflow.getEntityId()).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Non-existent Workflow - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NonExistentWorkflow_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId workflowId = testId(999); // Non-existent workflow ID
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Non-existent Entity - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NonExistentEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Workflow ID - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullWorkflowId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByIdAndEntityId(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Entity ID - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByIdAndEntityId(workflowId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                workflowUseCase.findByIdAndEntityId(workflowId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                workflowUseCase.findByIdAndEntityId(workflowId, entityId, "")
        );
    }

    @Test
    @DisplayName("Find By Name - Should Return Workflow")
    void findByName_ShouldReturnWorkflow() {
        String workflowName = "Test Workflow 0";
        ObjectId entityId = testId(2);

        Optional<SinergiaWorkflow> foundWorkflow = workflowUseCase.findByName(workflowName, TENANT_ID);

        assertThat(foundWorkflow).isPresent();
        assertThat(foundWorkflow.get().getName()).isEqualTo(workflowName);
        assertThat(foundWorkflow.get().getEntityId()).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Find By Name - Non-existent Workflow - Should Return Empty Optional")
    void findByName_NonExistentWorkflow_ShouldReturnEmptyOptional() {
        String workflowName = "Non-existent Workflow";

        Optional<SinergiaWorkflow> foundWorkflow = workflowUseCase.findByName(workflowName, TENANT_ID);

        assertThat(foundWorkflow).isNotPresent();
    }

    @Test
    @DisplayName("Find By Name - Null Workflow Name - Should Throw IllegalArgumentException")
    void findByName_NullWorkflowName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByName(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Workflow Name - Should Throw IllegalArgumentException")
    void findByName_BlankWorkflowName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByName("", TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowIllegalArgumentException() {
        String workflowName = "Test Workflow 0";

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByName(workflowName, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        String workflowName = "Test Workflow 0";

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findByName(workflowName, "")
        );
    }

    @Test
    @DisplayName("Find All - Should Return All Workflows")
    void findAll_ShouldReturnAllWorkflows() {
        List<SinergiaWorkflow> workflows = workflowUseCase.findAll(TENANT_ID);

        assertThat(workflows).hasSize(3); // We created 3 workflows in the setup
        assertThat(workflows.stream().anyMatch(w -> w.getName().equals("Test Workflow 0"))).isTrue();
        assertThat(workflows.stream().anyMatch(w -> w.getName().equals("Test Workflow 1"))).isTrue();
        assertThat(workflows.stream().anyMatch(w -> w.getName().equals("Test Workflow 2"))).isTrue();
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Update - Should Update Existing Workflow")
    void updateWorkflow_ShouldUpdateExistingWorkflow() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        SinergiaWorkflow existingWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);

        existingWorkflow.setLabel("Updated Workflow Label IT");
        existingWorkflow.getProcess().setContainer("Updated Container");

        SinergiaWorkflow updatedWorkflow = workflowUseCase.update(existingWorkflow, entityId, TENANT_ID, CURRENT_USER, true);

        assertThat(updatedWorkflow).isNotNull();
        assertThat(updatedWorkflow.getId()).isNotEqualTo(workflowId);
        assertThat(updatedWorkflow.getEntityId()).isNotEqualTo(entityId);
        assertThat(updatedWorkflow.getLabel()).isEqualTo("Updated Workflow Label IT");
        assertThat(updatedWorkflow.getProcess().getContainer()).isEqualTo("Updated Container");

        ObjectId newEntityId = updatedWorkflow.getEntityId();

        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getWorkflows()).hasSize(2);
        assertThat(newEntity.getWorkflows().stream().anyMatch(w -> w.getId().equals(updatedWorkflow.getId()))).isTrue();

        Workflow2Entity newWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(updatedWorkflow.getId(), TENANT_ID);
        assertThat(newWorkflow2Entity).isNotNull();
        assertThat(newWorkflow2Entity.getChildrenIds()).hasSize(1);

        Workflow2Entity oldWorkflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);
        assertThat(oldWorkflow2Entity).isNotNull();
        assertThat(oldWorkflow2Entity.getChildrenIds()).doesNotContain(newEntityId);
        assertThat(oldWorkflow2Entity.getChildrenIds()).doesNotContain(entityId);
    }

    @Test
    @DisplayName("Update - Null Workflow - Should Throw IllegalArgumentException")
    void updateWorkflow_NullWorkflow_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.update(null, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Workflow ID - Should Throw IllegalArgumentException")
    void updateWorkflow_NullWorkflowId_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setName("Updated Workflow");
        workflow.setLabel("Updated Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("Updated Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                workflowUseCase.update(workflow, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Entity ID - Should Throw IllegalArgumentException")
    void updateWorkflow_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(testId(0));
        workflow.setName("Updated Workflow");
        workflow.setLabel("Updated Workflow IT");
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("Updated Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.update(workflow, null, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Non-existent Workflow - Should Throw ResourceNotFoundBusinessException")
    void updateWorkflow_NonExistentWorkflow_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(testId(999)); // Non-existent workflow ID
        workflow.setName("Updated Workflow");
        workflow.setLabel("Updated Workflow IT");
        workflow.setEntityId(testId(2));
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("Updated Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                workflowUseCase.update(workflow, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateWorkflow_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(testId(0));
        workflow.setName("Updated Workflow");
        workflow.setLabel("Updated Workflow IT");
        workflow.setEntityId(testId(999)); // Non-existent entity ID
        workflow.setProcess(new SinergiaProcess());
        workflow.getProcess().setId(testId(3));
        workflow.getProcess().setContainer("Updated Container");
        workflow.getProcess().setNodes(new ArrayList<>());

        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.update(workflow, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Update Workflow Name - Should Throw BusinessRuleViolationException")
    void updateWorkflow_UpdateWorkflowName_ShouldThrowBusinessRuleViolationException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        SinergiaWorkflow existingWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);

        existingWorkflow.setName("New Workflow Name");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            workflowUseCase.update(existingWorkflow, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void updateWorkflow_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        SinergiaWorkflow existingWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);

        existingWorkflow.setLabel("Updated Workflow Label IT");
        existingWorkflow.getProcess().setContainer("Updated Container");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.update(existingWorkflow, entityId, null, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void updateWorkflow_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);
        SinergiaWorkflow existingWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);

        existingWorkflow.setLabel("Updated Workflow Label IT");
        existingWorkflow.getProcess().setContainer("Updated Container");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.update(existingWorkflow, entityId, "", CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Delete Workflow")
    void deleteById_ShouldDeleteWorkflow() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaWorkflow existingWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, TENANT_ID);
        assertThat(existingWorkflow).isNotNull();

        ObjectId newEntityId = workflowUseCase.deleteById(workflowId, entityId, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.findByIdAndEntityId(workflowId, newEntityId, TENANT_ID)
        );

        Workflow2Entity workflow2Entity = workflow2EntityUseCase.findByWorkflowId(workflowId, TENANT_ID);
        assertThat(workflow2Entity).isNotNull();
        assertThat(workflow2Entity.getChildrenIds()).doesNotContain(newEntityId);
        assertThat(workflow2Entity.getChildrenIds()).contains(testId(3));

        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getWorkflows().stream().noneMatch(workflow -> workflow.getId().equals(workflow2Entity.getId()))).isTrue();
    }

    @Test
    @DisplayName("Delete By Id - Null Workflow ID - Should Throw IllegalArgumentException")
    void deleteById_NullWorkflowId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Entity ID - Should Throw IllegalArgumentException")
    void deleteById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.deleteById(workflowId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non-existent Workflow ID - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentWorkflowId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId workflowId = testId(999); // Non-existent workflow ID
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.deleteById(workflowId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.deleteById(workflowId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Workflow Is Default - Should Throw BusinessRuleViolationException")
    void deleteById_WorkflowIsDefault_ShouldThrowBusinessRuleViolationException() {
        ObjectId workflowId = testId(2);
        ObjectId entityId = testId(5);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            workflowUseCase.deleteById(workflowId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.deleteById(workflowId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId workflowId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.deleteById(workflowId, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Should Return Workflows")
    void getAllWorkflowsByEntityId_ShouldReturnWorkflows() {
        ObjectId entityId = testId(2);

        List<SinergiaWorkflow> workflows = workflowUseCase.getAllWorkflowsByEntityId(entityId, TENANT_ID);

        assertThat(workflows).hasSize(2); // Entity 2 has 2 workflows
        assertThat(workflows.stream().anyMatch(w -> w.getName().equals("Test Workflow 0"))).isTrue();
        assertThat(workflows.stream().anyMatch(w -> w.getName().equals("Test Workflow 1"))).isTrue();
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Empty Entity - Should Return Empty List")
    void getAllWorkflowsByEntityId_EmptyEntity_ShouldReturnEmptyList() {
        ObjectId entityId = testId(4); // Entity 4 has no workflows

        List<SinergiaWorkflow> workflows = workflowUseCase.getAllWorkflowsByEntityId(entityId, TENANT_ID);

        assertThat(workflows).isEmpty();
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Non-existent Entity - Should Throw ResourceNotFoundBusinessException")
    void getAllWorkflowsByEntityId_NonExistentEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            workflowUseCase.getAllWorkflowsByEntityId(entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Null Entity ID - Should Throw IllegalArgumentException")
    void getAllWorkflowsByEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.getAllWorkflowsByEntityId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void getAllWorkflowsByEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.getAllWorkflowsByEntityId(entityId, null)
        );
    }

    @Test
    @DisplayName("Get All Workflows By Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void getAllWorkflowsByEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            workflowUseCase.getAllWorkflowsByEntityId(entityId, "")
        );
    }
}
