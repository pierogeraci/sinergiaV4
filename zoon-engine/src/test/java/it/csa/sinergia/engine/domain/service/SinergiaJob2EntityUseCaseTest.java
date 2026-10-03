package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Job2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Job2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2EntityDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.lifecycle.Startables;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaJob2EntityUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Job2Entity";

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @Autowired
    private MongoDbOutputPort<Job2EntityDocument> mongoDbOutputPort;
    @Autowired
    private Job2EntityUseCase job2EntityUseCase;
    @Autowired
    private Job2EntityToDocumentMapper job2EntityToDocumentMapper;

    @BeforeEach
    void setup() {
        Job2EntityDocument job2EntityDocument = new Job2EntityDocument();
        job2EntityDocument.setJobId(testId(0));
        job2EntityDocument.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(job2EntityDocument, "tenantId", COLLECTION_NAME);

        job2EntityDocument = new Job2EntityDocument();
        job2EntityDocument.setJobId(testId(1));
        job2EntityDocument.setChildrenIds(List.of(testId(1), testId(2), testId(3), testId(4)));
        mongoDbOutputPort.save(job2EntityDocument, "tenantId", COLLECTION_NAME);

        job2EntityDocument = new Job2EntityDocument();
        job2EntityDocument.setJobId(testId(2));
        job2EntityDocument.setChildrenIds(List.of(testId(1), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(job2EntityDocument, "tenantId", COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createJob2Entity() {
        Job2Entity job2Entity = new Job2Entity();
        job2Entity.setJobId(testId(3));
        job2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Job2Entity savedJob2Entity = job2EntityUseCase.save(job2Entity, "tenantId", "currentUser");

        Job2Entity foundJob2Entity = job2EntityUseCase.findById(savedJob2Entity.getId(), "tenantId");

        assertThat(foundJob2Entity).isNotNull();
        assertThat(foundJob2Entity.getJobId()).isEqualTo(testId(3));
        assertThat(foundJob2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(6), testId(7));
    }

    @Test
    @DisplayName("Create - Null Job ID - Should Throw IllegalArgumentException")
    void createJob2Entity_WithNullJobId_ShouldThrowIllegalArgumentException() {
        Job2Entity job2Entity = new Job2Entity();
        job2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.save(job2Entity, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null Job2Entity - Should Throw IllegalArgumentException")
    void createJob2Entity_WithNullJob2Entity_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.save(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createJob2Entity_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        Job2Entity job2Entity = new Job2Entity();
        job2Entity.setJobId(testId(3));
        job2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.save(job2Entity, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should Throw IllegalArgumentException")
    void createJob2Entity_WithBlankTenantId_ShouldThrowIllegalArgumentException() {
        Job2Entity job2Entity = new Job2Entity();
        job2Entity.setJobId(testId(3));
        job2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.save(job2Entity, " ", "currentUser")
        );
    }

    @Test
    @DisplayName("Find By ID - Should Return Ok")
    void findById_ShouldReturnOk() {
        Job2Entity job2Entity = new Job2Entity();
        job2Entity.setJobId(testId(3));
        job2Entity.setChildrenIds(List.of(testId(6), testId(7)));

        Job2Entity savedJob2Entity = job2EntityUseCase.save(job2Entity, "tenantId", "currentUser");

        Job2Entity foundJob2Entity = job2EntityUseCase.findById(savedJob2Entity.getId(), "tenantId");

        assertThat(foundJob2Entity).isNotNull();
        assertThat(foundJob2Entity.getJobId()).isEqualTo(testId(3));
        assertThat(foundJob2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(6), testId(7));
    }

    @Test
    @DisplayName("Find By ID - Null ID - Should Throw IllegalArgumentException")
    void findById_WithNullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Non-Existent ID - Should Throw ResourceNotFoundBusinessException")
    void findById_WithNonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.findById(nonExistentId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By ID - Null Db Name - Should Throw IllegalArgumentException")
    void findById_WithNullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId testId = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findById(testId, null)
        );
    }

    @Test
    @DisplayName("Find By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(3);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findById(id, "")
        );
    }

    @Test
    @DisplayName("Find By Job ID - Should Return Ok")
    void findByJobId_ShouldReturnOk() {
        Job2Entity foundJob2Entity = job2EntityUseCase.findByJobId(testId(2), "tenantId");

        assertThat(foundJob2Entity).isNotNull();
        assertThat(foundJob2Entity.getJobId()).isEqualTo(testId(2));
        assertThat(foundJob2Entity.getChildrenIds()).containsExactlyInAnyOrder(testId(1), testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find By Job ID - Null Job ID - Should Throw IllegalArgumentException")
    void findByJobId_WithNullJobId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findByJobId(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Job ID - Non-Existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void findByJobId_WithNonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistentJobId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.findByJobId(nonExistentJobId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find By Job ID - Null Db Name - Should Throw IllegalArgumentException")
    void findByJobId_WithNullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findByJobId(id, null)
        );
    }

    @Test
    @DisplayName("Find By Job ID - Blank Db Name - Should Throw IllegalArgumentException")
    void findByJobId_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.findByJobId(id, "")
        );
    }

    @Test
    @DisplayName("Delete By ID - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        ObjectId id = job2EntityUseCase.findByJobId(testId(1), "tenantId").getId();
        job2EntityUseCase.deleteById(id, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.findById(id, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete By ID - Null ID - Should Throw IllegalArgumentException")
    void deleteById_WithNullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By ID - Non-Existent ID - Should Throw ResourceNotFoundBusinessException")
    void deleteById_WithNonExistentId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId id = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.deleteById(id, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By ID - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_WithNullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.deleteById(id, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete By ID - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId id = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.deleteById(id, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity To Job - Should Return Ok")
    void addEntityToJob_ShouldReturnOk() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(8);

        ObjectId id = job2EntityUseCase.findByJobId(jobId, "tenantId").getId();

        Job2Entity updatedJob2Entity = job2EntityUseCase.addEntityToJob(id, entityId, "tenantId", "currentUser");

        assertThat(updatedJob2Entity).isNotNull();
        assertThat(updatedJob2Entity.getJobId()).isEqualTo(jobId);
        assertThat(updatedJob2Entity.getChildrenIds()).contains(entityId);
    }

    @Test
    @DisplayName("Add Entity To Job - Null Job ID - Should Throw IllegalArgumentException")
    void addEntityToJob_WithNullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(8);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.addEntityToJob(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity To Job - Null Entity ID - Should Throw IllegalArgumentException")
    void addEntityToJob_WithNullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.addEntityToJob(jobId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity To Job - Non-Existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void addEntityToJob_WithNonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(999);
        ObjectId entityId = testId(8);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.addEntityToJob(jobId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity To Job - Null Db Name - Should Throw IllegalArgumentException")
    void addEntityToJob_WithNullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(8);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.addEntityToJob(jobId, entityId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Add Entity To Job - Blank Db Name - Should Throw IllegalArgumentException")
    void addEntityToJob_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(0);
        ObjectId entityId = testId(8);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.addEntityToJob(jobId, entityId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Should Return Ok")
    void removeEntityFromJob_ShouldReturnOk() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(2);

        ObjectId id = job2EntityUseCase.findByJobId(jobId, "tenantId").getId();

        Job2Entity updatedJob2Entity = job2EntityUseCase.removeEntityFromJob(id, entityId, "tenantId", "currentUser");

        assertThat(updatedJob2Entity).isNotNull();
        assertThat(updatedJob2Entity.getJobId()).isEqualTo(jobId);
        assertThat(updatedJob2Entity.getChildrenIds()).doesNotContain(entityId);
    }

    @Test
    @DisplayName("Remove Entity From Job - Null Job ID - Should Throw IllegalArgumentException")
    void removeEntityFromJob_WithNullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.removeEntityFromJob(null, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Null Entity ID - Should Throw IllegalArgumentException")
    void removeEntityFromJob_WithNullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.removeEntityFromJob(jobId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Non-Existent Job ID - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromJob_WithNonExistentJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(999);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.removeEntityFromJob(jobId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Not Existing Entity In Job - Should Throw ResourceNotFoundBusinessException")
    void removeEntityFromJob_WithNotExistingEntityInJob_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(999);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
            job2EntityUseCase.removeEntityFromJob(jobId, entityId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Null Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromJob_WithNullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.removeEntityFromJob(jobId, entityId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Entity From Job - Blank Db Name - Should Throw IllegalArgumentException")
    void removeEntityFromJob_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(2);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            job2EntityUseCase.removeEntityFromJob(jobId, entityId, "", "currentUser")
        );
    }

}
