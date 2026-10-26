package it.csa.sinergia.engine.infrastructure.persistence;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import it.csa.sinergia.engine.domain.exception.BaseSinergiaBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantMongoDatabaseFactory;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Mongo reale (processo mongod temporaneo), nessun accesso ai database dell'applicazione. */
@EnabledIfEnvironmentVariable(named = "LOOKUP_TEST_MONGOD", matches = ".+")
class BpmnProcessMongoAdapterTest {
    static final String DB = "tenant_a";
    static final String BPMN = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
            + "<bpmn2:process id='p'/></bpmn2:definitions>";

    @TempDir Path temp;
    Process database;
    MongoClient client;
    BpmnProcessMongoAdapter repo;

    @BeforeEach
    void setup() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        database = new ProcessBuilder(System.getenv("LOOKUP_TEST_MONGOD"), "--dbpath", temp.toString(),
                "--bind_ip", "127.0.0.1", "--port", String.valueOf(port), "--quiet")
                .redirectErrorStream(true).redirectOutput(temp.resolve("mongo.log").toFile()).start();
        client = MongoClients.create("mongodb://127.0.0.1:" + port + "/?serverSelectionTimeoutMS=10000");
        client.getDatabase("admin").runCommand(new Document("ping", 1));
        repo = new BpmnProcessMongoAdapter(new MongoTemplate(new TenantMongoDatabaseFactory(client, "default_db")));
    }

    @AfterEach
    void stop() throws InterruptedException {
        if (client != null) client.close();
        if (database != null) {
            database.destroy();
            database.waitFor(20, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    private static String code(Runnable r) {
        return assertThrows(BaseSinergiaBusinessException.class, r::run).getErrorCode();
    }

    @Test
    void oneDraftPerProcessAndValidKey() {
        repo.createDraft(DB, "sinergia.Approval", "Approval", BPMN, null, "admin");
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_DRAFT_ALREADY_EXISTS_ERROR_CODE,
                code(() -> repo.createDraft(DB, "sinergia.Approval", "Altra", BPMN, null, "admin")));
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_KEY_INVALID_ERROR_CODE,
                code(() -> repo.createDraft(DB, "../x", "x", BPMN, null, "admin")));
        repo.createDraft(DB, "sinergia.Other", "Other", BPMN, null, "admin");
    }

    @Test
    void saveDraftDetectsConcurrentEdit() {
        var draft = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        assertEquals(1, draft.getRevision());
        var saved = repo.saveDraft(DB, draft.getId(), 1, "P2", "<x/>", "<svg/>",
                List.of(new BpmnProcessVersion.Issue("ELEMENT_NOT_ALLOWED", "t1", Map.of("type", "serviceTask"))), "b");
        assertEquals(2, saved.getRevision());
        assertEquals("<x/>", saved.getBpmn());
        assertEquals("serviceTask", saved.getValidationIssues().get(0).params().get("type"));
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_DRAFT_REVISION_CONFLICT_ERROR_CODE,
                code(() -> repo.saveDraft(DB, draft.getId(), 1, null, "<y/>", null, null, "c")));
        assertEquals("<x/>", repo.findById(DB, draft.getId()).orElseThrow().getBpmn());
    }

    @Test
    void savingWithoutPreviewClearsThePreviousSvg() {
        var draft = repo.createDraft(DB, "preview", "Preview", BPMN, null, "a");
        var withImage = repo.saveDraft(DB, draft.getId(), 1, "Preview", BPMN, "<svg/>", null, "a");
        assertEquals("<svg/>", withImage.getSvg());
        repo.saveDraft(DB, draft.getId(), 2, "Preview", BPMN, null, null, "a");
        assertNull(repo.findById(DB, draft.getId()).orElseThrow().getSvg());
    }

    @Test
    void publicationRevalidatesLegacyDraftAndDoesNotConsumeVersionWhenBlocked() {
        String unsupported = "<bpmn2:definitions xmlns:bpmn2='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                + "<bpmn2:process id='p'><bpmn2:serviceTask id='legacy-service'/></bpmn2:process>"
                + "</bpmn2:definitions>";
        var draft = repo.createDraft(DB, "p", "P", unsupported, null, "admin");

        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_UNSUPPORTED_ELEMENTS_ERROR_CODE,
                code(() -> repo.claimForPublication(DB, draft.getId(), "admin")));
        var blocked = repo.findById(DB, draft.getId()).orElseThrow();
        assertEquals(Status.DRAFT, blocked.getStatus());
        assertNull(blocked.getVersion());
        assertEquals("UNSUPPORTED_ELEMENT", blocked.getValidationIssues().get(0).code());
        assertEquals("legacy-service", blocked.getValidationIssues().get(0).elementId());

        var saved = repo.saveDraft(DB, draft.getId(), 1, "P", BPMN, null, List.of(), "admin");
        assertTrue(saved.getValidationIssues().isEmpty());
        assertEquals(1, repo.claimForPublication(DB, draft.getId(), "admin").getVersion(),
                "un tentativo bloccato non consuma un numero di versione");
    }

    @Test
    void versionsAreSequentialAndFailedNumberIsNeverReused() {
        var d1 = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        var c1 = repo.claimForPublication(DB, d1.getId(), "a");
        assertEquals(Status.PUBLISHING, c1.getStatus());
        assertEquals(1, c1.getVersion());
        // In pubblicazione la bozza non è più modificabile, ma se ne può aprire un'altra.
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE,
                code(() -> repo.saveDraft(DB, d1.getId(), 1, null, "<z/>", null, null, "a")));
        var failed = repo.markFailed(DB, d1.getId(), "CONTAINER_NOT_STARTED", "timeout", "a");
        assertEquals(Status.FAILED, failed.getStatus());
        assertEquals(1, failed.getVersion());

        var d2 = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        assertEquals(2, repo.claimForPublication(DB, d2.getId(), "a").getVersion());
        var published = repo.markPublished(DB, d2.getId(), "p_2", "a");
        assertEquals("p_2", published.getContainerId());
        assertNotNull(published.getPublishedDate());
        assertEquals(List.of(d2.getId()), repo.findByContainerId(DB, "p_2").stream()
                .map(BpmnProcessVersion::getId).toList());

        var d3 = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        var all = repo.findByProcessKey(DB, "p");
        assertEquals(List.of(d3.getId(), d2.getId(), d1.getId()), all.stream().map(BpmnProcessVersion::getId).toList());
        assertEquals(d2.getId(), repo.findLatestPublished(DB, "p").orElseThrow().getId());
        // Altro processo: numerazione indipendente.
        var other = repo.createDraft(DB, "q", "Q", BPMN, null, "a");
        assertEquals(1, repo.claimForPublication(DB, other.getId(), "a").getVersion());
    }

    @Test
    void transitionsOutOfOrderAreRejectedWithoutChanges() {
        var d = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE,
                code(() -> repo.markPublished(DB, d.getId(), "p_1", "a")));
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE,
                code(() -> repo.markFailed(DB, d.getId(), "X", null, "a")));
        repo.claimForPublication(DB, d.getId(), "a");
        repo.markPublished(DB, d.getId(), "p_1", "a");
        assertEquals(d.getId(), repo.findByContainerId(DB, "p_1").get(0).getId());
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE,
                code(() -> repo.claimForPublication(DB, d.getId(), "a")));
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE,
                code(() -> repo.markFailed(DB, d.getId(), "X", null, "a")));
        assertEquals(Status.PUBLISHED, repo.findById(DB, d.getId()).orElseThrow().getStatus());
        repo.markUnpublished(DB, d.getId(), "a");
        assertEquals(Status.UNPUBLISHED, repo.findByContainerId(DB, "p_1").get(0).getStatus());
        assertEquals(BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE,
                code(() -> repo.markFailed(DB, "000000000000000000000000", "X", null, "a")));
    }

    @Test
    void concurrentClaimsOfTheSameDraftHaveOneWinnerAndOneNumber() throws Exception {
        var d = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Callable<String> task = () -> {
                go.await();
                try {
                    return "ok:" + repo.claimForPublication(DB, d.getId(), "a").getVersion();
                } catch (BaseSinergiaBusinessException e) {
                    return e.getErrorCode();
                }
            };
            results.add(pool.submit(task));
        }
        go.countDown();
        List<String> outcomes = new ArrayList<>();
        for (var f : results) outcomes.add(f.get());
        pool.shutdown();
        assertEquals(1, outcomes.stream().filter(o -> o.startsWith("ok:")).count(), outcomes.toString());
        assertTrue(outcomes.contains("ok:1"));
        assertEquals(7, outcomes.stream().filter(BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE::equals).count());
        // Nessun numero sprecato: la prossima versione è la 2.
        repo.markPublished(DB, d.getId(), "p_1", "a");
        var next = repo.createDraft(DB, "p", "P", BPMN, null, "a");
        assertEquals(2, repo.claimForPublication(DB, next.getId(), "a").getVersion());
    }

    @Test
    void tenantsAreIsolated() {
        repo.createDraft("tenant_a", "p", "P", BPMN, null, "a");
        repo.createDraft("tenant_b", "p", "P", BPMN, null, "a");
        assertEquals(1, repo.findByProcessKey("tenant_a", "p").size());
        assertEquals(1, repo.findByProcessKey("tenant_b", "p").size());
        assertThrows(IllegalArgumentException.class, () -> repo.findByProcessKey("", "p"));
    }
}
