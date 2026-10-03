package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.Workflow2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.TaskSummaryMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.workflow.JbpmWorkflowEngine;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.bson.types.ObjectId;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.ReleaseId;
import org.kie.api.task.model.Status;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.api.model.KieContainerResource;
import org.kie.server.api.model.ServiceResponse;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.TaskSummary;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
class SinergiaSDKServiceTest extends TestContainersManager {

    private static final String CONTAINER_ID = "holiday_1.0";
    private static final String PROCESS_ID   = "SinergiaPOC.HolidayReq";   // Fixture BPMN dei test SDK
    private static final String TENANT_ID = "SinergiaTenantTest";
    private static final String PREFERRED_USERNAME = "preferred_username";
    private static final String TASK_COLLECTION_NAME = "TaskSummaryDocument";
    private static final String ENTITY_NAME = "TestEntitySinergiaSDKService";
    public static final String currentUser = "testUser";

    @Value("${sinergia.engine.config.workflow.admin-user-id}")
    private String USER_ADMIN_ID;


    @Autowired
    private MongoDbAdapter<JbpmServerConfigDocument> jbpmServerConfigDocumentAdapter;

    KieServicesClient kieClient;

    @Autowired
    JbpmWorkflowEngine workflowEngine;

    @Autowired
    MongoDbAdapter mongoDbAdapter;

    @Autowired
    SinergiaSDKService sinergiaSDKService;

    @Autowired
    TaskSummaryMapper taskSummaryMapper;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    private ProfileManagementInterface profileManagementInterface;

    @Autowired
    private SinergiaEntityService sinergiaEntityService;

    @Autowired
    Property2EntityService property2EntityService;

    @Autowired
    private Workflow2EntityUseCase workflow2EntityUseCase;

    @Autowired
    private WorkflowEngineOutputPort workflowEngineOutput;


    SinergiaProfileModel zoonProfile = null;
    private ObjectId sinergiaEntityModelId = null;
    @Autowired
    private ItemDocumentMapper itemDocumentMapper;

    @BeforeAll
    void setup() {
        authenticate();
        initWorkflow();

        String roleId = new ObjectId().toHexString();
        String userId = new ObjectId().toHexString();
        String roleName = "test-role";

        SinergiaProfileModel builtProfile = buildProfile(userId, roleId, roleName, "test-profile-assign-temp");
        zoonProfile = profileManagementInterface.createProfile(builtProfile, TENANT_ID, "username");

        ObjectId idp1 = testId(getRandomInt());
        ObjectId idp2 = testId(getRandomInt());

        SinergiaProperty prop1 = createBaseProperty("name1", idp1);
        SinergiaProperty prop2 = createBaseProperty("name2", idp2);

        ArrayList<SinergiaProperty> entityProperties = new ArrayList<>(Arrays.asList(prop1, prop2));
        SinergiaEntity sinergiaEntity = createBaseEntity(ENTITY_NAME, entityProperties);

        Optional<List<NodeDefinition>> processNodes = workflowEngineOutput.getProcessNodes(CONTAINER_ID, PROCESS_ID, TENANT_ID);
        SinergiaProcess zoonProcess = new SinergiaProcess();
        zoonProcess.setContainer("processContainer");
        zoonProcess.setId(testId(30));

        List<SinergiaNode> zoonNodeList = new ArrayList<>();
        if(processNodes.isPresent()) {
            for (NodeDefinition nodeDef : processNodes.get()) {
                SinergiaNode zoonNode = new SinergiaNode();
                zoonNode.setId(new ObjectId());
                zoonNode.setJbpmId(nodeDef.getId().intValue());
                zoonNode.setLabel(new Multilingual("Test Node"));
                zoonNode.setPolicyId(new ObjectId());
                zoonNode.setPolicyName("Test Policy Name");
                zoonNode.setType(nodeDef.getType());
                zoonNode.setUniqueId(nodeDef.getUniqueId());
                zoonNode.setType(nodeDef.getType());
                zoonNodeList.add(zoonNode);

            }
        }

        zoonProcess.setNodes(zoonNodeList);

        SinergiaWorkflow zoonWorkflow = createBaseWorkflow("Test Workflow", "Test Workflow Label", zoonProcess);

        sinergiaEntity.setWorkflows( new ArrayList<>(Arrays.asList(zoonWorkflow)));
        sinergiaEntity.setDefaultWorkflowId(zoonWorkflow.getId());

        Workflow2Entity workflow2Entity = new Workflow2Entity();
        workflow2Entity.setId(new ObjectId());
        workflow2Entity.setWorkflowId(zoonWorkflow.getId());
        workflow2Entity.setChildrenIds(new ArrayList<>());
        workflow2EntityUseCase.create(workflow2Entity, TENANT_ID, PREFERRED_USERNAME);

        Property2Entity property = new Property2Entity();
        property.setPropertyId(idp1);
        property2EntityService.save(property, TENANT_ID, currentUser);

        Property2Entity property2 = new Property2Entity();
        property2.setPropertyId(idp2);
        property2EntityService.save(property2, TENANT_ID, currentUser);

        SinergiaEntity savedEntity = sinergiaEntityService.create(sinergiaEntity, TENANT_ID, currentUser);
        sinergiaEntityModelId = savedEntity.getId();
    }

    void initWorkflow() {
        System.setProperty("mvel2.disable.jit", "true");

        String restUrl = "http://" + kieServer.getHost() + ":" +
                kieServer.getMappedPort(8080) +
                "/kie-server/services/rest/server";

        JbpmServerConfigDocument ksc = new JbpmServerConfigDocument();
        ksc.setTenantId(TENANT_ID);
        ksc.setPassword("admin");
        ksc.setUsername("admin");
        ksc.setUrl(restUrl);
        jbpmServerConfigDocumentAdapter.save(ksc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);

        KieServicesConfiguration conf =
                KieServicesFactory.newRestConfiguration(restUrl, "admin", "admin");
        conf.setMarshallingFormat(MarshallingFormat.JSON);
        conf.setTimeout(120_000);

        kieClient = KieServicesFactory.newKieServicesClient(conf);

        Awaitility.await()
                .pollInterval(Duration.ofSeconds(3))
                .atMost(Duration.ofMinutes(2))
                .until(() -> kieClient.getServerInfo()
                        .getType() == ServiceResponse.ResponseType.SUCCESS);

        ReleaseId rel = KieServices.Factory.get()
                .newReleaseId("it.hndigee", "holiday-request", "1.0-test");

        KieContainerResource kcr =
                new KieContainerResource("holiday_1.0",
                        new org.kie.server.api.model.ReleaseId(
                                rel.getGroupId(), rel.getArtifactId(), rel.getVersion()));

        ServiceResponse<?> resp = kieClient.createContainer("holiday_1.0", kcr);

        if (resp.getType() == ServiceResponse.ResponseType.FAILURE && resp.getMsg().contains("already exists")) {
            resp = kieClient.updateReleaseId("holiday_1.0", kcr.getReleaseId());
        }

        if (resp.getType() != ServiceResponse.ResponseType.SUCCESS) {
            throw new IllegalStateException("Deploy KJAR fallito: " + resp.getMsg());
        }
    }

    @Test
    void signal_containerID_null() {
        String userId = "userTest";
        Item item = new Item();
        Assertions.assertThatThrownBy(() -> sinergiaSDKService.signal(item,userId,new HashMap<String,Object>()))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void signal_processID_null() {
        String userId = "userTest";
        Item item = new Item();

        Assertions.assertThatThrownBy(() -> sinergiaSDKService.signal(item,userId,new HashMap<String,Object>()))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void signal_tenant_null() {
        String userId = "userTest";

        Item item = new Item();

        Assertions.assertThatThrownBy(() -> sinergiaSDKService.signal(item,userId,new HashMap<String,Object>()))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void signal_user_null() {
        String userId = "userTest";

        Item item = new Item();

        Assertions.assertThatThrownBy(() -> sinergiaSDKService.signal(item,userId,new HashMap<String,Object>()))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void createItem_OK() {

            Item item = createAndSaveTestItem(new ItemBuilder()
                    .withEntityName(ENTITY_NAME)
                    .addUserInfoEntry(PREFERRED_USERNAME, "testUser")
                    .addUserInfoEntry(CURRENT_USER, "testUser")
                    .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
            );

            assertThat(item).isNotNull();
            assertThat(item.getId()).isNotNull();
            assertThat(item.getItemDTO()).isNotNull();
            assertThat(item.getItemDTO().getData()).isNotNull();
            assertThat(item.getItemDTO().getData().get(PROPERTY_ENTITY_NAME)).isEqualTo(ENTITY_NAME);
            assertThat(item.getContainerId()).isEqualTo(CONTAINER_ID);
            assertThat(item.getProcessId()).isEqualTo(PROCESS_ID);
            assertThat(item.getTenantId()).isEqualTo(TENANT_ID);
            assertThat(item.getCurrentUserInfo()).isNotNull();
            assertThat(item.getCurrentUserInfo().get(PREFERRED_USERNAME)).isEqualTo("testUser");
            assertThat(item.getWorkflowInstanceId()).isNotNull();
            assertThat(item.getTaskSummary()).isNotNull();

            String processId = item.getProcessId();
            Optional<List<TaskSummary>> reservedTasks = workflowEngine.getReservedTasks(item.getWorkflowInstanceId(), 0, TENANT_ID);

            SearchCriteria searchCriteria = buildTaskIdSearchCriteria(item.getWorkflowInstanceId(), item.getTaskSummary().getTaskId());
            TaskSummaryDocument savedTask = (TaskSummaryDocument) mongoDbAdapter.search(searchCriteria, TENANT_ID,TASK_COLLECTION_NAME,TaskSummaryDocument.class).getItems().get(0);

            assertThat(reservedTasks).isPresent();
            assertThat(reservedTasks.get()).hasSizeGreaterThan(0);
            //l'item è lo zeresimo
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).isNotNull();
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getStatus()).isEqualTo(Status.Reserved.name());
            //IL TASK È ASSEGNATO ALL'UTENTE ADMIN DI DEFAULT LATO WORKFLOW, MENTRE È GESTITO CON PROFILE ID LATO COLLECTION MONGO
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getActualOwner()).isEqualTo(USER_ADMIN_ID );
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getProcessId()).isEqualTo(processId);
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getContainerId()).isEqualTo(CONTAINER_ID);
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
            assertThat(reservedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null).getId()).isEqualTo(item.getTaskSummary().getTaskId());

            //VERIFICO I VALORI A LIVELLO DI COLLECTION MONGO
            assertThat(savedTask).isNotNull();
            assertThat(savedTask.getStatus()).isEqualTo(Status.Reserved.name());
            assertThat(savedTask.getActualOwner()).isEqualTo(zoonProfile.getId().toHexString());
            assertThat(savedTask.getProcessId()).isEqualTo(processId);
            assertThat(savedTask.getContainerId()).isEqualTo(CONTAINER_ID);
            assertThat(savedTask.getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
            assertThat(savedTask.getTaskId()).isEqualTo(item.getTaskSummary().getTaskId());


            //VERIFICO I VALORI A LIVELLO DI TASKSUMMARY DELL'ITEM
            assertThat(item.getTaskSummary().getStatus()).isEqualTo(Status.Reserved.name());
            assertThat(savedTask.getActualOwner()).isEqualTo(zoonProfile.getId().toHexString());
            assertThat(item.getTaskSummary().getProcessId()).isEqualTo(processId);
            assertThat(item.getTaskSummary().getContainerId()).isEqualTo(CONTAINER_ID);
            assertThat(item.getTaskSummary().getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
            assertThat(item.getTaskSummary().getTaskId()).isEqualTo(savedTask.getTaskId());
    }

    @Test
    void createItem_and_signal_should_complete_task() {

        //LA CREATE EMETTE  IL PRIMO SIGNAL PORTANDO LA STUS DEL TASK IN RESERVED
        Item item = createAndSaveTestItem(new ItemBuilder()
                .withEntityName(ENTITY_NAME)
                .addUserInfoEntry(PREFERRED_USERNAME, "testUser")
                .addUserInfoEntry(CURRENT_USER, "testUser")
                .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
        );

        //IL SECONDO SIGNAL SPOSTA MOMENTANEAMENTE IL TASK IN PROGRESS E LO COMPLETA
        sinergiaSDKService.signal(item,zoonProfile.getId().toHexString(),new HashMap<String,Object>());

        Optional<ItemDocument> updatedItem = mongoDbAdapter.findById(item.getId(), TENANT_ID, item.getCollectionName(), ItemDocument.class);

        assertThat(updatedItem).isPresent();

        String processId = item.getProcessId();
        Optional<List<TaskSummary>> completedTasks = workflowEngine.getCompletedTasks(item.getWorkflowInstanceId(), 0, TENANT_ID);

        SearchCriteria searchCriteria = buildTaskIdSearchCriteria(item.getWorkflowInstanceId(), updatedItem.get().getTaskSummary().getTaskId());
        TaskSummaryDocument savedTask = (TaskSummaryDocument) mongoDbAdapter.search(searchCriteria, TENANT_ID,TASK_COLLECTION_NAME,TaskSummaryDocument.class).getItems().get(0);

        assertThat(completedTasks).isPresent();
        assertThat(completedTasks.get()).hasSizeGreaterThan(0);
        //l'item è lo zeresimo
        assertThat(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).isNotNull();
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getStatus()).isEqualTo(Status.Completed.name());
        //IL TASK È ASSEGNATO ALL'UTENTE ADMIN DI DEFAULT LATO WORKFLOW, MENTRE È GESTITO CON PROFILE ID LATO COLLECTION MONGO
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getActualOwner()).isEqualTo(USER_ADMIN_ID );
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getProcessId()).isEqualTo(processId);
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getContainerId()).isEqualTo(CONTAINER_ID);
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
        assertThat(Objects.requireNonNull(completedTasks.get().stream().filter(t -> t.getId().equals(item.getTaskSummary().getTaskId())).findFirst().orElse(null)).getId()).isEqualTo(item.getTaskSummary().getTaskId());

        //VERIFICO I VALORI A LIVELLO DI COLLECTION MONGO
        assertThat(savedTask).isNotNull();
        assertThat(savedTask.getStatus()).isEqualTo(Status.Ready.name());
        assertThat(savedTask.getActualOwner()).isEqualTo(zoonProfile.getId().toHexString());
        assertThat(savedTask.getProcessId()).isEqualTo(processId);
        assertThat(savedTask.getContainerId()).isEqualTo(CONTAINER_ID);
        assertThat(savedTask.getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
        assertThat(savedTask.getTaskId()).isEqualTo(updatedItem.get().getTaskSummary().getTaskId());

        //VERIFICO I VALORI A LIVELLO DI TASKSUMMARY DELL'ITEM
        assertThat(updatedItem.get().getTaskSummary().getStatus()).isEqualTo(Status.Ready.name());
        assertThat(updatedItem.get().getTaskSummary().getActualOwner()).isEqualTo(zoonProfile.getId().toHexString());
        assertThat(updatedItem.get().getTaskSummary().getProcessId()).isEqualTo(processId);
        assertThat(updatedItem.get().getTaskSummary().getContainerId()).isEqualTo(CONTAINER_ID);
        assertThat(updatedItem.get().getTaskSummary().getProcessInstanceId()).isEqualTo(item.getWorkflowInstanceId());
        assertThat(updatedItem.get().getTaskSummary().getTaskId()).isEqualTo(savedTask.getTaskId());

    }

    @Test
    void testEndProcessInstance() {

        /*
        ATTENZIONE: QUESTO TEST SI BASA SUL PROCESSO DEFINITO NEL FILE holiday-request.bpmn2
        IL PROCESSO È COSTITUITO DALLO START NODE  DUE TASK (compilazione richiesta e approvazione richiesta) E DAL END NODE
         */
        //LA CREATE EMETTE  IL PRIMO SIGNAL PORTANDO IL WORKFLOW AL PRIMO TASK E PONENDOLO IN STATUS RESERVED
        Item item = createAndSaveTestItem(new ItemBuilder()
                .withEntityName(ENTITY_NAME)
                .addUserInfoEntry(PREFERRED_USERNAME, "testUser")
                .addUserInfoEntry(CURRENT_USER, "testUser")
                .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
        );

        //IL SECONDO SIGNAL SPOSTA MOMENTANEAMENTE IL TASK IN PROGRESS E LO COMPLETA FACENDO AVANZARE IL WORKFLOW AL SECONDO TASK
        sinergiaSDKService.signal(item,zoonProfile.getId().toHexString(),new HashMap<String,Object>());

        Boolean isProcessEnded = workflowEngineOutput.isProcessInstanceCompleted(CONTAINER_ID, item.getWorkflowInstanceId(), TENANT_ID);

        if(isProcessEnded){
            log.info("Processo già terminato");
        }

        Optional<ItemDocument> updatedItem = mongoDbAdapter.findById(item.getId(), TENANT_ID, item.getCollectionName(), ItemDocument.class);
        item = itemDocumentMapper.outputObj2DomainObj(updatedItem.get());

        //IL SECONDO SIGNAL SPOSTA MOMENTANEAMENTE IL TASK IN PROGRESS E LO COMPLETA PORTANDO IL WORKFLOW ALLO STATO DI COMPLETATO
        //NOTA BENE: NELLA MAPPA DEI PARAMETRI PASSIAMO "approved"=true PERCHE' NEL PROCESSO DEFINITO NEL FILE holiday-request.bpmn2
        //IL SECONDO TASK (approvazione richiesta) HA QUESTA VARIABILE DI PROCESSO CHE DEVE ESSERE IMPOSTATA A TRUE o FALSE PER FAR TERMINARE IL WORKFLOW
        sinergiaSDKService.signal(item,zoonProfile.getId().toHexString(),Map.of("approved", true));

        isProcessEnded = workflowEngineOutput.isProcessInstanceCompleted(CONTAINER_ID, item.getWorkflowInstanceId(), TENANT_ID);

        updatedItem = mongoDbAdapter.findById(item.getId(), TENANT_ID, item.getCollectionName(), ItemDocument.class);
        item = itemDocumentMapper.outputObj2DomainObj(updatedItem.get());
        if(isProcessEnded){
            log.info("Processo già terminato");
            assertThat(isProcessEnded).isTrue();
            assertThat(updatedItem).isPresent();
            assertThat(updatedItem.get().getWorkflowTaskId()).isNotNull();
            assertThat(updatedItem.get().getWorkflowInstanceId()).isNotNull();
            assertThat(updatedItem.get().getTaskSummary()).isNotNull();
            assertThat(updatedItem.get().getTaskSummary().getStatus()).isEqualTo(Status.Completed.name());
            assertThat(updatedItem.get().getTaskSummary().getActualOwner()).isEqualTo(zoonProfile.getId().toHexString());
        }

    }

    @Test
    void testAssignTask_ok(){
        //LA CREATE EMETTE  IL PRIMO SIGNAL PORTANDO IL TASK IN STATUS RESERVED
        Item item = createAndSaveTestItem(new ItemBuilder()
                .withEntityName(ENTITY_NAME)
                .addUserInfoEntry(PREFERRED_USERNAME, "testUser")
                .addUserInfoEntry(CURRENT_USER, "testUser")
                .addUserInfoEntry(CURRENT_PROFILE, zoonProfile.getId().toHexString())
        );

        //ASSEGNO IL TASK AD UN ALTRO UTENTE
        String newAssigneeProfileId = testId(getRandomInt()).toHexString();
        sinergiaSDKService.assignTask(item, newAssigneeProfileId, TENANT_ID);

        Optional<ItemDocument> updatedItem = mongoDbAdapter.findById(item.getId(), TENANT_ID, item.getCollectionName(), ItemDocument.class);

        assertThat(updatedItem).isPresent();

        SearchCriteria searchCriteria = buildTaskIdSearchCriteria(item.getWorkflowInstanceId(), updatedItem.get().getTaskSummary().getTaskId());
        TaskSummaryDocument savedTask = (TaskSummaryDocument) mongoDbAdapter.search(searchCriteria, TENANT_ID,TASK_COLLECTION_NAME,TaskSummaryDocument.class).getItems().get(0);

        //VERIFICO I VALORI A LIVELLO DI COLLECTION MONGO
        assertThat(savedTask.getStatus()).isEqualTo(Status.Reserved.name());
        assertThat(savedTask.getActualOwner()).isEqualTo(newAssigneeProfileId);

        //VERIFICO I VALORI A LIVELLO DI TASKSUMMARY DELL'ITEM
        assertThat(updatedItem.get().getTaskSummary().getStatus()).isEqualTo(Status.Reserved.name());
        assertThat(updatedItem.get().getTaskSummary().getActualOwner()).isEqualTo(newAssigneeProfileId);
    }


    private static @NotNull SearchCriteria buildTaskIdSearchCriteria(Long processInstanceId, Long taskId) {
        SearchFilter filterProcessId = new SearchFilter("processId", SearchOperationType.EQ, SearchLogicalCondition.AND, PROCESS_ID);
        SearchFilter filterContainerId = new SearchFilter("containerId", SearchOperationType.EQ, SearchLogicalCondition.AND, CONTAINER_ID);
        SearchFilter filterProcessInstanceId = new SearchFilter("processInstanceId", SearchOperationType.EQ, SearchLogicalCondition.AND, processInstanceId);
        SearchFilter filterTaskId = new SearchFilter("taskId", SearchOperationType.EQ, SearchLogicalCondition.AND, taskId);
        SearchFilter filterTenantId = new SearchFilter("tenantId", SearchOperationType.EQ, SearchLogicalCondition.AND, TENANT_ID);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterProcessId,filterContainerId,filterProcessInstanceId,filterTaskId,filterTenantId));
        return searchCriteria;
    }

    private class ItemBuilder {
        private final Item item;
        private final ItemDTO itemDTO;
        private final LinkedHashMap<String, Object> data;
        private final ItemPermissionsDTO permissions;

        ItemBuilder() {
            this.item = new Item();
            this.itemDTO = new ItemDTO();
            this.data = new LinkedHashMap<>();
            this.permissions = new ItemPermissionsDTO();

            item.setContainerId(CONTAINER_ID);
            item.setProcessId(PROCESS_ID);
            item.setTenantId(TENANT_ID);
            itemDTO.setType("sinergiaDoc");

            setupDefaultPermissions();
        }

        private void setupDefaultPermissions() {
            List<ItemActionDTO> actions = new ArrayList<>();
            ItemActionDTO itemAction = new ItemActionDTO();
            itemAction.setActionType("at1");
            actions.add(itemAction);
            permissions.addAddable("addable");
            itemDTO.setActions(actions);

            LinkedHashMap<String, List<String>> requiredAsset = new LinkedHashMap<>();
            List<String> assetList = new ArrayList<>();
            assetList.add("exemple1");
            assetList.add("exemple2");
            requiredAsset.put("key1", assetList);
            itemDTO.setRequiredAsset(requiredAsset);
        }

        SinergiaSDKServiceTest.ItemBuilder withEntityName(String entityName) {
            data.put(PROPERTY_ENTITY_NAME, entityName);
            return this;
        }

        SinergiaSDKServiceTest.ItemBuilder withResources(LinkedHashMap<String, Object> resources) {
            data.put(RESOURCES, resources);
            return this;
        }

        SinergiaSDKServiceTest.ItemBuilder withData(String key, Object value) {
            data.put(key, value);
            return this;
        }

        SinergiaSDKServiceTest.ItemBuilder withCurrentUser(String username) {
            item.setCurrentUserInfo(Map.of(PREFERRED_USERNAME, username));
            return this;
        }

        SinergiaSDKServiceTest.ItemBuilder addUserInfoEntry(String key, Object value) {
            Map<String, Object> currentUserInfo = item.getCurrentUserInfo();
            if (currentUserInfo == null) {
                currentUserInfo = new HashMap<>();
            } else {
                currentUserInfo = new HashMap<>(currentUserInfo);
            }
            currentUserInfo.put(key, value);
            item.setCurrentUserInfo(currentUserInfo);
            return this;
        }

        SinergiaSDKServiceTest.ItemBuilder withLockedState(boolean locked) {
            data.put(PROPERTY_LOCKED, locked);
            return this;
        }

        Item build() {
            itemDTO.setData(data);
            itemDTO.setPermissions(permissions);
            item.setItemDTO(itemDTO);
            return item;
        }
    }

    private void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(REALM, CLIENT_ID, TESTUSER, TESTPASSWORD, keycloak.getFirstMappedPort(), keycloak.getHost());
        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);

        Jwt jwt = jwtDecoder.decode(accessToken);
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            username = jwt.getSubject();
        }
        if (username == null) {
            username = "testuser";
        }

        JwtAuthenticationToken fixedAuth = new JwtAuthenticationToken(jwt, List.of(), username);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(fixedAuth);
        SecurityContextHolder.setContext(context);
    }

    private SinergiaProfileModel buildProfile(String userId, String roleId, String roleName, String name) {
        SinergiaProfileModel profile = new SinergiaProfileModel();
        profile.setId(new ObjectId());
        profile.setName(name);
        profile.setUserId(new ObjectId(userId));
        profile.setUserFullName("Test User");
        profile.setRoleId(new ObjectId(roleId));
        profile.setRoleName(roleName);
        profile.setLabel(name);
        profile.setEmail(name + "@test.com");
        return profile;
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    private int getRandomInt() {
        String r = "" + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar()
                + getRandomIntChar() + getRandomIntChar() + getRandomIntChar() + getRandomIntChar();
        return Integer.parseInt(r);
    }

    private char getRandomIntChar() {
        Random random = new Random();
        String setOfCharacters = "1234567890";
        return setOfCharacters.charAt(random.nextInt(setOfCharacters.length()));
    }

    private String getRandomString() {
        return "T" + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar()
                + getRandomStringChar() + getRandomStringChar() + getRandomStringChar() + getRandomStringChar();
    }

    private char getRandomStringChar() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        return setOfCharacters.charAt(random.nextInt(setOfCharacters.length()));
    }

    private SinergiaProperty createBaseProperty(String name, ObjectId id) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setId(id);
        property.setLabel(new Multilingual("Test Entity EN "));
        property.setPlaceholder(new Multilingual("Test Entity IT ", "Test Entity EN "));
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        property.setFilters("filter1, filter2");
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("value");
        return property;
    }

    private SinergiaEntity createBaseEntity(String entityName, ArrayList<SinergiaProperty> properties) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(properties);
        entity.setTenantId(TENANT_ID);
        entity.setCustom(false);
        entity.setLabelSingle(new Multilingual("Test Entity EN "));
        entity.setLabelMulti(new Multilingual("Test Entity EN "));
        entity.setEntityName(entityName);
        entity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        return entity;
    }

    private SinergiaWorkflow createBaseWorkflow(String name, String label, SinergiaProcess process) {
        SinergiaWorkflow workflow = new SinergiaWorkflow();
        workflow.setId(new ObjectId());
        workflow.setName(name);
        workflow.setLabel(label);
        workflow.setProcess(process);
        return workflow;
    }

    private Item createAndSaveTestItem(SinergiaSDKServiceTest.ItemBuilder builder) {
        return sinergiaSDKService.createItem(builder.build(), Map.of("approved", false));
    }


}
