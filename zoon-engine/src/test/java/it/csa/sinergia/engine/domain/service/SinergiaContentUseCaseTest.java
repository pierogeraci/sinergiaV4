package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Content2EntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaContentUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaContentUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Component2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";
    private static final String C2E_COLLECTION_NAME = "Content2Entity";
    private static final String P2S_COLLECTION_NAME = "Property2Structured";
    private static final String C2L_COLLECTION_NAME = "Component2Layout";
    private static final String L2E_COLLECTION_NAME = "Layout2Entity";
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
    private MongoDbOutputPort<Content2EntityDocument> content2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Property2StructuredDocument> property2StructuredOutputPort;
    @Autowired
    private MongoDbOutputPort<Component2LayoutDocument> component2LayoutOutputPort;
    @Autowired
    private MongoDbOutputPort<Layout2EntityDocument> layout2EntityOutputPort;
    @Autowired
    private SinergiaContentUseCase zoonContentUseCase;
    @Autowired
    private Content2EntityUseCase content2EntityUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        createEntities();
        createHierarchyLists();
        createPermissionToEntityRelations();
        createComponentToPermissionRelations();
        createPropertyToEntityRelations();
        createActionToEntityRelations();
        createPropertyToStructuredRelations();
        createWorkflowToEntityRelations();
        createContentToEntityRelations();
        createLayoutToEntityRelations();
        createComponentToLayoutRelations();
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
        content2EntityOutputPort.dropCollection(TENANT_ID, C2E_COLLECTION_NAME);
        component2LayoutOutputPort.dropCollection(TENANT_ID, C2L_COLLECTION_NAME);
        layout2EntityOutputPort.dropCollection(TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaStructuredPropertyDocument> structuredPropertyList = createStructuredProperties(propertyList);
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
        LinkedList<SinergiaWorkflowDocument> workflowList = createWorkflow();
        LinkedList<SinergiaContentDocument> contentList = createContents();
        LinkedList<SinergiaLayoutDocument> layoutList = createLayouts(); // <-- aggiunto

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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredPropertyList.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>());
        entity.setContents(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(0)))); // <-- collego layout
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setLatestVersion(true);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredPropertyList.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        entity.setContents(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(1)))); // <-- collego layout
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setLatestVersion(true);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredPropertyList.get(0), structuredPropertyList.get(2))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(1))));
        entity.setContents(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(2)))); // <-- collego layout
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setLatestVersion(true);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredPropertyList.get(0), structuredPropertyList.get(1))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
        entity.setWorkflows(new ArrayList<>());
        entity.setContents(new ArrayList<>(List.of(contentList.get(0))));
        entity.setLayouts(new ArrayList<>()); // nessun layout per ora
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setLatestVersion(true);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredPropertyList.get(0), structuredPropertyList.get(1))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(3))));
        entity.setDefaultWorkflowId(workflowList.get(3).getId());
        entity.setContents(new ArrayList<>(List.of(contentList.get(1))));
        entity.setLayouts(new ArrayList<>()); // nessun layout per ora
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setLatestVersion(true);
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(6));
        entity.setEntityName("Test Entity " + 6);
        entity.setTenantId("mockTenantId");
        entity.setParentId(null);
        entity.setLabelSingleIT("Test Entity IT " + 6);
        entity.setLabelSingleEN("Test Entity EN " + 6);
        entity.setLabelMultiIT("Test Entities IT " + 6);
        entity.setLabelMultiEN("Test Entities EN " + 6);
        entity.setIcon("icon" + 6);
        entity.setColor("color" + 6);
        entity.setSearchable(true);
        entity.setValidationRuleId(testId(1));
        entity.setSecurityRuleId(testId(2));
        entity.setTitleRuleId(testId(3));
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJsScript("jsScript" + 6);
        entity.setDefaultLayoutId(testId(5));
        entity.setDefaultWorkflowId(testId(6));
        entity.setContents(new ArrayList<>());
        entity.setPermissions(new ArrayList<>());
        entity.setActions(new ArrayList<>());
        entity.setTasks(new ArrayList<>());
        entity.setPolicies(new ArrayList<>());
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(3))));
        entity.setDefaultWorkflowId(workflowList.get(3).getId());
        entity.setLayouts(new ArrayList<>());
        entity.setVersion(0);
        entity.setSinergiaDoc(true);
        entity.setProperties(new ArrayList<>());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        entity.setLatestVersion(true);
        entity.setContents(new ArrayList<>());
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(7));
        entity.setEntityName("Test Entity " + 7);
        entity.setParentId(testId(6));
        entity.setLabelSingleIT("Test Entity IT " + 7);
        entity.setLabelSingleEN("Test Entity EN " + 7);
        entity.setLabelMultiIT("Test Entities IT " + 7);
        entity.setLabelMultiEN("Test Entities EN " + 7);
        entity.setSearchable(true);
        entity.setValidationRuleId(testId(1));
        entity.setSecurityRuleId(testId(2));
        entity.setTitleRuleId(testId(3));
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJsScript("jsScript" + 6);
        entity.setDefaultLayoutId(testId(5));
        entity.setDefaultWorkflowId(testId(6));
        entity.setContents(new ArrayList<>());
        entity.setPermissions(new ArrayList<>());
        entity.setActions(new ArrayList<>());
        entity.setTasks(new ArrayList<>());
        entity.setPolicies(new ArrayList<>());
        entity.setWorkflows(new ArrayList<>(List.of()));
        entity.setLayouts(new ArrayList<>());
        entity.setVersion(0);
        entity.setSinergiaDoc(true);
        entity.setProperties(new ArrayList<>());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        entity.setContents(new ArrayList<>());
        entity.setLatestVersion(true);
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

    private LinkedList<SinergiaStructuredPropertyDocument> createStructuredProperties(LinkedList<SinergiaPropertyDocument> propertyList) {
        LinkedList<SinergiaStructuredPropertyDocument> structuredPropertyList = new LinkedList<>();
        SinergiaStructuredPropertyDocument structuredProperty = new SinergiaStructuredPropertyDocument();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("Test Structured Property " + 0);
        structuredProperty.setLabelIT("Test Structured Property " + 0);
        structuredProperty.setLabelEN("Test Structured Property EN " + 0);
        structuredProperty.setPlaceholderIT("Inserisci valore IT " + 0);
        structuredProperty.setPlaceholderEN("Insert value EN " + 0);
        structuredProperty.setAddRowListener("addRowListener" + 0);
        structuredProperty.setRemoveRowListener("removeRowListener" + 0);
        structuredProperty.setProperties(List.of(propertyList.get(1), propertyList.get(2)));
        structuredPropertyList.add(structuredProperty);

        structuredProperty = new SinergiaStructuredPropertyDocument();
        structuredProperty.setId(testId(11));
        structuredProperty.setName("Test Structured Property " + 1);
        structuredProperty.setLabelIT("Test Structured Property " + 1);
        structuredProperty.setLabelEN("Test Structured Property EN " + 1);
        structuredProperty.setPlaceholderIT("Inserisci valore IT " + 1);
        structuredProperty.setPlaceholderEN("Insert value EN " + 1);
        structuredProperty.setAddRowListener("addRowListener" + 1);
        structuredProperty.setRemoveRowListener("removeRowListener" + 1);
        structuredProperty.setProperties(List.of(propertyList.get(0), propertyList.get(3)));
        structuredPropertyList.add(structuredProperty);

        structuredProperty = new SinergiaStructuredPropertyDocument();
        structuredProperty.setId(testId(12));
        structuredProperty.setName("Test Structured Property " + 2);
        structuredProperty.setLabelIT("Test Structured Property " + 2);
        structuredProperty.setLabelEN("Test Structured Property EN " + 2);
        structuredProperty.setPlaceholderIT("Inserisci valore IT " + 2);
        structuredProperty.setPlaceholderEN("Insert value EN " + 2);
        structuredProperty.setAddRowListener("addRowListener" + 2);
        structuredProperty.setRemoveRowListener("removeRowListener" + 2);
        structuredProperty.setProperties(List.of(propertyList.get(0), propertyList.get(1), propertyList.get(4)));
        structuredPropertyList.add(structuredProperty);

        return structuredPropertyList;
    }

    private LinkedList<ComponentDocument> createComponents() {
        LinkedList<ComponentDocument> componentsList = new LinkedList<>();

        ComponentDocument representation = new ComponentDocument();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(1));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(1));
        representation.setName("Test Property " + 1);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(2));
        representation.setName("Test Property " + 2);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(3));
        representation.setName("Test Property " + 3);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(4));
        representation.setName("Test Property " + 4);
        representation.setEntityId(testId(4));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(5));
        representation.setName("Test Entity 5");
        representation.setEntityId(testId(6));
        representation.setProperties(false);
        representation.setStructuredProperties(false);
        representation.setContent(true);
        componentsList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(10));
        representation.setName("Test Structured Property " + 0);
        representation.setEntityId(testId(4));
        representation.setProperties(false);
        representation.setStructuredProperties(true);
        representation.setContent(false);
        componentsList.add(representation);

        return componentsList;
    }

    private LinkedList<SinergiaPermissionDocument> createPermissions() {
        LinkedList<ComponentDocument> componentsList = createComponents();

        LinkedList<SinergiaPermissionDocument> permissionList = new LinkedList<>();
        SinergiaPermissionDocument doc = new SinergiaPermissionDocument();
        doc.setId(testId(0));
        doc.setName("testPermission");
        doc.setLabel("Test Permission");
        doc.setReadableComponent(List.of(componentsList.get(0), componentsList.get(3), componentsList.get(4)));
        doc.setWritableComponent(List.of(componentsList.get(0), componentsList.get(3), componentsList.get(4)));
        doc.setAddableComponent(List.of(componentsList.get(0), componentsList.get(3), componentsList.get(4)));
        doc.setRemovableComponent(List.of(componentsList.get(0), componentsList.get(3), componentsList.get(4)));
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(1));
        doc.setName("testPermission2");
        doc.setLabel("Test Permission 2");
        doc.setReadableComponent(List.of(componentsList.get(0), componentsList.get(3)));
        doc.setWritableComponent(List.of());
        doc.setAddableComponent(List.of());
        doc.setRemovableComponent(List.of());
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(2));
        doc.setName("testPermission3");
        doc.setLabel("Test Permission 3");
        doc.setReadableComponent(List.of(componentsList.get(0), componentsList.get(3)));
        doc.setWritableComponent(List.of());
        doc.setAddableComponent(List.of());
        doc.setRemovableComponent(List.of());
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(3));
        doc.setName("testPermission4");
        doc.setLabel("Test Permission 4");
        doc.setReadableComponent(List.of(componentsList.get(0), componentsList.get(1)));
        doc.setWritableComponent(List.of(componentsList.get(0), componentsList.get(4)));
        doc.setAddableComponent(List.of(componentsList.get(0), componentsList.get(4)));
        doc.setRemovableComponent(List.of(componentsList.get(0), componentsList.get(4)));
        permissionList.add(doc);

        doc = new SinergiaPermissionDocument();
        doc.setId(testId(4));
        doc.setName("testPermission5");
        doc.setLabel("Test Permission 5");
        doc.setReadableComponent(List.of(componentsList.get(0), componentsList.get(1), componentsList.get(3)));
        doc.setWritableComponent(List.of(componentsList.get(0), componentsList.get(1), componentsList.get(3), componentsList.get(5)));
        doc.setAddableComponent(List.of(componentsList.get(0), componentsList.get(1), componentsList.get(3)));
        doc.setRemovableComponent(List.of(componentsList.get(0), componentsList.get(1), componentsList.get(3)));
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

    private LinkedList<SinergiaContentDocument> createContents() {
        LinkedList<SinergiaContentDocument> contentList = new LinkedList<>();
        SinergiaContentDocument content = new SinergiaContentDocument();
        content.setId(testId(90));
        content.setContentId(testId(6));
        content.setContentName("Test Entity " + 6);
        content.setEntityId(testId(4));
        content.setEntityName("Test Entity " + 4);
        content.setMultiple(true);
        content.setLabelIT("Test content IT " + 0);
        content.setLabelEN("Test content EN " + 0);
        content.setPlaceholderIT("Inserisci valore IT " + 0);
        content.setPlaceholderEN("Insert value EN " + 0);
        contentList.add(content);

        content = new SinergiaContentDocument();
        content.setId(testId(91));
        content.setContentId(testId(7));
        content.setContentName("Test Entity " + 7);
        content.setEntityId(testId(5));
        content.setEntityName("Test Entity " + 5);
        content.setMultiple(false);
        content.setLabelIT("Test content IT " + 1);
        content.setLabelEN("Test content EN " + 1);
        content.setPlaceholderIT("Inserisci valore IT " + 1);
        content.setPlaceholderEN("Insert value EN " + 1);
        contentList.add(content);

        return contentList;
    }

    private LinkedList<SinergiaAccordionComponentDocument> createAccordionComponents() {
        LinkedList<SinergiaAccordionComponentDocument> componentList = new LinkedList<>();

        SinergiaAccordionComponentDocument c = new SinergiaAccordionComponentDocument();
        c.setId(testId(120));
        c.setComponentId(testId(0)); // property 0
        c.setComponentName("Test Property 0");
        c.setRow(0);
        c.setStartingCol(0);
        c.setEndingCol(6);
        c.setContent(false);
        c.setProperty(true);
        c.setStructProperty(false);
        componentList.add(c);

        c = new SinergiaAccordionComponentDocument();
        c.setId(testId(121));
        c.setComponentId(testId(1)); // property 1
        c.setComponentName("Test Property 1");
        c.setRow(0);
        c.setStartingCol(6);
        c.setEndingCol(12);
        c.setContent(false);
        c.setProperty(true);
        c.setStructProperty(false);
        componentList.add(c);

        c = new SinergiaAccordionComponentDocument();
        c.setId(testId(122));
        c.setComponentId(testId(10)); // structured property 0
        c.setComponentName("Test Structured Property 0");
        c.setRow(1);
        c.setStartingCol(0);
        c.setEndingCol(12);
        c.setContent(false);
        c.setProperty(false);
        c.setStructProperty(true);
        componentList.add(c);

        return componentList;
    }

    private LinkedList<SinergiaAccordionDocument> createAccordions() {
        LinkedList<SinergiaAccordionComponentDocument> accordionComponents = createAccordionComponents();
        LinkedList<SinergiaAccordionDocument> accordionList = new LinkedList<>();

        SinergiaAccordionDocument a = new SinergiaAccordionDocument();
        a.setId(testId(110));
        a.setName("Test Accordion 110");
        a.setLabelIT("Test Accordion IT 110");
        a.setLabelEN("Test Accordion EN 110");
        a.setRow(0);
        a.setMobile(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        a.setTablet(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        a.setLaptop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        a.setDesktop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        accordionList.add(a);

        a = new SinergiaAccordionDocument();
        a.setId(testId(111));
        a.setName("Test Accordion 111");
        a.setLabelIT("Test Accordion IT 111");
        a.setLabelEN("Test Accordion EN 111");
        a.setRow(1);
        a.setMobile(new ArrayList<>(List.of(accordionComponents.get(2))));
        a.setTablet(new ArrayList<>(List.of(accordionComponents.get(2))));
        a.setLaptop(new ArrayList<>(List.of(accordionComponents.get(2))));
        a.setDesktop(new ArrayList<>(List.of(accordionComponents.get(2))));
        accordionList.add(a);

        return accordionList;
    }

    private LinkedList<SinergiaLayoutDocument> createLayouts() {
        LinkedList<SinergiaAccordionDocument> accordions = createAccordions();
        LinkedList<SinergiaLayoutDocument> layoutList = new LinkedList<>();

        SinergiaLayoutDocument l = new SinergiaLayoutDocument();
        l.setId(testId(100));
        l.setName("Test Layout 100");
        l.setEntityId(testId(1));
        l.setAccordions(new ArrayList<>(List.of(accordions.get(0), accordions.get(1))));
        layoutList.add(l);

        l = new SinergiaLayoutDocument();
        l.setId(testId(101));
        l.setName("Test Layout 101");
        l.setEntityId(testId(2));
        l.setAccordions(new ArrayList<>(List.of(accordions.get(0))));
        layoutList.add(l);

        l = new SinergiaLayoutDocument();
        l.setId(testId(102));
        l.setName("Test Layout 102");
        l.setEntityId(testId(3));
        l.setAccordions(new ArrayList<>(List.of(accordions.get(1))));
        layoutList.add(l);

        return layoutList;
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

    private void createComponentToPermissionRelations() {
        saveComponentToPermission(testId(0), List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));
        saveComponentToPermission(testId(1), List.of(testId(3), testId(4)));
        saveComponentToPermission(testId(2), List.of(testId(1)));
        saveComponentToPermission(testId(3), List.of(testId(0), testId(2), testId(4)));
        saveComponentToPermission(testId(4), List.of(testId(0), testId(1), testId(3)));
        saveComponentToPermission(testId(91), List.of(testId(4)));
    }

    private void saveComponentToPermission(ObjectId componentId, List<ObjectId> permissionIds) {
        Component2PermissionDocument doc = new Component2PermissionDocument(componentId, permissionIds);
        property2PermissionDocumentMongoDbOutputPort.save(doc, TENANT_ID, P2P_COLLECTION_NAME);
    }

    private void createPropertyToEntityRelations() {
        savePropertyToEntity(testId(0), List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(1), List.of(testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(2), List.of(testId(2), testId(4), testId(5)));
        savePropertyToEntity(testId(3), List.of(testId(3)));
        savePropertyToEntity(testId(4), List.of(testId(4), testId(5)));
        savePropertyToEntity(testId(10), List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(11), List.of(testId(2), testId(4), testId(5)));
        savePropertyToEntity(testId(12), List.of(testId(3)));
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

    private void createPropertyToStructuredRelations() {
        savePropertyToStructured(testId(0), List.of(testId(11), testId(12)));
        savePropertyToStructured(testId(1), List.of(testId(10), testId(12)));
        savePropertyToStructured(testId(2), List.of(testId(10)));
        savePropertyToStructured(testId(3), List.of(testId(11)));
        savePropertyToStructured(testId(4), List.of(testId(12)));
    }

    private void savePropertyToStructured(ObjectId propertyId, List<ObjectId> structuredIds) {
        Property2StructuredDocument property2Structured = new Property2StructuredDocument(propertyId, structuredIds);
        property2StructuredOutputPort.save(property2Structured, TENANT_ID, CURRENT_USER);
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

    private void createContentToEntityRelations() {
        saveContentToEntity(testId(90), testId(6), List.of(testId(4)));
        saveContentToEntity(testId(91), testId(7), List.of(testId(5)));
    }

    private void saveContentToEntity(ObjectId contentId, ObjectId entityId, List<ObjectId> entityIds) {
        Content2EntityDocument doc = new Content2EntityDocument(contentId, entityId, new ArrayList<>(entityIds));
        content2EntityOutputPort.save(doc, TENANT_ID, C2E_COLLECTION_NAME);
    }

    private void createLayoutToEntityRelations() {
        saveLayoutToEntity(testId(100), List.of(testId(1)));
        saveLayoutToEntity(testId(101), List.of(testId(2)));
        saveLayoutToEntity(testId(102), List.of(testId(3)));
    }

    private void saveLayoutToEntity(ObjectId layoutId, List<ObjectId> entityIds) {
        Layout2EntityDocument doc = new Layout2EntityDocument(layoutId, entityIds);
        layout2EntityOutputPort.save(doc, TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createComponentToLayoutRelations() {
        saveComponentToLayout(testId(0), List.of(testId(100), testId(101))); // property 0
        saveComponentToLayout(testId(1), List.of(testId(100)));             // property 1
        saveComponentToLayout(testId(10), List.of(testId(100), testId(102))); // structured property
        saveComponentToLayout(testId(120), List.of(testId(100)));           // accordion component
        saveComponentToLayout(testId(121), List.of(testId(100)));           // accordion component
        saveComponentToLayout(testId(122), List.of(testId(101), testId(102))); // accordion component
    }

    private void saveComponentToLayout(ObjectId componentId, List<ObjectId> layoutIds) {
        Component2LayoutDocument doc = new Component2LayoutDocument(componentId, layoutIds);
        component2LayoutOutputPort.save(doc, TENANT_ID, C2L_COLLECTION_NAME);
    }


    @Test
    @DisplayName("Create Content - Should Create Content")
    void createContentTest_ShouldCreateContent() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);
        ObjectId contentReferenceId = testId(6);

        SinergiaContent createdContent = zoonContentUseCase.create(newContent, entityId, TENANT_ID, CURRENT_USER);

        assertThat(createdContent).isNotNull();
        assertThat(createdContent.getId()).isNotNull();
        assertThat(createdContent.getLabel().getIt()).isEqualTo("New Content IT");

        Content2Entity content2Entity = content2EntityUseCase.findByContentId(createdContent.getId(), TENANT_ID);
        assertThat(content2Entity).isNotNull();
        assertThat(content2Entity.getChildrenIds()).hasSize(1);

        ObjectId newEntityId = content2Entity.getChildrenIds().get(0);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);

        assertThat(entity).isNotNull();
        assertThat(entity.getContents()).hasSize(1);
        assertThat(entity.getContents().get(0).getId()).isEqualTo(createdContent.getId());
        assertThat(entity.getContents().get(0).getContent().getId()).isEqualTo(contentReferenceId);
    }

    @Test
    @DisplayName("Create Content - Entity Not Found - Should Throw ResourceNotFoundBusinessException")
    void createContentTest_EntityNotFound_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.create(newContent, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Content Reference Not Found - Should Throw ResourceNotFoundBusinessException")
    void createContentTest_ContentReferenceNotFound_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(999), "Non-existent Entity", null, null, null)); // Non-existent content reference ID
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.create(newContent, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Null Content - Should Throw IllegalArgumentException")
    void createContentTest_NullContent_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(null, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Null Entity ID - Should Throw IllegalArgumentException")
    void createContentTest_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(newContent, null, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Null Content Reference - Should Throw IllegalArgumentException")
    void createContentTest_NullContentReference_ShouldThrowIllegalArgumentException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(null); // Null content reference
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(newContent, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Null Content Reference ID - Should Throw IllegalArgumentException")
    void createContentTest_NullContentReferenceId_ShouldThrowIllegalArgumentException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(null, "Test Entity 6", null, null, null)); // Null content reference ID
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(newContent, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Null Db Name - Should Throw IllegalArgumentException")
    void createContentTest_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(newContent, entityId, null, CURRENT_USER));
    }

    @Test
    @DisplayName("Create Content - Blank Db Name - Should Throw IllegalArgumentException")
    void createContentTest_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaContent newContent = new SinergiaContent();
        newContent.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        newContent.setEntity(new Reference(testId(3), "Test Entity 3", null, null, null));
        newContent.setMultiple(true);
        newContent.setLabel(new Multilingual("New Content IT", "New Content EN"));
        newContent.setPlaceholder(new Multilingual("Inserisci nuovo contenuto IT", "Insert new content EN"));

        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.create(newContent, entityId, "   ", CURRENT_USER));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Should Return Content")
    void findByIdAndEntityIdTest_ShouldReturnContent() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        SinergiaContent content = zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID);

        assertThat(content).isNotNull();
        assertThat(content.getId()).isEqualTo(contentId);
        assertThat(content.getEntity().getId()).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Content Not Exists - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityIdTest_ContentNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(999); // Non-existent content ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Entity Not Exists - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityIdTest_EntityNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999); // Non-existent entity ID
        ObjectId contentId = testId(90);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Content ID - Should Throw IllegalArgumentException")
    void findByIdAndEntityIdTest_NullContentId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.findByIdAndEntityId(null, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Entity ID - Should Throw IllegalArgumentException")
    void findByIdAndEntityIdTest_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(90);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, null, TENANT_ID));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityIdTest_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, entityId, null));
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityIdTest_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, entityId, "   "));
    }

    @Test
    @DisplayName("Update Content - Update Label - Should Update Content")
    void updateContentTest_UpdateLabel_ShouldUpdateContent() {
        ObjectId entityId = testId(5);
        ObjectId contentId = testId(91);

        SinergiaContent existingContent = zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID);
        assertThat(existingContent).isNotNull();
        assertThat(existingContent.getLabel().getIt()).isEqualTo("Test content IT 1");

        existingContent.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));

        SinergiaContent updatedContent = zoonContentUseCase.update(existingContent, entityId, TENANT_ID, CURRENT_USER);

        assertThat(updatedContent).isNotNull();
        assertThat(updatedContent.getId()).isNotEqualTo(contentId);
        assertThat(updatedContent.getLabel().getIt()).isEqualTo("Updated Content IT");

        Content2Entity content2Entity = content2EntityUseCase.findByContentId(updatedContent.getId(), TENANT_ID);
        assertThat(content2Entity).isNotNull();
        assertThat(content2Entity.getChildrenIds()).hasSize(1);

        ObjectId newEntityId = content2Entity.getChildrenIds().get(0);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getContents()).hasSize(1);
        assertThat(entity.getContents().get(0).getId()).isEqualTo(updatedContent.getId());
        assertThat(entity.getContents().get(0).getContent().getId()).isEqualTo(existingContent.getContent().getId());

        Content2Entity oldContent2Entity = content2EntityUseCase.findByContentId(contentId, TENANT_ID);
        assertThat(oldContent2Entity).isNotNull();
        assertThat(oldContent2Entity.getChildrenIds()).hasSize(1);
        assertThat(oldContent2Entity.getChildrenIds().get(0)).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Update Content - Update Content Reference - Should Throw BusinessRuleViolationException")
    void updateContentTest_UpdateContentReference_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        SinergiaContent existingContent = zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID);
        assertThat(existingContent).isNotNull();
        assertThat(existingContent.getLabel().getIt()).isEqualTo("Test content IT 0");

        existingContent.setContent(new Reference(testId(7), "Test Entity 7", null, null, null));

        Assertions.assertThrows(BusinessRuleViolationException.class, () -> zoonContentUseCase.update(existingContent, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Content Not Exists - Should Throw ResourceNotFoundBusinessException")
    void updateContentTest_ContentNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(999); // Non-existent content ID

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(contentId);
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(entityId, "Test Entity 4", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.update(contentToUpdate, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Entity Not Exists - Should Throw ResourceNotFoundBusinessException")
    void updateContentTest_EntityNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999); // Non-existent entity ID
        ObjectId contentId = testId(90);

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(contentId);
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(entityId, "Non-existent Entity", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.update(contentToUpdate, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Null Content - Should Throw IllegalArgumentException")
    void updateContentTest_NullContent_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.update(null, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Null Entity ID - Should Throw IllegalArgumentException")
    void updateContentTest_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(90);

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(contentId);
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(testId(4), "Test Entity 4", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.update(contentToUpdate, null, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Null Content ID - Should Throw IllegalArgumentException")
    void updateContentTest_NullContentId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(null); // Null content ID
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(entityId, "Test Entity 4", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.update(contentToUpdate, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Null Db Name - Should Throw IllegalArgumentException")
    void updateContentTest_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(contentId);
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(entityId, "Test Entity 4", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.update(contentToUpdate, entityId, null, CURRENT_USER));
    }

    @Test
    @DisplayName("Update Content - Blank Db Name - Should Throw IllegalArgumentException")
    void updateContentTest_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId contentId = testId(90);

        SinergiaContent contentToUpdate = new SinergiaContent();
        contentToUpdate.setId(contentId);
        contentToUpdate.setContent(new Reference(testId(6), "Test Entity 6", null, null, null));
        contentToUpdate.setEntity(new Reference(entityId, "Test Entity 4", null, null, null));
        contentToUpdate.setMultiple(true);
        contentToUpdate.setLabel(new Multilingual("Updated Content IT", "Updated Content EN"));
        contentToUpdate.setPlaceholder(new Multilingual("Inserisci contenuto aggiornato IT", "Insert updated content EN"));

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.update(contentToUpdate, entityId, "   ", CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Should Delete Content")
    void deleteContentTest_ShouldDeleteContent() {
        ObjectId entityId = testId(5);
        ObjectId contentId = testId(91);

        SinergiaContent existingContent = zoonContentUseCase.findByIdAndEntityId(contentId, entityId, TENANT_ID);
        assertThat(existingContent).isNotNull();

        SinergiaEntity newEntity = zoonContentUseCase.deleteById(contentId, entityId, TENANT_ID, CURRENT_USER);
        ObjectId newEntityId = newEntity.getId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.findByIdAndEntityId(contentId, newEntityId, TENANT_ID));

        Content2Entity relation = content2EntityUseCase.findByContentId(contentId, TENANT_ID);
        assertThat(relation).isNotNull();
        assertThat(relation.getChildrenIds()).hasSize(1);
        assertThat(relation.getChildrenIds().get(0)).isEqualTo(entityId);


        SinergiaEntity entity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getContents()).isEmpty();
    }

    @Test
    @DisplayName("Delete Content - Content Not Exists - Should Throw ResourceNotFoundBusinessException")
    void deleteContentTest_ContentNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(5);
        ObjectId contentId = testId(999); // Non-existent content ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.deleteById(contentId, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Entity Not Exists - Should Throw ResourceNotFoundBusinessException")
    void deleteContentTest_EntityNotExists_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999); // Non-existent entity ID
        ObjectId contentId = testId(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonContentUseCase.deleteById(contentId, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Null Content ID - Should Throw IllegalArgumentException")
    void deleteContentTest_NullContentId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(5);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Null Entity ID - Should Throw IllegalArgumentException")
    void deleteContentTest_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId contentId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.deleteById(contentId, null, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Null Db Name - Should Throw IllegalArgumentException")
    void deleteContentTest_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(5);
        ObjectId contentId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.deleteById(contentId, entityId, null, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Content - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteContentTest_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(5);
        ObjectId contentId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonContentUseCase.deleteById(contentId, entityId, "   ", CURRENT_USER));
    }

    @Test
    @DisplayName("Delete Referenced Entity - Should Delete Entity And Its References")
    void deleteReferencedEntityTest_ShouldDeleteEntityAndItsReferences() {
        ObjectId entityId = testId(5);

        SinergiaEntity existingEntity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(existingEntity).isNotNull();
        assertThat(existingEntity.getContents()).hasSize(1);

        List<Content2Entity> byReferenceId = content2EntityUseCase.findByReferenceId(entityId, TENANT_ID);

        sinergiaEntityUseCase.deleteById(entityId, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> sinergiaEntityUseCase.findById(entityId, TENANT_ID));

        for (Content2Entity relation : byReferenceId) {
            for (ObjectId childId : relation.getChildrenIds()) {
                SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
                assertThat(childEntity).isNotNull();
                assertThat(childEntity.getContents()).isEmpty();
            }
        }
    }

    @Test
    @DisplayName("Update Referenced Entity - Should Update Entity and its References")
    void updateReferencedEntityTest_ShouldUpdateEntityAndItsReferences() {
        ObjectId entityId = testId(5);

        SinergiaEntity existingEntity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(existingEntity).isNotNull();
        assertThat(existingEntity.getContents()).hasSize(1);

        existingEntity.setLabelSingle(new Multilingual("Updated Entity 5", "Updated Entity 5 EN"));

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.update(existingEntity, TENANT_ID, CURRENT_USER);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getId()).isNotEqualTo(entityId);

        ObjectId newEntityId = updatedEntity.getId();

        List<Content2Entity> byReferenceId = content2EntityUseCase.findByReferenceId(newEntityId, TENANT_ID);

        for (Content2Entity relation : byReferenceId) {
            for (ObjectId childId : relation.getChildrenIds()) {
                SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
                assertThat(childEntity).isNotNull();
                assertThat(childEntity.getContents()).hasSize(1);
                assertThat(childEntity.getContents().get(0).getContent().getId()).isEqualTo(newEntityId);
            }
        }
    }
}
