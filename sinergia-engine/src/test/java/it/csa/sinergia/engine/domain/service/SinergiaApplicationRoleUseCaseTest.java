package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Job2ApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleHierarchyListUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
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
class SinergiaApplicationRoleUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "SinergiaApplicationRoleModel";
    private static final String J2A_COLLECTION_NAME = "Job2ApplicationRole";
    private static final String HIERARCHY_COLLECTION_NAME = "SinergiaApplicationRoleHierarchy";
    private static final String ENTITY_COLLECTION_NAME = "SinergiaEntityModel";
    
    private static final String CURRENT_USER = "testUser";
    private static final String TENANT_ID = "tenantId";

    @Autowired
    private MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaApplicationRoleDocument> mongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<Job2ApplicationRoleDocument> job2ApplicationRoleMongoDbOutputPort;
    @Autowired
    private MongoDbOutputPort<SinergiaEntityDocument> sinergiaEntityMongoDbOutputPort;
    @Autowired
    private SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Autowired
    private SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase;
    @Autowired
    private Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;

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
        saveHierarchyList();
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
        job2ApplicationRoleMongoDbOutputPort.dropCollection(TENANT_ID, J2A_COLLECTION_NAME);
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.dropCollection(TENANT_ID, HIERARCHY_COLLECTION_NAME);
        sinergiaEntityMongoDbOutputPort.dropCollection(TENANT_ID, ENTITY_COLLECTION_NAME);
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
        entity.setJobs(new ArrayList<>(List.of(job0)));
        entity.setLatestVersion(true);
        sinergiaEntityMongoDbOutputPort.save(entity, TENANT_ID, ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(1));
        entity.setParentId(testId(0));
        entity.setEntityName("Test Entity 1");
        entity.setJobs(new ArrayList<>(List.of(job0, job1)));
        entity.setLatestVersion(true);
        sinergiaEntityMongoDbOutputPort.save(entity, TENANT_ID, ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(2));
        entity.setParentId(testId(0));
        entity.setEntityName("Test Entity 2");
        entity.setJobs(new ArrayList<>(List.of(job0, job2, job3)));
        entity.setLatestVersion(true);
        sinergiaEntityMongoDbOutputPort.save(entity, TENANT_ID, ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(3));
        entity.setParentId(testId(1));
        entity.setEntityName("Test Entity 3");
        entity.setJobs(new ArrayList<>(List.of(job0, job1)));
        entity.setLatestVersion(true);
        sinergiaEntityMongoDbOutputPort.save(entity, TENANT_ID, ENTITY_COLLECTION_NAME);
        entity = new SinergiaEntityDocument();
        entity.setId(testId(4));
        entity.setParentId(testId(3));
        entity.setEntityName("Test Entity 4");
        entity.setJobs(new ArrayList<>(List.of(job4)));
        entity.setLatestVersion(true);
        sinergiaEntityMongoDbOutputPort.save(entity, TENANT_ID, ENTITY_COLLECTION_NAME);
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
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(1));
        applRole.setParentId(testId(0));
        applRole.setRoleName("Test Role 1");
        applRole.setDescription("Description for Test Role 1");
        applRole.setSinergiaJobs(List.of(job00, job11));
        applRole.setVersion(0);
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(2));
        applRole.setParentId(testId(1));
        applRole.setRoleName("Test Role 2");
        applRole.setDescription("Description for Test Role 2");
        applRole.setSinergiaJobs(List.of(job00, job11, job22));
        applRole.setVersion(0);
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(3));
        applRole.setParentId(testId(1));
        applRole.setRoleName("Test Role 3");
        applRole.setDescription("Description for Test Role 3");
        applRole.setSinergiaJobs(List.of(job00, job13, job22));
        applRole.setVersion(0);
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(4));
        applRole.setParentId(testId(3));
        applRole.setRoleName("Test Role 4");
        applRole.setDescription("Description for Test Role 4");
        applRole.setSinergiaJobs(List.of(job13, job22, job32));
        applRole.setVersion(0);
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);

        applRole = new SinergiaApplicationRoleDocument();
        applRole.setId(testId(5));
        applRole.setParentId(testId(3));
        applRole.setRoleName("Test Role 5");
        applRole.setDescription("Description for Test Role 5");
        applRole.setSinergiaJobs(List.of(job00, job13, job22, job32, job44));
        applRole.setVersion(0);
        applRole.setLatestVersion(true);
        mongoDbOutputPort.save(applRole, TENANT_ID, COLLECTION_NAME);
    }

    private void saveJob2ApplicationRoles() {
        Job2ApplicationRoleDocument j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(0));
        j2a.setEntityId(testId(0));
        j2a.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(5)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(1));
        j2a.setEntityId(testId(1));
        j2a.setChildrenIds(List.of(testId(1), testId(2)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(1));
        j2a.setEntityId(testId(3));
        j2a.setChildrenIds(List.of(testId(3), testId(4), testId(5)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(2));
        j2a.setEntityId(testId(2));
        j2a.setChildrenIds(List.of(testId(2), testId(3), testId(4), testId(5)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(3));
        j2a.setEntityId(testId(2));
        j2a.setChildrenIds(List.of(testId(4), testId(5)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(4));
        j2a.setEntityId(testId(4));
        j2a.setChildrenIds(List.of(testId(5)));
        job2ApplicationRoleMongoDbOutputPort.save(j2a, TENANT_ID, J2A_COLLECTION_NAME);
    }

    private void saveHierarchyList() {
        SinergiaApplicationRoleHierarchyListDocument hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(0));
        hierarchyList.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(1));
        hierarchyList.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(2));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(3));
        hierarchyList.setChildrenIds(List.of(testId(4), testId(5)));
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(4));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);

        hierarchyList = new SinergiaApplicationRoleHierarchyListDocument();
        hierarchyList.setApplicationRoleId(testId(5));
        hierarchyList.setChildrenIds(List.of());
        zoonApplicationRoleHierarchyListDocumentMongoDbOutputPort.save(hierarchyList, TENANT_ID, HIERARCHY_COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void create_ShouldReturnOk() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setParentId(testId(5));
        role.setRoleName("New Role");
        role.setDescription("Description for New Role");
        
        SinergiaApplicationRole zoonApplicationRole = zoonApplicationRoleUseCase.create(role, TENANT_ID, CURRENT_USER);

        SinergiaApplicationRole retrievedRole = zoonApplicationRoleUseCase.findById(zoonApplicationRole.getId(), TENANT_ID);

        assertThat(retrievedRole).isNotNull();
        assertThat(retrievedRole.getId()).isEqualTo(zoonApplicationRole.getId());
        assertThat(retrievedRole.getRoleName()).isEqualTo("New Role");
        assertThat(retrievedRole.getSinergiaJobs()).hasSize(5);

        SinergiaApplicationRoleHierarchyList hierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(zoonApplicationRole.getId(), TENANT_ID);
        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();

        List<SinergiaApplicationRoleHierarchyList> hierarchyListChild = zoonApplicationRoleHierarchyListUseCase.findByChildId(zoonApplicationRole.getId(), TENANT_ID);
        assertThat(hierarchyListChild).hasSize(4);

        Job2ApplicationRole j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(zoonApplicationRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).doesNotContain(zoonApplicationRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(3), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(zoonApplicationRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(2), testId(2), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(zoonApplicationRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(3), testId(2), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(zoonApplicationRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(4), testId(4), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(zoonApplicationRole.getId());

    }

    @Test
    @DisplayName("Create - Null ApplicationRole - Should Throw IllegalArgumentException")
    void create_NullApplicationRole_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.create(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Existing Role Name - Should Throw IllegalArgumentException")
    void create_ExistingRoleName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setParentId(testId(5));
        role.setRoleName("Test Role 0");
        role.setDescription("Description for New Role");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonApplicationRoleUseCase.create(role, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null ParentId - Should Return Ok")
    void create_NullParentId_ShouldReturnOk() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setParentId(null);
        role.setRoleName("New Role with Null Parent");
        role.setDescription("Description for New Role with Null Parent");

        SinergiaApplicationRole zoonApplicationRole = zoonApplicationRoleUseCase.create(role, TENANT_ID, CURRENT_USER);

        SinergiaApplicationRole retrievedRole = zoonApplicationRoleUseCase.findById(zoonApplicationRole.getId(), TENANT_ID);

        assertThat(retrievedRole).isNotNull();
        assertThat(retrievedRole.getId()).isEqualTo(zoonApplicationRole.getId());
        assertThat(retrievedRole.getRoleName()).isEqualTo("New Role with Null Parent");
        assertThat(retrievedRole.getSinergiaJobs()).isNull();

        SinergiaApplicationRoleHierarchyList hierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(zoonApplicationRole.getId(), TENANT_ID);
        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).isEmpty();

        List<SinergiaApplicationRoleHierarchyList> hierarchyListChild = zoonApplicationRoleHierarchyListUseCase.findByChildId(zoonApplicationRole.getId(), TENANT_ID);
        assertThat(hierarchyListChild).isEmpty();
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void create_BlankDbName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setParentId(testId(5));
        role.setRoleName("New Role");
        role.setDescription("Description for New Role");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.create(role, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should Throw IllegalArgumentException")
    void create_NullDbName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setParentId(testId(5));
        role.setRoleName("New Role");
        role.setDescription("Description for New Role");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.create(role, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Should Return Ok")
    void update_ShouldReturnOk() {
        SinergiaApplicationRole role = zoonApplicationRoleUseCase.findById(testId(3), TENANT_ID);
        
        SinergiaJob job01 = new SinergiaJob();
        job01.setId(testId(0));
        job01.setEntityId(testId(1));
        job01.setJobName("Test Job 0");
        SinergiaJob job13 = new SinergiaJob();
        job13.setId(testId(1));
        job13.setEntityId(testId(3));
        job13.setJobName("Test Job 1");
        SinergiaJob job22 = new SinergiaJob();
        job22.setId(testId(2));
        job22.setEntityId(testId(2));
        job22.setJobName("Test Job 2");
        
        role.setDescription("Updated Description");
        role.setSinergiaJobs(List.of(job01, job13, job22));


        SinergiaApplicationRole updatedRole = zoonApplicationRoleUseCase.update(role, TENANT_ID, CURRENT_USER);

        assertThat(updatedRole).isNotNull();
        assertThat(updatedRole.getId()).isNotEqualTo(role.getId());
        assertThat(updatedRole.getDescription()).isEqualTo("Updated Description");
        assertThat(updatedRole.getSinergiaJobs()).hasSize(3);

        SinergiaApplicationRoleHierarchyList hierarchyList = zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(updatedRole.getId(), TENANT_ID);
        assertThat(hierarchyList).isNotNull();
        assertThat(hierarchyList.getChildrenIds()).hasSize(2);

        ObjectId oldId = role.getId();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleHierarchyListUseCase.findByApplicationRoleId(oldId, TENANT_ID)
        );

        List<SinergiaApplicationRoleHierarchyList> hierarchyListOldChild = zoonApplicationRoleHierarchyListUseCase.findByChildId(oldId, TENANT_ID);
        assertThat(hierarchyListOldChild).isEmpty();

        List<SinergiaApplicationRoleHierarchyList> hierarchyListChild = zoonApplicationRoleHierarchyListUseCase.findByChildId(updatedRole.getId(), TENANT_ID);
        assertThat(hierarchyListChild).hasSize(2);

        Job2ApplicationRole j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(1), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(updatedRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).doesNotContain(updatedRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(3), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(updatedRole.getId());
        j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(2), testId(2), TENANT_ID);
        assertThat(j2a).isNotNull();
        assertThat(j2a.getChildrenIds()).contains(updatedRole.getId());
    }

    @Test
    @DisplayName("Update - Null ApplicationRole - Should Throw IllegalArgumentException")
    void update_NullApplicationRole_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.update(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Non-Existing ApplicationRole - Should Throw ResourceNotFoundBusinessException")
    void update_NonExistingApplicationRole_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setId(testId(999)); // Non-existing ID
        role.setParentId(testId(1));
        role.setRoleName("Updated Role");
        role.setDescription("Updated Description");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleUseCase.update(role, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Existing Role Name - Should Throw IllegalArgumentException")
    void update_ExistingRoleName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setId(testId(3));
        role.setParentId(testId(1));
        role.setRoleName("Test Role 0"); // Existing role name
        role.setDescription("Updated Description");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                zoonApplicationRoleUseCase.update(role, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should Throw IllegalArgumentException")
    void update_BlankDbName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setId(testId(3));
        role.setParentId(testId(1));
        role.setRoleName("Updated Role");
        role.setDescription("Updated Description");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.update(role, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should Throw IllegalArgumentException")
    void update_NullDbName_ShouldThrowException() {
        SinergiaApplicationRole role = new SinergiaApplicationRole();
        role.setId(testId(3));
        role.setParentId(testId(1));
        role.setRoleName("Updated Role");
        role.setDescription("Updated Description");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.update(role, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("FindById - Should Return Ok")
    void findById_ShouldReturnOk() {
        SinergiaApplicationRole role = zoonApplicationRoleUseCase.findById(testId(3), TENANT_ID);

        assertThat(role).isNotNull();
        assertThat(role.getId()).isEqualTo(testId(3));
        assertThat(role.getRoleName()).isEqualTo("Test Role 3");
        assertThat(role.getSinergiaJobs()).hasSize(3);
    }

    @Test
    @DisplayName("FindById - Non-Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findById_NonExistingId_ShouldThrowException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleUseCase.findById(id, TENANT_ID)
        );
    }

    @Test
    @DisplayName("FindById - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("FindById - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowException() {
        ObjectId id = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("FindById - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowException() {
        ObjectId id = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findById(id, null)
        );
    }

    @Test
    @DisplayName("DeleteById - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        SinergiaApplicationRole role = zoonApplicationRoleUseCase.findById(testId(3), TENANT_ID);
        assertThat(role).isNotNull();

        zoonApplicationRoleUseCase.deleteById(testId(3), TENANT_ID, CURRENT_USER);

        Job2ApplicationRole j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), TENANT_ID);
        assertThat(j2a).isNotNull();

        for (int i = 3; i <= 5; i++) {
            ObjectId deletedId = testId(i);
            Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                    zoonApplicationRoleUseCase.findById(deletedId, TENANT_ID)
            );
        }
    }

    @Test
    @DisplayName("DeleteById - Non-Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NonExistingId_ShouldThrowException() {
        ObjectId nonExistingId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                zoonApplicationRoleUseCase.deleteById(nonExistingId, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("DeleteById - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.deleteById(null, TENANT_ID, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("DeleteById - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowException() {
        ObjectId id = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.deleteById(id, "", CURRENT_USER)
        );
    }

    @Test
    @DisplayName("DeleteById - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowException() {
        ObjectId id = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.deleteById(id, null, CURRENT_USER)
        );
    }

    @Test
    @DisplayName("FindByName - Should Return Ok")
    void findByName_ShouldReturnOk() {
        String roleName = "Test Role 3";
        Optional<SinergiaApplicationRole> role = zoonApplicationRoleUseCase.findByName(roleName, TENANT_ID);

        assertThat(role).isPresent();
        assertThat(role.get().getRoleName()).isEqualTo(roleName);
        assertThat(role.get().getId()).isEqualTo(testId(3));
    }

    @Test
    @DisplayName("FindByName - Non-Existing Role Name - Should Return Empty Optional")
    void findByName_NonExistingRoleName_ShouldReturnEmptyOptional() {
        String nonExistingRoleName = "Non Existing Role";
        Optional<SinergiaApplicationRole> role = zoonApplicationRoleUseCase.findByName(nonExistingRoleName, TENANT_ID);

        assertThat(role).isEmpty();
    }

    @Test
    @DisplayName("FindByName - Null Role Name - Should Throw IllegalArgumentException")
    void findByName_NullRoleName_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findByName(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("FindByName - Blank Db Name - Should Throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowException() {
        String roleName = "Test Role 3";
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findByName(roleName, "")
        );
    }

    @Test
    @DisplayName("FindByName - Null Db Name - Should Throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowException() {
        String roleName = "Test Role 3";
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findByName(roleName, null)
        );
    }

    @Test
    @DisplayName("FindAll - Should Return Ok")
    void findAll_ShouldReturnOk() {
        List<SinergiaApplicationRoleResponseDTO> roles = zoonApplicationRoleUseCase.findAll(TENANT_ID);

        assertThat(roles).hasSize(6);
        assertThat(roles.get(0).getRoleName()).isEqualTo("Test Role 0");
        assertThat(roles.get(1).getRoleName()).isEqualTo("Test Role 1");
        assertThat(roles.get(2).getRoleName()).isEqualTo("Test Role 2");
        assertThat(roles.get(3).getRoleName()).isEqualTo("Test Role 3");
        assertThat(roles.get(4).getRoleName()).isEqualTo("Test Role 4");
        assertThat(roles.get(5).getRoleName()).isEqualTo("Test Role 5");
    }

    @Test
    @DisplayName("FindAll - Blank Db Name - Should Throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("FindAll - Null Db Name - Should Throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Search - Should Return Ok")
    void search_ShouldReturnOk() {
        SearchCriteria searchCriteria = new SearchCriteria();
        SearchFilter searchFilter = new SearchFilter("roleName", SearchOperationType.EQ, SearchLogicalCondition.AND, "Test Role 3");
        searchCriteria.setFilters(List.of(searchFilter));

        SearchResults<SinergiaApplicationRole> searchResults = zoonApplicationRoleUseCase.search(searchCriteria, TENANT_ID);

        assertThat(searchResults.getTotalElements()).isEqualTo(1);
        assertThat(searchResults.getItems()).hasSize(1);
        assertThat(searchResults.getItems().get(0).getRoleName()).isEqualTo("Test Role 3");
    }

    @Test
    @DisplayName("Search - Empty Criteria - Should Return All Roles")
    void search_EmptyCriteria_ShouldReturnAllRoles() {
        SearchCriteria searchCriteria = new SearchCriteria();
        SearchResults<SinergiaApplicationRole> searchResults = zoonApplicationRoleUseCase.search(searchCriteria, TENANT_ID);

        assertThat(searchResults.getTotalElements()).isEqualTo(6);
        assertThat(searchResults.getItems()).hasSize(6);
    }

    @Test
    @DisplayName("Search - Null Criteria - Should Throw IllegalArgumentException")
    void search_NullCriteria_ShouldThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.search(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Search - Blank Db Name - Should Throw IllegalArgumentException")
    void search_BlankDbName_ShouldThrowException() {
        SearchCriteria searchCriteria = new SearchCriteria();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.search(searchCriteria, "")
        );
    }

    @Test
    @DisplayName("Search - Null Db Name - Should Throw IllegalArgumentException")
    void search_NullDbName_ShouldThrowException() {
        SearchCriteria searchCriteria = new SearchCriteria();
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                zoonApplicationRoleUseCase.search(searchCriteria, null)
        );
    }
}
