package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaPropertyDocumentMapper;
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
class SinergiaStructuredPropertyUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String P2J_COLLECTION_NAME = "Permission2Job";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Component2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String PR2S_COLLECTION_NAME = "Property2Structured";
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
    private Permission2EntityUseCase permission2EntityUseCase;
    @Autowired
    private SinergiaPropertyUseCase zoonPropertyUseCase;
    @Autowired
    private SinergiaPermissionMapper zoonPermissionMapper;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    @Autowired
    private Component2PermissionUseCase component2PermissionUseCase;
    @Autowired
    private Property2EntityUseCase property2EntityUseCase;
    @Autowired
    private Action2EntityUseCase action2EntityUseCase;
    @Autowired
    private Property2StructuredUseCase property2StructuredUseCase;
    @Autowired
    private SinergiaStructuredPropertyUseCase zoonStructuredPropertyUseCase;
    @Autowired
    private SinergiaPropertyMapper zoonPropertyMapper;
    @Autowired
    private SinergiaPropertyDocumentMapper zoonPropertyDocumentMapper;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        createEntities();
        createHierarchyLists();
        createPermissionToEntityRelations();
        createPermissionToJobRelations();
        createPropertyToPermissionRelations();
        createPropertyToEntityRelations();
        createActionToEntityRelations();
        createPropertyToStructuredRelations();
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
        property2StructuredOutputPort.dropCollection(TENANT_ID, PR2S_COLLECTION_NAME);
        component2LayoutOutputPort.dropCollection(TENANT_ID, C2L_COLLECTION_NAME);
        layout2EntityOutputPort.dropCollection(TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaStructuredPropertyDocument> structuredProperties = createStructuredProperties(propertyList);
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(0))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(0)))); // layout 100
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(1)))); // layout 101
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setStructuredProperties(new ArrayList<>(List.of(structuredProperties.get(1), structuredProperties.get(3))));
        entity.setJobs(new ArrayList<>());
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(2)))); // layout 102
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
        entity.setLayouts(new ArrayList<>(List.of(layoutList.get(3)))); // layout 103
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
        entity.setLayouts(new ArrayList<>()); // questa non ha layout associato
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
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

    private LinkedList<SinergiaStructuredPropertyDocument> createStructuredProperties(LinkedList<SinergiaPropertyDocument> propertyList) {

        SinergiaPropertyDocument p0 = propertyList.get(0);
        SinergiaPropertyDocument p1 = propertyList.get(1);
        SinergiaPropertyDocument p2 = propertyList.get(2);
        SinergiaPropertyDocument p3 = propertyList.get(3);
        SinergiaPropertyDocument p4 = propertyList.get(4);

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
        p1.setStructuredId(testId(10));
        p2.setStructuredId(testId(10));
        structuredProperty.setProperties(List.of(p1, p2));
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
        p0.setStructuredId(testId(11));
        p3.setStructuredId(testId(11));
        structuredProperty.setProperties(List.of(p0, p3));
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
        p0.setStructuredId(testId(12));
        p1.setStructuredId(testId(12));
        p4.setStructuredId(testId(12));
        structuredProperty.setProperties(List.of(p0, p1, p4));
        structuredPropertyList.add(structuredProperty);

        structuredProperty = new SinergiaStructuredPropertyDocument();
        structuredProperty.setId(testId(13));
        structuredProperty.setName("Test Structured Property " + 3);
        structuredProperty.setLabelIT("Test Structured Property " + 3);
        structuredProperty.setLabelEN("Test Structured Property EN " + 3);
        structuredProperty.setPlaceholderIT("Inserisci valore IT " + 3);
        structuredProperty.setPlaceholderEN("Insert value EN " + 3);
        structuredProperty.setAddRowListener("addRowListener" + 3);
        structuredProperty.setRemoveRowListener("removeRowListener" + 3);
        p0.setStructuredId(testId(13));
        p3.setStructuredId(testId(13));
        structuredProperty.setProperties(List.of(p0, p3));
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

    private LinkedList<SinergiaAccordionComponentDocument> createAccordionComponents() {
        LinkedList<SinergiaAccordionComponentDocument> componentList = new LinkedList<>();

        SinergiaAccordionComponentDocument comp = new SinergiaAccordionComponentDocument();
        comp.setId(testId(120));
        comp.setComponentId(testId(0)); // property 0
        comp.setComponentName("Test Property 0");
        comp.setRow(0);
        comp.setStartingCol(0);
        comp.setEndingCol(6);
        comp.setContent(false);
        comp.setProperty(true);
        comp.setStructProperty(false);
        componentList.add(comp);

        comp = new SinergiaAccordionComponentDocument();
        comp.setId(testId(121));
        comp.setComponentId(testId(1)); // property 1
        comp.setComponentName("Test Property 1");
        comp.setRow(0);
        comp.setStartingCol(6);
        comp.setEndingCol(12);
        comp.setContent(false);
        comp.setProperty(true);
        comp.setStructProperty(false);
        componentList.add(comp);

        comp = new SinergiaAccordionComponentDocument();
        comp.setId(testId(122));
        comp.setComponentId(testId(10)); // structured property 0
        comp.setComponentName("Test Structured Property 0");
        comp.setRow(1);
        comp.setStartingCol(0);
        comp.setEndingCol(12);
        comp.setContent(false);
        comp.setProperty(false);
        comp.setStructProperty(true);
        componentList.add(comp);

        return componentList;
    }

    private LinkedList<SinergiaAccordionDocument> createAccordions() {
        LinkedList<SinergiaAccordionComponentDocument> comps = createAccordionComponents();
        LinkedList<SinergiaAccordionDocument> accList = new LinkedList<>();

        SinergiaAccordionDocument acc = new SinergiaAccordionDocument();
        acc.setId(testId(110));
        acc.setName("Accordion 110");
        acc.setLabelIT("Accordion IT 110");
        acc.setLabelEN("Accordion EN 110");
        acc.setRow(0);
        acc.setMobile(new ArrayList<>(List.of(comps.get(0), comps.get(1), comps.get(2))));
        acc.setTablet(new ArrayList<>(List.of(comps.get(0), comps.get(1), comps.get(2))));
        acc.setLaptop(new ArrayList<>(List.of(comps.get(0), comps.get(1), comps.get(2))));
        acc.setDesktop(new ArrayList<>(List.of(comps.get(0), comps.get(1), comps.get(2))));
        accList.add(acc);

        acc = new SinergiaAccordionDocument();
        acc.setId(testId(111));
        acc.setName("Accordion 111");
        acc.setLabelIT("Accordion IT 111");
        acc.setLabelEN("Accordion EN 111");
        acc.setRow(1);
        acc.setMobile(new ArrayList<>(List.of(comps.get(0), comps.get(1))));
        acc.setTablet(new ArrayList<>(List.of(comps.get(0), comps.get(1))));
        acc.setLaptop(new ArrayList<>(List.of(comps.get(0), comps.get(1))));
        acc.setDesktop(new ArrayList<>(List.of(comps.get(0), comps.get(1))));
        accList.add(acc);

        acc = new SinergiaAccordionDocument();
        acc.setId(testId(112));
        acc.setName("Accordion 112");
        acc.setLabelIT("Accordion IT 112");
        acc.setLabelEN("Accordion EN 112");
        acc.setRow(2);
        acc.setMobile(new ArrayList<>(List.of(comps.get(2))));
        acc.setTablet(new ArrayList<>());
        acc.setLaptop(new ArrayList<>(List.of(comps.get(2))));
        acc.setDesktop(new ArrayList<>(List.of(comps.get(1))));
        accList.add(acc);

        return accList;
    }

    private LinkedList<SinergiaLayoutDocument> createLayouts() {
        LinkedList<SinergiaAccordionDocument> accs = createAccordions();
        LinkedList<SinergiaLayoutDocument> layouts = new LinkedList<>();

        SinergiaLayoutDocument layout = new SinergiaLayoutDocument();
        layout.setId(testId(100));
        layout.setName("Layout 100");
        layout.setEntityId(testId(1));
        layout.setAccordions(new ArrayList<>(List.of(accs.get(0), accs.get(1))));
        layouts.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(101));
        layout.setName("Layout 101");
        layout.setEntityId(testId(2));
        layout.setAccordions(new ArrayList<>(List.of(accs.get(0), accs.get(2))));
        layouts.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(102));
        layout.setName("Layout 102");
        layout.setEntityId(testId(3));
        layout.setAccordions(new ArrayList<>(List.of(accs.get(1), accs.get(2))));
        layouts.add(layout);

        layout = new SinergiaLayoutDocument();
        layout.setId(testId(103));
        layout.setName("Layout 103");
        layout.setEntityId(testId(4));
        layout.setAccordions(new ArrayList<>());
        layouts.add(layout);

        return layouts;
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
        permission2JobOutputPort.save(doc, TENANT_ID, "Permission2Job");
    }

    private void createPropertyToPermissionRelations() {
        savePropertyToPermission(testId(0), List.of(testId(0), testId(1), testId(2), testId(3), testId(4)));
        savePropertyToPermission(testId(1), List.of(testId(3), testId(4)));
        savePropertyToPermission(testId(2), List.of(testId(1)));
        savePropertyToPermission(testId(3), List.of(testId(0), testId(2), testId(4)));
        savePropertyToPermission(testId(4), List.of(testId(0), testId(1), testId(3)));
        savePropertyToPermission(testId(10), List.of());
        savePropertyToPermission(testId(11), List.of());
        savePropertyToPermission(testId(12), List.of());
        savePropertyToPermission(testId(13), List.of());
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
        savePropertyToEntity(testId(10), List.of(testId(1), testId(2), testId(4), testId(5)));
        savePropertyToEntity(testId(11), List.of(testId(2), testId(3), testId(4), testId(5)));
        savePropertyToEntity(testId(12), List.of());
        savePropertyToEntity(testId(13), List.of(testId(3)));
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
        savePropertyToStructured(testId(0), List.of(testId(11), testId(12), testId(13)));
        savePropertyToStructured(testId(1), List.of(testId(10), testId(12)));
        savePropertyToStructured(testId(2), List.of(testId(10)));
        savePropertyToStructured(testId(3), List.of(testId(13)));
        savePropertyToStructured(testId(3), List.of(testId(11)));
        savePropertyToStructured(testId(4), List.of(testId(12)));
    }

    private void savePropertyToStructured(ObjectId propertyId, List<ObjectId> structuredIds) {
        Property2Structured property2Structured = new Property2Structured(new ObjectId(), propertyId, structuredIds);
        property2StructuredUseCase.save(property2Structured, TENANT_ID, CURRENT_USER);
    }

    private void createLayoutToEntityRelations() {
        saveLayoutToEntity(testId(100), List.of(testId(1)));
        saveLayoutToEntity(testId(101), List.of(testId(2)));
        saveLayoutToEntity(testId(102), List.of(testId(3)));
        saveLayoutToEntity(testId(103), List.of(testId(4)));
        saveLayoutToEntity(testId(104), List.of());
    }

    private void saveLayoutToEntity(ObjectId layoutId, List<ObjectId> entityIds) {
        Layout2EntityDocument doc = new Layout2EntityDocument(layoutId, entityIds);
        layout2EntityOutputPort.save(doc, TENANT_ID, L2E_COLLECTION_NAME);
    }

    private void createComponentToLayoutRelations() {
        // Property components
        saveComponentToLayout(testId(0), List.of(testId(100), testId(101))); // usata in accordion di layout 100 e 101
        saveComponentToLayout(testId(1), List.of(testId(100), testId(101))); // usata in accordion di layout 100 e 101
        saveComponentToLayout(testId(2), List.of());                        // non usata nei layout
        saveComponentToLayout(testId(3), List.of());                        // non usata nei layout
        saveComponentToLayout(testId(4), List.of());                        // non usata nei layout

        // Structured property components
        saveComponentToLayout(testId(10), List.of(testId(100), testId(101), testId(102))); // structured 0
        saveComponentToLayout(testId(11), List.of());                                      // structured 1
        saveComponentToLayout(testId(12), List.of());                                      // structured 2
        saveComponentToLayout(testId(13), List.of(testId(102)));                           // structured 3

        // Accordion component wrappers
        saveComponentToLayout(testId(120), List.of(testId(100)));                          // accordion comp 0 → layout 100
        saveComponentToLayout(testId(121), List.of(testId(100)));                          // accordion comp 1 → layout 100
        saveComponentToLayout(testId(122), List.of(testId(100), testId(101), testId(102))); // accordion comp 2 → in più layout
    }

    private void saveComponentToLayout(ObjectId componentId, List<ObjectId> layoutIds) {
        Component2LayoutDocument doc = new Component2LayoutDocument(componentId, layoutIds);
        component2LayoutOutputPort.save(doc, TENANT_ID, C2L_COLLECTION_NAME);
    }


    @Test
    @DisplayName("Create - Should Return Ok")
    void createZoonStructuredProperty_shouldReturnOk() {

        LinkedList<SinergiaProperty> properties = new LinkedList<>(
                createProperties().stream()
                        .map(document -> zoonPropertyDocumentMapper.outputObj2DomainObj(document))
                        .toList()
        );

        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("New Structured Property");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(List.of());

        ObjectId structuredPropertyId = structuredProperty.getId();

        ObjectId entityId = testId(2);
        SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(oldEntity).isNotNull();

        SinergiaStructuredProperty createdStructuredProperty = zoonStructuredPropertyUseCase.create(structuredProperty, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdStructuredProperty).isNotNull();
        assertThat(createdStructuredProperty.getId()).isEqualTo(structuredProperty.getId());
        assertThat(createdStructuredProperty.getName()).isEqualTo(structuredProperty.getName());

        ObjectId newEntityId = createdStructuredProperty.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getStructuredProperties()).isNotNull();
        assertThat(newEntity.getStructuredProperties()).hasSize(2);
        assertThat(newEntity.getStructuredProperties()).anyMatch(p -> p.getId().equals(createdStructuredProperty.getId()));

        Property2Entity relation = property2EntityUseCase.findByPropertyId(structuredPropertyId, TENANT_ID);
        assertThat(relation).isNotNull();
        assertThat(relation.getEntityIds()).isNotEmpty();
        assertThat(relation.getEntityIds()).contains(newEntityId);

        List<ObjectId> currentPropertyIds = newEntity.getStructuredProperties().stream().map(SinergiaStructuredProperty::getId).toList();
        List<ObjectId> oldPropertyIds = oldEntity.getStructuredProperties().stream().map(SinergiaStructuredProperty::getId).toList();

        assertThat(currentPropertyIds).contains(structuredProperty.getId());
        assertThat(oldPropertyIds).isNotEmpty().doesNotContain(structuredProperty.getId());

        ObjectId oldEntityId = oldEntity.getId();
        assertThat(sinergiaEntityHierarchyListUseCase.findByChildId(newEntityId, TENANT_ID)).hasSize(1);
        assertThat(sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds()).hasSize(2);
        assertThat(sinergiaEntityHierarchyListUseCase.findByChildId(oldEntityId, TENANT_ID)).isEmpty();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () -> sinergiaEntityHierarchyListUseCase.findByEntityId(oldEntityId, TENANT_ID));

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(structuredPropertyId, TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isEmpty();

        for (SinergiaPermission permission : newEntity.getPermissions()) {
            Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(permission.getId(), TENANT_ID);
            assertThat(permission2Entity).isNotNull();
            assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);
        }


        for (SinergiaProperty property : structuredProperty.getProperties()) {
            ObjectId propertyId = property.getId();
            Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(propertyId, TENANT_ID);
            assertThat(property2Structured).isNotNull();
            assertThat(property2Structured.getChildrenIds()).isEmpty();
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
    @DisplayName("Create - Null Structured Property - Should Throw IllegalArgumentException")
    void createZoonStructuredProperty_nullStructuredProperty_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Entity ID - Should Throw IllegalArgumentException")
    void createZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("New Structured Property");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void createZoonStructuredProperty_nonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("New Structured Property");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, nonExistentEntityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Name - Should Throw BusinessRuleViolationException")
    void createZoonStructuredProperty_nullName_shouldThrowBusinessRuleViolationException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName(null); // Null name
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Name - Should Throw BusinessRuleViolationException")
    void createZoonStructuredProperty_blankName_shouldThrowBusinessRuleViolationException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName(""); // Blank name
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Name Already Exists - Should Throw ResourceAlreadyExistsBusinessException")
    void createZoonStructuredProperty_nameAlreadyExists_shouldThrowResourceAlreadyExistsBusinessException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("Test Structured Property 0"); // This name already exists
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name- Should Throw IllegalArgumentException")
    void createZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("New Structured Property");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(6));
        structuredProperty.setName("New Structured Property");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.create(structuredProperty, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Updated Label - Should Return Ok")
    void updateZoonStructuredProperty_updatedLabel_shouldReturnOk() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);
        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, TENANT_ID);
        assertThat(structuredProperty).isNotNull();

        String newLabelIT = "Updated Label IT";
        String newLabelEN = "Updated Label EN";
        structuredProperty.setLabel(new Multilingual(newLabelIT, newLabelEN));

        SinergiaStructuredProperty updatedStructuredProperty = zoonStructuredPropertyUseCase.update(structuredProperty, entityId, TENANT_ID, CURRENT_USER);
        ObjectId updatedStructuredPropertyId = updatedStructuredProperty.getId();
        ObjectId updatedEntityId = updatedStructuredProperty.getEntityId();
        assertThat(updatedStructuredProperty).isNotNull();
        assertThat(updatedStructuredPropertyId).isNotEqualTo(structuredPropertyId);
        assertThat(updatedStructuredProperty.getLabel().getIt()).isEqualTo(newLabelIT);
        assertThat(updatedStructuredProperty.getLabel().getEn()).isEqualTo(newLabelEN);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, TENANT_ID)
        );
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, updatedEntityId, TENANT_ID)
        );

        Property2Entity newProperty2Entity = property2EntityUseCase.findByPropertyId(updatedStructuredPropertyId, TENANT_ID);
        assertThat(newProperty2Entity).isNotNull();
        assertThat(newProperty2Entity.getEntityIds()).hasSize(3);
        assertThat(newProperty2Entity.getEntityIds()).contains(updatedEntityId);
        assertThat(newProperty2Entity.getEntityIds()).doesNotContain(entityId);

        Property2Entity oldProperty2Entity = property2EntityUseCase.findByPropertyId(structuredPropertyId, TENANT_ID);
        assertThat(oldProperty2Entity).isNotNull();
        assertThat(oldProperty2Entity.getEntityIds()).hasSize(1);
        assertThat(oldProperty2Entity.getEntityIds()).doesNotContain(updatedEntityId);
        assertThat(oldProperty2Entity.getEntityIds()).doesNotContain(entityId);

        List<Property2Structured> property2Structured = property2StructuredUseCase.findByChildId(updatedStructuredPropertyId, TENANT_ID);
        assertThat(property2Structured).hasSize(2);

    }

    @Test
    @DisplayName("Update - Null Structured Property - Should Throw IllegalArgumentException")
    void updateZoonStructuredProperty_nullStructuredProperty_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.update(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Entity ID - Should Throw IllegalArgumentException")
    void updateZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("Updated Structured Property");
        structuredProperty.setLabel(new Multilingual("Aggiornata Proprietà Strutturata IT", "Updated Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonStructuredProperty_nonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("Updated Structured Property");
        structuredProperty.setLabel(new Multilingual("Aggiornata Proprietà Strutturata IT", "Updated Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, nonExistentEntityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Update Name - Should Throw BusinessRuleViolationException")
    void updateZoonStructuredProperty_UpdateName_shouldThrowBusinessRuleViolationException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("A brand new name");
        structuredProperty.setLabel(new Multilingual("Nuova Proprietà Strutturata IT", "New Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void updateZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("Updated Structured Property");
        structuredProperty.setLabel(new Multilingual("Aggiornata Proprietà Strutturata IT", "Updated Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void updateZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(10));
        structuredProperty.setName("Updated Structured Property");
        structuredProperty.setLabel(new Multilingual("Aggiornata Proprietà Strutturata IT", "Updated Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Structured Property Not Found - Should Throw ResourceNotFoundBusinessException")
    void updateZoonStructuredProperty_notFound_shouldThrowResourceNotFoundBusinessException() {
        SinergiaStructuredProperty structuredProperty = new SinergiaStructuredProperty();
        structuredProperty.setId(testId(999)); // Non-existent ID
        structuredProperty.setName("Updated Structured Property");
        structuredProperty.setLabel(new Multilingual("Aggiornata Proprietà Strutturata IT", "Updated Structured Property EN"));
        structuredProperty.setPlaceholder(new Multilingual("Inserisci valore IT", "Insert value EN"));
        structuredProperty.setAddRowListener("addRowListener6");
        structuredProperty.setRemoveRowListener("removeRowListener6");
        structuredProperty.setProperties(new LinkedList<>());

        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.update(structuredProperty, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findByIdZoonStructuredProperty_shouldReturnOk() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);
        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, TENANT_ID);
        assertThat(structuredProperty).isNotNull();
        assertThat(structuredProperty.getId()).isEqualTo(structuredPropertyId);
        assertThat(structuredProperty.getName()).isEqualTo("Test Structured Property 0");
        assertThat(structuredProperty.getLabel().getIt()).isEqualTo("Test Structured Property 0");
        assertThat(structuredProperty.getLabel().getEn()).isEqualTo("Test Structured Property EN 0");
    }

    @Test
    @DisplayName("Find By Id - Null Structured Property ID - Should Throw IllegalArgumentException")
    void findByIdZoonStructuredProperty_nullStructuredPropertyId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findById(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Entity ID - Should Throw IllegalArgumentException")
    void findByIdZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Non-existent Structured Property ID - Should Throw ResourceNotFoundBusinessException")
    void findByIdZoonStructuredProperty_nonExistentStructuredPropertyId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentStructuredPropertyId = testId(999);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(nonExistentStructuredPropertyId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findByIdZoonStructuredProperty_nonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, nonExistentEntityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, "")
        );
    }

    @Test
    @DisplayName("Delete - Node Structured Property - Should Return Ok")
    void deleteZoonStructuredProperty_NodeStructuredProperty_shouldReturnOk() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);
        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, TENANT_ID);
        assertThat(structuredProperty).isNotNull();

        zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, entityId, TENANT_ID, CURRENT_USER);

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 2", TENANT_ID);
        assertThat(updatedEntity).isNotNull();

        ObjectId updatedEntityId = updatedEntity.getId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, updatedEntityId, TENANT_ID)
        );

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(structuredPropertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).doesNotContain(updatedEntityId);

        List<Property2Structured> property2Structured = property2StructuredUseCase.findByChildId(structuredPropertyId, TENANT_ID);
        assertThat(property2Structured).isEmpty();
    }

    @Test
    @DisplayName("Delete - Root Structured Property - Should Return Ok")
    void deleteZoonStructuredProperty_RootStructuredProperty_shouldReturnOk() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(1);
        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredPropertyId, entityId, TENANT_ID);
        assertThat(structuredProperty).isNotNull();

        zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, entityId, TENANT_ID, CURRENT_USER);

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 2", TENANT_ID);
        assertThat(updatedEntity).isNotNull();

        ObjectId updatedEntityId = updatedEntity.getId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findById(structuredPropertyId, updatedEntityId, TENANT_ID)
        );

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(structuredPropertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).doesNotContain(updatedEntityId);

        List<Property2Structured> property2Structured = property2StructuredUseCase.findByChildId(structuredPropertyId, TENANT_ID);
        assertThat(property2Structured).isEmpty();
    }

    @Test
    @DisplayName("Delete - Null Structured Property ID - Should Throw IllegalArgumentException")
    void deleteZoonStructuredProperty_nullStructuredPropertyId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete - Null Entity ID - Should Throw IllegalArgumentException")
    void deleteZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete - Non-existent Structured Property ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonStructuredProperty_nonExistentStructuredPropertyId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentStructuredPropertyId = testId(999);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(nonExistentStructuredPropertyId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonStructuredProperty_nonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, nonExistentEntityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete - Null Db Name - Should Throw IllegalArgumentException")
    void deleteZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId structuredPropertyId = testId(10);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.deleteById(structuredPropertyId, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Name - Should Return Ok")
    void findByNameZoonStructuredProperty_shouldReturnOk() {
        String structuredPropertyName = "Test Structured Property 0";
        ObjectId entityId = testId(2);
        Optional<SinergiaStructuredProperty> structuredProperty = zoonStructuredPropertyUseCase.findByName(structuredPropertyName, entityId, TENANT_ID);
        assertThat(structuredProperty).isPresent();
        assertThat(structuredProperty.get().getName()).isEqualTo(structuredPropertyName);
        assertThat(structuredProperty.get().getId()).isEqualTo(testId(10));
    }

    @Test
    @DisplayName("Find By Name - Null Name - Should Throw IllegalArgumentException")
    void findByNameZoonStructuredProperty_nullName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findByName(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Entity ID - Should Throw IllegalArgumentException")
    void findByNameZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        String structuredPropertyName = "Test Structured Property 0";
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findByName(structuredPropertyName, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findByNameZoonStructuredProperty_nonExistentEntityId_shouldThrowResourceNotFoundBusinessException() {
        String structuredPropertyName = "Test Structured Property 0";
        ObjectId nonExistentEntityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonStructuredPropertyUseCase.findByName(structuredPropertyName, nonExistentEntityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Non-existent Structured Property Name - Should Return Empty Optional")
    void findByNameZoonStructuredProperty_nonExistentStructuredPropertyName_shouldReturnEmptyOptional() {
        String nonExistentStructuredPropertyName = "Non-existent Structured Property";
        ObjectId entityId = testId(2);
        Optional<SinergiaStructuredProperty> structuredProperty = zoonStructuredPropertyUseCase.findByName(nonExistentStructuredPropertyName, entityId, TENANT_ID);
        assertThat(structuredProperty).isEmpty();
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findByNameZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        String structuredPropertyName = "Test Structured Property 0";
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findByName(structuredPropertyName, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findByNameZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        String structuredPropertyName = "Test Structured Property 0";
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonStructuredPropertyUseCase.findByName(structuredPropertyName, entityId, "")
        );
    }

    @Test
    @DisplayName("Add Sub Property - Should Return Ok")
    void addSubZoonStructuredProperty_shouldReturnOk() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("Default Value 7");
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        SinergiaProperty prop = zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER);

        SinergiaStructuredProperty newStructuredProperty = zoonStructuredPropertyUseCase.findById(prop.getStructuredId(), prop.getEntityId(), TENANT_ID);
        assertThat(newStructuredProperty).isNotNull();
        assertThat(newStructuredProperty.getId()).isNotEqualTo(structuredPropertyId);

        ObjectId newStructuredPropertyId = newStructuredProperty.getId();
        ObjectId newEntityId = newStructuredProperty.getEntityId();
        assertThat(newStructuredProperty.getProperties()).hasSize(3);
        assertThat(newStructuredProperty.getProperties().stream().allMatch(p -> p.getStructuredId().equals(newStructuredPropertyId))).isTrue();
        assertThat(newStructuredProperty.getProperties().stream().allMatch(p -> p.getEntityId().equals(newEntityId))).isTrue();
        assertThat(newStructuredProperty.getProperties().stream().anyMatch(p -> p.getId().equals(property.getId()))).isTrue();

        Property2Entity p2e = property2EntityUseCase.findByPropertyId(property.getId(), TENANT_ID);
        assertThat(p2e).isNotNull();
        assertThat(p2e.getEntityIds()).contains(newEntityId);

        Property2Entity sp2e = property2EntityUseCase.findByPropertyId(newStructuredPropertyId, TENANT_ID);
        assertThat(sp2e).isNotNull();
        assertThat(sp2e.getEntityIds()).contains(newEntityId);

        Property2Structured p2s = property2StructuredUseCase.findByPropertyId(property.getId(), TENANT_ID);
        assertThat(p2s).isNotNull();
        assertThat(p2s.getChildrenIds()).contains(newStructuredPropertyId);
    }

    @Test
    @DisplayName("Add Sub Property - Null Property - Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_nullProperty_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(null, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Null Property Name - Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_nullPropertyName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Null Structured Id - Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_nullStructuredId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Null Entity Id - Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId structuredId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, null, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Not Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void addSubZoonStructuredProperty_notExistingEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(999);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Not Existing Structured - Should Throw ResourceNotFoundBusinessException")
    void addSubZoonStructuredProperty_notExistingStructuredId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(999);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Null Db Name- Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Add Sub Property - Blank Db Name- Should Throw IllegalArgumentException")
    void addSubZoonStructuredProperty_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(7));
        property.setPropertyName("Test Property " + 7);
        property.setLabel(new Multilingual("label 7 IT", "label 7 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.addSubProperty(property, entityId, structuredPropertyId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Should Return Ok")
    void removeSubProperty_shouldReturnOk() {
        ObjectId structuredId = testId(13);
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(3);

        SinergiaStructuredProperty newZoonStructuredProperty = zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, TENANT_ID, CURRENT_USER);
        ObjectId newStructuredId = newZoonStructuredProperty.getId();
        ObjectId newEntityId = newZoonStructuredProperty.getEntityId();

        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);

        assertThat(newStructuredId).isNotEqualTo(structuredId);
        assertThat(newEntityId).isNotEqualTo(entityId);
        assertThat(newZoonStructuredProperty.getProperties()).noneMatch(p -> p.getId().equals(propertyId));
        assertThat(newEntity.getProperties()).noneMatch(p -> p.getId().equals(propertyId));

        Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(propertyId, TENANT_ID);
        assertThat(property2Structured.getChildrenIds()).noneMatch(id -> id.equals(newZoonStructuredProperty));

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(propertyId, TENANT_ID);
        assertThat(property2Entity.getEntityIds()).noneMatch(id -> id.equals(newEntityId));

        property2Entity = property2EntityUseCase.findByPropertyId(newStructuredId, TENANT_ID);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);
    }

    @Test
    @DisplayName("Remove Sub Property - Null Property ID - Should Throw IllegalArgumentException")
    void removeSubProperty_nullPropertyId_shouldThrowIllegalArgumentException() {
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.removeSubProperty(null, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Null Structured ID - Should Throw IllegalArgumentException")
    void removeSubProperty_nullStructuredId_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Null Entity ID - Should Throw IllegalArgumentException")
    void removeSubProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, null, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Not Existing Property ID - Should Throw ResourceNotFoundBusinessException")
    void removeSubProperty_notExistingPropertyId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(999);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Not Existing Structured ID - Should Throw ResourceNotFoundBusinessException")
    void removeSubProperty_notExistingStructuredId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(999);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void removeSubProperty_notExistingEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Null Db Name- Should Throw IllegalArgumentException")
    void removeSubProperty_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Remove Sub Property - Blank Db Name- Should Throw IllegalArgumentException")
    void removeSubProperty_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.removeSubProperty(propertyId, entityId, structuredId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Should Return Ok")
    void updateSubProperty_shouldReturnOk() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);
        ObjectId propertyId = testId(3);

        SinergiaProperty property = zoonPropertyUseCase.findById(propertyId, entityId, TENANT_ID);
        property.setLabel(new Multilingual("Updated label 3 IT", "Updated label 3 EN"));
        property.setStringValue("Updated Value 3");

        SinergiaProperty prop = zoonPropertyUseCase.updateSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER);

        SinergiaStructuredProperty updatedStructuredProperty = zoonStructuredPropertyUseCase.findById(prop.getStructuredId(), prop.getEntityId(), TENANT_ID);
        assertThat(updatedStructuredProperty).isNotNull();
        assertThat(updatedStructuredProperty.getId()).isNotEqualTo(structuredPropertyId);

        ObjectId updatedStructuredPropertyId = updatedStructuredProperty.getId();
        ObjectId updatedEntityId = updatedStructuredProperty.getEntityId();
        assertThat(updatedStructuredProperty.getProperties()).hasSize(2);
        assertThat(updatedStructuredProperty.getProperties().stream().allMatch(p -> p.getStructuredId().equals(updatedStructuredPropertyId))).isTrue();
        assertThat(updatedStructuredProperty.getProperties().stream().anyMatch(p -> p.getPropertyName().equals(property.getPropertyName()))).isTrue();

        SinergiaProperty updatedProperty = updatedStructuredProperty.getProperties().stream()
                .filter(p -> p.getPropertyName().equals(property.getPropertyName()))
                .findFirst()
                .orElse(null);
        assertThat(updatedProperty).isNotNull();
        assertThat(updatedProperty.getLabel().getIt()).isEqualTo("Updated label 3 IT");
        assertThat(updatedProperty.getLabel().getEn()).isEqualTo("Updated label 3 EN");

        ObjectId newPropertyId = updatedProperty.getId();
        assertThat(newPropertyId).isNotEqualTo(propertyId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(newPropertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).contains(updatedEntityId);

        property2Entity = property2EntityUseCase.findByPropertyId(updatedStructuredPropertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).contains(updatedEntityId);

        Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(newPropertyId, TENANT_ID);
        assertThat(property2Structured).isNotNull();
        assertThat(property2Structured.getChildrenIds()).contains(updatedStructuredPropertyId);
    }

    @Test
    @DisplayName("Update Sub Property - Null Property - Should Throw IllegalArgumentException")
    void updateSubProperty_nullProperty_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(null, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Null Property ID - Should Throw IllegalArgumentException")
    void updateSubProperty_nullPropertyId_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("Test Property " + 999);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("value");
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Name Changed - Should Throw BusinessRuleViolationException")
    void updateSubProperty_nameChanged_shouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);
        ObjectId propertyId = testId(3);

        SinergiaProperty property = zoonPropertyUseCase.findById(propertyId, entityId, TENANT_ID);
        property.setPropertyName("A Brand New Name");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Null Property Name - Should Throw IllegalArgumentException")
    void updateSubProperty_nullPropertyName_shouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId structuredPropertyId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(3));
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredPropertyId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Null Structured ID - Should Throw IllegalArgumentException")
    void updateSubProperty_nullStructuredId_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Null Entity ID - Should Throw IllegalArgumentException")
    void updateSubProperty_nullEntityId_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, null, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Not Existing Property ID - Should Throw ResourceNotFoundBusinessException")
    void updateSubProperty_notExistingPropertyId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(999);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(testId(999));
        property.setPropertyName("Test Property " + 999);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Not Existing Structured ID - Should Throw ResourceNotFoundBusinessException")
    void updateSubProperty_notExistingStructuredId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(999);
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateSubProperty_notExistingEntityId_shouldThrowResourceNotFoundBusinessException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(999);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Null Db Name- Should Throw IllegalArgumentException")
    void updateSubProperty_nullDbName_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update Sub Property - Blank Db Name- Should Throw IllegalArgumentException")
    void updateSubProperty_blankDbName_shouldThrowIllegalArgumentException() {
        ObjectId propertyId = testId(3);
        ObjectId structuredId = testId(13);
        ObjectId entityId = testId(3);

        SinergiaProperty property = new SinergiaProperty();
        property.setId(propertyId);
        property.setPropertyName("Test Property " + 3);
        property.setLabel(new Multilingual("label 3 IT", "label 3 EN"));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setSearchable(true);
        property.setSortable(true);
        property.setTableColumn(true);
        property.setLookupTableColumn(false);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPropertyUseCase.updateSubProperty(property, entityId, structuredId, "", CURRENT_USER)
        );
    }
}
