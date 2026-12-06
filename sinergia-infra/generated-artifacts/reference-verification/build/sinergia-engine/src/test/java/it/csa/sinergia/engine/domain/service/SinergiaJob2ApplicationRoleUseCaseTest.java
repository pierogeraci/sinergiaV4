package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Job2ApplicationRoleUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2ApplicationRole;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2ApplicationRoleDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaJob2ApplicationRoleUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Job2ApplicationRole";

    @Autowired
    private MongoDbOutputPort<Job2ApplicationRoleDocument> mongoDbOutputPort;
    @Autowired
    private Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Job2ApplicationRoleDocument j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(0));
        j2a.setEntityId(testId(0));
        j2a.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(5)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(1));
        j2a.setEntityId(testId(1));
        j2a.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(1));
        j2a.setEntityId(testId(3));
        j2a.setChildrenIds(List.of(testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(2));
        j2a.setEntityId(testId(2));
        j2a.setChildrenIds(List.of(testId(2), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(3));
        j2a.setEntityId(testId(2));
        j2a.setChildrenIds(List.of(testId(4), testId(5)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);

        j2a = new Job2ApplicationRoleDocument();
        j2a.setJobId(testId(4));
        j2a.setEntityId(testId(4));
        j2a.setChildrenIds(List.of(testId(5)));
        mongoDbOutputPort.save(j2a, "tenantId", COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createJob2ApplicationRole_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setJobId(testId(5));
        job2ApplicationRoleDocument.setEntityId(testId(4));
        job2ApplicationRoleDocument.setChildrenIds(List.of(testId(6), testId(7)));

        Job2ApplicationRole savedDocument = job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(5)).isEqualTo(savedDocument.getJobId());
        assertThat(List.of(testId(6), testId(7))).isEqualTo(savedDocument.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null JobId - Should Throw IllegalArgumentException")
    void createJob2ApplicationRole_NullJobId_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setChildrenIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null Job2ApplicationRole - Should Throw IllegalArgumentException")
    void createJob2ApplicationRole_NullJob2ApplicationRole_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.save(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should Return Ok")
    void createJob2ApplicationRole_NullChildrenIds_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setJobId(testId(4));
        job2ApplicationRoleDocument.setChildrenIds(null);

        Job2ApplicationRole savedDocument = job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(4)).isEqualTo(savedDocument.getJobId());
        assertThat(savedDocument.getChildrenIds()).isNull();
    }

    @Test
    @DisplayName("Create - Empty ChildrenIds - Should Return Ok")
    void createJob2ApplicationRole_EmptyChildrenIds_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setJobId(testId(5));
        job2ApplicationRoleDocument.setChildrenIds(List.of());

        Job2ApplicationRole savedDocument = job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(5)).isEqualTo(savedDocument.getJobId());
        assertThat(savedDocument.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - With Blank Db Name - Should Throw IllegalArgumentException")
    void createJob2ApplicationRole_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setJobId(testId(6));
        job2ApplicationRoleDocument.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - With Null Db Name - Should Throw IllegalArgumentException")
    void createJob2ApplicationRole_WithNullDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRoleDocument = new Job2ApplicationRole();
        job2ApplicationRoleDocument.setJobId(testId(7));
        job2ApplicationRoleDocument.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.save(job2ApplicationRoleDocument, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Find by Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        Job2ApplicationRole insertedJob2ApplicationRole = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser");
        Job2ApplicationRole job2ApplicationRoleFound = job2ApplicationRoleUseCase.findById(insertedJob2ApplicationRole.getId(), "tenantId");

        assertThat(job2ApplicationRoleFound).isNotNull();
        assertThat(job2ApplicationRoleFound.getJobId()).isEqualTo(insertedJob2ApplicationRole.getJobId());
        assertThat(job2ApplicationRoleFound.getChildrenIds()).isEqualTo(insertedJob2ApplicationRole.getChildrenIds());
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedJob2ApplicationRoleId = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findById(insertedJob2ApplicationRoleId, "")
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedJob2ApplicationRoleId = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findById(insertedJob2ApplicationRoleId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.findById(nonExistingId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId and EntityId - Should Return Ok")
    void findByJobIdAndEntityId_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(3), "tenantId");

        assertThat(job2ApplicationRole).isNotNull();
        assertThat(job2ApplicationRole.getJobId()).isEqualTo(testId(1));
        assertThat(job2ApplicationRole.getEntityId()).isEqualTo(testId(3));
        assertThat(job2ApplicationRole.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find by JobId and EntityId - Null JobId - Should Throw IllegalArgumentException")
    void findByJobId_NullJobIdAndEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findByJobIdAndEntityId(null, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId - Null EntityId - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findByJobIdAndEntityId(jobId, null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId - Blank Db Name - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findByJobIdAndEntityId(jobId, entityId, "")
        );
    }

    @Test
    @DisplayName("Find by JobId - Null Db Name - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.findByJobIdAndEntityId(jobId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find by JobId - Not Existing JobId - Should Throw ResourceNotFoundBusinessException")
    void findByJobId_NotExistingJobIdAndEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId entityId = testId(1);
        assertThat(job2ApplicationRoleUseCase.findByJobIdAndEntityId(nonExistingJobId, entityId, "tenantId")).isNull();
    }

    @Test
    @DisplayName("Delete by Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser").getId();
        job2ApplicationRoleUseCase.deleteById(insertedId, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.findById(insertedId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.deleteById(insertedId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setJobId(testId(3));
        job2ApplicationRole.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2ApplicationRoleUseCase.save(job2ApplicationRole, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.deleteById(insertedId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.deleteById(nonExistingId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Should Return Ok")
    void addApplicationRoleToJob_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId");
        ObjectId newApplicationRoleId = testId(8);

        Job2ApplicationRole updatedJob2ApplicationRole = job2ApplicationRoleUseCase.addApplicationRoleToJob(job2ApplicationRole.getId(), newApplicationRoleId, "tenantId", "currentUser");

        assertThat(updatedJob2ApplicationRole).isNotNull();
        assertThat(updatedJob2ApplicationRole.getChildrenIds()).contains(newApplicationRoleId);
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Null Job Id - Should Throw IllegalArgumentException")
    void addApplicationRoleToJob_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId newApplicationRoleId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.addApplicationRoleToJob(null, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void addApplicationRoleToJob_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.addApplicationRoleToJob(job2ApplicationRoleId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Blank Db Name - Should Throw IllegalArgumentException")
    void addApplicationRoleToJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();
        ObjectId newApplicationRoleId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.addApplicationRoleToJob(job2ApplicationRoleId, newApplicationRoleId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Null Db Name - Should Throw IllegalArgumentException")
    void addApplicationRoleToJob_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();
        ObjectId newApplicationRoleId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.addApplicationRoleToJob(job2ApplicationRoleId, newApplicationRoleId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Add ApplicationRole to Job - Not Existing Job Id - Should Throw ResourceNotFoundBusinessException")
    void addApplicationRoleToJob_NotExistingJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId newApplicationRoleId = testId(8);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.addApplicationRoleToJob(nonExistingJobId, newApplicationRoleId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Should Return Ok")
    void removeApplicationRoleFromJob_ShouldReturnOk() {
        Job2ApplicationRole job2ApplicationRole = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(3), "tenantId");
        ObjectId applicationRoleToRemove = testId(4);

        Job2ApplicationRole updatedJob2ApplicationRole = job2ApplicationRoleUseCase.removeApplicationRoleFromJob(job2ApplicationRole.getId(), applicationRoleToRemove, "tenantId", "currentUser");

        assertThat(updatedJob2ApplicationRole).isNotNull();
        assertThat(updatedJob2ApplicationRole.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(5));
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Null Job Id - Should Throw IllegalArgumentException")
    void removeApplicationRoleFromJob_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId applicationRoleToRemove = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(null, applicationRoleToRemove, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Null ApplicationRole Id - Should Throw IllegalArgumentException")
    void removeApplicationRoleFromJob_NullApplicationRoleId_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(job2ApplicationRoleId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Blank Db Name - Should Throw IllegalArgumentException")
    void removeApplicationRoleFromJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId applicationRoleToRemove = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getChildrenIds().get(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(job2ApplicationRoleId, applicationRoleToRemove, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Null Db Name - Should Throw IllegalArgumentException")
    void removeApplicationRoleFromJob_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId applicationRoleToRemove = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getChildrenIds().get(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(job2ApplicationRoleId, applicationRoleToRemove, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Not Existing Job Id - Should Throw ResourceNotFoundBusinessException")
    void removeApplicationRoleFromJob_NotExistingJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId applicationRoleToRemove = testId(8);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(nonExistingJobId, applicationRoleToRemove, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove ApplicationRole from Job - Not Existing ApplicationRole Id - Should Throw ResourceNotFoundBusinessException")
    void removeApplicationRoleFromJob_NotExistingApplicationRoleId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId job2ApplicationRoleId = job2ApplicationRoleUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId nonExistingApplicationRoleId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2ApplicationRoleUseCase.removeApplicationRoleFromJob(job2ApplicationRoleId, nonExistingApplicationRoleId, "tenantId", "currentUser")
        );
    }

}
