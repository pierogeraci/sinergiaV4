package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaEntityMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPropertyDTO;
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
class SinergiaPropertyUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String P2J_COLLECTION_NAME = "Permission2Job";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Component2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String P2S_COLLECTION_NAME = "Property2Structured";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";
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
    private MongoDbOutputPort<Property2StructuredDocument> property2StructuredOutputPort;
    @Autowired
    private MongoDbOutputPort<Workflow2EntityDocument> workflow2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Component2LayoutDocument> component2LayoutOutputPort;
    @Autowired
    private MongoDbOutputPort<Layout2EntityDocument> layout2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Permission2JobDocument> permission2JobOutputPort;
    @Autowired
    private SinergiaPermissionUseCase zoonPermissionUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private SinergiaPropertyUseCase zoonPropertyUseCase;
    @Autowired
    private SinergiaStructuredPropertyUseCase zoonStructuredPropertyUseCase;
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
    private Property2StructuredUseCase property2StructuredUseCase;
    @Autowired
    private Component2LayoutUseCase component2LayoutUseCase;
    @Autowired
    private Action2EntityUseCase action2EntityUseCase;
    @Autowired
    private Layout2EntityUseCase layout2EntityUseCase;
    @Autowired
    private SinergiaEntityMapper sinergiaEntityMapper;
    @Autowired
    private SinergiaEntityDocumentMapper sinergiaEntityDocumentMapper;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        createEntities();
        createHierarchyLists();
        createPermissionToEntityRelations();
        createPermissionToJob();
        createComponentToPermissionRelations();
        createPropertyToEntityRelations();
        createActionToEntityRelations();
        createPropertyToStructuredRelations();
        createWorkflowToEntityRelations();
        createLayoutToEntityRelations();
        createComponentToLayoutRelations();

        cleanPropertiesEntityId();
    }

    @AfterEach
    void dropDb() {
        sinergiaEntityOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        permission2EntityOutputPort.dropCollection(TENANT_ID, P2E_COLLECTION_NAME);
        property2PermissionDocumentMongoDbOutputPort.dropCollection(TENANT_ID, P2P_COLLECTION_NAME);
        property2EntityOutputPort.dropCollection(TENANT_ID, PR2E_COLLECTION_NAME);
        sinergiaEntityHierarchyListOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        action2EntityOutputPort.dropCollection(TENANT_ID, A2E_COLLECTION_NAME);
        property2StructuredOutputPort.dropCollection(TENANT_ID, P2S_COLLECTION_NAME);
        workflow2EntityOutputPort.dropCollection(TENANT_ID, W2E_COLLECTION_NAME);
        component2LayoutOutputPort.dropCollection(TENANT_ID, C2L_COLLECTION_NAME);
        layout2EntityOutputPort.dropCollection(TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaStructuredPropertyDocument> structuredProperties = createStructuredProperties(propertyList);
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
        LinkedList<SinergiaWorkflowDocument> workflowList = createWorkflow();
        LinkedList<SinergiaLayoutDocument> layoutList = createLayout();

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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setLayouts(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        entity.setDefaultWorkflowId(workflowList.get(0).getId());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setLayouts(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        entity.setDefaultWorkflowId(workflowList.get(0).getId());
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0), structuredProperties.get(2))));
        entity.setJobs(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(2))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(1))));
        entity.setDefaultWorkflowId(workflowList.get(1).getId());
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0), structuredProperties.get(1))));
        entity.setJobs(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(3))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        entity.setDefaultWorkflowId(workflowList.get(0).getId());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0), structuredProperties.get(1))));
        entity.setJobs(new ArrayList<>());
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(1))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(3))));
        entity.setDefaultWorkflowId(workflowList.get(3).getId());
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
            if (i == 0) property.setEntityId(testId(1));
            else if (i == 1 || i == 3) property.setEntityId(testId(3));
            else if (i == 2) property.setEntityId(testId(2));
            else property.setEntityId(testId(4));
        }
        return propertyList;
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

    private LinkedList<SinergiaAccordionComponentDocument> createAccordionComponents() {
        LinkedList<SinergiaAccordionComponentDocument> componentList = new LinkedList<>();
        SinergiaAccordionComponentDocument component = new SinergiaAccordionComponentDocument();
        component.setId(testId(120));
        component.setComponentId(testId(0));
        component.setComponentName("Test Property 0");
        component.setRow(0);
        component.setStartingCol(0);
        component.setEndingCol(6);
        component.setContent(false);
        component.setProperty(true);
        component.setStructProperty(false);
        componentList.add(component);

        component = new SinergiaAccordionComponentDocument();
        component.setId(testId(121));
        component.setComponentId(testId(1));
        component.setComponentName("Test Property 1");
        component.setRow(0);
        component.setStartingCol(6);
        component.setEndingCol(12);
        component.setContent(false);
        component.setProperty(true);
        component.setStructProperty(false);
        componentList.add(component);

        component = new SinergiaAccordionComponentDocument();
        component.setId(testId(122));
        component.setComponentId(testId(10));
        component.setComponentName("Test Structured Property 0");
        component.setRow(1);
        component.setStartingCol(0);
        component.setEndingCol(12);
        component.setContent(false);
        component.setProperty(false);
        component.setStructProperty(true);
        componentList.add(component);

        return componentList;
    }

    private LinkedList<SinergiaAccordionDocument> createAccordions() {
        LinkedList<SinergiaAccordionComponentDocument> accordionComponents = createAccordionComponents();

        LinkedList<SinergiaAccordionDocument> accordionList = new LinkedList<>();
        SinergiaAccordionDocument accordion = new SinergiaAccordionDocument();
        accordion.setId(testId(110));
        accordion.setName("Test Accordion 110");
        accordion.setLabelIT("Test Accordion IT 110");
        accordion.setLabelEN("Test Accordion EN 110");
        accordion.setRow(0);
        accordion.setMobile(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1), accordionComponents.get(2))));
        accordion.setTablet(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1), accordionComponents.get(2))));
        accordion.setLaptop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1), accordionComponents.get(2))));
        accordion.setDesktop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1), accordionComponents.get(2))));
        accordionList.add(accordion);

        accordion = new SinergiaAccordionDocument();
        accordion.setId(testId(111));
        accordion.setName("Test Accordion 111");
        accordion.setLabelIT("Test Accordion IT 111");
        accordion.setLabelEN("Test Accordion EN 111");
        accordion.setRow(1);
        accordion.setMobile(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        accordion.setTablet(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        accordion.setLaptop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        accordion.setDesktop(new ArrayList<>(List.of(accordionComponents.get(0), accordionComponents.get(1))));
        accordionList.add(accordion);

        accordion = new SinergiaAccordionDocument();
        accordion.setId(testId(112));
        accordion.setName("Test Accordion 112");
        accordion.setLabelIT("Test Accordion IT 112");
        accordion.setLabelEN("Test Accordion EN 112");
        accordion.setRow(2);
        accordion.setMobile(new ArrayList<>(List.of(accordionComponents.get(2))));
        accordion.setTablet(new ArrayList<>(List.of()));
        accordion.setLaptop(new ArrayList<>(List.of(accordionComponents.get(2))));
        accordion.setDesktop(new ArrayList<>(List.of(accordionComponents.get(1))));
        accordionList.add(accordion);

        return accordionList;
    }

    private LinkedList<SinergiaLayoutDocument> createLayout() {
        LinkedList<SinergiaAccordionDocument> accordions = createAccordions();

        LinkedList<SinergiaLayoutDocument> layoutList = new LinkedList<>();
        SinergiaLayoutDocument layout = new SinergiaLayoutDocument();
        layout.setId(testId(100));
        layout.setName("Test Layout 100");
        layout.setEntityId(testId(0));
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(0), accordions.get(1))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(101));
        layout.setName("Test Layout 101");
        layout.setEntityId(testId(2));
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(0), accordions.get(2))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(102));
        layout.setName("Test Layout 102");
        layout.setEntityId(testId(3));
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(1), accordions.get(2))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(103));
        layout.setName("Test Layout 103");
        layout.setEntityId(testId(4));
        layout.setAccordions(new ArrayList<>(List.of()));
        layoutList.add(layout);

        return layoutList;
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

    private LinkedList<ComponentDocument> createPropertyRepresentations() {
        LinkedList<ComponentDocument> propertyRepresentationList = new LinkedList<>();

        ComponentDocument representation = new ComponentDocument();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(1));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(1));
        representation.setName("Test Property " + 1);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(2));
        representation.setName("Test Property " + 2);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(3));
        representation.setName("Test Property " + 3);
        representation.setEntityId(testId(4));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        propertyRepresentationList.add(representation);

        representation = new ComponentDocument();
        representation.setId(testId(4));
        representation.setName("Test Property " + 4);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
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

    private void createPermissionToJob() {
        savePermissionToJob(testId(0), List.of());
        savePermissionToJob(testId(1), List.of());
        savePermissionToJob(testId(2), List.of());
        savePermissionToJob(testId(3), List.of());
        savePermissionToJob(testId(4), List.of());
    }

    private void savePermissionToJob(ObjectId permissionId, List<ObjectId> jobIds) {
        Permission2JobDocument doc = new Permission2JobDocument(permissionId, jobIds);
        permission2JobOutputPort.save(doc, TENANT_ID, P2J_COLLECTION_NAME);
    }

    private void createComponentToPermissionRelations() {
        saveComponentToPermission(testId(0), List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));
        saveComponentToPermission(testId(1), List.of(testId(3), testId(4)));
        saveComponentToPermission(testId(2), List.of(testId(1)));
        saveComponentToPermission(testId(3), List.of(testId(0), testId(2), testId(4)));
        saveComponentToPermission(testId(4), List.of(testId(0), testId(1), testId(3)));
        saveComponentToPermission(testId(10), List.of());
        saveComponentToPermission(testId(11), List.of());
        saveComponentToPermission(testId(12), List.of());
    }

    private void saveComponentToPermission(ObjectId propertyId, List<ObjectId> permissionIds) {
        Component2PermissionDocument doc = new Component2PermissionDocument(propertyId, permissionIds);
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
        Property2Structured property2Structured = new Property2Structured(new ObjectId(), propertyId, structuredIds);
        property2StructuredUseCase.save(property2Structured, TENANT_ID, CURRENT_USER);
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

    private void createLayoutToEntityRelations() {
        saveLayoutToEntity(testId(100), List.of(testId(0)));
        saveLayoutToEntity(testId(101), List.of(testId(2)));
        saveLayoutToEntity(testId(102), List.of(testId(3)));
        saveLayoutToEntity(testId(103), List.of(testId(4)));
    }

    private void saveLayoutToEntity(ObjectId layoutId, List<ObjectId> entityIds) {
        Layout2EntityDocument doc = new Layout2EntityDocument(layoutId, entityIds);
        layout2EntityOutputPort.save(doc, TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createComponentToLayoutRelations() {
        saveComponentToLayout(testId(0), List.of(testId(100)));
        saveComponentToLayout(testId(1), List.of(testId(100)));
        saveComponentToLayout(testId(2), List.of());
        saveComponentToLayout(testId(3), List.of());
        saveComponentToLayout(testId(4), List.of());
        saveComponentToLayout(testId(10), List.of(testId(100), testId(101), testId(102)));
        saveComponentToLayout(testId(11), List.of());
        saveComponentToLayout(testId(12), List.of());
        saveComponentToLayout(testId(120), List.of(testId(100)));
        saveComponentToLayout(testId(121), List.of(testId(100)));
        saveComponentToLayout(testId(122), List.of(testId(100), testId(101), testId(102)));
    }

    private void saveComponentToLayout(ObjectId componentId, List<ObjectId> layoutIds) {
        Component2LayoutDocument doc = new Component2LayoutDocument(componentId, layoutIds);
        component2LayoutOutputPort.save(doc, TENANT_ID, C2L_COLLECTION_NAME);
    }

    private void cleanPropertiesEntityId() {
        List<SinergiaEntityResponseDTO> entities = sinergiaEntityUseCase.findAll(TENANT_ID);
        for (SinergiaEntityResponseDTO entity : entities) {
            SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(new ObjectId(entity.getId()), TENANT_ID);
            ArrayList<SinergiaProperty> properties = new ArrayList<>(sinergiaEntity.getProperties());
            for (SinergiaProperty property : properties) {
                property.setEntityId(sinergiaEntity.getId());
            }
            sinergiaEntity.setProperties(properties);
            SinergiaEntityDocument sinergiaEntityDocument = sinergiaEntityDocumentMapper.domainObj2OutputObject(sinergiaEntity);
            sinergiaEntityOutputPort.save(sinergiaEntityDocument, TENANT_ID, COLLECTION_NAME);
        }
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createZoonPropertyTest_ShouldReturnOk() {
        SinergiaProperty zoonProperty = new SinergiaProperty();
        zoonProperty.setId(testId(9));
        zoonProperty.setPropertyName("New Property");
        zoonProperty.setLabel(new Multilingual("New Property", "Nuova Proprietà"));
        zoonProperty.setPlaceholder(new Multilingual("Enter new value", "Inserisci nuovo valore"));
        zoonProperty.setType(SinergiaProperty.ZoonPropertyType.STRING);
        zoonProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        zoonProperty.setFilters("newFilter1, newFilter2");
        zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        zoonProperty.setStringValue("value");
        zoonProperty.setValidator("newValidatorScript");
        zoonProperty.setListener("newListenerScript");
        zoonProperty.setSearchable(true);
        zoonProperty.setSortable(true);
        zoonProperty.setTableColumn(true);
        zoonProperty.setLookupTableColumn(false);

        // Create the property
        SinergiaProperty createdZoonProperty = zoonPropertyUseCase.create(zoonProperty, testId(2), TENANT_ID, CURRENT_USER);

        ObjectId newEntityId = createdZoonProperty.getEntityId();
        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newSinergiaEntity).isNotNull();

        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(testId(2), TENANT_ID);
        assertThat(oldSinergiaEntity).isNotNull();

        Property2Entity relation = property2EntityUseCase.findByPropertyId(testId(9), TENANT_ID);
        assertThat(relation).isNotNull();
        assertThat(relation.getEntityIds()).isNotEmpty();
        assertThat(relation.getEntityIds()).contains(newEntityId);

        List<ObjectId> currentPropertyIds = newSinergiaEntity.getProperties().stream().map(SinergiaProperty::getId).toList();

        List<ObjectId> oldPropertyIds = oldSinergiaEntity.getProperties().stream().map(SinergiaProperty::getId).toList();

        assertThat(currentPropertyIds).contains(zoonProperty.getId());
        assertThat(oldPropertyIds).isNotEmpty().doesNotContain(zoonProperty.getId());

        assertThat(createdZoonProperty).isNotNull();
        assertThat(createdZoonProperty.getId()).isEqualTo(zoonProperty.getId());

        ObjectId oldEntityId = oldSinergiaEntity.getId();
        assertThat(sinergiaEntityHierarchyListUseCase.findByChildId(newEntityId, TENANT_ID)).hasSize(1);
        assertThat(sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds()).hasSize(2);
        assertThat(sinergiaEntityHierarchyListUseCase.findByChildId(oldEntityId, TENANT_ID)).isEmpty();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> sinergiaEntityHierarchyListUseCase.findByEntityId(oldEntityId, TENANT_ID));

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(9), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isEmpty();

        Component2Layout component2Layout = component2LayoutUseCase.findByComponentId(testId(11), TENANT_ID);
        assertThat(component2Layout).isNotNull();
        assertThat(component2Layout.getChildrenIds()).isEmpty();

        for (SinergiaPermission permission : newSinergiaEntity.getPermissions()) {
            Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(permission.getId(), TENANT_ID);
            assertThat(permission2Entity).isNotNull();
            assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);
        }

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(2), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).hasSize(2);
        assertThat(action2Entity.getEntityIds()).doesNotContain(newEntityId);

        action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

    }

    @Test
    @DisplayName("Create - With Existing Property Name in the Entity - Should Return BusinessException")
    void createZoonPropertyTest_WithExistingPropertyName_ShouldReturnBusinessException() {
        SinergiaProperty zoonProperty = new SinergiaProperty();
        zoonProperty.setId(testId(12));
        zoonProperty.setPropertyName("Test Property 0");
        zoonProperty.setLabel(new Multilingual("Test Property", "Proprietà di Test"));
        zoonProperty.setPlaceholder(new Multilingual("Inserisci valore", "Enter value"));
        zoonProperty.setType(SinergiaProperty.ZoonPropertyType.STRING);
        zoonProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        zoonProperty.setFilters("filter1, filter2");
        zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        zoonProperty.setStringValue("value");
        zoonProperty.setValidator("validatorScript");
        zoonProperty.setListener("listenerScript");
        zoonProperty.setSearchable(true);
        zoonProperty.setSortable(true);
        zoonProperty.setTableColumn(true);
        zoonProperty.setLookupTableColumn(false);

        ObjectId entityId = testId(0);

        Assertions.assertThrows(BusinessRuleViolationException.class, () -> zoonPropertyUseCase.create(zoonProperty, entityId, TENANT_ID, CURRENT_USER));

    }

    @Test
    @DisplayName("Create - With Existing Property Name in another Entity - Should Return Ok")
    void createZoonPropertyTest_WithExistingPropertyNameInAnotherEntity_ShouldReturnOk() {
        SinergiaProperty zoonProperty = new SinergiaProperty();
        zoonProperty.setId(testId(13));
        zoonProperty.setEntityId(testId(3));
        zoonProperty.setPropertyName("Test Property 3");
        zoonProperty.setLabel(new Multilingual("Test Property", "Proprietà di Test"));
        zoonProperty.setPlaceholder(new Multilingual("Inserisci valore", "Enter value"));
        zoonProperty.setType(SinergiaProperty.ZoonPropertyType.STRING);
        zoonProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        zoonProperty.setFilters("filter1, filter2");
        zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        zoonProperty.setStringValue("value");
        zoonProperty.setValidator("validatorScript");
        zoonProperty.setListener("listenerScript");
        zoonProperty.setSearchable(true);
        zoonProperty.setSortable(true);
        zoonProperty.setTableColumn(true);
        zoonProperty.setLookupTableColumn(false);

        // Create the property in a different entity
        SinergiaEntityDocument anotherEntity = sinergiaEntityOutputPort.findById(testId(4), TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class).orElseThrow();

        SinergiaProperty createdZoonProperty = zoonPropertyUseCase.create(zoonProperty, anotherEntity.getId(), TENANT_ID, CURRENT_USER);

        Optional<Property2EntityDocument> relationOpt = property2EntityOutputPort.findDocumentByFieldEqualsTo("propertyId", testId(13), TENANT_ID, PR2E_COLLECTION_NAME, Property2EntityDocument.class);

        assertThat(relationOpt).isPresent();

        Property2EntityDocument relation = relationOpt.get();

        Optional<SinergiaEntityDocument> currentEntityOpt = sinergiaEntityOutputPort.findById(relation.getEntityIds().get(0), TENANT_ID, COLLECTION_NAME, SinergiaEntityDocument.class);

        assertThat(currentEntityOpt).isPresent();

        List<String> currentPropertyIds = currentEntityOpt.get().getProperties().stream().map(p -> p.getId().toHexString()).toList();

        assertThat(currentPropertyIds).contains(zoonProperty.getId().toHexString());

        assertThat(createdZoonProperty).isNotNull();
        assertThat(createdZoonProperty.getId()).isEqualTo(zoonProperty.getId());
    }

    @Test
    @DisplayName("Find by ID - Should Return Ok")
    void findZoonPropertyByIdTest_ShouldReturnOk() {
        ObjectId propertyId = testId(1);
        ObjectId entityId = testId(3);


        SinergiaProperty foundProperty = zoonPropertyUseCase.findById(propertyId, entityId, TENANT_ID);

        assertThat(foundProperty).isNotNull();
        assertThat(foundProperty.getId()).isEqualTo(propertyId);
        assertThat(foundProperty.getPropertyName()).isEqualTo("Test Property 1");
    }

    @Test
    @DisplayName("Find by ID - With Non-Existent Property ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonPropertyByIdTest_WithNonExistentPropertyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId entityId = testId(0);


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findById(nonExistentPropertyId, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find by ID - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonPropertyByIdTest_WithNonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(1);
        ObjectId nonExistentEntityId = testId(999);


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findById(propertyId, nonExistentEntityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find by ID - With Not-Matching Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonPropertyByIdTest_WithNotMatchingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(1); // This entity does not have the property


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findById(propertyId, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find by ID - With Null ID Should Throw IllegalArgumentException")
    void findZoonPropertyByIdTest_WithNullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(0);


        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonPropertyUseCase.findById(null, entityId, TENANT_ID));

    }

    @Test
    @DisplayName("Update - Should Return Ok")
    void updateZoonPropertyTest_ShouldReturnOk() {
        ObjectId propertyId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaProperty existingProperty = zoonPropertyUseCase.findById(propertyId, entityId, TENANT_ID);

        List<ObjectId> affectedLayoutIds = component2LayoutUseCase.findByComponentId(propertyId, TENANT_ID).getChildrenIds();

        // Update the property
        Multilingual label = new Multilingual();
        label.setIt("Updated Property IT");
        label.setEn("Updated Property EN");
        existingProperty.setLabel(label);
        existingProperty.setStringValue("Updated Property STRING");

        SinergiaProperty updatedProperty = zoonPropertyUseCase.update(existingProperty, entityId, TENANT_ID, CURRENT_USER);
        ObjectId updatedPropertyId = updatedProperty.getId();
        ObjectId newEntityId = updatedProperty.getEntityId();

        assertThat(updatedProperty).isNotNull();
        assertThat(updatedProperty.getLabel().getIt()).isEqualTo("Updated Property IT");
        assertThat(updatedProperty.getLabel().getEn()).isEqualTo("Updated Property EN");

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(updatedPropertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).hasSize(3);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);
        assertThat(property2Entity.getEntityIds()).doesNotContain(entityId);

        Property2Entity oldProperty2Entity = property2EntityUseCase.findByPropertyId(propertyId, TENANT_ID);
        assertThat(oldProperty2Entity).isNotNull();
        assertThat(oldProperty2Entity.getEntityIds()).hasSize(2);
        assertThat(oldProperty2Entity.getEntityIds()).doesNotContain(newEntityId);

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        updatedEntity.getPermissions().forEach(permission -> {
            Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(permission.getId(), TENANT_ID);
            assertThat(permission2Entity).isNotNull();
            assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);
        });

        updatedEntity.getLayouts().forEach(layout -> {
            Layout2Entity layout2Entity = layout2EntityUseCase.findByLayoutId(layout.getId(), TENANT_ID);
            assertThat(layout2Entity).isNotNull();
            assertThat(layout2Entity.getChildrenIds()).contains(newEntityId);

            assertThat(layout.getId()).isNotIn(affectedLayoutIds);
        });

        updatedEntity.getLayouts().forEach(layout -> {
            layout.getAccordions().forEach(accordion -> {
                assertThat(accordion.getId())
                        .isNotIn(List.of(testId(110), testId(111), testId(112)));

                accordion.getMobile().forEach(component -> {
                    if (component.isProperty()) {
                        assertThat(component.getComponentId())
                                .isEqualTo(updatedPropertyId)
                                .isNotEqualTo(propertyId);
                    }
                });
                accordion.getTablet().forEach(component -> {
                    if (component.isProperty()) {
                        assertThat(component.getComponentId())
                                .isEqualTo(updatedPropertyId)
                                .isNotEqualTo(propertyId);
                    }
                });
                accordion.getLaptop().forEach(component -> {
                    if (component.isProperty()) {
                        assertThat(component.getComponentId())
                                .isEqualTo(updatedPropertyId)
                                .isNotEqualTo(propertyId);
                    }
                });
                accordion.getDesktop().forEach(component -> {
                    if (component.isProperty()) {
                        assertThat(component.getComponentId())
                                .isEqualTo(updatedPropertyId)
                                .isNotEqualTo(propertyId);
                    }
                });
            });
        });


        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(updatedPropertyId, TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).hasSize(3);

        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(propertyId, TENANT_ID);
        assertThat(oldComponent2Permission).isNotNull();
        assertThat(oldComponent2Permission.getChildrenIds()).hasSize(2);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);
        assertThat(action2Entity.getEntityIds()).doesNotContain(entityId);

    }

    @Test
    @DisplayName("Update - With Non-Existent Property ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonPropertyTest_WithNonExistentPropertyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId entityId = testId(0);


        SinergiaPropertyDTO nonExistentProperty = new SinergiaPropertyDTO();
        nonExistentProperty.setId(nonExistentPropertyId.toHexString());
        nonExistentProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX.name());
        nonExistentProperty.setType(SinergiaProperty.ZoonPropertyType.STRING.name());
        nonExistentProperty.setOption(SinergiaProperty.ZoonPropertyOption.STRING.name());
        nonExistentProperty.setLabelIT("Non Existent Property IT");
        nonExistentProperty.setLabelEN("Non Existent Property EN");

        SinergiaProperty zoonProperty = zoonPropertyMapper.inputRequestObj2DomainObj(nonExistentProperty);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.update(zoonProperty, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Update - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonPropertyTest_WithNonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(1);
        ObjectId nonExistentEntityId = testId(999);


        SinergiaProperty existingProperty = zoonPropertyUseCase.findById(propertyId, testId(3), TENANT_ID);

        // Update the property
        Multilingual label = new Multilingual();
        label.setIt("Updated Property IT");
        label.setEn("Updated Property EN");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.update(existingProperty, nonExistentEntityId, TENANT_ID, CURRENT_USER));

    }

    @Test
    @DisplayName("Update - With Not-Matching Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonPropertyTest_WithNotMatchingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(1); // This entity does not have the property


        SinergiaProperty existingProperty = zoonPropertyUseCase.findById(propertyId, testId(3), TENANT_ID);

        // Update the property
        Multilingual label = new Multilingual();
        label.setIt("Updated Property IT");
        label.setEn("Updated Property EN");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.update(existingProperty, entityId, TENANT_ID, CURRENT_USER));

    }

    @Test
    @DisplayName("Delete - Should Return Ok")
    void deleteZoonPropertyTest_ShouldReturnOk() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(3);

        zoonPropertyUseCase.deleteById(propertyId, entityId, TENANT_ID, CURRENT_USER);

        Optional<Property2EntityDocument> relationOpt = property2EntityOutputPort.findDocumentByFieldEqualsTo("propertyId", propertyId, TENANT_ID, PR2E_COLLECTION_NAME, Property2EntityDocument.class);

        assertThat(relationOpt).isPresent();
        assertThat(relationOpt.get().getEntityIds()).contains(entityId);

        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 3", TENANT_ID);
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getProperties().stream().noneMatch(prop -> prop.getId().equals(propertyId))).isTrue();

        newSinergiaEntity.getPermissions().forEach(permission -> {
            assertThat(permission.getWritableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getReadableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getAddableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getRemovableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
        });

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(propertyId, TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).hasSize(1);
    }

    @Test
    @DisplayName("Delete - With Layout - Should Return Ok")
    void deleteZoonPropertyTest_WithLayout_ShouldReturnOk() {
        ObjectId propertyId = testId(0);
        ObjectId entityId = testId(2);

        zoonPropertyUseCase.deleteById(propertyId, entityId, TENANT_ID, CURRENT_USER);

        Optional<Property2EntityDocument> relationOpt = property2EntityOutputPort.findDocumentByFieldEqualsTo("propertyId", propertyId, TENANT_ID, PR2E_COLLECTION_NAME, Property2EntityDocument.class);

        assertThat(relationOpt).isPresent();
        assertThat(relationOpt.get().getEntityIds()).contains(entityId);

        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 2", TENANT_ID);
        assertThat(newSinergiaEntity).isNotNull();
        assertThat(newSinergiaEntity.getProperties().stream().noneMatch(prop -> prop.getId().equals(propertyId))).isTrue();

        newSinergiaEntity.getPermissions().forEach(permission -> {
            assertThat(permission.getWritableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getReadableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getAddableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
            assertThat(permission.getRemovableComponent()).noneMatch(prop -> prop.getId().equals(propertyId) && prop.getEntityId().equals(newSinergiaEntity.getId()));
        });

        newSinergiaEntity.getLayouts().forEach(layout -> {
            layout.getAccordions().forEach(accordion -> {
                assertThat(accordion.getMobile()).noneMatch(component -> component.getComponentId().equals(propertyId));
                assertThat(accordion.getDesktop()).noneMatch(component -> component.getComponentId().equals(propertyId));
                assertThat(accordion.getLaptop()).noneMatch(component -> component.getComponentId().equals(propertyId));
                assertThat(accordion.getTablet()).noneMatch(component -> component.getComponentId().equals(propertyId));
            });
        });

    }

    @Test
    @DisplayName("Delete - With Non-Existent Property ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonPropertyTest_WithNonExistentPropertyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentPropertyId = testId(999);
        ObjectId entityId = testId(0);


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.deleteById(nonExistentPropertyId, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonPropertyTest_WithNonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(1);
        ObjectId nonExistentEntityId = testId(999);


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.deleteById(propertyId, nonExistentEntityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete - With Not-Matching Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonPropertyTest_WithNotMatchingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(1); // This entity does not have the property


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.deleteById(propertyId, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete - With Null ID Should Throw IllegalArgumentException")
    void deleteZoonPropertyTest_WithNullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(0);


        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonPropertyUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Delete - With Null Entity ID Should Throw IllegalArgumentException")
    void deleteZoonPropertyTest_WithNullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(1);


        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonPropertyUseCase.deleteById(propertyId, null, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("FindAll By Entity ID - Should Return Ok")
    void findByEntityIdTest_ShouldReturnOk() {
        ObjectId entityId = testId(2);


        List<SinergiaProperty> properties = zoonPropertyUseCase.findByEntityId(entityId, TENANT_ID, CURRENT_USER);

        assertThat(properties).hasSize(2); // Entity 1 has 2 properties
        assertThat(properties.get(0).getPropertyName()).isEqualTo("Test Property 0");
        assertThat(properties.get(1).getPropertyName()).isEqualTo("Test Property 2");
    }

    @Test
    @DisplayName("FindAll By Entity ID - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findByEntityIdTest_WithNonExistentChildId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentEntityId = testId(999);


        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findByEntityId(nonExistentEntityId, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("FindAll By Entity ID - With Null Entity ID Should Throw IllegalArgumentException")
    void findByEntityIdTest_WithNullChildId_ShouldThrowIllegalArgumentException() {


        Assertions.assertThrows(IllegalArgumentException.class, () -> zoonPropertyUseCase.findByEntityId(null, TENANT_ID, CURRENT_USER));
    }

    @Test
    @DisplayName("Find by Name - Should Return Ok")
    void findZoonPropertyByNameTest_ShouldReturnOk() {
        String propertyName = "Test Property 1";
        ObjectId entityId = testId(3);


        SinergiaProperty foundProperty = zoonPropertyUseCase.findByName(propertyName, entityId, TENANT_ID);

        assertThat(foundProperty).isNotNull();
        assertThat(foundProperty.getPropertyName()).isEqualTo(propertyName);
    }

    @Test
    @DisplayName("Find by Name - With Non-Existent Property Name - Should Return Empty Optional")
    void findZoonPropertyByNameTest_WithNonExistentPropertyName_ShouldReturnEmptyOptional() {
        String nonExistentPropertyName = "Non Existent Property";
        ObjectId entityId = testId(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findByName(nonExistentPropertyName, entityId, TENANT_ID));
    }

    @Test
    @DisplayName("Find by Name - With Non-Existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonPropertyByNameTest_WithNonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        String propertyName = "Test Property 1";
        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> zoonPropertyUseCase.findByName(propertyName, nonExistentEntityId, TENANT_ID));
    }

}

