package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaActionMapper;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.*;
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
class SinergiaActionUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaEntityModel";
    private static final String A2E_COLLECTION_NAME = "Action2Entity";
    private static final String A2J_COLLECTION_NAME = "Action2Job";
    private static final String J2E_COLLECTION_NAME = "Job2Entity";
    private static final String J2P_COLLECTION_NAME = "Job2Policy";
    private static final String HIERARCHY_COLLECTION_NAME = "SinergiaEntityHierarchy";
    private static final String TENANT_ID = "mockTenantId";
    private static final String CURRENT_USER = "testUser";

    @Autowired
    private MongoDbOutputPort<SinergiaEntityHierarchyListDocument> sinergiaEntityHierarchyListOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaEntityDocument> sinergiaEntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Action2EntityDocument> action2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Action2JobDocument> action2JobOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2EntityDocument> job2EntityOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2PolicyDocument> job2PolicyOutputPort;
    @Autowired
    private SinergiaActionUseCase zoonActionUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Autowired
    private Action2EntityUseCase action2EntityUseCase;
    @Autowired
    private Action2JobUseCase action2JobUseCase;
    @Autowired
    private Job2EntityUseCase job2EntityUseCase;
    @Autowired
    private SinergiaActionMapper zoonActionMapper;
    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setUp() {
        LinkedList<SinergiaActionDocument> actionDocumentList = createAction();
        LinkedList<SinergiaJobDocument> jobDocumentList = createJob(actionDocumentList);
        createEntitiesWithActions(actionDocumentList, jobDocumentList);
        createHierarchyLists();
        createActionToEntityRelations();
        createJobToEntityRelations();
        createJobToPolicyRelations();
        createActionToJobRelations();
    }

    @AfterEach
    void dropDb() {
        sinergiaEntityHierarchyListOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        sinergiaEntityOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        action2EntityOutputPort.dropCollection(TENANT_ID, A2E_COLLECTION_NAME);
        action2JobOutputPort.dropCollection(TENANT_ID, A2J_COLLECTION_NAME);
        job2EntityOutputPort.dropCollection(TENANT_ID, J2E_COLLECTION_NAME);
        job2PolicyOutputPort.dropCollection(TENANT_ID, J2P_COLLECTION_NAME);
    }

    private LinkedList<SinergiaJobDocument> createJob(LinkedList<SinergiaActionDocument> actionList) {
        LinkedList<SinergiaJobDocument> zoonJobDocumentList = new LinkedList<>();
        SinergiaJobDocument zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(1));
        zoonJobDocument.setJobName("Test Job 1");
        zoonJobDocument.setLabel("Test Job IT 1");
        zoonJobDocument.setActions(new ArrayList<>(List.of(actionList.get(0), actionList.get(1))));
        zoonJobDocumentList.add(zoonJobDocument);

        zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(2));
        zoonJobDocument.setJobName("Test Job 2");
        zoonJobDocument.setLabel("Test Job IT 2");
        zoonJobDocument.setActions(new ArrayList<>(List.of(actionList.get(1), actionList.get(2))));
        zoonJobDocumentList.add(zoonJobDocument);

        zoonJobDocument = new SinergiaJobDocument();
        zoonJobDocument.setId(testId(3));
        zoonJobDocument.setJobName("Test Job 3");
        zoonJobDocument.setLabel("Test Job IT 3");
        zoonJobDocument.setActions(new ArrayList<>(List.of(actionList.get(2), actionList.get(3))));
        zoonJobDocumentList.add(zoonJobDocument);

        return zoonJobDocumentList;
    }

    private LinkedList<SinergiaActionDocument> createAction() {
        LinkedList<SinergiaActionDocument> zoonActionDocumentList = new LinkedList<>();
        SinergiaActionDocument zoonActionDocument = new SinergiaActionDocument();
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

    private void createEntitiesWithActions(LinkedList<SinergiaActionDocument> actions, LinkedList<SinergiaJobDocument> jobs) {
        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(testId(1));
        entity.setEntityName("Entity 1");
        entity.setLabelSingleIT("Test Entity IT 1");
        entity.setLabelSingleEN("Test Entity EN 1");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setProperties(new ArrayList<>());
        entity.setJobs(new ArrayList<>());
        entity.setActions(new ArrayList<>(List.of(actions.get(0))));
        entity.setJobs(new ArrayList<>(List.of(jobs.get(0))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(2));
        entity.setEntityName("Entity 2");
        entity.setLabelSingleIT("Test Entity IT 2");
        entity.setLabelSingleEN("Test Entity EN 2");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setProperties(new ArrayList<>());
        entity.setJobs(new ArrayList<>());
        entity.setActions(new ArrayList<>(List.of(actions.get(0), actions.get(1))));
        entity.setJobs(new ArrayList<>(List.of(jobs.get(0), jobs.get(1))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(3));
        entity.setEntityName("Entity 3");
        entity.setLabelSingleIT("Test Entity IT 3");
        entity.setLabelSingleEN("Test Entity EN 3");
        entity.setProperties(new ArrayList<>());
        entity.setJobs(new ArrayList<>());
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setActions(new ArrayList<>(List.of(actions.get(0), actions.get(2))));
        entity.setJobs(new ArrayList<>(List.of(jobs.get(1), jobs.get(2))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(4));
        entity.setEntityName("Entity 4");
        entity.setLabelSingleIT("Test Entity IT 4");
        entity.setLabelSingleEN("Test Entity EN 4");
        entity.setProperties(new ArrayList<>());
        entity.setJobs(new ArrayList<>());
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setActions(new ArrayList<>(List.of(actions.get(0), actions.get(1), actions.get(2))));
        entity.setJobs(new ArrayList<>(List.of(jobs.get(0), jobs.get(1), jobs.get(2))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);

        entity = new SinergiaEntityDocument();
        entity.setId(testId(5));
        entity.setEntityName("Entity 5");
        entity.setLabelSingleIT("Test Entity IT 5");
        entity.setLabelSingleEN("Test Entity EN 5");
        entity.setProperties(new ArrayList<>());
        entity.setJobs(new ArrayList<>());
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setActions(new ArrayList<>(List.of(actions.get(0), actions.get(2), actions.get(3))));
        entity.setJobs(new ArrayList<>(List.of(jobs.get(1), jobs.get(2))));
        sinergiaEntityOutputPort.save(entity, TENANT_ID, COLLECTION_NAME);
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

    private void createActionToEntityRelations() {
        saveActionToEntity(testId(1), List.of(testId(1), testId(2), testId(3), testId(4)));
        saveActionToEntity(testId(2), List.of(testId(2), testId(4)));
        saveActionToEntity(testId(3), List.of(testId(3), testId(4), testId(5)));
        saveActionToEntity(testId(4), List.of(testId(5)));
    }

    private void saveActionToEntity(ObjectId actionId, List<ObjectId> entityIds) {
        Action2EntityDocument doc = new Action2EntityDocument(actionId, entityIds);
        action2EntityOutputPort.save(doc, TENANT_ID, A2E_COLLECTION_NAME);
    }

    private void createActionToJobRelations() {
        saveAction2Job(testId(1), List.of(testId(1), testId(2), testId(3)));
        saveAction2Job(testId(2), List.of(testId(1), testId(2)));
        saveAction2Job(testId(3), List.of(testId(2), testId(3)));
        saveAction2Job(testId(4), List.of(testId(3)));
    }

    private void saveAction2Job(ObjectId actionId, List<ObjectId> jobIds) {
        Action2JobDocument doc = new Action2JobDocument(actionId, jobIds);
        action2JobOutputPort.save(doc, TENANT_ID, A2J_COLLECTION_NAME);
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

    private void createJobToPolicyRelations() {
        saveJobToPolicy(testId(1), testId(2));
        saveJobToPolicy(testId(1), testId(4));
        saveJobToPolicy(testId(3), testId(5));
    }

    private void saveJobToPolicy(ObjectId jobId, ObjectId entityId) {
        Job2PolicyDocument job2PolicyDocument = new Job2PolicyDocument(jobId, entityId, new ArrayList<>(0));
        job2PolicyOutputPort.save(job2PolicyDocument, TENANT_ID, J2P_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Leaf Entity - Should Return Ok")
    void createZoonAction_LeafEntity_ShouldReturnOk() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(5));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(5));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(5);

        SinergiaAction createdAction = zoonActionUseCase.save(action, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdAction).isNotNull();
        assertThat(createdAction.getId()).isEqualTo(action.getId());

        ObjectId newEntityId = createdAction.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getActions().stream().map(SinergiaAction::getId))
                .anyMatch(id -> id.equals(action.getId()));

        List<ObjectId> affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds();
        assertThat(affectedEntities).isEmpty(); // Leaf entity should not affect others
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createZoonAction_ShouldReturnOk() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(6));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(6));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(2);

        SinergiaAction createdAction = zoonActionUseCase.save(action, entityId, TENANT_ID, CURRENT_USER);
        assertThat(createdAction).isNotNull();
        assertThat(createdAction.getId()).isEqualTo(action.getId());

        ObjectId newEntityId = createdAction.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntityId).isNotNull();
        assertThat(newEntity.getActions().stream().map(SinergiaAction::getId))
                .anyMatch(id -> id.equals(action.getId()));

        List<ObjectId> affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds();
        for (ObjectId affectedEntityId : affectedEntities) {
            SinergiaEntity affectedEntity = sinergiaEntityUseCase.findById(affectedEntityId, TENANT_ID);
            assertThat(affectedEntity.getActions().stream().map(SinergiaAction::getId))
                    .anyMatch(id -> id.equals(action.getId()));
        }

        Action2Job action2Job = action2JobUseCase.findByActionId(action.getId(), TENANT_ID);
        assertThat(action2Job).isNotNull();
        assertThat(action2Job.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Null Action - Should Throw IllegalArgumentException")
    void createZoonAction_NullAction_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.save(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Entity ID - Should Throw IllegalArgumentException")
    void createZoonAction_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(7));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(7));
        action.setType(SinergiaAction.ZoonActionType.SALVA);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.save(action, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void createZoonAction_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(8));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(8));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(999); // Non-existing entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.save(action, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createZoonAction_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(8));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(8));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.save(action, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createZoonAction_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(9));
        action.setName("New Action");
        action.setLabel(new Multilingual("Nuova Azione IT", "New Action EN"));
        action.setRuleId(testId(9));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.save(action, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By ID - Should Return Ok")
    void findZoonActionById_ShouldReturnOk() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);
        SinergiaAction foundAction = zoonActionUseCase.findById(actionId, entityId, TENANT_ID);

        assertThat(foundAction).isNotNull();
        assertThat(foundAction.getId()).isEqualTo(actionId);
        assertThat(foundAction.getName()).isEqualTo("Test Action 1");
    }

    @Test
    @DisplayName("Find By ID - Non Existing Action - Should Throw ResourceNotFoundBusinessException")
    void findZoonActionById_NonExistingAction_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId actionId = testId(999); // Non-existing action ID
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.findById(actionId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Null Action ID - Should Throw IllegalArgumentException")
    void findZoonActionById_NullActionId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findById(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Null Entity ID - Should Throw IllegalArgumentException")
    void findZoonActionById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findById(actionId, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonActionById_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(999); // Non-existing entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.findById(actionId, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By ID - Null Db Name - Should Throw IllegalArgumentException")
    void findZoonActionById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findById(actionId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findZoonActionById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findById(actionId, entityId, "")
        );
    }

    @Test
    @DisplayName("Update - Should Return Ok")
    void updateZoonAction_ShouldReturnOk() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        SinergiaAction zoonAction = zoonActionUseCase.findById(actionId, entityId, TENANT_ID);
        zoonAction.setLabel(new Multilingual("Azione Aggiornata IT", "Updated Action EN"));
        zoonAction.setRuleId(testId(9));

        SinergiaAction updatedAction = zoonActionUseCase.update(zoonAction, entityId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction).isNotNull();
        assertThat(updatedAction.getLabel().getIt()).isEqualTo("Azione Aggiornata IT");
        assertThat(updatedAction.getLabel().getEn()).isEqualTo("Updated Action EN");

        ObjectId newEntityId = updatedAction.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getActions().stream().map(SinergiaAction::getRuleId))
                .anyMatch(id -> id.equals(zoonAction.getRuleId()));

        List<SinergiaJob> jobList = newEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaAction> jobActions = job.getActions();
            assertThat(jobActions.stream().map(SinergiaAction::getId))
                    .noneMatch(id -> id.equals(actionId));
        }

        List<ObjectId> affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds();
        for (ObjectId affectedEntityId : affectedEntities) {
            SinergiaEntity affectedEntity = sinergiaEntityUseCase.findById(affectedEntityId, TENANT_ID);
            assertThat(affectedEntity.getActions().stream().map(SinergiaAction::getRuleId))
                    .anyMatch(id -> id.equals(zoonAction.getRuleId()));
        }
    }

    @Test
    @DisplayName("Update - Leaf Entity - Should Return Ok")
    void updateZoonAction_LeafEntity_ShouldReturnOk() {
        ObjectId actionId = testId(4);
        ObjectId entityId = testId(5);

        SinergiaAction zoonAction = zoonActionUseCase.findById(actionId, entityId, TENANT_ID);
        zoonAction.setName("Updated Leaf Action");
        zoonAction.setLabel(new Multilingual("Azione Foglia Aggiornata IT", "Updated Leaf Action EN"));
        zoonAction.setRuleId(testId(10));

        SinergiaAction updatedAction = zoonActionUseCase.update(zoonAction, entityId, TENANT_ID, CURRENT_USER);

        assertThat(updatedAction).isNotNull();
        assertThat(updatedAction.getName()).isEqualTo("Updated Leaf Action");
        assertThat(updatedAction.getLabel().getIt()).isEqualTo("Azione Foglia Aggiornata IT");
        assertThat(updatedAction.getLabel().getEn()).isEqualTo("Updated Leaf Action EN");

        ObjectId newEntityId = updatedAction.getEntityId();
        SinergiaEntity newEntity = sinergiaEntityUseCase.findById(newEntityId, TENANT_ID);
        assertThat(newEntity).isNotNull();
        assertThat(newEntity.getActions().stream().map(SinergiaAction::getRuleId))
                .anyMatch(id -> id.equals(zoonAction.getRuleId()));

        List<SinergiaJob> jobList = newEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaAction> jobActions = job.getActions();
            assertThat(jobActions.stream().map(SinergiaAction::getId))
                    .noneMatch(id -> id.equals(actionId));
        }

        List<ObjectId> affectedEntities = sinergiaEntityHierarchyListUseCase.findByEntityId(newEntityId, TENANT_ID).getChildrenIds();
        assertThat(affectedEntities).isEmpty();
    }

    @Test
    @DisplayName("Update - Null Action - Should Throw IllegalArgumentException")
    void updateZoonAction_NullAction_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.update(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Entity ID - Should Throw IllegalArgumentException")
    void updateZoonAction_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(6));
        action.setName("Updated Action");
        action.setLabel(new Multilingual("Azione Aggiornata IT", "Updated Action EN"));
        action.setRuleId(testId(6));
        action.setType(SinergiaAction.ZoonActionType.SALVA);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.update(action, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonAction_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(7));
        action.setName("Updated Action");
        action.setLabel(new Multilingual("Azione Aggiornata IT", "Updated Action EN"));
        action.setRuleId(testId(7));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(999); // Non-existing entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.update(action, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void updateZoonAction_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(8));
        action.setName("Updated Action");
        action.setLabel(new Multilingual("Azione Aggiornata IT", "Updated Action EN"));
        action.setRuleId(testId(8));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.update(action, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void updateZoonAction_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaAction action = new SinergiaAction();
        action.setId(testId(9));
        action.setName("Updated Action");
        action.setLabel(new Multilingual("Azione Aggiornata IT", "Updated Action EN"));
        action.setRuleId(testId(9));
        action.setType(SinergiaAction.ZoonActionType.SALVA);
        ObjectId entityId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.update(action, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteZoonActionById_ShouldReturnOk() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        zoonActionUseCase.deleteById(actionId, entityId, TENANT_ID, CURRENT_USER);

        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, TENANT_ID);
        assertThat(entity.getActions().stream().map(SinergiaAction::getId))
                .anyMatch(id -> id.equals(actionId));

        SearchFilter filterName = new SearchFilter("entityName", SearchOperationType.EQ, SearchLogicalCondition.AND, "Entity 2");
        SearchFilter filterVersion = new SearchFilter("version", SearchOperationType.EQ, SearchLogicalCondition.AND, 1);
        List<SearchFilter> searchFilters = new ArrayList<>(List.of(filterName, filterVersion));
        SearchSortOrder searchSortOrder = new SearchSortOrder("entityName", SearchSortDirection.ASC);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(searchFilters);
        searchCriteria.setSortOrder(searchSortOrder);
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        SinergiaEntity newSinergiaEntity = sinergiaEntityUseCase.search(searchCriteria, TENANT_ID).getItems().get(0);

        assertThat(newSinergiaEntity.getActions().stream().map(SinergiaAction::getId))
                .noneMatch(id -> id.equals(actionId));

        List<SinergiaJob> jobList = newSinergiaEntity.getJobs();
        for (SinergiaJob job : jobList) {
            List<SinergiaAction> jobActions = job.getActions();
            assertThat(jobActions.stream().map(SinergiaAction::getId))
                    .noneMatch(id -> id.equals(actionId));
        }
    }

    @Test
    @DisplayName("Delete By Id - Non Existing Action - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonActionById_NonExistingAction_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId actionId = testId(999); // Non-existing action ID
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.deleteById(actionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Action ID - Should Throw IllegalArgumentException")
    void deleteZoonActionById_NullActionId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.deleteById(null, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Entity ID - Should Throw IllegalArgumentException")
    void deleteZoonActionById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.deleteById(actionId, null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteZoonActionById_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(999); // Non-existing entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.deleteById(actionId, entityId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteZoonActionById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.deleteById(actionId, entityId, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteZoonActionById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId actionId = testId(1);
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.deleteById(actionId, entityId, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Find By Name - Should Return Ok")
    void findZoonActionByName_ShouldReturnOk() {
        String actionName = "Test Action 1";
        ObjectId entityId = testId(2);

        SinergiaAction foundAction = zoonActionUseCase.findByName(actionName, entityId, TENANT_ID);

        assertThat(foundAction.getName()).isEqualTo(actionName);
        assertThat(foundAction.getId()).isEqualTo(testId(1));
    }

    @Test
    @DisplayName("Find By Name - Non Existing Action - Should Return Empty Optional")
    void findZoonActionByName_NonExistingAction_ShouldReturnEmptyOptional() {
        String actionName = "Non Existing Action";
        ObjectId entityId = testId(2);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.findByName(actionName, entityId, TENANT_ID)
        );

    }

    @Test
    @DisplayName("Find By Name - Null Action Name - Should Throw IllegalArgumentException")
    void findZoonActionByName_NullActionName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findByName(null, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Entity ID - Should Throw IllegalArgumentException")
    void findZoonActionByName_NullEntityId_ShouldThrowIllegalArgumentException() {
        String actionName = "Test Action 1";

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findByName(actionName, null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Not Existing Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findZoonActionByName_NotExistingEntityId_ShouldThrowResourceNotFoundBusinessException() {
        String actionName = "Test Action 1";
        ObjectId entityId = testId(999); // Non-existing entity ID

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonActionUseCase.findByName(actionName, entityId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findZoonActionByName_NullDbName_ShouldThrowIllegalArgumentException() {
        String actionName = "Test Action 1";
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findByName(actionName, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findZoonActionByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        String actionName = "Test Action 1";
        ObjectId entityId = testId(2);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonActionUseCase.findByName(actionName, entityId, "")
        );
    }


}
