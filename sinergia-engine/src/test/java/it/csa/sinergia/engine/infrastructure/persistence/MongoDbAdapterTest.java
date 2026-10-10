package it.csa.sinergia.engine.infrastructure.persistence;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.model.TestDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

@Component
@Slf4j
class MongoDbAdapterTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";
    private static final String COLLECTION_NAME = "testCollection";

    @Autowired
    private MongoDbAdapter<TestDocument> mongoDbAdapter;

    @AfterEach
    void cleanUp() {
        mongoDbAdapter.dropCollection(DATABASE_NAME, COLLECTION_NAME);
    }

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }

    private TestDocument createAndSave(String name, String status, int priority) {
        TestDocument d = new TestDocument();
        d.setName(name);
        d.setStatus(status);
        d.setPriority(priority);
        d.setCreationDate(Date.from(Instant.now()));
        d.setCreationUser("tester");
        return mongoDbAdapter.save(d, DATABASE_NAME, COLLECTION_NAME);
    }

    @Test
    void searchWithEqualSortValuesPagesEveryRecordExactlyOnceInIdOrder() {
        List<ObjectId> expected = new ArrayList<>();
        for (int i = 0; i < 25; i++) expected.add(createAndSave("n" + i, "A", 7).getId());
        expected.sort(Comparator.naturalOrder());
        List<ObjectId> seen = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            SearchCriteria criteria = new SearchCriteria();
            criteria.setPageNumber(page);
            criteria.setPageSize(10);
            criteria.setFilters(Collections.emptyList());
            criteria.setSortOrder(new SearchSortOrder("priority", SearchSortDirection.DESC));
            mongoDbAdapter.search(criteria, DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                    .getItems().forEach(d -> seen.add(d.getId()));
        }
        assertThat(seen).containsExactlyElementsOf(expected);
    }

    @Test
    void mongoDbAdapterFindByIdWithNullDatabaseName_shouldThrowsIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(new ObjectId(), null, COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindByIdWithNullCollectionName_shouldThrowsIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(new ObjectId(), DATABASE_NAME, null, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterSave_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());
    }

    @Test
    void mongoDbAdapterSaveWithNullDatabaseName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.save(doc, null, COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterSaveWithBlankDatabaseName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.save(doc, "", COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterSaveWithNullCollectionName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.save(doc, DATABASE_NAME, null);
        });
    }

    @Test
    void mongoDbAdapterSaveWithBlankCollectionName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.save(doc, DATABASE_NAME, "");
        });
    }

    @Test
    void mongoDbAdapterSaveWrongDBName_shouldReturnEmpty() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");


        TestDocument save = mongoDbAdapter.save(doc, "wrong", COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        assertThat(mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)).isEmpty();

    }

    @Test
    void mongoDbAdapterSaveWrongDBCollectionName_shouldReturnEmpty() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, "wrong");
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        assertThat(mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)).isEmpty();

    }

    @Test
    void mongoDbAdapterUpsertNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.upsert(doc, null, COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterUpsertBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.upsert(doc, "", COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterUpsertNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.upsert(doc, DATABASE_NAME, null);
        });
    }

    @Test
    void mongoDbAdapterUpsertBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.upsert(doc, DATABASE_NAME, "");
        });
    }

    @Test
    void mongoDbAdapterUpsert_newElement() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        UpdateResult result = mongoDbAdapter.upsert(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(result.wasAcknowledged()).isTrue();
    }

    @Test
    void mongoDbAdapterUpsert_elementExist() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());

        doc.setId(save.getId());
        doc.setDescription("This is a new description");

        UpdateResult updateResult = mongoDbAdapter.upsert(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(updateResult.wasAcknowledged()).isTrue();
        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> {
                    assertThat(foundDoc).isNotNull();
                    assertThat(foundDoc.getDescription()).isEqualTo("This is a new description");
                });
    }

    @Test
    void mongoDbAdapterUpsert_elementExistBis() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());

        doc.setId(save.getId());
        doc.setDescription("This is a new description");

        UpdateResult updateResult = mongoDbAdapter.upsert(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(updateResult.wasAcknowledged()).isTrue();
        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> {
                    assertThat(foundDoc).isNotNull();
                    assertThat(foundDoc.getDescription()).isNotEqualTo("This is a test task");
                });
    }

    @Test
    void mongoDbAdapterUpdateExistingElement_shouldUpdateSuccesfully() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setModificationDate(Date.from(Instant.now()));
        doc.setModificationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());

        doc.setId(save.getId());
        doc.setDescription("This is a new description");

        UpdateResult updateResult = mongoDbAdapter.update(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(updateResult.wasAcknowledged()).isTrue();
        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> {
                    assertThat(foundDoc).isNotNull();
                    assertThat(foundDoc.getDescription()).isEqualTo("This is a new description");
                    assertThat(foundDoc.getModificationUser()).isEqualTo("testUser");
                    assertThat(foundDoc.getModificationDate()).isNotNull();
                });
    }

    @Test
    void mongoDbAdapterUpdateNonExistingElement_shouldError() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setModificationDate(Date.from(Instant.now()));
        doc.setModificationUser("testUser");


        mongoDbAdapter.findById(new ObjectId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());

        doc.setId(new ObjectId());
        doc.setDescription("This is a new description");

        UpdateResult updateResult = mongoDbAdapter.update(doc, DATABASE_NAME, COLLECTION_NAME);

        log.info("Update result: {}", updateResult);

        assertThat(updateResult.wasAcknowledged()).isTrue();
        assertThat(updateResult.getModifiedCount()).isZero();
        assertThat(updateResult.getMatchedCount()).isZero();

    }

    @Test
    void mongoDbAdapterUpdateWithNullDatabaseName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setModificationDate(Date.from(Instant.now()));
        doc.setModificationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.update(doc, null, COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterUpdateWithNullCollectionName_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setModificationDate(Date.from(Instant.now()));
        doc.setModificationUser("testUser");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.update(doc, DATABASE_NAME, null);
        });
    }

    @Test
    void mongoDbAdapterUpdateWithNullEntityId_shouldThrowsIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setModificationDate(Date.from(Instant.now()));
        doc.setModificationUser("testUser");
        doc.setId(null);

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.update(doc, DATABASE_NAME, COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterFindById_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc).isNotNull());
    }

    @Test
    void mongoDbAdapterFindByIdNotFound_shouldReturnNotFound() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Optional<TestDocument> maybeDoc = mongoDbAdapter.findById(new ObjectId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(maybeDoc).isNotPresent();
    }

    @Test
    void mongoDbAdapterFindByIdNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();


        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(save.getId(), null, COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindByIdBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(save.getId(), "", COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindByIdNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(save.getId(), DATABASE_NAME, null, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindByIdBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findById(save.getId(), DATABASE_NAME, "", TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterLogicalDelete_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.logicalDelete(save.getId(), DATABASE_NAME, COLLECTION_NAME, "testUser");

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc.getCancellationDate()).isNotNull());
    }

    @Test
    void mongoDbAdapterLogicalDeleteNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.logicalDelete(save.getId(), null, COLLECTION_NAME, "testUser");
        });
    }

    @Test
    void mongoDbAdapterLogicalDeleteBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> mongoDbAdapter.logicalDelete(save.getId(), "", COLLECTION_NAME, "testUser"));
    }

    @Test
    void mongoDbAdapterLogicalDeleteNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> mongoDbAdapter.logicalDelete(save.getId(), DATABASE_NAME, null, "testUser"));

    }

    @Test
    void mongoDbAdapterLogicalDeleteBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> mongoDbAdapter.logicalDelete(save.getId(), DATABASE_NAME, "", "testUser"));
    }

    @Test
    void mongoDbAdapterTestDelete_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.deleteById(save.getId(), DATABASE_NAME, COLLECTION_NAME);

        Optional<TestDocument> maybeDoc = mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(maybeDoc).isNotPresent();
    }

    @Test
    void mongoDbAdapterPhysicalDelete_onActiveDocument_shouldReturnTrue() {
        // 1) Creo e salvo un documento “attivo” (endDate = null)
        TestDocument doc = new TestDocument();
        doc.setName("ActiveDeleteTest");
        doc.setJbpmId(123L);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("tester");
        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        ObjectId id = saved.getId();

        // 2) Chiamo deleteById: deve rimuovere fisicamente il documento
        boolean deleted = mongoDbAdapter.deleteById(id, DATABASE_NAME, COLLECTION_NAME);

        // 3) Mi aspetto true
        assertThat(deleted).isTrue();

        // 4) Verifico che non sia più recuperabile
        Optional<TestDocument> maybe = mongoDbAdapter.findById(id, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(maybe).isEmpty();
    }

    @Test
    void mongoDbAdapterTestDeleteNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.deleteById(save.getId(), null, COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterTestDeleteBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.deleteById(save.getId(), "", COLLECTION_NAME);
        });
    }

    @Test
    void mongoDbAdapterTestDeleteNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.deleteById(save.getId(), DATABASE_NAME, null);
        });
    }

    @Test
    void mongoDbAdapterTestDeleteBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.deleteById(save.getId(), DATABASE_NAME, "");
        });
    }

    @Test
    void mongoDbAdapterAddIdToFieldNullId_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(null, testId(4), "idList", DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToField_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.addIdToField(save.getId(), testId(9), "idList", DATABASE_NAME, COLLECTION_NAME, "jbpmId");

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc.getIdList()).contains(testId(9)));
    }

    @Test
    void mongoDbAdapterAddIdToFieldNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), "idList", null, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToFieldBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), "idList", "", COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToFieldNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), "idList", DATABASE_NAME, null, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToFieldBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), "idList", DATABASE_NAME, "", "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToFieldBlankNullFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), null, DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterAddIdToFieldBlankFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addIdToField(save.getId(), testId(4), "", DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterTestRemoveIdFromFieldNullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(null, testId(4), "idList", DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterTestRemoveIdFromField_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "idList", DATABASE_NAME, COLLECTION_NAME, "jbpmId");

        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc.getIdList()).doesNotContain(save.getId()));
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "idList", null, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "idList", "", COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "idList", DATABASE_NAME, null, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "idList", DATABASE_NAME, "", "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldBlankNullFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), null, DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldBlankFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(save.getId(), testId(2), "", DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterRemoveIdFromFieldNullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeIdFromField(null, testId(2), "idList", DATABASE_NAME, COLLECTION_NAME, "jbpmId")
        );
    }

    @Test
    void mongoDbAdapterTestReplaceFieldValue_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));
        doc.setCustomId(testId(6));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.replaceFieldValue(save.getId(), "customId", testId(6), testId(7), DATABASE_NAME, COLLECTION_NAME, "currentUser");
        mongoDbAdapter.findById(save.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(foundDoc -> assertThat(foundDoc.getCustomId()).isEqualTo(testId(7)));

    }

    @Test
    void mongoDbAdapterReplaceFieldValueNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", testId(2), testId(3), null, COLLECTION_NAME, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterReplaceFieldValueBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", testId(2), testId(3), "", COLLECTION_NAME, "currentUser")
        );

    }

    @Test
    void mongoDbAdapterReplaceFieldValueNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", testId(2), testId(3), DATABASE_NAME, null, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterReplaceFieldValueBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", testId(2), testId(3), DATABASE_NAME, "", "currentUser")
        );
    }

    @Test
    void mongoDbAdapterReplaceFieldValueBlankNullFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), null, testId(2), testId(3), DATABASE_NAME, COLLECTION_NAME, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterReplaceFieldValueBlankFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "", testId(2), testId(3), DATABASE_NAME, COLLECTION_NAME, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterTestReplaceFieldValueNullId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.replaceFieldValue(null, "customId", testId(6), testId(7), DATABASE_NAME, COLLECTION_NAME, "currentUser");
        });
    }

    @Test
    void mongoDbAdapterTestReplaceFieldValueNullOldValue_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", null, testId(3), DATABASE_NAME, COLLECTION_NAME, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterTestReplaceFieldValueNullNewValue_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(1), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.replaceFieldValue(save.getId(), "idList", testId(2), null, DATABASE_NAME, COLLECTION_NAME, "currentUser")
        );
    }

    @Test
    void mongoDbAdapterTestFindAllIdsByChildId_shouldReturnOk() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(7), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument doc2 = new TestDocument();
        doc2.setJbpmId(1L);
        doc2.setName("Test Task");
        doc2.setSubject("Test Subject");
        doc2.setDescription("This is a test task");
        doc2.setStatus("New");
        doc2.setPriority(1);
        doc2.setSkippable(false);
        doc2.setActualOwner("testUser");
        doc2.setActivationTime(Date.from(Instant.now()));
        doc2.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc2.setProcessInstanceId(100L);
        doc2.setProcessId("process-123");
        doc2.setContainerId("container-456");
        doc2.setParentId("parent-789");
        doc2.setCorrelationKey("correlation-key-001");
        doc2.setProcessType(1L);
        doc2.setIdList(Arrays.asList(testId(7), testId(2)));

        doc2.setCreationDate(Date.from(Instant.now()));
        doc2.setCreationUser("testUser");

        TestDocument doc3 = new TestDocument();
        doc3.setJbpmId(1L);
        doc3.setName("Test Task");
        doc3.setSubject("Test Subject");
        doc3.setDescription("This is a test task");
        doc3.setStatus("New");
        doc3.setPriority(1);
        doc3.setSkippable(false);
        doc3.setActualOwner("testUser");
        doc3.setActivationTime(Date.from(Instant.now()));
        doc3.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc3.setProcessInstanceId(100L);
        doc3.setProcessId("process-123");
        doc3.setContainerId("container-456");
        doc3.setParentId("parent-789");
        doc3.setCorrelationKey("correlation-key-001");
        doc3.setProcessType(1L);
        doc3.setIdList(List.of(testId(2)));

        doc3.setCreationDate(Date.from(Instant.now()));
        doc3.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.save(doc2, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        mongoDbAdapter.save(doc3, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Optional<List<TestDocument>> foundDocs = mongoDbAdapter.findAllIdsByChildId(testId(7), "idList", DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(foundDocs).isPresent();
        assertThat(foundDocs.get()).hasSize(2);
        assertThat(foundDocs.get().get(0).getIdList()).contains(testId(7));
        assertThat(foundDocs.get().get(1).getIdList()).contains(testId(7));
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdNullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(testId(5), "idList", null, COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdBlankDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(testId(5), "idList", "", COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdNullCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(testId(5), "idList", DATABASE_NAME, null, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdBlankCollectionName_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(testId(5), "idList", DATABASE_NAME, "", TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdBlankNullFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(testId(5), null, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdBlankFieldname_shouldThrowIllegalArgumentException() {
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(100L);
        doc.setProcessId("process-123");
        doc.setContainerId("container-456");
        doc.setParentId("parent-789");
        doc.setCorrelationKey("correlation-key-001");
        doc.setProcessType(1L);
        doc.setIdList(Arrays.asList(testId(0), testId(5), testId(2)));

        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument save = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(save).isNotNull();
        assertThat(save.getId()).isNotNull();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.findAllIdsByChildId(testId(5), "", DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildIdNullChildId_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            mongoDbAdapter.findAllIdsByChildId(null, "idList", DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        });
    }

    @Test
    void findById_excludesDeleted() {
        TestDocument d = new TestDocument();
        d.setName("to delete");
        d.setCreationDate(Date.from(Instant.now()));
        d.setCreationUser("u");

        // save → present
        d = mongoDbAdapter.save(d, DATABASE_NAME, COLLECTION_NAME);
        assertThat(mongoDbAdapter.findById(d.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)).isPresent();

        // delete → cancellationDate set, findById should hide
        mongoDbAdapter.logicalDelete(d.getId(), DATABASE_NAME, COLLECTION_NAME, "u2");
        Optional<TestDocument> post = mongoDbAdapter.findById(d.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(post).isEmpty();

        // direct raw fetch via a special method if needed to check cancellationDate:
        Optional<TestDocument> raw = mongoDbAdapter.findById(d.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(raw).isEmpty();

    }

    @Test
    void findAll_excludesDeleted() {
        TestDocument a = new TestDocument();
        a.setName("a"); a.setCreationDate(Date.from(Instant.now())); a.setCreationUser("u");
        TestDocument b = new TestDocument();
        b.setName("b"); b.setCreationDate(Date.from(Instant.now())); b.setCreationUser("u");
        a = mongoDbAdapter.save(a, DATABASE_NAME, COLLECTION_NAME);
        b = mongoDbAdapter.save(b, DATABASE_NAME, COLLECTION_NAME);

        // delete one
        mongoDbAdapter.logicalDelete(a.getId(), DATABASE_NAME, COLLECTION_NAME, "u2");

        // raw findAll should exclude a
        var all = mongoDbAdapter.findAll(DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(all).extracting(TestDocument::getId).doesNotContain(a.getId());
        assertThat(all).extracting(TestDocument::getId).contains(b.getId());
    }
    @Test
    void invalidLogicalDeleteArgs_shouldThrow() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.logicalDelete(null, DATABASE_NAME, COLLECTION_NAME, "u")
        );
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.logicalDelete(new ObjectId(), null, COLLECTION_NAME, "u")
        );
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.logicalDelete(new ObjectId(), "", COLLECTION_NAME, "u")
        );
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.logicalDelete(new ObjectId(), DATABASE_NAME, null, "u")
        );
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.logicalDelete(new ObjectId(), DATABASE_NAME, "", "u")
        );
    }

    @Test
    void mongoDbAdapterUpsert_onLogicallyDeletedDocument_shouldThrowIllegalStateException() {
        // 1) Creo e salvo un documento “normale”
        TestDocument doc = new TestDocument();
        doc.setJbpmId(1L);
        doc.setName("Test Task");
        doc.setSubject("Test Subject");
        doc.setDescription("This is a test task");
        // ... popolo gli altri campi obbligatori ...
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) Lo cancelliamo logicamente
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "testUser");

        // 3) Prepariamo una “modifica” su quel documento
        saved.setDescription("Trying to resurrect");
        // (endDate è già diverso da null)

        // 4) Il tentativo di upsert deve fallire
        Assertions.assertThrows(
                BusinessRuleViolationException.class,
                () -> mongoDbAdapter.upsert(saved, DATABASE_NAME, COLLECTION_NAME),
                "Non deve essere possibile upsertare un documento già cancellato logicamente"
        );
    }

    @Test
    void mongoDbAdapterUpdate_onLogicallyDeletedDocument_shouldNotMatchOrModify() {
        // 1) preparo un TestDocument e lo salvo
        TestDocument doc = new TestDocument();
        doc.setJbpmId(123L);
        doc.setName("LogicalDeleteTest");
        doc.setSubject("Subject");
        doc.setDescription("Original description");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("testUser");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(200L);
        doc.setProcessId("process-X");
        doc.setContainerId("container-Y");
        doc.setParentId("parent-Z");
        doc.setCorrelationKey("corr-key");
        doc.setProcessType(1L);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("testUser");

        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) cancello logicamente il documento
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "deleterUser");

        // 3) modifico in memoria una property e provo a fare update()
        saved.setDescription("Attempted update after logical delete");
        UpdateResult result = mongoDbAdapter.update(saved, DATABASE_NAME, COLLECTION_NAME);

        // 4) verifico che non abbia trovato (matched) né modificato (modified) alcun documento
        assertThat(result.getMatchedCount()).isZero();
        assertThat(result.getModifiedCount()).isZero();

        // 5) confermo che il documento non viene ricercato
        Optional<TestDocument> reloaded = mongoDbAdapter.findById(saved.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(reloaded).isEmpty();
    }

    @Test
    void mongoDbAdapterFindByFieldEqualsTo_onLogicallyDeletedDocument_shouldReturnEmpty() {
        // 1) Creo e salvo un documento con name = "LogDeleteTest"
        TestDocument doc = new TestDocument();
        doc.setJbpmId(42L);
        doc.setName("LogDeleteTest");
        doc.setSubject("Subj");
        doc.setDescription("Descr");
        doc.setStatus("New");
        doc.setPriority(1);
        doc.setSkippable(false);
        doc.setActualOwner("userA");
        doc.setActivationTime(Date.from(Instant.now()));
        doc.setExpirationTime(Date.from(Instant.now().plusSeconds(3600)));
        doc.setProcessInstanceId(500L);
        doc.setProcessId("proc-A");
        doc.setContainerId("cont-B");
        doc.setParentId("parent-C");
        doc.setCorrelationKey("key-123");
        doc.setProcessType(1L);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("userA");

        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) Confermo che prima della cancellazione logica lo trovo per name
        Optional<TestDocument> foundBefore = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "name", "LogDeleteTest", DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(foundBefore).isPresent();

        // 3) Cancello logicamente il documento
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "deleterUser");

        // 4) Provo a cercarlo di nuovo per lo stesso campo => deve tornare vuoto
        Optional<TestDocument> foundAfter = mongoDbAdapter.findDocumentByFieldEqualsTo(
                "name", "LogDeleteTest", DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(foundAfter).isEmpty();
    }

    @Test
    void mongoDbAdapterPhysicalDelete_onLogicallyDeletedDocument_shouldReturnFalse() {
        // 1) Creo e salvo un documento
        TestDocument doc = new TestDocument();
        doc.setName("LogicalDeleteThenPhysicalTest");
        doc.setJbpmId(456L);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("tester");
        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        ObjectId id = saved.getId();

        // 2) Cancello logicamente
        mongoDbAdapter.logicalDelete(id, DATABASE_NAME, COLLECTION_NAME, "deleter");

        // 3) Provo a cancellare fisicamente: non deve rimuovere nulla
        boolean deleted = mongoDbAdapter.deleteById(id, DATABASE_NAME, COLLECTION_NAME);

        // 4) Mi aspetto false
        assertThat(deleted).isFalse();

        // 5) Verifico che resti in collezione se interrogo senza filtro endDate
        Optional<TestDocument> byId = mongoDbAdapter.findById(id, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(byId).isEmpty();
    }

    @Test
    void mongoDbAdapterAddIdToField_onLogicallyDeleted_shouldNotModify() {
        // 1) Creo e salvo un documento con un array idList iniziale
        TestDocument doc = new TestDocument();
        doc.setJbpmId(123L);
        doc.setName("LogicalDeleteTest");
        doc.setIdList(new ArrayList<>()); // parte vuoto
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("tester");
        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) Cancello logicamente il documento
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");

        // 3) Tento di aggiungere un nuovo ObjectId al campo idList
        ObjectId newId = testId(42);
        UpdateResult result = mongoDbAdapter.addIdToField(
                saved.getId(),
                newId,
                "idList",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );

        // 4) Verifico che non sia stata effettuata alcuna modifica
        assertThat(result.wasAcknowledged()).isTrue();
        assertThat(result.getModifiedCount()).isZero();

        // 5) Controllo in mongo che il documento non abbia l'id aggiunto
        Optional<TestDocument> reloaded = mongoDbAdapter.findById(
                saved.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class
        );
        assertThat(reloaded).isEmpty();
    }

    @Test
    void mongoDbAdapterRemoveIdFromField_onLogicallyDeleted_shouldNotModify() {
        // 1) Creo e salvo un documento con un array idList contenente un valore
        TestDocument doc = new TestDocument();
        doc.setJbpmId(456L);
        doc.setName("LogicalDeleteRemoveTest");
        ObjectId childId = testId(99);
        doc.setIdList(new ArrayList<>(List.of(childId)));
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("tester");
        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) Cancello logicamente il documento
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");

        // 3) Tenta di rimuovere childId da idList
        UpdateResult result = mongoDbAdapter.removeIdFromField(
                saved.getId(),
                childId,
                "idList",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );

        // 4) Verifica che non sia stata effettuata alcuna modifica
        assertThat(result.wasAcknowledged()).isTrue();
        assertThat(result.getModifiedCount()).isZero();

        // 5) Ricarica il documento e controlla che idList sia rimasto invariato
        Optional<TestDocument> reloaded = mongoDbAdapter.findById(
                saved.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class
        );
        assertThat(reloaded).isEmpty();
    }

    @Test
    void mongoDbAdapterReplaceFieldValue_onLogicallyDeleted_shouldNotModify() {
        // 1) Preparo un documento con un campo customId
        ObjectId oldId = testId(21);
        ObjectId newId = testId(22);
        TestDocument doc = new TestDocument();
        doc.setJbpmId(999L);
        doc.setName("LogicalDeleteReplaceTest");
        doc.setCustomId(oldId);
        doc.setCreationDate(Date.from(Instant.now()));
        doc.setCreationUser("tester");
        // salvare il documento
        TestDocument saved = mongoDbAdapter.save(doc, DATABASE_NAME, COLLECTION_NAME);
        assertThat(saved.getId()).isNotNull();

        // 2) Cancello logicamente il documento
        mongoDbAdapter.logicalDelete(saved.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");

        // 3) Provo a sostituire oldId con newId sul documento logicamente cancellato
        UpdateResult result = mongoDbAdapter.replaceFieldValue(
                saved.getId(),
                "customId",
                oldId,
                newId,
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );

        // 4) Controllo che non sia avvenuta alcuna modifica
        assertThat(result.wasAcknowledged()).isTrue();
        assertThat(result.getModifiedCount()).isZero();

        // 5) Ricarico il documento e verifico che customId sia rimasto invariato
        Optional<TestDocument> reloaded = mongoDbAdapter.findById(
                saved.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class
        );
        assertThat(reloaded).isEmpty();
    }

    @Test
    void mongoDbAdapterFindAllIdsByChildId_onLogicallyDeleted_shouldNotReturnDeleted() {
        // id del child da cercare
        ObjectId childId = testId(42);

        // 1) Creo tre documenti che contengono childId nella lista
        TestDocument doc1 = new TestDocument();
        doc1.setName("Doc1");
        doc1.setIdList(Arrays.asList(childId, testId(1)));
        doc1.setCreationDate(Date.from(Instant.now()));
        doc1.setCreationUser("tester");
        TestDocument saved1 = mongoDbAdapter.save(doc1, DATABASE_NAME, COLLECTION_NAME);

        TestDocument doc2 = new TestDocument();
        doc2.setName("Doc2");
        doc2.setIdList(Arrays.asList(childId, testId(2)));
        doc2.setCreationDate(Date.from(Instant.now()));
        doc2.setCreationUser("tester");
        TestDocument saved2 = mongoDbAdapter.save(doc2, DATABASE_NAME, COLLECTION_NAME);

        TestDocument doc3 = new TestDocument();
        doc3.setName("Doc3");
        doc3.setIdList(Arrays.asList(childId, testId(3)));
        doc3.setCreationDate(Date.from(Instant.now()));
        doc3.setCreationUser("tester");
        TestDocument saved3 = mongoDbAdapter.save(doc3, DATABASE_NAME, COLLECTION_NAME);

        // 2) Logicamente cancello il secondo documento
        mongoDbAdapter.logicalDelete(saved2.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");

        // 3) Eseguo la ricerca per childId
        Optional<List<TestDocument>> result = mongoDbAdapter.findAllIdsByChildId(
                childId,
                "idList",
                DATABASE_NAME,
                COLLECTION_NAME,
                TestDocument.class
        );

        // 4) Verifico che il documento cancellato logicamente non sia restituito
        assertThat(result).isPresent();
        List<TestDocument> found = result.get();
        assertThat(found).hasSize(2);
        assertThat(found)
                .extracting(TestDocument::getId)
                .doesNotContain(saved2.getId())
                .containsExactlyInAnyOrder(saved1.getId(), saved3.getId());
    }

    @Test
    void mongoDbAdapterAddDocumentToField_shouldAddChildEmbeddedOnce() {
        // 1) Creo documento root vuoto
        TestDocument root = new TestDocument();
        root.setName("root");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>());
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        ObjectId childId = new ObjectId();
        // 2) Creo embedded
        TestDocument child = new TestDocument();
        child.setId(childId);
        child.setName("child-1");
        child.setCreationDate(Date.from(Instant.now()));
        child.setCreationUser("tester");

        // 3) addDocumentToField
        UpdateResult res = mongoDbAdapter.addChildDocumentToList(
                root.getId(),
                child,
                TestDocument.class,
                "childDocs",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );
        assertThat(res.wasAcknowledged()).isTrue();
        assertThat(res.getModifiedCount()).isEqualTo(1);

        // 4) Verifica presenza
        mongoDbAdapter.findById(root.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(found -> {
                    assertThat(found.getChildDocs()).hasSize(1);
                    assertThat(found.getChildDocs().get(0).getName()).isEqualTo("child-1");
                    assertThat(found.getChildDocs().get(0).getId()).isEqualTo(childId);
                });
    }

    @Test
    void mongoDbAdapterAddDocumentToField_shouldAddSimpleChildEmbeddedOnce() {
        // 1) Creo documento root vuoto
        TestDocument root = new TestDocument();
        root.setName("root");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>());
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        // 2) Creo embedded
        ObjectId child = new ObjectId();


        // 3) addDocumentToField
        UpdateResult res = mongoDbAdapter.addChildDocumentToList(
                root.getId(),
                child,
                TestDocument.class,
                "flatList",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );
        assertThat(res.wasAcknowledged()).isTrue();
        assertThat(res.getModifiedCount()).isEqualTo(1);

        // 4) Verifica presenza
        mongoDbAdapter.findById(root.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(found -> {
                    assertThat(found.getFlatList()).hasSize(1);
                    assertThat(found.getFlatList().get(0)).isEqualTo(child);
                });
    }

    @Test
    void mongoDbAdapterAddDocumentToField_shouldAddTwoSimpleChildEmbeddedOnce() {
        // 1) Creo documento root vuoto
        TestDocument root = new TestDocument();
        root.setName("root");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>());
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        // 2) Creo embedded
        ObjectId child = new ObjectId();
        ObjectId child2 = new ObjectId();


        // 3) addDocumentToField
        UpdateResult res = mongoDbAdapter.addChildDocumentToList(
                root.getId(),
                child,
                TestDocument.class,
                "flatList",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );
        assertThat(res.wasAcknowledged()).isTrue();
        assertThat(res.getModifiedCount()).isEqualTo(1);

        // 3) addDocumentToField
        res = mongoDbAdapter.addChildDocumentToList(
                root.getId(),
                child2,
                TestDocument.class,
                "flatList",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );
        assertThat(res.wasAcknowledged()).isTrue();
        assertThat(res.getModifiedCount()).isEqualTo(1);

        // 4) Verifica presenza
        Optional<TestDocument> byId = mongoDbAdapter.findById(root.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        byId.ifPresent(found -> {
                    assertThat(found.getFlatList()).hasSize(2);
                });

    }

    @Test
    void mongoDbAdapterAddChildDocumentToList_shouldAddTwoChildEmbeddedOnce() {
        TestDocument root = new TestDocument();
        root.setName("dupRoot");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>());
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        final ObjectId rootId = root.getId();
        TestDocument child = new TestDocument();
        child.setId(new ObjectId());
        child.setName("dupChild");
        child.setCreationDate(Date.from(Instant.now()));
        child.setCreationUser("tester");

        TestDocument child2 = new TestDocument();
        child2.setId(new ObjectId());
        child2.setName("dupChild");
        child2.setCreationDate(Date.from(Instant.now()));
        child2.setCreationUser("tester");

        // primo inserimento
        UpdateResult updateResult = mongoDbAdapter.addChildDocumentToList(root.getId(),
                child,
                TestDocument.class,
                "childDocs",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester");

        assertThat(updateResult.wasAcknowledged()).isTrue();
        assertThat(updateResult.getModifiedCount()).isEqualTo(1);

        // 3) addDocumentToField
        updateResult = mongoDbAdapter.addChildDocumentToList(
                root.getId(),
                child2,
                TestDocument.class,
                "childDocs",
                DATABASE_NAME,
                COLLECTION_NAME,
                "tester"
        );
        assertThat(updateResult.wasAcknowledged()).isTrue();
        assertThat(updateResult.getModifiedCount()).isEqualTo(1);

        // 4) Verifica presenza
        Optional<TestDocument> byId = mongoDbAdapter.findById(root.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        byId.ifPresent(found -> {
            assertThat(found.getChildDocs()).hasSize(2);
        });
    }

    @Test
    void mongoDbAdapterRemoveDocumentFromField_shouldRemoveChildEmbedded() {
        // root con un child
        TestDocument child = new TestDocument();
        child.setId(new ObjectId());
        child.setName("toRemove");
        child.setCreationDate(Date.from(Instant.now()));
        child.setCreationUser("tester");

        TestDocument root = new TestDocument();
        root.setName("rootRemove");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>(List.of(child)));
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        // rimuovo
        UpdateResult res = mongoDbAdapter.removeChildDocumentFromList(
                root.getId(),
                child.getId(),          // usa l'_id del child
                "childDocs",
                DATABASE_NAME,
                COLLECTION_NAME,
                TestDocument.class,
                "tester"
        );

        assertThat(res.wasAcknowledged()).isTrue();
        assertThat(res.getModifiedCount()).isEqualTo(1);

        mongoDbAdapter.findById(root.getId(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
                .ifPresent(found -> assertThat(found.getChildDocs()).isEmpty());
    }

    @Test
    void mongoDbAdapterRemoveChildDocumentFromList_nonExistingChild_shouldThrowResourceNotFoundBusinessException() {
        TestDocument root = new TestDocument();
        final ObjectId rootId = new ObjectId();
        root.setId(rootId);
        root.setName("rootNoOp");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>());
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        // 4) Il tentativo di upsert deve fallire
        Assertions.assertThrows(
                ResourceNotFoundBusinessException.class,
                () -> {
                    mongoDbAdapter.removeChildDocumentFromList(
                            rootId,
                            testId(777),          // childId assente
                            "childDocs",
                            DATABASE_NAME,
                            COLLECTION_NAME,
                            TestDocument.class,
                            "tester"
                    );
                }
        );
    }

    @Test
    void mongoDbAdapterAddChildDocumentToList_nullEmbedded_shouldThrowIllegalArgumentException() {
        TestDocument root = new TestDocument();
        final ObjectId rootId = new ObjectId();
        root.setId(rootId);
        root.setName("rootErr");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addChildDocumentToList(rootId,
                        null,
                        TestDocument.class,
                        "childDocs",
                        DATABASE_NAME,
                        COLLECTION_NAME,
                        "tester"
                ));
    }

    @Test
    void mongoDbAdapterAddChildDocumentToList_nullDatabaseName_shouldThrowIllegalArgumentException() {
        TestDocument child = new TestDocument();
        child.setId(new ObjectId());
        child.setName("toRemove");
        child.setCreationDate(Date.from(Instant.now()));
        child.setCreationUser("tester");

        TestDocument root = new TestDocument();
        final ObjectId rootId = new ObjectId();
        root.setName("rootRemove");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>(List.of(child)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addChildDocumentToList(rootId,
                        child,
                        TestDocument.class,
                        "childDocs",
                        null,
                        COLLECTION_NAME,
                        "tester"
                ));
    }

    @Test
    void mongoDbAdapterAddChildDocumentToField_invalidListName_shouldThrowIllegalArgumentException() {
        TestDocument child = new TestDocument();
        child.setId(new ObjectId());
        child.setName("toRemove");
        child.setCreationDate(Date.from(Instant.now()));
        child.setCreationUser("tester");

        TestDocument root = new TestDocument();
        final ObjectId rootId = new ObjectId();
        root.setName("rootRemove");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root.setChildDocs(new ArrayList<>(List.of(child)));

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.addChildDocumentToList(rootId,
                        child,
                        TestDocument.class,
                        "testcampofinto",
                        DATABASE_NAME,
                        COLLECTION_NAME,
                        "tester"
                ));
    }

    @Test
    void mongoDbAdapterRemoveChildDocumentFromList_nullChildId_shouldThrow() {
        TestDocument root = new TestDocument();
        final ObjectId rootId = new ObjectId();
        root.setId(rootId);
        root.setName("rootErr4");
        root.setCreationDate(Date.from(Instant.now()));
        root.setCreationUser("tester");
        root = mongoDbAdapter.save(root, DATABASE_NAME, COLLECTION_NAME);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeChildDocumentFromList(
                        rootId,                 // ok
                        null,                   // childId mancante
                        "childDocs",
                        DATABASE_NAME,
                        COLLECTION_NAME,
                        TestDocument.class,
                        "tester"
                ));
    }

    @Test
    void mongoDbAdapterRemoveChildDocumentFromList_nullCollection_shouldThrow() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.removeChildDocumentFromList(
                        new ObjectId(),
                        testId(123),
                        "childDocs",
                        DATABASE_NAME,
                        null,                 // collectionName mancante
                        TestDocument.class,
                        "tester"
                ));
    }

    @Test
    void mongoDbAdapterFindByIds_shouldReturnOk() {

        List<ObjectId> ids = new ArrayList<>();

        TestDocument document = new TestDocument();
        document.setId(new ObjectId());
        document.setName("firstName");
        document.setCreationDate(Date.from(Instant.now()));
        document.setCreationUser("tester");
        TestDocument save = mongoDbAdapter.save(document, DATABASE_NAME, COLLECTION_NAME);
        ids.add(save.getId());

        document = new TestDocument();
        document.setName("secondName");
        document.setCreationDate(Date.from(Instant.now()));
        document.setCreationUser("tester");
        save = mongoDbAdapter.save(document, DATABASE_NAME, COLLECTION_NAME);
        ids.add(save.getId());

        document = new TestDocument();
        document.setName("thirdName");
        document.setCreationDate(Date.from(Instant.now()));
        document.setCreationUser("tester");
        save = mongoDbAdapter.save(document, DATABASE_NAME, COLLECTION_NAME);
        ids.add(save.getId());

        List<TestDocument> res = mongoDbAdapter.findByIds(ids, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(3);
    }

    @Test
    void mongoDbAdapterFindByIds_nullIds_shouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
            mongoDbAdapter.findByIds(null, DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void mongoDbAdapterFindByIds_emptyIds_shouldReturnEmptyList() {
        List<TestDocument> res = mongoDbAdapter.findByIds(new ArrayList<>(), DATABASE_NAME, COLLECTION_NAME, TestDocument.class);
        assertThat(res).isEmpty();
    }

    @Test
    void mongoDbAdapterFindByIds_nullDatabaseName_shouldThrowIllegalArgumentException() {
        List<ObjectId> ids = new ArrayList<>();
        ids.add(new ObjectId());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            mongoDbAdapter.findByIds(ids, null, COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void mongoDbAdapterFindByIds_blankDatabaseName_shouldThrowIllegalArgumentException() {
        List<ObjectId> ids = new ArrayList<>();
        ids.add(new ObjectId());

        Assertions.assertThrows(IllegalArgumentException.class, () ->
            mongoDbAdapter.findByIds(ids, "", COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void searchByCriteria_AND_shouldReturnExpectedDocs() {
        createAndSave("A-task", "NEW", 1);
        createAndSave("B-task", "NEW", 2);
        createAndSave("C-task", "DONE", 3);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("status",   SearchOperationType.EQ,  SearchLogicalCondition.AND, "NEW"),
                new SearchFilter("priority", SearchOperationType.GTE, SearchLogicalCondition.AND, 2)
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(1)
                .first().extracting(TestDocument::getName).isEqualTo("B-task");
    }

    @Test
    void searchByCriteria_OR_shouldReturnUnion() {
        createAndSave("A", "NEW", 1);
        createAndSave("B", "IN_PROGRESS", 2);
        createAndSave("C", "DONE", 3);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("status", SearchOperationType.EQ, SearchLogicalCondition.AND, "NEW"),
                new SearchFilter("status", SearchOperationType.EQ, SearchLogicalCondition.OR,  "DONE")
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).extracting(TestDocument::getStatus)
                .containsExactlyInAnyOrder("NEW", "DONE");
    }

    @Test
    void searchByCriteria_containsAndSortAsc_shouldWork() {
        createAndSave("alpha-task",  "NEW", 3);
        createAndSave("beta",        "NEW", 1);
        createAndSave("gamma-task",  "NEW", 2);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("name", SearchOperationType.CONTAINS, SearchLogicalCondition.AND, "task")
        ));
        sc.setSortOrder(new SearchSortOrder("priority", SearchSortDirection.ASC));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(2);
        assertThat(res.get(0).getPriority()).isLessThan(res.get(1).getPriority()); // ASC
    }

    @Test
    void searchByCriteria_inOperator_shouldReturnSubset() {
        TestDocument a = createAndSave("alpha", "S1", 1);
        createAndSave("beta",  "S2", 2);
        TestDocument g = createAndSave("gamma", "S3", 3);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("name",
                        SearchOperationType.IN,
                        SearchLogicalCondition.AND,
                        List.of("alpha", "gamma"))
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).extracting(TestDocument::getId)
                .containsExactlyInAnyOrder(a.getId(), g.getId());
    }

    @Test
    void searchByCriteria_excludesLogicallyDeletedDocs() {
        TestDocument kept  = createAndSave("keepMe",   "ACTIVE", 1);
        TestDocument toDel = createAndSave("delMe",    "ACTIVE", 1);

        mongoDbAdapter.logicalDelete(toDel.getId(), DATABASE_NAME, COLLECTION_NAME, "tester");

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("status", SearchOperationType.EQ, SearchLogicalCondition.AND, "ACTIVE")
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).extracting(TestDocument::getId)
                .containsExactly(kept.getId())
                .doesNotContain(toDel.getId());
    }

    @Test
    void searchByCriteria_nullCriteria_shouldThrow() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.searchByCriteria(null, DATABASE_NAME, COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void searchByCriteria_nullDatabaseName_shouldThrow() {
        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(Collections.emptyList());
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.searchByCriteria(sc, null, COLLECTION_NAME, TestDocument.class)
        );
    }

    @Test
    void searchByCriteria_blankCollectionName_shouldThrow() {
        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(Collections.emptyList());
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                mongoDbAdapter.searchByCriteria(sc, DATABASE_NAME, "", TestDocument.class)
        );
    }

    @Test
    void searchByCriteria_NIN_shouldExcludeSpecifiedValues() {
        createAndSave("doc-S1", "S1", 1);
        createAndSave("doc-S2", "S2", 2);
        createAndSave("doc-S3", "S3", 3);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("status",
                        SearchOperationType.NIN,
                        SearchLogicalCondition.AND,
                        List.of("S1", "S3"))
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(1)
                .first().extracting(TestDocument::getStatus).isEqualTo("S2");
    }

    @Test
    void searchByCriteria_NE_shouldReturnDocsWhereFieldIsDifferent() {
        createAndSave("okDoc",   "OK", 1);
        createAndSave("koDoc",   "KO", 1);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("status",
                        SearchOperationType.NE,
                        SearchLogicalCondition.AND,
                        "OK")
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(1)
                .first().extracting(TestDocument::getStatus).isEqualTo("KO");
    }

    @Test
    void searchByCriteria_contains_caseInsensitive_shouldMatch() {
        createAndSave("Alpha-TASK",  "NEW", 1);   // maiuscolo
        createAndSave("Beta",        "NEW", 2);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("name",
                        SearchOperationType.CONTAINS,
                        SearchLogicalCondition.AND,
                        "task")                // minuscolo
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).hasSize(1)
                .first().extracting(TestDocument::getName).isEqualTo("Alpha-TASK");
    }

    @Test
    void searchByCriteria_contains_noMatch_shouldReturnEmptyList() {
        createAndSave("FirstDoc",  "NEW", 1);
        createAndSave("SecondDoc", "NEW", 2);

        SearchCriteria sc = new SearchCriteria();
        sc.setFilters(List.of(
                new SearchFilter("name",
                        SearchOperationType.CONTAINS,
                        SearchLogicalCondition.AND,
                        "NotPresent")
        ));

        List<TestDocument> res = mongoDbAdapter.searchByCriteria(
                sc, DATABASE_NAME, COLLECTION_NAME, TestDocument.class);

        assertThat(res).isEmpty();
    }

}
