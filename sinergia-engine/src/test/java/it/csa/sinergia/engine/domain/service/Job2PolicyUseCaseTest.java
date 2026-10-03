package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.Job2PolicyUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Job2Policy;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2PolicyDocument;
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
class Job2PolicyUseCaseTest extends TestContainersManagerLight {

    private static final String COLLECTION_NAME = "Job2Policy";

    @Autowired
    private MongoDbOutputPort<Job2PolicyDocument> mongoDbOutputPort;
    @Autowired
    private Job2PolicyUseCase job2PolicyUseCase;

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    @BeforeEach
    void setup() {

        Job2PolicyDocument j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(0));
        j2p.setEntityId(testId(0));
        j2p.setChildrenIds(List.of(testId(0), testId(1), testId(2), testId(3), testId(5)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);

        j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(1));
        j2p.setEntityId(testId(1));
        j2p.setChildrenIds(List.of(testId(1), testId(2)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);

        j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(1));
        j2p.setEntityId(testId(3));
        j2p.setChildrenIds(List.of(testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);

        j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(2));
        j2p.setEntityId(testId(2));
        j2p.setChildrenIds(List.of(testId(2), testId(3), testId(4), testId(5)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);

        j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(3));
        j2p.setEntityId(testId(2));
        j2p.setChildrenIds(List.of(testId(4), testId(5)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);

        j2p = new Job2PolicyDocument();
        j2p.setJobId(testId(4));
        j2p.setEntityId(testId(4));
        j2p.setChildrenIds(List.of(testId(5)));
        mongoDbOutputPort.save(j2p, "tenantId", COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection("tenantId", COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Should Return Ok")
    void createJob2Policy_ShouldReturnOk() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setJobId(testId(5));
        job2PolicyDocument.setEntityId(testId(4));
        job2PolicyDocument.setChildrenIds(List.of(testId(6), testId(7)));

        Job2Policy savedDocument = job2PolicyUseCase.create(job2PolicyDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(5)).isEqualTo(savedDocument.getJobId());
        assertThat(List.of(testId(6), testId(7))).isEqualTo(savedDocument.getChildrenIds());
    }

    @Test
    @DisplayName("Create - Null JobId - Should Throw IllegalArgumentException")
    void createJob2Policy_NullJobId_ShouldThrowIllegalArgumentException() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setChildrenIds(List.of(testId(6), testId(7)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.create(job2PolicyDocument, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null Job2Policy - Should Throw IllegalArgumentException")
    void createJob2Policy_NullJob2Policy_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.create(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - Null ChildrenIds - Should Return Ok")
    void createJob2Policy_NullChildrenIds_ShouldReturnOk() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setJobId(testId(4));
        job2PolicyDocument.setChildrenIds(null);

        Job2Policy savedDocument = job2PolicyUseCase.create(job2PolicyDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(4)).isEqualTo(savedDocument.getJobId());
        assertThat(savedDocument.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - Empty ChildrenIds - Should Return Ok")
    void createJob2Policy_EmptyChildrenIds_ShouldReturnOk() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setJobId(testId(5));
        job2PolicyDocument.setChildrenIds(List.of());

        Job2Policy savedDocument = job2PolicyUseCase.create(job2PolicyDocument, "tenantId", "currentUser");

        assertThat(savedDocument).isNotNull();
        assertThat(testId(5)).isEqualTo(savedDocument.getJobId());
        assertThat(savedDocument.getChildrenIds()).isEmpty();
    }

    @Test
    @DisplayName("Create - With Blank Db Name - Should Throw IllegalArgumentException")
    void createJob2Policy_WithBlankDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setJobId(testId(6));
        job2PolicyDocument.setChildrenIds(List.of(testId(8), testId(9)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.create(job2PolicyDocument, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Create - With Null Db Name - Should Throw IllegalArgumentException")
    void createJob2Policy_WithNullDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2PolicyDocument = new Job2Policy();
        job2PolicyDocument.setJobId(testId(7));
        job2PolicyDocument.setChildrenIds(List.of(testId(10), testId(11)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.create(job2PolicyDocument, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Find by Id - Should Return Ok")
    void findById_ShouldReturnOk() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        Job2Policy insertedJob2Policy = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser");
        Job2Policy job2PolicyFound = job2PolicyUseCase.findById(insertedJob2Policy.getId(), "tenantId");

        assertThat(job2PolicyFound).isNotNull();
        assertThat(job2PolicyFound.getJobId()).isEqualTo(insertedJob2Policy.getJobId());
        assertThat(job2PolicyFound.getChildrenIds()).isEqualTo(insertedJob2Policy.getChildrenIds());
    }

    @Test
    @DisplayName("Find by Id - Null Id - Should Throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findById(null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by Id - Blank Db Name - Should Throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedJob2PolicyId = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findById(insertedJob2PolicyId, "")
        );
    }

    @Test
    @DisplayName("Find by Id - Null Db Name - Should Throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedJob2PolicyId = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findById(insertedJob2PolicyId, null)
        );
    }

    @Test
    @DisplayName("Find by Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void findById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.findById(nonExistingId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId and EntityId - Should Return Ok")
    void findByJobIdAndEntityId_ShouldReturnOk() {
        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(3), "tenantId");

        assertThat(job2Policy).isNotNull();
        assertThat(job2Policy.getJobId()).isEqualTo(testId(1));
        assertThat(job2Policy.getEntityId()).isEqualTo(testId(3));
        assertThat(job2Policy.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(4), testId(5));
    }

    @Test
    @DisplayName("Find by JobId and EntityId - Null JobId - Should Throw IllegalArgumentException")
    void findByJobId_NullJobIdAndEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(null, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId - Null EntityId - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_NullEntityId_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(jobId, null, "tenantId")
        );
    }

    @Test
    @DisplayName("Find by JobId - Blank Db Name - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(jobId, entityId, "")
        );
    }

    @Test
    @DisplayName("Find by JobId - Null Db Name - Should Throw IllegalArgumentException")
    void findByJobIdAndEntityId_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId jobId = testId(1);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(jobId, entityId, null)
        );
    }

    @Test
    @DisplayName("Find by JobId - Not Existing JobId - Should Throw ResourceNotFoundBusinessException")
    void findByJobId_NotExistingJobIdAndEntityId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId entityId = testId(1);
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.findByJobIdAndEntityId(nonExistingJobId, entityId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete by Id - Should Return Ok")
    void deleteById_ShouldReturnOk() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser").getId();
        job2PolicyUseCase.deleteById(insertedId, "tenantId", "currentUser");

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.findById(insertedId, "tenantId")
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Id - Should Throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.deleteById(null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Blank Db Name - Should Throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.deleteById(insertedId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Null Db Name - Should Throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        Job2Policy job2Policy = new Job2Policy();
        job2Policy.setJobId(testId(3));
        job2Policy.setChildrenIds(List.of(testId(6), testId(7)));

        ObjectId insertedId = job2PolicyUseCase.create(job2Policy, "tenantId", "currentUser").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.deleteById(insertedId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Delete by Id - Not Existing Id - Should Throw ResourceNotFoundBusinessException")
    void deleteById_NotExistingId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.deleteById(nonExistingId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Policy to Job - Should Return Ok")
    void addPolicyToJob_ShouldReturnOk() {
        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId");
        ObjectId newPolicyId = testId(8);

        Job2Policy updatedJob2Policy = job2PolicyUseCase.addChildToPolicy(job2Policy.getId(), newPolicyId, "tenantId", "currentUser");

        assertThat(updatedJob2Policy).isNotNull();
        assertThat(updatedJob2Policy.getChildrenIds()).contains(newPolicyId);
    }

    @Test
    @DisplayName("Add Policy to Job - Null Job Id - Should Throw IllegalArgumentException")
    void addPolicyToJob_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId newPolicyId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.addChildToPolicy(null, newPolicyId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Policy to Job - Null Policy Id - Should Throw IllegalArgumentException")
    void addPolicyToJob_NullPolicyId_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.addChildToPolicy(job2PolicyId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Policy to Job - Blank Db Name - Should Throw IllegalArgumentException")
    void addPolicyToJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();
        ObjectId newPolicyId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.addChildToPolicy(job2PolicyId, newPolicyId, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Add Policy to Job - Null Db Name - Should Throw IllegalArgumentException")
    void addPolicyToJob_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(0), testId(0), "tenantId").getId();
        ObjectId newPolicyId = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.addChildToPolicy(job2PolicyId, newPolicyId, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Add Policy to Job - Not Existing Job Id - Should Throw ResourceNotFoundBusinessException")
    void addPolicyToJob_NotExistingJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId newPolicyId = testId(8);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.addChildToPolicy(nonExistingJobId, newPolicyId, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Should Return Ok")
    void removePolicyFromJob_ShouldReturnOk() {
        Job2Policy job2Policy = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(3), "tenantId");
        ObjectId policyToRemove = testId(4);

        Job2Policy updatedJob2Policy = job2PolicyUseCase.removeChildFromPolicy(job2Policy.getId(), policyToRemove, "tenantId", "currentUser");

        assertThat(updatedJob2Policy).isNotNull();
        assertThat(updatedJob2Policy.getChildrenIds()).containsExactlyInAnyOrder(testId(3), testId(5));
    }

    @Test
    @DisplayName("Remove Policy from Job - Null Job Id - Should Throw IllegalArgumentException")
    void removePolicyFromJob_NullJobId_ShouldThrowIllegalArgumentException() {
        ObjectId policyToRemove = testId(8);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(null, policyToRemove, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Null Policy Id - Should Throw IllegalArgumentException")
    void removePolicyFromJob_NullPolicyId_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(job2PolicyId, null, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Blank Db Name - Should Throw IllegalArgumentException")
    void removePolicyFromJob_BlankDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId policyToRemove = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getChildrenIds().get(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(job2PolicyId, policyToRemove, "", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Null Db Name - Should Throw IllegalArgumentException")
    void removePolicyFromJob_NullDbName_ShouldThrowIllegalArgumentException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId policyToRemove = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getChildrenIds().get(0);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(job2PolicyId, policyToRemove, null, "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Not Existing Job Id - Should Throw ResourceNotFoundBusinessException")
    void removePolicyFromJob_NotExistingJobId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId nonExistingJobId = testId(999);
        ObjectId policyToRemove = testId(8);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(nonExistingJobId, policyToRemove, "tenantId", "currentUser")
        );
    }

    @Test
    @DisplayName("Remove Policy from Job - Not Existing Policy Id - Should Throw ResourceNotFoundBusinessException")
    void removePolicyFromJob_NotExistingPolicyId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId job2PolicyId = job2PolicyUseCase.findByJobIdAndEntityId(testId(1), testId(1), "tenantId").getId();
        ObjectId nonExistingPolicyId = testId(999);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                job2PolicyUseCase.removeChildFromPolicy(job2PolicyId, nonExistingPolicyId, "tenantId", "currentUser")
        );
    }

}
