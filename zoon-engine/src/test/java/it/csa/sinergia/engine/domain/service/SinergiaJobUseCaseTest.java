package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaJobUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaApplicationRoleModel";
    private static final String J2A_COLLECTION_NAME = "Job2ApplicationRole";
    private static final String J2E_COLLECTION_NAME = "Job2Entity";
    private static final String J2P_COLLECTION_NAME = "Job2Policy";
    private static final String AR_HIERARCHY_COLLECTION_NAME = "SinergiaApplicationRoleHierarchy";
    private static final String ENTITY_COLLECTION_NAME = "SinergiaEntityModel";
    private static final String ENTITY_HIERARCHY_COLLECTION_NAME = "SinergiaEntityHierarchy";

    @Autowired
    private SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;

    @Autowired
    private MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaApplicationRoleDocument> mongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2ApplicationRoleDocument> job2ApplicationRoleMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2EntityDocument> job2EntityMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaEntityDocument> sinergiaEntityMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaEntityHierarchyListDocument> sinergiaEntityHierarchyListMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2PolicyDocument> job2PolicyMongoDbOutputPort;
    @Autowired
    private SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Autowired
    private SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase;
    @Autowired
    private Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;
    @Autowired
    private Job2EntityUseCase job2EntityUseCase;
    @Autowired
    private SinergiaJobUseCase zoonJobUseCase;
    @Autowired
    private SinergiaEntityUseCase sinergiaEntityUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        /*
    ┌───────────────────────────────┐
    │       SETUP TEST DATA         │
    └───────────────────────────────┘

    SinergiaApplicationRoleModel (gerarchia di ruoli):

        Role 0
        └── Role 1
            ├── Role 2
            ├── Role 3
            │   ├── Role 4
            │   └── Role 5

    Job2ApplicationRole (relazione job → ruoli figli):

        Job 0 → [Role 0]
        Job 1 → [Role 0, Role 1]
        Job 2 → [Role 0, Role 1, Role 2]
        Job 3 → [Role 0, Role 1, Role 2]
        Job 4 → [Role 1, Role 2, Role 3]
        Job 5 → [Role 0, Role 1, Role 2, Role 3, Role 4]

    SinergiaApplicationRoleHierarchy (relazione ruolo → discendenti):

        Role 0 → [0, 1, 2, 3, 4, 5]
        Role 1 → [1, 2, 3, 4, 5]
        Role 2 → []
        Role 3 → [4, 5]
        Role 4 → []
        Role 5 → []
 */

        saveSinergiaEntity();
        saveZoonApplicationRoles();
        saveJob2ApplicationRoles();
        saveJob2Entity();
        saveARHierarchyList();
        saveEntityHierarchyList();
        createJob2PolicyRelation();
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
        job2ApplicationRoleMongoDbOutputPort.dropCollection("tenantId", J2A_COLLECTION_NAME);
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.dropCollection("tenantId", AR_HIERARCHY_COLLECTION_NAME);
        job2EntityMongoDbOutputPort.dropCollection("tenantId", J2E_COLLECTION_NAME);
        job2PolicyMongoDbOutputPort.dropCollection("tenantId", J2P_COLLECTION_NAME);
        sinergiaEntityMongoDbOutputPort.dropCollection("tenantId", ENTITY_COLLECTION_NAME);
        sinergiaEntityHierarchyListMongoDbOutputPort.dropCollection("tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);
    }

    private void saveSinergiaEntity() {

        SinergiaJobDocument job0 = new SinergiaJobDocument();
        job0.setId(testId(0));
        job0.setJobName("Test Job 0");
        SinergiaJobDocument job1 = new SinergiaJobDocument();
        job1.setId(testId(1));
        job1.setJobName("Test Job 1");
        SinergiaJobDocument job2 = new SinergiaJobDocument();
        job2.setId(testId(2));
        job2.setJobName("Test Job 2");
        SinergiaJobDocument job3 = new SinergiaJobDocument();
        job3.setId(testId(3));
        job3.setJobName("Test Job 3");
        SinergiaJobDocument job4 = new SinergiaJobDocument();
        job4.setId(testId(4));
        job4.setJobName("Test Job 4");

        SinergiaEntityDocument entity = new SinergiaEntityDocument();
        entity.setId(testId(0));
        entity.setParentId(null);
        entity.setEntityName("Test Entity");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJobs(new ArrayList<>(List.of(job0)));
        sinergiaEntityMongoDbOutputPort.save(entity, "tenantId", ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(1));
        entity.setParentId(testId(0));
        entity.setEntityName("Test Entity 1");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJobs(new ArrayList<>(List.of(job0, job1)));
        sinergiaEntityMongoDbOutputPort.save(entity, "tenantId", ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(2));
        entity.setParentId(testId(0));
        entity.setEntityName("Test Entity 2");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJobs(new ArrayList<>(List.of(job0, job2, job3)));
        sinergiaEntityMongoDbOutputPort.save(entity, "tenantId", ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(3));
        entity.setParentId(testId(1));
        entity.setEntityName("Test Entity 3");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJobs(new ArrayList<>(List.of(job0, job1)));
        sinergiaEntityMongoDbOutputPort.save(entity, "tenantId", ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(4));
        entity.setParentId(testId(3));
        entity.setEntityName("Test Entity 4");
        entity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY.name());
        entity.setJobs(new ArrayList<>(List.of(job4)));
        sinergiaEntityMongoDbOutputPort.save(entity, "tenantId", ENTITY_COLLECTION_NAME);
    }

    private void saveZoonApplicationRoles() {

        SinergiaJobDocument job00 = new SinergiaJobDocument();
        job00.setId(testId(0));
        job00.setEntityId(testId(0));
        job00.setJobName("Test Job 0");
        SinergiaJobDocument job11 = new SinergiaJobDocument();
        job11.setId(testId(1));
        job11.setEntityId(testId(1));
        job11.setJobName("Test Job 1");
        SinergiaJobDocument job13 = new SinergiaJobDocument();
        job13.setId(testId(1));
        job13.setEntityId(testId(3));
        job13.setJobName("Test Job 1");
        SinergiaJobDocument job22 = new SinergiaJobDocument();
        job22.setId(testId(2));
        job22.setEntityId(testId(2));
        job22.setJobName("Test Job 2");
        SinergiaJobDocument job32 = new SinergiaJobDocument();
        job32.setId(testId(3));
        job32.setEntityId(testId(2));
        job32.setJobName("Test Job 3");
        SinergiaJobDocument job44 = new SinergiaJobDocument();
        job44.setId(testId(4));
        job44.setEntityId(testId(4));
        job44.setJobName("Test Job 4");

        SinergiaApplicationRoleDocument applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(0));
        applRole.setParentId(null);
        applRole.setRoleName("Test Role 0");
        applRole.setDescription("Description for Test Role 0");
        applRole.setSinergiaJobs(List.of(job00));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(1));
        applRole.setParentId(testId(0));
        applRole.setRoleName("Test Role 1");
        applRole.setDescription("Description for Test Role 1");
        applRole.setSinergiaJobs(List.of(job00, job11));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(2));
        applRole.setParentId(testId(1));
        applRole.setRoleName("Test Role 2");
        applRole.setDescription("Description for Test Role 2");
        applRole.setSinergiaJobs(List.of(job00, job11, job22));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(3));
        applRole.setParentId(testId(1));
        applRole.setRoleName("Test Role 3");
        applRole.setDescription("Description for Test Role 3");
        applRole.setSinergiaJobs(List.of(job00, job13, job22));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(4));
        applRole.setParentId(testId(3));
        applRole.setRoleName("Test Role 4");
        applRole.setDescription("Description for Test Role 4");
        applRole.setSinergiaJobs(List.of(job13, job22, job32));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(5));
        applRole.setParentId(testId(3));
        applRole.setRoleName("Test Role 5");
        applRole.setDescription("Description for Test Role 5");
        applRole.setSinergiaJobs(List.of(job00, job13, job22, job32, job44));
        applRole.setVersion(0);
        mongoDbOutputPort.save(applRole, "tenantId", COLLECTION_NAME);
    }

    private void saveJob2ApplicationRoles() {
        saveSingleJ2A(0, 0, List.of(testId(0), testId(1), testId(2), testId(3), testId(5)));
        saveSingleJ2A(0, 1, List.of());
        saveSingleJ2A(0, 2, List.of());
        saveSingleJ2A(0, 3, List.of());
        saveSingleJ2A(1, 1, List.of(testId(1), testId(2)));
        saveSingleJ2A(1, 3, List.of(testId(3), testId(4), testId(5)));
        saveSingleJ2A(2, 2, List.of(testId(2), testId(3), testId(4), testId(5)));
        saveSingleJ2A(3, 2, List.of(testId(4), testId(5)));
        saveSingleJ2A(4, 4, List.of(testId(5)));
    }

    private void saveSingleJ2A(int job, int entity, List<ObjectId> children) {
        Job2ApplicationRoleDocument j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(job));
        j2a.setEntityId(testId(entity));
        j2a.setChildrenIds(children);
        job2ApplicationRoleMongoDbOutputPort.save(j2a, "tenantId", J2A_COLLECTION_NAME);
    }

    private void saveJob2Entity() {
        Job2EntityDocument j2e = new Job2EntityDocument();
        j2e.setJobId(testId(0));
        j2e.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3)));
        job2EntityMongoDbOutputPort.save(j2e, "tenantId", J2E_COLLECTION_NAME);

        j2e = new Job2EntityDocument();
        j2e.setJobId(testId(1));
        j2e.setChildrenIds(List.of(testId(1), testId(3)));
        job2EntityMongoDbOutputPort.save(j2e, "tenantId", J2E_COLLECTION_NAME);

        j2e = new Job2EntityDocument();
        j2e.setJobId(testId(2));
        j2e.setChildrenIds(List.of(testId(2)));
        job2EntityMongoDbOutputPort.save(j2e, "tenantId", J2E_COLLECTION_NAME);

        j2e = new Job2EntityDocument();
        j2e.setJobId(testId(3));
        j2e.setChildrenIds(List.of(testId(2)));
        job2EntityMongoDbOutputPort.save(j2e, "tenantId", J2E_COLLECTION_NAME);

        j2e = new Job2EntityDocument();
        j2e.setJobId(testId(4));
        j2e.setChildrenIds(List.of(testId(4)));
        job2EntityMongoDbOutputPort.save(j2e, "tenantId", J2E_COLLECTION_NAME);
    }

    private void saveARHierarchyList() {
        SinergiaApplicationRoleHierarchyListDocument hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(0));
        hierarchyList.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(1));
        hierarchyList.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(2));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(3));
        hierarchyList.setChildrenIds(List.of(testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(4));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(5));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, "tenantId", AR_HIERARCHY_COLLECTION_NAME);
    }

    private void saveEntityHierarchyList() {
        SinergiaEntityHierarchyListDocument entityHierarchyList = new SinergiaEntityHierarchyListDocument();
        entityHierarchyList.setEntityId(testId(0));
        entityHierarchyList.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        sinergiaEntityHierarchyListMongoDbOutputPort.save(entityHierarchyList, "tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);
        entityHierarchyList = new SinergiaEntityHierarchyListDocument();
        entityHierarchyList.setEntityId(testId(1));
        entityHierarchyList.setChildrenIds(List.of(testId(3), testId(4)));
        sinergiaEntityHierarchyListMongoDbOutputPort.save(entityHierarchyList, "tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);
        entityHierarchyList = new SinergiaEntityHierarchyListDocument();
        entityHierarchyList.setEntityId(testId(2));
        entityHierarchyList.setChildrenIds(List.of());
        sinergiaEntityHierarchyListMongoDbOutputPort.save(entityHierarchyList, "tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);
        entityHierarchyList = new SinergiaEntityHierarchyListDocument();
        entityHierarchyList.setEntityId(testId(3));
        entityHierarchyList.setChildrenIds(List.of(testId(4)));
        sinergiaEntityHierarchyListMongoDbOutputPort.save(entityHierarchyList, "tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);
        entityHierarchyList = new SinergiaEntityHierarchyListDocument();
        entityHierarchyList.setEntityId(testId(4));
        entityHierarchyList.setChildrenIds(List.of());
        sinergiaEntityHierarchyListMongoDbOutputPort.save(entityHierarchyList, "tenantId", ENTITY_HIERARCHY_COLLECTION_NAME);

    }

    private void createJob2PolicyRelation() {
        Job2PolicyDocument doc = new Job2PolicyDocument();
        doc.setJobId(testId(1));
        doc.setEntityId(testId(3));
        doc.setChildrenIds(new ArrayList<>(0));
        job2PolicyMongoDbOutputPort.save(doc, "tenantId", J2P_COLLECTION_NAME);

        doc = new Job2PolicyDocument();
        doc.setJobId(testId(1));
        doc.setEntityId(testId(4));
        doc.setChildrenIds(new ArrayList<>(0));
        job2PolicyMongoDbOutputPort.save(doc, "tenantId", J2P_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createZoonJob_ShouldReturnOk() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 6");

        ObjectId entityId = testId(3);

        SinergiaJob createdJob = zoonJobUseCase.create(job, entityId, "tenantId", "currentUser");
        assertThat(createdJob).isNotNull();
        assertThat(createdJob.getId()).isNotNull();
        assertThat(createdJob.getJobName()).isEqualTo("Test Job 6");

        ObjectId createdJobId = createdJob.getId();

        Job2Entity job2Entity = job2EntityUseCase.findByJobId(createdJobId, "tenantId");
        assertThat(job2Entity).isNotNull();
        assertThat(job2Entity.getChildrenIds()).hasSize(2);

        assertThat(job2ApplicationRoleUseCase.findByJobIdAndEntityId(createdJobId, entityId, "tenantId")).isNull();

        for (ObjectId childId : job2Entity.getChildrenIds()) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(childId, "tenantId");
            assertThat(entity).isNotNull();
            assertThat(entity.getJobs()).extracting(SinergiaJob::getId).contains(createdJobId);

            Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(createdJobId, childId, "tenantId");
            assertThat(job2ApplicationRole).isNotNull();
            assertThat(job2ApplicationRole.getChildrenIds()).isNull();

            if (entity.getEntityName().equals("Test Entity 3")) {
                ObjectId newTestId = entity.getId();
                SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newTestId, "tenantId");
                assertThat(entityHierarchyList).isNotNull();
                assertThat(entityHierarchyList.getChildrenIds()).hasSize(1);
            }
            else {
                ObjectId newTestId = entity.getId();
                SinergiaEntityHierarchyList entityHierarchyList = sinergiaEntityHierarchyListUseCase.findByEntityId(newTestId, "tenantId");
                assertThat(entityHierarchyList).isNotNull();
                assertThat(entityHierarchyList.getChildrenIds()).isEmpty();
            }
        }

    }

    @Test
    @DisplayName("Create - Null Job - Should Throw IllegalArgumentException")
    void createZoonJob_NullJob_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.create(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null Entity ID - Should Throw IllegalArgumentException")
    void createZoonJob_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 7");
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.create(job, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Empty Job Name - Should Throw IllegalArgumentException")
    void createZoonJob_EmptyJobName_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("");
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.create(job, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Duplicate Job Name - Should Throw BusinessRuleViolationException")
    void createZoonJob_DuplicateJobName_ShouldThrowBusinessRuleViolationException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 0");
        ObjectId entityId = testId(3);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            zoonJobUseCase.create(job, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void createZoonJob_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 8");
        ObjectId nonExistentEntityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonJobUseCase.create(job, nonExistentEntityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void createZoonJob_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 9");
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonJobUseCase.create(job, entityId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createZoonJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 10");
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonJobUseCase.create(job, entityId, " ", "currentUser")
        );
    }

    @Test
    @DisplayName("Find By ID - From EntityId - Should Return Ok")
    void findById_ShouldReturnOk() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(0);
        SinergiaJob foundJob = zoonJobUseCase.findById(jobId, entityId, "tenantId");

        assertThat(foundJob).isNotNull();
        assertThat(foundJob.getId()).isEqualTo(jobId);
        assertThat(foundJob.getJobName()).isEqualTo("Test Job 0");
    }

    @Test
    @DisplayName("Find By ID - Non-existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void findById_NonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentJobId = testId(999);
        ObjectId entityId = testId(0);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.findById(nonExistentJobId, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findById_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(0);
        ObjectId nonExistentEntityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.findById(jobId, nonExistentEntityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Null Job ID - Should Throw IllegalArgumentException")
    void findById_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findById(null, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Null Entity ID - Should Throw IllegalArgumentException")
    void findById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findById(jobId, null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findById(jobId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findById(jobId, entityId, " ")
        );
    }

    @Test
    @DisplayName("Update - Should Return Ok")
    void updateZoonJob_ShouldReturnOk() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(3);
        SinergiaJob jobToUpdate = zoonJobUseCase.findById(jobId, entityId, "tenantId");
        jobToUpdate.setJobName("Updated Job Name");

        SinergiaJob updatedJob = zoonJobUseCase.update(jobToUpdate, entityId, "tenantId", "currentUser");
        assertThat(updatedJob).isNotNull();
        assertThat(updatedJob.getId()).isEqualTo(jobId);
        assertThat(updatedJob.getJobName()).isEqualTo("Updated Job Name");

        Job2Entity job2Entity = job2EntityUseCase.findByJobId(updatedJob.getId(), "tenantId");
        assertThat(job2Entity).isNotNull();
        assertThat(job2Entity.getChildrenIds()).hasSize(2);

        for (ObjectId childId : job2Entity.getChildrenIds()) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(childId, "tenantId");
            assertThat(entity).isNotNull();
            assertThat(entity.getJobs()).extracting(SinergiaJob::getId).contains(updatedJob.getId());

            Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(updatedJob.getId(), childId, "tenantId");
            assertThat(job2ApplicationRole).isNotNull();
            if (entity.getEntityName().equals("Test Entity 3")) {
                assertThat(job2ApplicationRole.getChildrenIds()).hasSize(3);
                assertThat(job2ApplicationRole.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(4), testId(5));
            } else {
                assertThat(job2ApplicationRole.getChildrenIds()).isEmpty();
            }
        }

    }

    @Test
    @DisplayName("Update - Null Job - Should Throw IllegalArgumentException")
    void updateZoonJob_NullJob_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.update(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Null Entity ID - Should Throw IllegalArgumentException")
    void updateZoonJob_NullEntityId_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 11");
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.update(job, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Existing Job Name - Should Throw BusinessRuleViolationException")
    void updateZoonJob_ExistingJobName_ShouldThrowBusinessRuleViolationException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(3);
        SinergiaJob jobToUpdate = zoonJobUseCase.findById(jobId, entityId, "tenantId");
        jobToUpdate.setJobName("Test Job 0"); // Existing job name

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
            zoonJobUseCase.update(jobToUpdate, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void updateZoonJob_NullDbName_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 12");
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.update(job, entityId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void updateZoonJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        SinergiaJob job = new SinergiaJob();
        job.setJobName("Test Job 13");
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.update(job, entityId, " ", "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Non-existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonJob_NonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentJobId = testId(999);
        ObjectId entityId = testId(3);
        SinergiaJob job = new SinergiaJob();
        job.setId(nonExistentJobId);
        job.setJobName("Test Job 14");
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.update(job, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Update - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void updateZoonJob_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(1);
        ObjectId nonExistentEntityId = testId(999);
        SinergiaJob job = new SinergiaJob();
        job.setId(jobId);
        job.setJobName("Test Job 15");
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.update(job, nonExistentEntityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Find By Name - Should Return Ok")
    void findByName_ShouldReturnOk() {
        String jobName = "Test Job 0";
        ObjectId entityId = testId(0);
        Optional<SinergiaJob> foundJob = zoonJobUseCase.findByName(jobName, entityId, "tenantId");

        assertThat(foundJob).isPresent();
        assertThat(foundJob.get().getJobName()).isEqualTo(jobName);
    }

    @Test
    @DisplayName("Find By Name - Non-existent Job Name - Should Return Empty Optional")
    void findByName_NonExistentJobName_ShouldReturnEmptyOptional() {
        String nonExistentJobName = "Non-existent Job";
        ObjectId entityId = testId(0);
        Optional<SinergiaJob> foundJob = zoonJobUseCase.findByName(nonExistentJobName, entityId, "tenantId");

        assertThat(foundJob).isNotPresent();
    }

    @Test
    @DisplayName("Find By Name - Null Job Name - Should Throw IllegalArgumentException")
    void findByName_NullJobName_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findByName(null, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Name - Null Entity ID - Should Throw IllegalArgumentException")
    void findByName_NullEntityId_ShouldThrowIllegalArgumentException() {
        String jobName = "Test Job 0";
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findByName(jobName, null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Name - Empty Job Name - Should Throw IllegalArgumentException")
    void findByName_EmptyJobName_ShouldThrowIllegalArgumentException() {
        String jobName = "";
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findByName(jobName, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Name - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void findByName_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        String jobName = "Test Job 0";
        ObjectId nonExistentEntityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.findByName(jobName, nonExistentEntityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should Throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowIllegalArgumentException() {
        String jobName = "Test Job 0";
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findByName(jobName, entityId, null)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Db Name - Should Throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        String jobName = "Test Job 0";
        ObjectId entityId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findByName(jobName, entityId, " ")
        );
    }

    @Test
    @DisplayName("Delete By Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(3);
        SinergiaJob jobToDelete = zoonJobUseCase.findById(jobId, entityId, "tenantId");

        zoonJobUseCase.deleteById(jobToDelete.getId(), entityId, "tenantId", "currentUser");

        SearchFilter filterName = new SearchFilter("entityName", SearchOperationType.EQ, SearchLogicalCondition.AND, "Test Entity 3");
        SearchFilter filterVersion = new SearchFilter("version", SearchOperationType.EQ, SearchLogicalCondition.AND, 1);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterName, filterVersion));

        SearchResults<SinergiaEntity> searchResults = sinergiaEntityUseCase.search(searchCriteria, "tenantId");
        assertThat(searchResults.getTotalElements()).isEqualTo(1);
        SinergiaEntity entity = searchResults.getItems().get(0);

        assertThat(entity.getJobs()).extracting(SinergiaJob::getId).doesNotContain(jobToDelete.getId());
        Job2Entity job2Entity = job2EntityUseCase.findByJobId(jobToDelete.getId(), "tenantId");
        assertThat(job2Entity).isNotNull();
        assertThat(job2Entity.getChildrenIds()).doesNotContain(entity.getId());

        Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(jobToDelete.getId(), entity.getId(), "tenantId");
        assertThat(job2ApplicationRole).isNull();

    }

    @Test
    @DisplayName("Delete By Id - Non-existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentJobId = testId(999);
        ObjectId entityId = testId(3);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.deleteById(nonExistentJobId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Job ID - Should Throw IllegalArgumentException")
    void deleteById_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.deleteById(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Entity ID - Should Throw IllegalArgumentException")
    void deleteById_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.deleteById(jobId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Non-existent Entity ID - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistentEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(1);
        ObjectId nonExistentEntityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            zoonJobUseCase.deleteById(jobId, nonExistentEntityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.deleteById(jobId, entityId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonJobUseCase.deleteById(jobId, entityId, " ", "currentUser")
        );
    }

    @Test
    @DisplayName("FindAll - Should Return Ok")
    void findAll_ShouldReturnOk() {
        List<SinergiaJobResponseDTO> searchResults = zoonJobUseCase.findAll("tenantId");
        assertThat(searchResults).hasSize(9);
    }

    @Test
    @DisplayName("FindAll - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            zoonJobUseCase.findAll(null)
        );
    }

}
