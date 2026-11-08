package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaJobDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ReferenceResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaPolicyUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String P2E_COLLECTION_NAME = "Permission2Entity";
    private static final String PR2E_COLLECTION_NAME = "Property2Entity";
    private static final String P2P_COLLECTION_NAME = "Property2Permission";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String W2E_COLLECTION_NAME = "Workflow2Entity";
    private static final String PLCY2E_COLLECTION_NAME = "Policy2Entity";
    private static final String J2P_COLLECTION_NAME = "Job2Policy";
    private static final String J2E_COLLECTION_NAME = "Job2Entity";
    private static final String P2W_COLLECTION_NAME = "Policy2Workflow";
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
    private MongoDbOutputPort<Component2PermissionDocument> component2PermissionDocumentMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Property2EntityDocument> property2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Action2EntityDocument> action2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Workflow2EntityDocument> workflow2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Policy2EntityDocument> policy2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2PolicyDocument> job2PolicyOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2EntityDocument> job2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Policy2WorkflowDocument> policy2WorkflowOutputPort;
    @Autowired
    private SinergiaPolicyUseCase zoonPolicyUseCase;
    @Autowired
    private Policy2EntityUseCase policy2EntityUseCase;
    @Autowired
    private Job2PolicyUseCase job2PolicyUseCase;
    @Autowired
    private Policy2WorkflowUseCase policy2WorkflowUseCase;
    @Autowired
    private SinergiaJobDocumentMapper zoonJobDocumentMapper;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    @Autowired
    private SinergiaJobUseCase zoonJobUseCase;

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
        createPolicyToEntityRelations();
        createJobToPolicyRelations();
        createJobToEntityRelations();
        createPolicy2Workflow();
    }

    @AfterEach
    void dropDb() {
        sinergiaEntityOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        permission2EntityOutputPort.dropCollection(TENANT_ID, P2E_COLLECTION_NAME);
        component2PermissionDocumentMongoDbOutputPort.dropCollection(TENANT_ID, P2P_COLLECTION_NAME);
        property2EntityOutputPort.dropCollection(TENANT_ID, PR2E_COLLECTION_NAME);
        sinergiaEntityHierarchyListOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        action2EntityOutputPort.dropCollection(TENANT_ID, A2E_COLLECTION_NAME);
        workflow2EntityOutputPort.dropCollection(TENANT_ID, W2E_COLLECTION_NAME);
        policy2EntityOutputPort.dropCollection(TENANT_ID, PLCY2E_COLLECTION_NAME);
        job2PolicyOutputPort.dropCollection(TENANT_ID, J2P_COLLECTION_NAME);
        job2EntityOutputPort.dropCollection(TENANT_ID, J2E_COLLECTION_NAME);
        policy2WorkflowOutputPort.dropCollection(TENANT_ID, P2W_COLLECTION_NAME);
    }

    private void createEntities() {
        LinkedList<SinergiaPropertyDocument> propertyList = createProperties();
        LinkedList<SinergiaPermissionDocument> permissionList = createPermissions();
        LinkedList<SinergiaActionDocument> actionList = createAction();
        LinkedList<SinergiaWorkflowDocument> workflowList = createWorkflow();
        LinkedList<SinergiaJobDocument> jobList = createJob();
        LinkedList<SinergiaPolicyDocument> policyList = createPolicy();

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
        entity.setWorkflows(new ArrayList<>());
        entity.setPolicies(new ArrayList<>());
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(1), jobList.get(2))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(0), workflowList.get(2))));
        entity.setPolicies(new ArrayList<>(List.of(policyList.get(0))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(3))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(4))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(1))));
        entity.setPolicies(new ArrayList<>(List.of(policyList.get(1))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(4))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3))));
        entity.setWorkflows(new ArrayList<>());
        entity.setPolicies(new ArrayList<>(List.of(policyList.get(2))));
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
        entity.setJobs(new ArrayList<>(List.of(jobList.get(5))));
        entity.setPermissions(new ArrayList<>(List.of(permissionList.get(0), permissionList.get(1), permissionList.get(3))));
        entity.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(2), actionList.get(3), actionList.get(4))));
        entity.setWorkflows(new ArrayList<>(List.of(workflowList.get(3))));
        entity.setDefaultWorkflowId(workflowList.get(3).getId());
        entity.setPolicies(new ArrayList<>(List.of(policyList.get(3))));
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
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setId(testId(60));
        node.setJbpmId(60);
        node.setLabel("Test Node 63");
        node.setPolicyId(testId(103));
        node.setPolicyName("Test Policy 3");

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
        workflow.getProcess().setNodes(new ArrayList<>(List.of(node)));
        workflowList.add(workflow);

        return workflowList;
    }

    private LinkedList<SinergiaJobDocument> createJob() {
        LinkedList<SinergiaJobDocument> jobList = new LinkedList<>();
        SinergiaJobDocument job = new SinergiaJobDocument();
        job.setId(testId(70));
        job.setJobName("Test Job 0");
        job.setLabel("Test Job IT 0");
        job.setEntityId(testId(0));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(71));
        job.setJobName("Test Job 1");
        job.setLabel("Test Job IT 1");
        job.setEntityId(testId(1));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(72));
        job.setJobName("Test Job 2");
        job.setLabel("Test Job IT 2");
        job.setEntityId(testId(1));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(73));
        job.setJobName("Test Job 3");
        job.setLabel("Test Job IT 3");
        job.setEntityId(testId(2));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(74));
        job.setJobName("Test Job 4");
        job.setLabel("Test Job IT 4");
        job.setEntityId(testId(3));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(74));
        job.setJobName("Test Job 4");
        job.setLabel("Test Job IT 4");
        job.setEntityId(testId(4));
        jobList.add(job);

        job = new SinergiaJobDocument();
        job.setId(testId(74));
        job.setJobName("Test Job 4");
        job.setLabel("Test Job IT 4");
        job.setEntityId(testId(5));
        jobList.add(job);

        return jobList;
    }

    private LinkedList<SinergiaPolicyDocument> createPolicy() {
        LinkedList<SinergiaPolicyDocument> policyList = new LinkedList<>();
        LinkedList<SinergiaAceDocument> aceList = createAce();

        SinergiaPolicyDocument policy = new SinergiaPolicyDocument();
        policy.setId(testId(100));
        policy.setName("Test Policy 0");
        policy.setLabel("Test Policy IT 0");
        policy.setEntityId(testId(1));
        policy.setAces(new ArrayList<>(List.of(aceList.get(0), aceList.get(1))));
        policyList.add(policy);

        policy = new SinergiaPolicyDocument();
        policy.setId(testId(101));
        policy.setName("Test Policy 1");
        policy.setLabel("Test Policy IT 1");
        policy.setEntityId(testId(2));
        policy.setAces(new ArrayList<>(List.of(aceList.get(2))));
        policyList.add(policy);

        policy = new SinergiaPolicyDocument();
        policy.setId(testId(102));
        policy.setName("Test Policy 2");
        policy.setLabel("Test Policy IT 2");
        policy.setEntityId(testId(3));
        policy.setAces(new ArrayList<>(List.of(aceList.get(3), aceList.get(4))));
        policyList.add(policy);

        policy = new SinergiaPolicyDocument();
        policy.setId(testId(103));
        policy.setName("Test Policy 3");
        policy.setLabel("Test Policy IT 3");
        policy.setEntityId(testId(4));
        policy.setAces(new ArrayList<>(List.of(aceList.get(5))));
        policyList.add(policy);

        return policyList;
    }

    private LinkedList<SinergiaAceDocument> createAce() {
        LinkedList<SinergiaAceDocument> aceList = new LinkedList<>();
        LinkedList<SinergiaJobDocument> jobList = createJob();

        SinergiaAceDocument ace = new SinergiaAceDocument();
        ace.setId(testId(200));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(300));
        ace.setPrincipalValueName("Test Principal 0");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(0), jobList.get(1))));
        aceList.add(ace);

        ace = new SinergiaAceDocument();
        ace.setId(testId(201));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(301));
        ace.setPrincipalValueName("Test Principal 1");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(2), jobList.get(3))));
        aceList.add(ace);

        ace = new SinergiaAceDocument();
        ace.setId(testId(202));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(302));
        ace.setPrincipalValueName("Test Principal 2");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(4))));
        aceList.add(ace);

        ace = new SinergiaAceDocument();
        ace.setId(testId(203));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(303));
        ace.setPrincipalValueName("Test Principal 3");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(4), jobList.get(5))));
        aceList.add(ace);

        ace = new SinergiaAceDocument();
        ace.setId(testId(204));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(304));
        ace.setPrincipalValueName("Test Principal 4");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(0), jobList.get(1), jobList.get(2), jobList.get(3), jobList.get(4), jobList.get(5))));
        aceList.add(ace);

        ace = new SinergiaAceDocument();
        ace.setId(testId(205));
        ace.setPrincipalType(SinergiaPrincipalType.GENERIC_PRINCIPAL.name());
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST.name());
        ace.setPrincipalValueId(testId(305));
        ace.setPrincipalValueName("Test Principal 5");
        ace.setJobs(new ArrayList<>(List.of(jobList.get(6))));
        aceList.add(ace);

        return aceList;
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
        component2PermissionDocumentMongoDbOutputPort.save(doc, TENANT_ID, P2P_COLLECTION_NAME);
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

    private void createPolicyToEntityRelations() {
        savePolicyToEntity(testId(100), List.of(testId(2)));
        savePolicyToEntity(testId(101), List.of(testId(3)));
        savePolicyToEntity(testId(102), List.of(testId(4)));
        savePolicyToEntity(testId(103), List.of(testId(5)));
    }

    private void savePolicyToEntity(ObjectId policyId, List<ObjectId> entityIds) {
        Policy2EntityDocument doc = new Policy2EntityDocument(policyId, entityIds);
        policy2EntityOutputPort.save(doc, TENANT_ID, PLCY2E_COLLECTION_NAME);
    }

    private void createJobToPolicyRelations() {
        saveJobToPolicy(testId(70), testId(0), List.of(testId(100), testId(102)));
        saveJobToPolicy(testId(71), testId(1), List.of(testId(100), testId(102)));
        saveJobToPolicy(testId(72), testId(1), List.of(testId(100), testId(102)));
        saveJobToPolicy(testId(73), testId(2), List.of(testId(100), testId(102)));
        saveJobToPolicy(testId(74), testId(3), List.of(testId(101), testId(102)));
        saveJobToPolicy(testId(74), testId(4), List.of(testId(102)));
        saveJobToPolicy(testId(74), testId(5), List.of(testId(103)));
    }

    private void saveJobToPolicy(ObjectId jobId, ObjectId entityId, List<ObjectId> policyIds) {
        Job2PolicyDocument doc = new Job2PolicyDocument(jobId, entityId, policyIds);
        job2PolicyOutputPort.save(doc, TENANT_ID, J2P_COLLECTION_NAME);
    }

    private void createJobToEntityRelations() {
        saveJob2Entity(testId(70), List.of(testId(1)));
        saveJob2Entity(testId(71), List.of(testId(2)));
        saveJob2Entity(testId(72), List.of(testId(2)));
        saveJob2Entity(testId(73), List.of(testId(3)));
        saveJob2Entity(testId(74), List.of(testId(4), testId(5)));
    }

    private void saveJob2Entity(ObjectId jobId, List<ObjectId> entityIds) {
        Job2EntityDocument doc = new Job2EntityDocument(jobId, entityIds);
        job2EntityOutputPort.save(doc, TENANT_ID, J2E_COLLECTION_NAME);
    }

    private void createPolicy2Workflow() {
        savePolicy2Workflow(testId(100), List.of());
        savePolicy2Workflow(testId(101), List.of());
        savePolicy2Workflow(testId(102), List.of());
        savePolicy2Workflow(testId(103), List.of(testId(2)));
    }

    private void savePolicy2Workflow(ObjectId policyId, List<ObjectId> workflowIds) {
        Policy2WorkflowDocument doc = new Policy2WorkflowDocument(policyId, workflowIds);
        policy2WorkflowOutputPort.save(doc, TENANT_ID, P2W_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should create a new ZoonPolicy")
    void create_ShouldCreateNewZoonPolicy() {

        ObjectId entityId = testId(4);

        LinkedList<SinergiaJobDocument> jobList = createJob();
        LinkedList<SinergiaJob> jobs = jobList.stream()
                .map(zoonJobDocumentMapper::outputObj2DomainObj)
                .collect(Collectors.toCollection(LinkedList::new));

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(new ArrayList<>(List.of(jobs.get(2), jobs.get(3))));

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>(List.of(ace)));
        SinergiaPolicy createdPolicy = zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER);

        assertThat(createdPolicy.getName()).isEqualTo("New Policy");
        assertThat(createdPolicy.getLabel()).isEqualTo("New Policy Label");
        assertThat(createdPolicy.getAces()).hasSize(1);
        assertThat(createdPolicy.getAces().get(0).getPrincipalType()).isEqualTo(SinergiaPrincipalType.APPLICATION_ROLE);

        ObjectId createdPolicyId = createdPolicy.getId();
        ObjectId newEntityId = createdPolicy.getEntityId();

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(createdPolicyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).contains(newEntityId);

        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(jobs.get(2).getId(), jobs.get(2).getEntityId(), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(createdPolicyId);

        job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(jobs.get(3).getId(), jobs.get(3).getEntityId(), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(createdPolicyId);

        SinergiaEntityHierarchyList affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(affectedEntities).isNotNull();
        assertThat(affectedEntities.getChildrenIds()).hasSize(1);

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(createdPolicyId, TENANT_ID);
        assertThat(policy2Workflow).isNotNull();
        assertThat(policy2Workflow.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Policy - Should Throw IllegalArgumentException")
    void create_NullZoonPolicy_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Entity Id - Should Throw IllegalArgumentException")
    void create_NullEntityId_ShouldThrowIllegalArgumentException() {
        LinkedList<SinergiaJobDocument> jobList = createJob();
        LinkedList<SinergiaJob> jobs = jobList.stream()
                .map(zoonJobDocumentMapper::outputObj2DomainObj)
                .collect(Collectors.toCollection(LinkedList::new));

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(new ArrayList<>(List.of(jobs.get(2), jobs.get(3))));

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setAces(new ArrayList<>(List.of(ace)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Not existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void create_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = new ObjectId();

        LinkedList<SinergiaJobDocument> jobList = createJob();
        LinkedList<SinergiaJob> jobs = jobList.stream()
                .map(zoonJobDocumentMapper::outputObj2DomainObj)
                .collect(Collectors.toCollection(LinkedList::new));

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(new ArrayList<>(List.of(jobs.get(2), jobs.get(3))));

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setAces(new ArrayList<>(List.of(ace)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Ace List - Should Throw IllegalArgumentException")
    void create_NullAceList_ShouldThrowIllegalArgumentException() {

        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(null);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Empty Ace List - Should create a new ZoonPolicy")
    void create_EmptyAceList_ShouldCreateNewZoonPolicy() {
        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>());
        SinergiaPolicy createdPolicy = zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER);

        assertThat(createdPolicy.getName()).isEqualTo("New Policy");
        assertThat(createdPolicy.getLabel()).isEqualTo("New Policy Label");
        assertThat(createdPolicy.getAces()).isEmpty();

        ObjectId createdPolicyId = createdPolicy.getId();
        ObjectId newEntityId = createdPolicy.getEntityId();

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(createdPolicyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).contains(newEntityId);

        SinergiaEntityHierarchyList affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID);
        assertThat(affectedEntities).isNotNull();
        assertThat(affectedEntities.getChildrenIds()).hasSize(1);
    }

    @Test
    @DisplayName("Create - Ace with Null Principal - Should Throw IllegalArgumentException")
    void create_AceWithNullPrincipal_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        LinkedList<SinergiaJobDocument> jobList = createJob();
        LinkedList<SinergiaJob> jobs = jobList.stream()
                .map(zoonJobDocumentMapper::outputObj2DomainObj)
                .collect(Collectors.toCollection(LinkedList::new));

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipal(null);
        ace.setJobs(new ArrayList<>(List.of(jobs.get(2), jobs.get(3))));

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>(List.of(ace)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Ace with Null Jobs - Should Throw IllegalArgumentException")
    void create_AceWithNullJobs_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(null);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>(List.of(ace)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Ace with Empty Jobs - Should create a new ZoonPolicy")
    void create_AceWithEmptyJobs_ShouldCreateNewZoonPolicy() {
        ObjectId entityId = testId(4);

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(new ArrayList<>());

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>(List.of(ace)));

        SinergiaPolicy createdPolicy = zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdPolicy.getName()).isEqualTo("New Policy");
        assertThat(createdPolicy.getLabel()).isEqualTo("New Policy Label");
        assertThat(createdPolicy.getAces()).hasSize(1);
        assertThat(createdPolicy.getAces().get(0).getPrincipalType()).isEqualTo(SinergiaPrincipalType.APPLICATION_ROLE);
        assertThat(createdPolicy.getAces().get(0).getJobs()).isEmpty();
    }

    @Test
    @DisplayName("Create - Ace with Not Existing Job - Should Throw ResourceNotFoundBusinessException")
    void create_AceWithNotExistingJob_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(4);

        SinergiaJob job = new SinergiaJob();
        job.setId(new ObjectId());
        job.setEntityId(entityId);

        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.APPLICATION_ROLE);
        ace.setPrincipalSourceType(SinergiaPolicySourceType.LIST);
        ace.setPrincipal(new Reference(new ObjectId(), "Role Name", "Role Name", "Role Name", null));
        ace.setJobs(new ArrayList<>(List.of(job)));

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>(List.of(ace)));

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Duplicate Policy Name - Should Throw BusinessRuleViolationException")
    void create_DuplicatePolicyName_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("Test Policy 3");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>());

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("New Policy");
        policy.setLabel("New Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.create(policy, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Should return a ZoonPolicy")
    void findByIdAndEntityId_ShouldReturnZoonPolicy() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getId()).isEqualTo(policyId);
        assertThat(policy.getEntityId()).isEqualTo(entityId);
        assertThat(policy.getName()).isEqualTo("Test Policy 2");
        assertThat(policy.getLabel()).isEqualTo("Test Policy IT 2");
        assertThat(policy.getAces()).hasSize(2);
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Not existing Policy Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NotExistingPolicyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(3);
        ObjectId policyId = new ObjectId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Not existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void findByIdAndEntityId_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = new ObjectId();
        ObjectId policyId = testId(102);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Policy Id - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullPolicyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Entity Id - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Id And Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, "")
        );
    }

    @Test
    @DisplayName("Find By Entity Id - Should return a list of ZoonPolicy")
    void findByEntityId_ShouldReturnListOfZoonPolicy() {
        ObjectId entityId = testId(5);

        List<SinergiaPolicy> policies = zoonPolicyUseCase.getAllPoliciesByEntityId(entityId, TENANT_ID);
        assertThat(policies).hasSize(1);
        assertThat(policies.get(0).getId()).isEqualTo(testId(103));
        assertThat(policies.get(0).getEntityId()).isEqualTo(entityId);
        assertThat(policies.get(0).getName()).isEqualTo("Test Policy 3");
        assertThat(policies.get(0).getLabel()).isEqualTo("Test Policy IT 3");
        assertThat(policies.get(0).getAces()).hasSize(1);
    }

    @Test
    @DisplayName("Find By Entity Id - Not existing Entity Id - Should return an empty list")
    void findByEntityId_NotExistingEntityId_ShouldReturnEmptyList() {
        ObjectId entityId = new ObjectId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.getAllPoliciesByEntityId(entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Entity Id - Null Entity Id - Should Throw IllegalArgumentException")
    void findByEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getAllPoliciesByEntityId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Entity Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getAllPoliciesByEntityId(entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Entity Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getAllPoliciesByEntityId(entityId, "")
        );
    }

    @Test
    @DisplayName("Find By Name - Should return a ZoonPolicy")
    void findByName_ShouldReturnZoonPolicy() {
        String policyName = "Test Policy 2";

        Optional<SinergiaPolicy> policy = zoonPolicyUseCase.findByName(policyName, TENANT_ID);
        assertThat(policy).isPresent();
        assertThat(policy.get().getId()).isEqualTo(testId(102));
        assertThat(policy.get().getName()).isEqualTo(policyName);
        assertThat(policy.get().getLabel()).isEqualTo("Test Policy IT 2");
        assertThat(policy.get().getAces()).hasSize(2);
    }

    @Test
    @DisplayName("Find By Name - Not existing Policy Name - Should return an empty Optional")
    void findByName_NotExistingPolicyName_ShouldReturnEmptyOptional() {
        String policyName = "Non Existing Policy Name";

        Optional<SinergiaPolicy> policy = zoonPolicyUseCase.findByName(policyName, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy).isEmpty();
    }

    @Test
    @DisplayName("Find By Name - Null Policy Name - Should Throw IllegalArgumentException")
    void findByName_NullPolicyName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByName(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Policy Name - Should Throw IllegalArgumentException")
    void findByName_BlankPolicyName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByName("", TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowIllegalArgumentException() {
        String policyName = "Test Policy 2";

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByName(policyName, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        String policyName = "Test Policy 2";

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByName(policyName, "")
        );
    }

    @Test
    @DisplayName("Find All - Should return a list of ZoonPolicy")
    void findAll_ShouldReturnListOfZoonPolicy() {
        List<SinergiaPolicy> policies = zoonPolicyUseCase.findAll(TENANT_ID);
        assertThat(policies).hasSize(4);
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Find By Policy Id - Should return a List of Policies")
    void findByPolicyId_ShouldReturnListOfPolicies() {
        ObjectId policyId = testId(102);

        List<SinergiaPolicy> policies = zoonPolicyUseCase.findByPolicyId(policyId, TENANT_ID);
        assertThat(policies).hasSize(1);
        assertThat(policies.stream().map(SinergiaPolicy::getId).toList().contains(policyId)).isTrue();
    }

    @Test
    @DisplayName("Find By Policy Id - Not existing Policy Id - Should Throw ResourceNotFoundBusinessException")
    void findByPolicyId_NotExistingPolicyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId policyId = new ObjectId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.findByPolicyId(policyId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Policy Id - Null Policy Id - Should Throw IllegalArgumentException")
    void findByPolicyId_NullPolicyId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByPolicyId(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Policy Id - Null Db Name - Should Throw IllegalArgumentException")
    void findByPolicyId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByPolicyId(policyId, null)
        );
    }

    @Test
    @DisplayName("Find By Policy Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findByPolicyId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.findByPolicyId(policyId, "")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should delete a ZoonPolicy")
    void deleteById_ShouldDeleteZoonPolicy() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        ObjectId newEntityId = zoonPolicyUseCase.deleteById(policyId, entityId, TENANT_ID, CURRENT_USER);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.findByIdAndEntityId(policyId, newEntityId, TENANT_ID)
        );

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(policyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).doesNotContain(newEntityId);

        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(70), testId(0), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).doesNotContain(policyId);

        job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(73), testId(2), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).doesNotContain(policyId);
    }

    @Test
    @DisplayName("Delete By Id - Policy linked to Workflow - Should Throw BusinessRuleViolationException")
    void deleteById_PolicyLinkedToWorkflow_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(5);
        ObjectId policyId = testId(103);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not existing Policy Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingPolicyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = new ObjectId();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = new ObjectId();
        ObjectId policyId = testId(102);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Policy Id - Should Throw IllegalArgumentException")
    void deleteById_NullPolicyId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Entity Id - Should Throw IllegalArgumentException")
    void deleteById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.deleteById(policyId, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Update Label - Should update a ZoonPolicy")
    void update_UpdateLabel_ShouldUpdateZoonPolicy() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getLabel()).isEqualTo("Test Policy IT 2");

        policy.setLabel("Updated Label");
        SinergiaPolicy updatedPolicy = zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, true);
        assertThat(updatedPolicy).isNotNull();

        ObjectId updatedPolicyId = updatedPolicy.getId();
        ObjectId newEntityId = updatedPolicy.getEntityId();

        assertThat(updatedPolicy.getId()).isEqualTo(updatedPolicyId);
        assertThat(updatedPolicy.getEntityId()).isEqualTo(newEntityId);
        assertThat(updatedPolicy.getName()).isEqualTo("Test Policy 2");
        assertThat(updatedPolicy.getLabel()).isEqualTo("Updated Label");
        assertThat(updatedPolicy.getAces()).hasSize(2);

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(updatedPolicyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).contains(newEntityId);

        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(70), testId(0), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(updatedPolicyId);

        job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(73), testId(2), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(updatedPolicyId);

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(updatedPolicyId, TENANT_ID);
        assertThat(policy2Workflow).isNotNull();
        assertThat(policy2Workflow.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Update - Policy Linked to Workflow - Should update a ZoonPolicy")
    void update_PolicyLinkedToWorkflow_ShouldUpdateZoonPolicy() {
        ObjectId entityId = testId(5);
        ObjectId policyId = testId(103);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getLabel()).isEqualTo("Test Policy IT 3");

        policy.setLabel("Updated Label");
        SinergiaPolicy updatedPolicy = zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, true);
        assertThat(updatedPolicy).isNotNull();

        ObjectId updatedPolicyId = updatedPolicy.getId();
        ObjectId newEntityId = updatedPolicy.getEntityId();

        assertThat(updatedPolicy.getId()).isEqualTo(updatedPolicyId);
        assertThat(updatedPolicy.getEntityId()).isEqualTo(newEntityId);
        assertThat(updatedPolicy.getName()).isEqualTo("Test Policy 3");
        assertThat(updatedPolicy.getLabel()).isEqualTo("Updated Label");
        assertThat(updatedPolicy.getAces()).hasSize(1);

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(updatedPolicyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).contains(newEntityId);

        Policy2Workflow policy2Workflow = policy2WorkflowUseCase.findByPolicyId(updatedPolicyId, TENANT_ID);
        assertThat(policy2Workflow).isNotNull();
        assertThat(policy2Workflow.getChildrenIds()).hasSize(1);
    }

    @Test
    @DisplayName("Update - Update Name - Should Throw BusinessRuleViolationException")
    void update_UpdateName_ShouldThrowBusinessRuleViolationException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getName()).isEqualTo("Test Policy 2");

        policy.setName("Test Policy 1");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null ZoonPolicy - Should Throw IllegalArgumentException")
    void update_NullZoonPolicy_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.update(null, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Entity Id - Should Throw IllegalArgumentException")
    void update_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, testId(4), TENANT_ID);
        assertThat(policy).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.update(policy, null, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Not existing Entity Id - Should Throw ResourceNotFoundBusinessException")
    void update_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = new ObjectId();
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, testId(4), TENANT_ID);
        assertThat(policy).isNotNull();

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Not existing Policy Id - Should Throw ResourceNotFoundBusinessException")
    void update_NotExistingPolicyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId entityId = testId(4);

        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setId(new ObjectId());
        policy.setName("Non Existing Policy");
        policy.setLabel("Non Existing Policy Label");
        policy.setEntityId(entityId);
        policy.setAces(new ArrayList<>());

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.update(policy, entityId, null, CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.update(policy, entityId, "", CURRENT_USER, true)
        );
    }

    @Test
    @DisplayName("Update - Not Versioning - Should update a ZoonPolicy")
    void update_NotVersioning_ShouldUpdateZoonPolicy() {
        ObjectId entityId = testId(4);
        ObjectId policyId = testId(102);

        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, entityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getLabel()).isEqualTo("Test Policy IT 2");

        policy.setLabel("Updated Label");
        SinergiaPolicy updatedPolicy = zoonPolicyUseCase.update(policy, entityId, TENANT_ID, CURRENT_USER, false);
        assertThat(updatedPolicy).isNotNull();

        ObjectId updatedPolicyId = updatedPolicy.getId();
        ObjectId newEntityId = updatedPolicy.getEntityId();

        assertThat(newEntityId).isEqualTo(entityId);
        assertThat(updatedPolicy.getId()).isEqualTo(updatedPolicyId);
        assertThat(updatedPolicy.getEntityId()).isEqualTo(newEntityId);
        assertThat(updatedPolicy.getName()).isEqualTo("Test Policy 2");
        assertThat(updatedPolicy.getLabel()).isEqualTo("Updated Label");
        assertThat(updatedPolicy.getAces()).hasSize(2);

        Policy2Entity policy2Entity = policy2EntityUseCase.findByPolicyId(updatedPolicyId, TENANT_ID);
        assertThat(policy2Entity).isNotNull();
        assertThat(policy2Entity.getChildrenIds()).contains(newEntityId);

        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(70), testId(0), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(updatedPolicyId);

        job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(73), testId(2), TENANT_ID);
        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getChildrenIds()).contains(updatedPolicyId);
    }

    @Test
    @DisplayName("Update Job - Should update Jobs in ZoonPolicy")
    void updateJob_ShouldUpdateJobsInZoonPolicy() {
        ObjectId jobId = testId(74);
        ObjectId entityId = testId(4);

        SinergiaJob zoonJob = zoonJobUseCase.findById(jobId, entityId, TENANT_ID);
        assertThat(zoonJob).isNotNull();
        assertThat(zoonJob.getJobName()).isEqualTo("Test Job 4");
        assertThat(zoonJob.getLabel()).isEqualTo("Test Job IT 4");

        zoonJob.setLabel("Updated Job Label");
        SinergiaJob updatedJob = zoonJobUseCase.update(zoonJob, entityId, TENANT_ID, CURRENT_USER);
        assertThat(updatedJob).isNotNull();
        assertThat(updatedJob.getId()).isEqualTo(jobId);
        assertThat(updatedJob.getJobName()).isEqualTo("Test Job 4");

        ObjectId newEntityId = updatedJob.getEntityId();
        ObjectId newJobId = updatedJob.getId();
        assertThat(newEntityId).isEqualTo(entityId);

        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(newJobId, newEntityId, TENANT_ID);
        assertThat(job2Policy).isNotNull();
        // childrenIds should still contain the same policy id(s)
        assertThat(job2Policy.getChildrenIds()).isNotEmpty();

        ObjectId policyId = job2Policy.getChildrenIds().get(0);
        SinergiaPolicy policy = zoonPolicyUseCase.findByIdAndEntityId(policyId, newEntityId, TENANT_ID);
        assertThat(policy).isNotNull();
        assertThat(policy.getAces()).isNotEmpty();
        assertThat(policy.getAces().get(0).getJobs().stream().map(SinergiaJob::getId).toList()).contains(newJobId);
    }

    @Test
    @DisplayName("Delete Job - Should remove Job from ZoonPolicy")
    void deleteJob_ShouldRemoveJobFromZoonPolicy() {
        ObjectId jobId = testId(74);
        ObjectId entityId = testId(4);

        SinergiaJob zoonJob = zoonJobUseCase.findById(jobId, entityId, TENANT_ID);
        assertThat(zoonJob).isNotNull();
        assertThat(zoonJob.getJobName()).isEqualTo("Test Job 4");
        assertThat(zoonJob.getLabel()).isEqualTo("Test Job IT 4");

        ObjectId newEntityId = zoonJobUseCase.deleteById(jobId, entityId, TENANT_ID, CURRENT_USER);
        assertThat(newEntityId).isNotEqualTo(entityId);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonJobUseCase.findById(jobId, newEntityId, TENANT_ID)
        );

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(jobId, newEntityId, TENANT_ID)
        );

        List<SinergiaPolicy> allPolicies = zoonPolicyUseCase.findAll(TENANT_ID);
        for (SinergiaPolicy policy : allPolicies) {
            for (SinergiaAce ace : policy.getAces()) {
                for (SinergiaJob job : ace.getJobs()) {
                    assertThat(job.getId().equals(jobId) && job.getEntityId().equals(newEntityId)).isFalse();
                    assertThat(job.getId().equals(jobId) && job.getEntityId().equals(entityId)).isFalse();
                }
            }
        }

    }

    @Test
    @DisplayName("Get Principal Reference - Should return the correct principal")
    void getPrincipalReference_ShouldReturnTheCorrectPrincipal() {
        List<ReferenceResponseDTO> principalReference = zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "da lista", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "del ruolo", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "del profilo", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "da regola", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "da componente", testId(1), TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Gruppo", "da lista", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Gruppo", "del ruolo", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Gruppo", "del profilo", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Ruolo", "da lista", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
        principalReference = zoonPolicyUseCase.getPrincipalReference("Ruolo", "del profilo", null, TENANT_ID);
        assertThat(principalReference).isNotNull();
    }

    @Test
    @DisplayName("Get Principal Reference - Invalid Principal Type - Should Throw IllegalArgumentException")
    void getPrincipalReference_InvalidPrincipalType_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getPrincipalReference("Invalid Type", "da lista", null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Principal Reference - Invalid Source - Should Throw IllegalArgumentException")
    void getPrincipalReference_InvalidSource_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "invalid source", null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Get Principal Reference - Null Db Name - Should Throw IllegalArgumentException")
    void getPrincipalReference_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "da lista", null, null)
        );
    }

    @Test
    @DisplayName("Get Principal Reference - Blank Db Name - Should Throw IllegalArgumentException")
    void getPrincipalReference_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonPolicyUseCase.getPrincipalReference("Definizione di ruolo", "da lista", null, "")
        );
    }

}
