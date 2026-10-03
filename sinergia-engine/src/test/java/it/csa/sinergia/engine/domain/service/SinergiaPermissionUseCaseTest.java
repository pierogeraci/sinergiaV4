package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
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
class SinergiaPermissionUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Component2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String P2J_COLLECTION_NAME = "Permission2Job";
    private static final String J2E_COLLECTION_NAME = "Job2Entity";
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
    MongoDbOutputPort<Permission2JobDocument> permission2JobOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2EntityDocument> job2EntityOutputPort;
    @Autowired
    private SinergiaPermissionUseCase zoonPermissionUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private Permission2EntityUseCase permission2EntityUseCase;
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
    private Permission2JobUseCase permission2JobUseCase;
    @Autowired
    private Job2EntityUseCase job2EntityUseCase;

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
        createJobToEntityRelations();
        createPermissionToJobRelations();
    }

    @AfterEach
    void dropDb() {
        sinergiaEntityOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        permission2EntityOutputPort.dropCollection(TENANT_ID, P2E_COLLECTION_NAME);
        property2PermissionDocumentMongoDbOutputPort.dropCollection(TENANT_ID, P2P_COLLECTION_NAME);
        property2EntityOutputPort.dropCollection(TENANT_ID, PR2E_COLLECTION_NAME);
        sinergiaEntityHierarchyListOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        action2EntityOutputPort.dropCollection(TENANT_ID, A2E_COLLECTION_NAME);
        permission2JobOutputPort.dropCollection(TENANT_ID, P2J_COLLECTION_NAME);
        job2EntityOutputPort.dropCollection(TENANT_ID, J2E_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
        LinkedList<SinergiaJobDocument> jobList = createJob(permissionList);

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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(0))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(0) ,jobList.get(1))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(1), jobList.get(2))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(0), jobList.get(1), jobList.get(2))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(1), jobList.get(2))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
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
        }
        return propertyList;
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

    private LinkedList<SinergiaJobDocument> createJob(LinkedList<SinergiaPermissionDocument> permissionList) {
        LinkedList<SinergiaJobDocument> zoonJobDocumentList = new LinkedList<>();
        SinergiaJobDocument zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(1));
        zoonJobDocument.setJobName("Test Job 1");
        zoonJobDocument.setLabel("Test Job IT 1");
        zoonJobDocument.setPermissions(new ArrayList<>(List.of(permissionList.get(0))));
        zoonJobDocumentList.add(zoonJobDocument);

        zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(2));
        zoonJobDocument.setJobName("Test Job 2");
        zoonJobDocument.setLabel("Test Job IT 2");
        zoonJobDocument.setPermissions(new ArrayList<>(List.of(permissionList.get(1), permissionList.get(3))));
        zoonJobDocumentList.add(zoonJobDocument);

        zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(3));
        zoonJobDocument.setJobName("Test Job 3");
        zoonJobDocument.setLabel("Test Job IT 3");
        zoonJobDocument.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(2), permissionList.get(4))));
        zoonJobDocumentList.add(zoonJobDocument);

        return zoonJobDocumentList;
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

    private void createPermissionToJobRelations() {
        savePermissionToJob(testId(0), List.of(testId(1), testId(2), testId(3)));
        savePermissionToJob(testId(1), List.of(testId(2), testId(3)));
        savePermissionToJob(testId(2), List.of(testId(3)));
        savePermissionToJob(testId(3), List.of(testId(2)));
        savePermissionToJob(testId(4), List.of(testId(3)));
    }

    private void savePermissionToJob(ObjectId permissionId, List<ObjectId> entityIds) {
        Permission2JobDocument doc = new Permission2JobDocument(permissionId, entityIds);
        permission2JobOutputPort.save(doc, TENANT_ID, P2J_COLLECTION_NAME);
    }

    private void createJobToEntityRelations() {
        saveJobToEntity(testId(1), List.of(testId(1), testId(2), testId(4)));
        saveJobToEntity(testId(2), List.of(testId(2), testId(3), testId(4), testId(5)));
        saveJobToEntity(testId(3), List.of(testId(3), testId(4), testId(5)));
    }

    private void saveJobToEntity(ObjectId jobId, List<ObjectId> entityIds) {
        Job2EntityDocument doc = new Job2EntityDocument(jobId, entityIds);
        job2EntityOutputPort.save(doc, TENANT_ID, J2E_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createZoonPermission_ShouldReturnOk() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        ObjectId propertyId = testId(0);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        SinergiaPermission createdPermission = zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdPermission).isNotNull();
        assertThat(createdPermission.getId()).isEqualTo(zoonPermission.getId());
        assertThat(createdPermission.getName()).isEqualTo(zoonPermission.getName());

        ObjectId newEntityId = createdPermission.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getPermissions()).isNotNull();
        assertThat(newEntity.getPermissions()).anyMatch(p -> p.getId().equals(zoonPermission.getId()));

        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(sinergiaEntityHierarchyList.getChildrenIds()).hasSize(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(zoonPermission.getId(), TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(3);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(propertyId, TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(6);
        assertThat(component2Permission.getChildrenIds()).contains(zoonPermission.getId());

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(propertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(5);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Permission2Job permission2Job = permission2JobUseCase.findByPermissionId(zoonPermission.getId(), TENANT_ID);
        assertThat(permission2Job).isNotNull();
        assertThat(permission2Job.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Leaf Entity - Should Return Ok")
    void createZoonPermission_LeafEntity_ShouldReturnOk() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        ObjectId propertyId = testId(0);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(5);

        SinergiaPermission createdPermission = zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdPermission).isNotNull();
        assertThat(createdPermission.getId()).isEqualTo(zoonPermission.getId());
        assertThat(createdPermission.getName()).isEqualTo(zoonPermission.getName());

        ObjectId newEntityId = createdPermission.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getPermissions()).isNotNull();
        assertThat(newEntity.getPermissions()).anyMatch(p -> p.getId().equals(zoonPermission.getId()));

        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(sinergiaEntityHierarchyList).isNotNull();
        assertThat(sinergiaEntityHierarchyList.getChildrenIds()).isEmpty();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(zoonPermission.getId(), TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(1);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(propertyId, TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(6);
        assertThat(component2Permission.getChildrenIds()).contains(zoonPermission.getId());

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(propertyId, TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(5);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

    }

    @Test
    @DisplayName("Create - Entity Not Found - Should Throw ResourceNotFoundBusinessException")
    void createZoonPermission_EntityNotFound_ShouldThrowResourceNotFoundBusinessException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Permission Already Exists - Should Throw ResourceAlreadyExistsBusinessException")
    void createZoonPermission_AlreadyExists_ShouldThrowResourceAlreadyExistsBusinessException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("testPermission"); // Already exists
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Permission Name Already Exists - Should Throw BusinessRuleViolationException")
    void createZoonPermission_NameAlreadyExists_ShouldThrowBusinessRuleViolationException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("testPermission"); // Already exists
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Invalid Property Representation - Should Throw BusinessRuleViolationException")
    void createZoonPermission_InvalidPropertyRepresentation_ShouldThrowBusinessRuleViolationException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(null); // Invalid entity ID
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Entity ID - Should Throw IllegalArgumentException")
    void createZoonPermission_InvalidEntityId_ShouldThrowIllegalArgumentException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Not Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void createZoonPermission_NotExistingEntity_ShouldThrowResourceNotFoundBusinessException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createZoonPermission_NullDbName_ShouldThrowIllegalArgumentException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createZoonPermission_BlankDbName_ShouldThrowIllegalArgumentException() {

        Component representation = new Component();
        representation.setId(testId(0));
        representation.setName("Test Property " + 0);
        representation.setEntityId(testId(2));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(testId(5));
        zoonPermission.setName("Test Permission 6");
        zoonPermission.setLabel("Test Permission 6");
        zoonPermission.setReadableComponent(List.of(representation));
        zoonPermission.setWritableComponent(List.of(representation));
        zoonPermission.setAddableComponent(List.of(representation));
        zoonPermission.setRemovableComponent(List.of(representation));

        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.save(zoonPermission, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaPermission permission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(permission).isNotNull();
        assertThat(permission.getId()).isEqualTo(permissionId);
        assertThat(permission.getName()).isEqualTo("testPermission");
        assertThat(permission.getLabel()).isEqualTo("Test Permission");
        assertThat(permission.getReadableComponent()).isNotEmpty();
        assertThat(permission.getReadableComponent()).anyMatch(p -> p.getId().equals(testId(0)));
    }

    @Test
    @DisplayName("Find By Id - Null Entity Id - Should Throw IllegalArgumentException")
    void findById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findById(permissionId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Not Existing Found - Should Throw ResourceNotFoundBusinessException")
    void findById_NotExistingEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(999); // Non-existent entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findById(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Not Existing Permission - Should Throw ResourceNotFoundBusinessException")
    void findById_NotExistingPermission_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId permissionId = testId(999); // Non-existent permission ID
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findById(permissionId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findById(permissionId, entityId, "")
        );
    }

    @Test
    @DisplayName("Update - Simple update - Should Return Ok")
    void updateZoonPermission_SimpleUpdate_ShouldReturnOk() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();
        existingPermission.setLabel("newLabel");

        SinergiaPermission updatedPermission = zoonPermissionUseCase.update(existingPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getId()).isNotEqualTo(permissionId);
        assertThat(updatedPermission.getLabel()).isEqualTo("newLabel");

        ObjectId newPermissionId = updatedPermission.getId();
        ObjectId newEntityId = updatedPermission.getEntityId();

        SinergiaPermission foundPermission = zoonPermissionUseCase.findById(newPermissionId, newEntityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.getLabel()).isEqualTo("newLabel");

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).isNotNull();
        assertThat(updatedEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

        List<SinergiaJob> jobList = updatedEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaPermission> jobPermissions = job.getPermissions();
            assertThat(jobPermissions.stream().map(SinergiaPermission::getId))
                    .noneMatch(id -> id.equals(permissionId));
        }

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(newPermissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(3);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(0), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(5);
        assertThat(component2Permission.getChildrenIds()).contains(newPermissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(0), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(5);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).isNotEmpty();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

    }

    @Test
    @DisplayName("Update - Add Property - Should Return Ok")
    void updateZoonPermission_AddProperty_ShouldReturnOk() {
        ObjectId permissionId = testId(3);
        ObjectId entityId = testId(4);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        List<Component> writableProperties = new ArrayList<>(existingPermission.getWritableComponent());
        Component representation = new Component();
        representation.setId(testId(2));
        representation.setName("Test Property " + 2);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);
        writableProperties.add(representation);

        List<Component> readableProperties = new ArrayList<>(existingPermission.getReadableComponent());
        readableProperties.add(representation);

        existingPermission.setWritableComponent(writableProperties);
        existingPermission.setReadableComponent(readableProperties);

        SinergiaPermission updatedPermission = zoonPermissionUseCase.update(existingPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getId()).isNotEqualTo(permissionId);
        assertThat(updatedPermission.getWritableComponent()).isNotEmpty();
        assertThat(updatedPermission.getWritableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));
        assertThat(updatedPermission.getReadableComponent()).isNotEmpty();
        assertThat(updatedPermission.getReadableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));

        ObjectId newPermissionId = updatedPermission.getId();
        ObjectId newEntityId = updatedPermission.getEntityId();

        SinergiaPermission foundPermission = zoonPermissionUseCase.findById(newPermissionId, newEntityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.getWritableComponent()).isNotEmpty();
        assertThat(foundPermission.getWritableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));
        assertThat(foundPermission.getReadableComponent()).isNotEmpty();
        assertThat(foundPermission.getReadableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).isNotNull();
        assertThat(updatedEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(newPermissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(2);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(2), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(2);
        assertThat(component2Permission.getChildrenIds()).contains(newPermissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(2), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(3);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).isNotEmpty();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        for (ObjectId childId : entityHierarchyList.getChildrenIds()) {
            SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
            assertThat(childEntity).isNotNull();
            assertThat(childEntity.getPermissions()).isNotNull();
            assertThat(childEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

            assertThat(property2Entity.getEntityIds()).contains(childId);
            assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        }
    }

    @Test
    @DisplayName("Update - Add Writable Property - Should Return Ok")
    void updateZoonPermission_AddWritableProperty_ShouldReturnOk() {
        ObjectId permissionId = testId(3);
        ObjectId entityId = testId(4);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        List<Component> writableProperties = new ArrayList<>(existingPermission.getWritableComponent());

        Component representation = new Component();
        representation.setId(testId(4));
        representation.setName("Test Property " + 4);
        representation.setEntityId(testId(3));
        representation.setProperties(true);
        representation.setStructuredProperties(false);
        representation.setContent(false);

        writableProperties.add(representation);
        existingPermission.setWritableComponent(writableProperties);

        SinergiaPermission updatedPermission = zoonPermissionUseCase.update(existingPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getId()).isNotEqualTo(permissionId);
        assertThat(updatedPermission.getWritableComponent()).isNotEmpty();
        assertThat(updatedPermission.getWritableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));

        ObjectId newPermissionId = updatedPermission.getId();
        ObjectId newEntityId = updatedPermission.getEntityId();

        SinergiaPermission foundPermission = zoonPermissionUseCase.findById(newPermissionId, newEntityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.getWritableComponent()).isNotEmpty();
        assertThat(foundPermission.getWritableComponent()).anyMatch(p -> p.getId().equals(representation.getId()));

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).isNotNull();
        assertThat(updatedEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(newPermissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(2);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(4), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(3);
        assertThat(component2Permission.getChildrenIds()).contains(newPermissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(4), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(2);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).isNotEmpty();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        for (ObjectId childId : entityHierarchyList.getChildrenIds()) {
            SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
            assertThat(childEntity).isNotNull();
            assertThat(childEntity.getPermissions()).isNotNull();
            assertThat(childEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

            assertThat(property2Entity.getEntityIds()).contains(childId);
            assertThat(action2Entity.getEntityIds()).contains(newEntityId);
        }
    }

    @Test
    @DisplayName("Update - Remove Writable Properties - Should Return Ok")
    void updateZoonPermission_RemoveWritableProperties_ShouldReturnOk() {
        ObjectId permissionId = testId(3);
        ObjectId entityId = testId(4);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        Component representationToRemove = new Component();
        representationToRemove.setId(testId(4));
        representationToRemove.setName("Test Property " + 4);
        representationToRemove.setEntityId(testId(3));
        representationToRemove.setProperties(true);
        representationToRemove.setStructuredProperties(false);
        representationToRemove.setContent(false);

        List<Component> writableProperties = new ArrayList<>(existingPermission.getWritableComponent());
        writableProperties.remove(representationToRemove);
        existingPermission.setWritableComponent(writableProperties);

        SinergiaPermission updatedPermission = zoonPermissionUseCase.update(existingPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getId()).isNotEqualTo(permissionId);
        assertThat(updatedPermission.getWritableComponent()).isNotEmpty();
        assertThat(updatedPermission.getWritableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));

        ObjectId newPermissionId = updatedPermission.getId();
        ObjectId newEntityId = updatedPermission.getEntityId();

        SinergiaPermission foundPermission = zoonPermissionUseCase.findById(newPermissionId, newEntityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.getWritableComponent()).isNotEmpty();
        assertThat(foundPermission.getWritableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).isNotNull();
        assertThat(updatedEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(newPermissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(2);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(4), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(3);
        assertThat(component2Permission.getChildrenIds()).contains(newPermissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(4), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(2);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).isNotEmpty();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        for (ObjectId childId : entityHierarchyList.getChildrenIds()) {
            SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
            assertThat(childEntity).isNotNull();
            assertThat(childEntity.getPermissions()).isNotNull();
            assertThat(childEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

            assertThat(property2Entity.getEntityIds()).contains(childId);
            assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        }
    }

    @Test
    @DisplayName("Update - Remove Property - Should Return Ok")
    void updateZoonPermission_RemoveProperty_ShouldReturnOk() {
        ObjectId permissionId = testId(3);
        ObjectId entityId = testId(4);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        Component representationToRemove = new Component();
        representationToRemove.setId(testId(0));
        representationToRemove.setName("Test Property " + 0);
        representationToRemove.setEntityId(testId(1));
        representationToRemove.setProperties(true);
        representationToRemove.setStructuredProperties(false);
        representationToRemove.setContent(false);

        List<Component> writableProperties = new ArrayList<>(existingPermission.getWritableComponent());
        List<Component> readableProperties = new ArrayList<>(existingPermission.getReadableComponent());
        List<Component> addableProperties = new ArrayList<>(existingPermission.getAddableComponent());
        List<Component> removableProperties = new ArrayList<>(existingPermission.getRemovableComponent());
        writableProperties.remove(representationToRemove);
        readableProperties.remove(representationToRemove);
        addableProperties.remove(representationToRemove);
        removableProperties.remove(representationToRemove);
        existingPermission.setWritableComponent(writableProperties);
        existingPermission.setReadableComponent(readableProperties);
        existingPermission.setAddableComponent(addableProperties);
        existingPermission.setRemovableComponent(removableProperties);

        SinergiaPermission updatedPermission = zoonPermissionUseCase.update(existingPermission, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedPermission).isNotNull();
        assertThat(updatedPermission.getId()).isNotEqualTo(permissionId);
        assertThat(updatedPermission.getReadableComponent()).isNotEmpty();
        assertThat(updatedPermission.getReadableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(updatedPermission.getWritableComponent()).isNotEmpty();
        assertThat(updatedPermission.getWritableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(updatedPermission.getAddableComponent()).isNotEmpty();
        assertThat(updatedPermission.getAddableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(updatedPermission.getRemovableComponent()).isNotEmpty();
        assertThat(updatedPermission.getRemovableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));

        ObjectId newPermissionId = updatedPermission.getId();
        ObjectId newEntityId = updatedPermission.getEntityId();

        SinergiaPermission foundPermission = zoonPermissionUseCase.findById(newPermissionId, newEntityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.getReadableComponent()).isNotEmpty();
        assertThat(foundPermission.getReadableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(foundPermission.getWritableComponent()).isNotEmpty();
        assertThat(foundPermission.getWritableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(foundPermission.getAddableComponent()).isNotEmpty();
        assertThat(foundPermission.getAddableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));
        assertThat(foundPermission.getRemovableComponent()).isNotEmpty();
        assertThat(foundPermission.getRemovableComponent()).noneMatch(p -> p.getId().equals(representationToRemove.getId()));


        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).isNotNull();
        assertThat(updatedEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).isNotEmpty();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, TENANT_ID)
        );

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(newPermissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).isNotEmpty();
        assertThat(permission2Entity.getChildrenIds()).hasSize(2);
        assertThat(permission2Entity.getChildrenIds()).contains(newEntityId);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(0), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).isNotEmpty();
        assertThat(component2Permission.getChildrenIds()).hasSize(4);
        assertThat(component2Permission.getChildrenIds()).doesNotContain(newPermissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(0), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).isNotEmpty();
        assertThat(property2Entity.getEntityIds()).hasSize(5);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).isNotEmpty();
        assertThat(action2Entity.getEntityIds()).hasSize(5);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        for (ObjectId childId : entityHierarchyList.getChildrenIds()) {
            SinergiaEntity childEntity = sinergiaEntityUseCase.findById(childId, TENANT_ID);
            assertThat(childEntity).isNotNull();
            assertThat(childEntity.getPermissions()).isNotNull();
            assertThat(childEntity.getPermissions()).anyMatch(p -> p.getId().equals(newPermissionId));

            assertThat(property2Entity.getEntityIds()).contains(childId);
            assertThat(action2Entity.getEntityIds()).contains(newEntityId);

        }
    }

    @Test
    @DisplayName("Delete By Id - Multi Entity - Should Return Ok")
    void deleteById_MultiEntity_ShouldReturnOk() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        zoonPermissionUseCase.deleteById(permissionId, entityId, TENANT_ID, CURRENT_USER);

        SinergiaEntity newEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 2", TENANT_ID);
        ObjectId newEntityId = newEntity.getId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.findById(permissionId, newEntityId, TENANT_ID)
        );

        List<SinergiaJob> jobList = newEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaPermission> jobPermissions = job.getPermissions();
            assertThat(jobPermissions.stream().map(SinergiaPermission::getId))
                    .noneMatch(id -> id.equals(permissionId));
        }

        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getPermissions()).hasSize(1);

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).hasSize(2);

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntity.getId(), TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(2);

        Permission2Entity permission2Entity = permission2EntityUseCase.findByPermissionId(permissionId, TENANT_ID);
        assertThat(permission2Entity).isNotNull();
        assertThat(permission2Entity.getChildrenIds()).hasSize(2);

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(0), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).contains(permissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(0), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).doesNotContain(entityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).doesNotContain(entityId);
    }

    @Test
    @DisplayName("Delete By Id - Single Entity - Should Return Ok")
    void deleteById_SingleEntity_ShouldReturnOk() {
        ObjectId permissionId = testId(3);
        ObjectId entityId = testId(4);

        SinergiaPermission existingPermission = zoonPermissionUseCase.findById(permissionId, entityId, TENANT_ID);
        assertThat(existingPermission).isNotNull();

        zoonPermissionUseCase.deleteById(permissionId, entityId, TENANT_ID, CURRENT_USER);

        SinergiaEntity newEntity = sinergiaEntityUseCase.findByNameLastVersion("Test Entity 4", TENANT_ID);
        ObjectId newEntityId = newEntity.getId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.findById(permissionId, newEntityId, TENANT_ID)
        );

        List<SinergiaJob> jobList = newEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaPermission> jobPermissions = job.getPermissions();
            assertThat(jobPermissions.stream().map(SinergiaPermission::getId))
                    .noneMatch(id -> id.equals(permissionId));
        }

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(updatedEntity).isNotNull();
        assertThat(updatedEntity.getPermissions()).hasSize(2);

        SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntity.getId(), TENANT_ID);
        assertThat(entityHierarchyList).isNotNull();
        assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                permission2EntityUseCase.findByPermissionId(permissionId, TENANT_ID)
        );

        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(testId(0), TENANT_ID);
        assertThat(component2Permission).isNotNull();
        assertThat(component2Permission.getChildrenIds()).doesNotContain(permissionId);

        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(testId(0), TENANT_ID);
        assertThat(property2Entity).isNotNull();
        assertThat(property2Entity.getEntityIds()).doesNotContain(entityId);
        assertThat(property2Entity.getEntityIds()).contains(newEntityId);

        Action2Entity action2Entity = action2EntityUseCase.findByActionId(testId(0), TENANT_ID);
        assertThat(action2Entity).isNotNull();
        assertThat(action2Entity.getEntityIds()).doesNotContain(entityId);
        assertThat(action2Entity.getEntityIds()).contains(newEntityId);

    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Entity Id - Should Throw IllegalArgumentException")
    void deleteById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.deleteById(permissionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non Existing Permission - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistingPermission_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId permissionId = testId(999);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.deleteById(permissionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Non Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistingEntity_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.deleteById(permissionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.deleteById(permissionId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId permissionId = testId(0);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.deleteById(permissionId, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Name - Valid Name - Should Return Permission")
    void findByName_ValidName_ShouldReturnPermission() {
        String permissionName = "testPermission";
        ObjectId entityId = testId(2);

        Optional<SinergiaPermission> foundPermission = zoonPermissionUseCase.findByName(permissionName, entityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.isPresent()).isTrue();
        assertThat(foundPermission.get().getName()).isEqualTo(permissionName);
        assertThat(foundPermission.get().getEntityId()).isEqualTo(entityId);
    }

    @Test
    @DisplayName("Find By Name - Null Name - Should Throw IllegalArgumentException")
    void findByName_NullName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findByName(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Name - Should Throw IllegalArgumentException")
    void findByName_BlankName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findByName("", entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Non Existing Permission - Should Return Empty Optional")
    void findByName_NonExistingPermission_ShouldReturnEmptyOptional() {
        String permissionName = "Non Existing Permission";
        ObjectId entityId = testId(2);

        Optional<SinergiaPermission> foundPermission = zoonPermissionUseCase.findByName(permissionName, entityId, TENANT_ID);
        assertThat(foundPermission).isNotNull();
        assertThat(foundPermission.isPresent()).isFalse();
    }

    @Test
    @DisplayName("Find By Name - Null Entity Id - Should Throw IllegalArgumentException")
    void findByName_NullEntityId_ShouldThrowIllegalArgumentException() {
        String permissionName = "Test Permission 0";
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findByName(permissionName, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Non Existing Entity - Should Throw ResourceNotFoundBusinessException")
    void findByName_NonExistingEntity_ShouldThrowResourceNotFoundBusinessException() {
        String permissionName = "Test Permission 0";
        ObjectId entityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPermissionUseCase.findByName(permissionName, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowIllegalArgumentException() {
        String permissionName = "Test Permission 0";
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findByName(permissionName, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        String permissionName = "Test Permission 0";
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPermissionUseCase.findByName(permissionName, entityId, "")
        );
    }
}
