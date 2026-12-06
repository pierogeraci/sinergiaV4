package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaAccordionToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaLayoutUseCaseTest extends TestContainersManagerLight {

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
    private MongoDbOutputPort<Permission2JobDocument> permission2JobOutputPort;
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
    private SinergiaLayoutUseCase zoonLayoutUseCase;
    @Autowired
    private Component2LayoutUseCase component2LayoutUseCase;
    @Autowired
    private Property2StructuredUseCase property2StructuredUseCase;
    @Autowired
    private Layout2EntityUseCase layout2EntityUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private SinergiaEntityDocumentMapper sinergiaEntityDocumentMapper;
    @Autowired
    private SinergiaAccordionToDocumentMapper zoonAccordionToDocumentMapper;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        createEntities();
        createHierarchyLists();
        createPermissionToEntityRelations();
        createPermissionToJobRelations();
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
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(0))));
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
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(1))));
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
        layout.setEntityId(testId(1)); // <-- deve puntare a entity(1), non 0
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(0), accordions.get(1))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(101));
        layout.setName("Test Layout 101");
        layout.setEntityId(testId(2)); // entity(2)
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(0), accordions.get(2))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(102));
        layout.setName("Test Layout 102");
        layout.setEntityId(testId(3)); // entity(3)
        layout.setAccordions(new ArrayList<>(List.of(accordions.get(1), accordions.get(2))));
        layoutList.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(103));
        layout.setName("Test Layout 103");
        layout.setEntityId(testId(4)); // entity(4)
        layout.setAccordions(new ArrayList<>());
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

    private void createPermissionToJobRelations() {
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
        saveLayoutToEntity(testId(100), List.of(testId(1)));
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
    @DisplayName("Create - Should Create A New Layout")
    void create_ShouldCreateANewLayout() {

        ObjectId entityId = testId(4);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(testId(104));
        layout.setName("New Layout");
        layout.setEntityId(testId(4));
        layout.setAccordions(new ArrayList<>());
        SinergiaLayout createdLayout = zoonLayoutUseCase.create(layout, entityId, TENANT_ID, CURRENT_USER);

        ObjectId newEntityId = createdLayout.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);

        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getLayouts()).anyMatch(zoonLayout -> zoonLayout.getId().equals(layout.getId()));

        Layout2Entity layout2Entity = layout2EntityUseCase.findByLayoutId(layout.getId(), TENANT_ID);
        assertThat(layout2Entity).isNotNull();
        assertThat(layout2Entity.getChildrenIds()).contains(newEntityId);
    }

    @Test
    @DisplayName("Create - Null Layout - Should Throw IllegalArgumentException")
    void create_NullLayout_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.create(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null EntityId - Should Throw IllegalArgumentException")
    void create_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.create(layout, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Not-Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void create_NotExistingEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.create(layout, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Layout Name Already Exists - Should Throw BusinessRuleViolationException")
    void create_LayoutNameAlreadyExists_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(4);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("Test Layout 103");
        layout.setEntityId(testId(4));
        layout.setAccordions(new ArrayList<>());

        assertThrows(BusinessRuleViolationException.class, () ->
                zoonLayoutUseCase.create(layout, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.create(layout, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.create(layout, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Should Return The Layout")
    void findByIdAndEntityId_ShouldReturnTheLayout() {
        ObjectId entityId = testId(3);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getLayouts()).isNotEmpty();

        SinergiaLayout layout = entity.getLayouts().get(0);
        SinergiaLayout foundLayout = zoonLayoutUseCase.findByIdAndEntityId(layout.getId(), entityId, TENANT_ID);
        assertThat(foundLayout).isNotNull();
        assertThat(foundLayout.getId()).isEqualTo(layout.getId());
        assertThat(foundLayout.getName()).isEqualTo(layout.getName());
        assertThat(foundLayout.getEntityId()).isEqualTo(layout.getEntityId());
        assertThat(foundLayout.getAccordions()).hasSameSizeAs(layout.getAccordions());
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Not-Existing Layout Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NotExistingLayoutId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(3);
        ObjectId layoutId = testId(999);

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layoutId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Not-Existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999);
        ObjectId layoutId = testId(102);

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layoutId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Layout Id - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullLayoutId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Entity Id - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(102);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layoutId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId layoutId = testId(102);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layoutId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId layoutId = testId(102);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layoutId, entityId, "")
        );
    }

    @Test
    @DisplayName("Update - Should Update The Layout")
    void update_ShouldUpdateTheLayout() {
        ObjectId entityId = testId(3);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getLayouts()).isNotEmpty();

        SinergiaLayout layout = entity.getLayouts().get(0);
        layout.setAccordions(new ArrayList<>());
        ObjectId oldLayoutId = layout.getId();

        SinergiaLayout updatedLayout = zoonLayoutUseCase.update(layout, entityId, TENANT_ID, CURRENT_USER, true);
        assertThat(updatedLayout).isNotNull();
        assertThat(updatedLayout.getId()).isNotEqualTo(oldLayoutId);
        assertThat(updatedLayout.getEntityId()).isNotEqualTo(entityId);
        assertThat(updatedLayout.getAccordions()).isEmpty();

        ObjectId newEntityId = updatedLayout.getEntityId();

        SinergiaLayout foundLayout = zoonLayoutUseCase.findByIdAndEntityId(updatedLayout.getId(), newEntityId, TENANT_ID);
        assertThat(foundLayout).isNotNull();
        assertThat(foundLayout.getAccordions()).isEmpty();

        Layout2Entity layout2Entity = layout2EntityUseCase.findByLayoutId(updatedLayout.getId(), TENANT_ID);
        assertThat(layout2Entity).isNotNull();
        assertThat(layout2Entity.getChildrenIds()).contains(newEntityId).doesNotContain(entityId);

        Layout2Entity oldLayout2Entity = layout2EntityUseCase.findByLayoutId(oldLayoutId, TENANT_ID);
        assertThat(oldLayout2Entity).isNotNull();
        assertThat(oldLayout2Entity.getChildrenIds()).contains(entityId).doesNotContain(newEntityId);

        List<Component2Layout> byChildId = component2LayoutUseCase.findByChildId(updatedLayout.getId(), TENANT_ID);
        assertThat(byChildId).isEmpty();
    }

    @Test
    @DisplayName("Update - Add Accordion To Layout - Should Update The Layout")
    void update_AddAccordionToLayout_ShouldUpdateTheLayout() {
        ObjectId entityId = testId(4);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getLayouts()).isNotEmpty();

        LinkedList<SinergiaAccordionDocument> accordions = createAccordions();
        SinergiaAccordion newAccordion = zoonAccordionToDocumentMapper.outputObj2DomainObj(accordions.get(2));

        SinergiaLayout layout = entity.getLayouts().get(0);
        layout.getAccordions().add(newAccordion);
        ObjectId oldLayoutId = layout.getId();

        SinergiaLayout updatedLayout = zoonLayoutUseCase.update(layout, entityId, TENANT_ID, CURRENT_USER, true);
        assertThat(updatedLayout).isNotNull();
        assertThat(updatedLayout.getId()).isNotEqualTo(oldLayoutId);
        assertThat(updatedLayout.getEntityId()).isNotEqualTo(entityId);
        assertThat(updatedLayout.getAccordions()).hasSize(1);

        ObjectId newLayoutId = updatedLayout.getId();
        ObjectId newEntityId = updatedLayout.getEntityId();

        SinergiaLayout foundLayout = zoonLayoutUseCase.findByIdAndEntityId(newLayoutId, newEntityId, TENANT_ID);
        assertThat(foundLayout).isNotNull();
        assertThat(foundLayout.getAccordions()).hasSize(1);
        assertThat(foundLayout.getAccordions().get(0).getId()).isEqualTo(newAccordion.getId());
        assertThat(foundLayout.getAccordions().get(0).getName()).isEqualTo(newAccordion.getName());
    }

    @Test
    @DisplayName("Update - Null Layout - Should Throw IllegalArgumentException")
    void update_NullLayout_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.update(null, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null EntityId - Should Throw IllegalArgumentException")
    void update_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.update(layout, null, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Update Name - Should Throw BusinessRuleViolationException")
    void update_UpdateName_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(3);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getLayouts()).isNotEmpty();

        SinergiaLayout layout = entity.getLayouts().get(0);
        layout.setName("A very new name");

        assertThrows(BusinessRuleViolationException.class, () ->
                zoonLayoutUseCase.update(layout, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Not-Existing Layout - Should Throw ResourceNotFoundBusinessException")
    void update_NotExistingLayout_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(2);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(testId(999));
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.update(layout, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Not-Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void update_NotExistingEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(testId(102));
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.update(layout, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(testId(102));
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.update(layout, entityId, null, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(testId(102));
        layout.setName("New Layout");
        layout.setEntityId(testId(104));
        layout.setAccordions(new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.update(layout, entityId, "", CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Should Delete The Layout")
    void deleteByIdAndEntityId_ShouldDeleteTheLayout() {
        ObjectId entityId = testId(3);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity).isNotNull();
        assertThat(entity.getLayouts()).isNotEmpty();

        SinergiaLayout layout = entity.getLayouts().get(0);
        ObjectId newEntityId = zoonLayoutUseCase.deleteById(layout.getId(), entityId, TENANT_ID, CURRENT_USER);

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.findByIdAndEntityId(layout.getId(), newEntityId, TENANT_ID)
        );

        Layout2Entity layout2Entity = layout2EntityUseCase.findByLayoutId(layout.getId(), TENANT_ID);
        assertThat(layout2Entity).isNotNull();

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getLayouts()).noneMatch(zoonLayout -> zoonLayout.getId().equals(layout.getId()));
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Not-Existing Layout Id - Should Throw ResourceNotFoundBusinessException")
    void deleteByIdAndEntityId_NotExistingLayoutId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(1);
        ObjectId layoutId = testId(999);

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.deleteById(layoutId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Not-Existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void deleteByIdAndEntityId_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999);
        ObjectId layoutId = testId(101);

        assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonLayoutUseCase.deleteById(layoutId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Null Layout Id - Should Throw IllegalArgumentException")
    void deleteByIdAndEntityId_NullLayoutId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Null Entity Id - Should Throw IllegalArgumentException")
    void deleteByIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId layoutId = testId(101);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.deleteById(layoutId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteByIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        ObjectId layoutId = testId(101);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.deleteById(layoutId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id And Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteByIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        ObjectId layoutId = testId(101);

        assertThrows(IllegalArgumentException.class, () ->
                zoonLayoutUseCase.deleteById(layoutId, entityId, "", CURRENT_USER)
        );
    }

}
