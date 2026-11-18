package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Regole di pubblicazione con KIE simulato: lo stato PUBLISHED dipende solo da verifiche reali. */
public class BpmnPublicationServiceTest {

    static final String TENANT = "tenant_a";
    static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\"><rect width=\"100\" height=\"50\"/></svg>";
    String bpmn;
    InMemoryRepository repo;
    FakeKie kie;

    @BeforeEach
    void setup() throws IOException {
        bpmn = new String(getClass().getResourceAsStream("/bpmn/approval-process.bpmn2").readAllBytes(), StandardCharsets.UTF_8);
        repo = new InMemoryRepository();
        kie = new FakeKie();
    }

    BpmnPublicationService service(Duration timeout) {
        return new BpmnPublicationService(repo, kie, timeout, Duration.ofMillis(10));
    }

    String draft() {
        var v = repo.createDraft(TENANT, "approval", "Approvazione", bpmn, List.of(), "admin");
        v.setSvg(SVG);
        return v.getId();
    }

    @Test
    void publishesOnlyAfterStartedContainerCatalogAndTestInstance() {
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(Status.PUBLISHED, v.getStatus());
        assertEquals("tenant_a.approval_1.0.1", v.getContainerId());
        assertEquals(List.of("install", "find", "create", "find", "process", "image", "start", "abort", "count"), kie.calls);
        assertEquals(Map.of("x", "", "sinergiaPublicationTest", true), kie.startedWith);
        assertTrue(kie.containers.containsKey(v.getContainerId()));
    }

    @Test
    void publishedKjarCarriesTheTechnicalGroupWhileTheDraftStaysUnchanged() throws IOException {
        String id = draft();
        String draftBefore = repo.byId.get(id).getBpmn();
        var v = new BpmnPublicationService(repo, kie, Duration.ofSeconds(5), Duration.ofMillis(10), "gruppo-tecnico")
                .publish(TENANT, id, "admin");
        assertEquals(Status.PUBLISHED, v.getStatus());
        String kjarBpmn = kjarBpmn(kie.lastKjar);
        assertTrue(kjarBpmn.contains(">gruppo-tecnico<"), kjarBpmn);
        assertEquals(draftBefore, repo.byId.get(id).getBpmn(), "la bozza non deve cambiare");
        assertFalse(draftBefore.contains("gruppo-tecnico"));
        // Senza configurazione (costruttore di test) i task restano come nell'editor.
        setupForSvg(SVG);
        service(Duration.ofSeconds(5)).publish(TENANT, repo.byId.keySet().iterator().next(), "admin");
        assertFalse(kjarBpmn(kie.lastKjar).contains("gruppo-tecnico"));
        assertThrows(IllegalArgumentException.class,
                () -> new BpmnPublicationService(repo, kie, Duration.ofSeconds(5), Duration.ofMillis(10), "a,b"));
    }

    private static String kjarBpmn(BpmnKjarBuilder.BuildResult kjar) throws IOException {
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(kjar.jarBytes()), StandardCharsets.UTF_8)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.getName().endsWith(".bpmn2")) return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("BPMN assente dal KJAR");
    }

    @Test
    void missingOrInvalidArchivedSvgFailsBeforeAnyKieWrite() {
        for (String svg : new String[]{null, "", " ", "<svg/>", "<html/>"}) {
            setupForSvg(svg);
            kie.containers.put("container-gia-in-uso", "STARTED");
            var v = service(Duration.ofSeconds(5)).publish(TENANT, repo.byId.keySet().iterator().next(), "admin");
            assertEquals(Status.FAILED, v.getStatus());
            assertEquals(BpmnPublicationService.FAILURE_IMAGE_MISSING, v.getFailureCode());
            assertTrue(v.getFailureDetail().contains("SVG"));
            assertTrue(kie.calls.isEmpty(), "non deve installare né toccare container");
            assertEquals(Map.of("container-gia-in-uso", "STARTED"), kie.containers);
        }
    }

    private void setupForSvg(String svg) {
        repo = new InMemoryRepository();
        kie = new FakeKie();
        repo.byId.get(draft()).setSvg(svg);
    }

    @Test
    void missingMalformedOrUnavailableKieImageFailsAndCleansOnlyNewContainer() {
        for (String image : new String[]{null, "", "<svg/>", "<!-- <svg -->", "<html/>"}) {
            setupForSvg(SVG);
            kie.image = image;
            kie.containers.put("container-gia-in-uso", "STARTED");
            var v = service(Duration.ofSeconds(5)).publish(TENANT, repo.byId.keySet().iterator().next(), "admin");
            assertEquals(BpmnPublicationService.FAILURE_IMAGE_MISSING, v.getFailureCode());
            assertFalse(kie.calls.contains("start"), "non avviare la prova senza immagine valida");
            assertEquals(Map.of("container-gia-in-uso", "STARTED"), kie.containers);
        }
        setupForSvg(SVG);
        kie.imageThrows = true;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, repo.byId.keySet().iterator().next(), "admin");
        assertEquals(BpmnPublicationService.FAILURE_IMAGE_MISSING, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void containerNeverStartedIsTimedOutFailedAndCleanedUp() {
        kie.finalStatus = "CREATING";
        var v = service(Duration.ofMillis(300)).publish(TENANT, draft(), "admin");
        assertEquals(Status.FAILED, v.getStatus());
        assertEquals(BpmnPublicationService.FAILURE_TIMEOUT, v.getFailureCode());
        assertTrue(kie.containers.isEmpty(), "il container non avviato non deve restare");
        assertNull(v.getContainerId());
    }

    @Test
    void failedContainerKeepsKieMessage() {
        kie.finalStatus = "FAILED";
        kie.message = "compilazione: errore alla riga 3";
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(Status.FAILED, v.getStatus());
        assertTrue(v.getFailureDetail().contains("riga 3"));
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void timeoutInsideKieCallLeavesFailedVersionAndNoContainer() {
        kie.createDelay = 2000;
        var v = service(Duration.ofMillis(200)).publish(TENANT, draft(), "admin");
        assertEquals(Status.FAILED, v.getStatus());
        assertEquals(BpmnPublicationService.FAILURE_TIMEOUT, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void uninterruptibleKieCallCompletingAfterTimeoutIsStillCleanedUp() throws Exception {
        kie.uninterruptibleCreateMillis = 700;
        var v = service(Duration.ofMillis(200)).publish(TENANT, draft(), "admin");
        assertEquals(BpmnPublicationService.FAILURE_TIMEOUT, v.getFailureCode());
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline && (kie.createCount == 0 || !kie.calls.contains("dispose-late"))) {
            Thread.sleep(50);
        }
        Thread.sleep(300);
        assertTrue(kie.containers.isEmpty(), "il container creato in ritardo deve essere rimosso");
    }

    @Test
    void processMissingFromCatalogIsFailed() {
        kie.processPresent = false;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(BpmnPublicationService.FAILURE_PROCESS_NOT_IN_CATALOG, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void testInstanceFailureIsFailedAndRemovesContainer() {
        kie.startFails = true;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(Status.FAILED, v.getStatus());
        assertEquals(BpmnPublicationService.FAILURE_INSTANCE_START, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void processCompletedDuringStartIsPublishedWithoutAbort() {
        kie.stateAfterStart = 2;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(Status.PUBLISHED, v.getStatus());
        assertFalse(kie.calls.contains("abort"), "un'istanza già conclusa non va abortita (KIE risponde 404)");
    }

    @Test
    void instanceStillActiveAfterAbortIsNotPublished() {
        kie.abortIgnored = true;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(BpmnPublicationService.FAILURE_INSTANCE_CLEANUP, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void remainingActiveInstanceIsNotPublished() {
        kie.activeAfterAbort = 1;
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(BpmnPublicationService.FAILURE_INSTANCE_CLEANUP, v.getFailureCode());
        assertTrue(kie.containers.isEmpty());
    }

    @Test
    void invalidBpmnFailsBeforeTouchingKie() {
        String id = repo.createDraft(TENANT, "broken", "x", "<definitions/>", List.of(), "admin").getId();
        repo.byId.get(id).setSvg(SVG);
        var v = service(Duration.ofSeconds(5)).publish(TENANT, id, "admin");
        assertEquals(BpmnPublicationService.FAILURE_BPMN_INVALID, v.getFailureCode());
        assertEquals(List.of(), kie.calls);
    }

    @Test
    void repeatedRequestsDoNotCreateAnythingNew() {
        String id = draft();
        var s = service(Duration.ofSeconds(5));
        var first = s.publish(TENANT, id, "admin");
        int callsAfterFirst = kie.calls.size();
        var second = s.publish(TENANT, id, "admin");
        assertEquals(first.getContainerId(), second.getContainerId());
        assertEquals(callsAfterFirst, kie.calls.size());
        assertEquals(1, kie.installed.size());

        kie.processPresent = false;
        String failedId = repo.createDraft(TENANT, "other", "o", bpmn, List.of(), "admin").getId();
        var failed = s.publish(TENANT, failedId, "admin");
        int calls = kie.calls.size();
        var again = s.publish(TENANT, failedId, "admin");
        assertEquals(failed.getFailureCode(), again.getFailureCode());
        assertEquals(calls, kie.calls.size(), "un FAILED resta consultabile senza nuove chiamate a KIE");
    }

    @Test
    void publicationInProgressIsAConflict() {
        String id = draft();
        repo.claimForPublication(TENANT, id, "altro");
        assertThrows(BusinessRuleViolationException.class, () -> service(Duration.ofSeconds(5)).publish(TENANT, id, "admin"));
        assertEquals(List.of(), kie.calls);
    }

    @Test
    void staleContainerFromEarlierAttemptIsRecreatedNotDuplicated() {
        String id = draft();
        kie.containers.put("tenant_a.approval_1.0.1", "FAILED");
        var v = service(Duration.ofSeconds(5)).publish(TENANT, id, "admin");
        assertEquals(Status.PUBLISHED, v.getStatus());
        assertEquals(1, kie.containers.size());
        assertEquals(1, kie.createCount);
    }

    @Test
    void kjarIsDeterministic() {
        var a = new BpmnKjarBuilder().build(bpmn, SVG, "it.x", "a", "1.0.1");
        var b = new BpmnKjarBuilder().build(bpmn, SVG, "it.x", "a", "1.0.1");
        assertArrayEquals(a.jarBytes(), b.jarBytes());
        assertEquals("sinergia.ApprovalProcess", a.processId());
    }

    @Test
    void defaultsCoverDeclaredTypesOnly() {
        var values = BpmnPublicationService.defaults(Map.of("a", "String", "b", "java.lang.Integer",
                "c", "Boolean", "d", "com.x.Custom"));
        assertEquals(Map.of("a", "", "b", 0, "c", false), values);
    }

    @Test
    void stalePublishingIsFailedAndResiduesRemoved() {
        String id = draft();
        var claimed = repo.claimForPublication(TENANT, id, "admin");
        kie.containers.put(BpmnPublicationService.containerId(TENANT, claimed), "STARTED");
        kie.createCount = 1;
        var recovered = service(Duration.ofSeconds(5)).recoverStalePublications(TENANT, "system");
        assertEquals(1, recovered.size());
        assertEquals(Status.FAILED, recovered.get(0).getStatus());
        assertEquals(BpmnPublicationService.FAILURE_INTERRUPTED, recovered.get(0).getFailureCode());
        assertTrue(kie.containers.isEmpty());
        assertTrue(kie.calls.contains("abort"));
    }

    @Test
    void recentPublishingIsLeftAloneUntilStale() {
        repo.claimForPublication(TENANT, draft(), "admin");
        repo.respectStaleLimit = true;
        assertTrue(service(Duration.ofSeconds(5)).recoverStalePublications(TENANT, "system").isEmpty());
        repo.respectStaleLimit = false;
        assertEquals(1, service(Duration.ofSeconds(5)).recoverStalePublications(TENANT, "system").size());
    }

    // --- ripubblicazione con stessa versione e stesso container ---

    String published() {
        var v = service(Duration.ofSeconds(5)).publish(TENANT, draft(), "admin");
        assertEquals(Status.PUBLISHED, v.getStatus());
        kie.calls.clear();
        return v.getId();
    }

    @Test
    void republishOfStartedPublishedVersionDoesNothing() {
        String id = published();
        var r = service(Duration.ofSeconds(5)).republish(TENANT, id, "admin");
        assertFalse(r.changed());
        assertEquals(Status.PUBLISHED, r.version().getStatus());
        assertEquals(List.of("find"), kie.calls);
    }

    @Test
    void republishOfUnpublishedVersionRecreatesSameContainerWithoutTestInstance() {
        String id = published();
        String containerId = repo.byId.get(id).getContainerId();
        kie.containers.remove(containerId);
        repo.markUnpublished(TENANT, id, "admin");
        var r = service(Duration.ofSeconds(5)).republish(TENANT, id, "admin");
        assertTrue(r.changed());
        assertEquals(Status.PUBLISHED, r.version().getStatus());
        assertEquals(1, r.version().getVersion());
        assertEquals(containerId, r.version().getContainerId());
        assertNull(repo.byId.get(id).getUnpublishedUser());
        assertEquals("STARTED", kie.containers.get(containerId));
        assertEquals(List.of("find", "installed?", "create-existing", "find"), kie.calls);
    }

    @Test
    void republishOfPublishedVersionWithMissingContainerRestoresIt() {
        String id = published();
        String containerId = repo.byId.get(id).getContainerId();
        kie.containers.remove(containerId);
        var r = service(Duration.ofSeconds(5)).republish(TENANT, id, "admin");
        assertTrue(r.changed());
        assertEquals(Status.PUBLISHED, r.version().getStatus());
        assertEquals("STARTED", kie.containers.get(containerId));
    }

    @Test
    void republishRebuildsTheArtifactOnlyWhenMissing() {
        String id = published();
        kie.containers.clear();
        kie.installed.clear();
        service(Duration.ofSeconds(5)).republish(TENANT, id, "admin");
        assertEquals(List.of("find", "installed?", "install", "create-existing", "find"), kie.calls);
        assertEquals("1.0.1", kie.lastKjar.version());
    }

    @Test
    void failedRepublishRemovesTheContainerAndKeepsTheVersionUnpublished() {
        String id = published();
        kie.containers.clear();
        repo.markUnpublished(TENANT, id, "admin");
        kie.finalStatus = "FAILED";
        var e = assertThrows(BusinessRuleViolationException.class,
                () -> service(Duration.ofSeconds(5)).republish(TENANT, id, "admin"));
        assertEquals("BPMN_PROCESS_REPUBLISH_FAILED", e.getErrorCode());
        assertTrue(kie.containers.isEmpty());
        assertEquals(Status.UNPUBLISHED, repo.byId.get(id).getStatus());
    }

    @Test
    void republishRejectsVersionsNeverPublished() {
        String id = draft();
        var e = assertThrows(BusinessRuleViolationException.class,
                () -> service(Duration.ofSeconds(5)).republish(TENANT, id, "admin"));
        assertEquals("BPMN_PROCESS_INVALID_STATE", e.getErrorCode());
        assertTrue(kie.calls.isEmpty());
    }

    static class FakeKie implements BpmnContainerPort {
        final List<String> calls = Collections.synchronizedList(new ArrayList<>());
        final Map<String, String> containers = new java.util.concurrent.ConcurrentHashMap<>();
        final Set<String> installed = new HashSet<>();
        volatile BpmnKjarBuilder.BuildResult lastKjar;
        String finalStatus = "STARTED";
        String message;
        String image = SVG;
        boolean imageThrows;
        boolean processPresent = true, startFails, abortIgnored;
        Integer instanceState, stateAfterStart = 1;
        long createDelay, activeAfterAbort, uninterruptibleCreateMillis;
        int createCount;
        Map<String, Object> startedWith;

        public void installArtifact(BpmnKjarBuilder.BuildResult kjar) {
            calls.add("install");
            lastKjar = kjar;
            installed.add(kjar.artifactId() + kjar.version());
        }

        public Optional<ContainerState> findContainer(String t, String id) {
            calls.add("find");
            String status = containers.get(id);
            return status == null ? Optional.empty() : Optional.of(new ContainerState(status, message));
        }

        public ContainerState createContainer(String t, String id, BpmnKjarBuilder.BuildResult kjar) {
            calls.add("create");
            createCount++;
            long end = System.currentTimeMillis() + uninterruptibleCreateMillis;
            while (System.currentTimeMillis() < end) { Thread.onSpinWait(); }
            try { Thread.sleep(createDelay); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
            containers.put(id, finalStatus);
            return new ContainerState("CREATING", null);
        }

        public boolean artifactInstalled(String g, String a, String v) {
            calls.add("installed?");
            return installed.contains(a + v);
        }

        public ContainerState createContainer(String t, String id, String g, String a, String v) {
            calls.add("create-existing");
            createCount++;
            containers.put(id, finalStatus);
            return new ContainerState("CREATING", null);
        }

        public void disposeContainer(String t, String id) {
            calls.add("dispose");
            boolean removed = containers.remove(id) != null;
            if (createCount > 0 && removed && uninterruptibleCreateMillis > 0) calls.add("dispose-late");
        }

        public Optional<ProcessInfo> findProcess(String t, String c, String p) {
            calls.add("process");
            return processPresent ? Optional.of(new ProcessInfo(p, Map.of("x", "String", "y", "com.x.Custom"))) : Optional.empty();
        }

        public String getProcessImage(String t, String c, String p) {
            calls.add("image");
            if (imageThrows) throw new IllegalStateException("immagine non disponibile");
            return image;
        }

        public long startInstance(String t, String c, String p, Map<String, Object> vars) {
            calls.add("start");
            if (startFails) throw new IllegalStateException("variabile mancante");
            startedWith = vars;
            instanceState = stateAfterStart;
            return 7;
        }

        public void abortInstance(String t, String c, long i) {
            calls.add("abort");
            if (!abortIgnored && Integer.valueOf(1).equals(instanceState)) instanceState = 3;
        }

        public Optional<Integer> findInstanceState(String t, long i) { return Optional.ofNullable(instanceState); }

        public boolean containerExists(String t, String id) { return containers.containsKey(id); }

        public List<Long> listActiveInstanceIds(String t, String c) { calls.add("list"); return List.of(7L); }

        public long countActiveInstances(String t, String c) { calls.add("count"); return activeAfterAbort; }
    }

    public static class InMemoryRepository implements BpmnProcessRepository {
        final Map<String, BpmnProcessVersion> byId = new LinkedHashMap<>();
        final Map<String, Integer> counters = new HashMap<>();

        public BpmnProcessVersion createDraft(String db, String key, String name, String bpmn, List<BpmnProcessVersion.Issue> issues, String user) {
            var v = new BpmnProcessVersion();
            v.setId(UUID.randomUUID().toString());
            v.setProcessKey(key);
            v.setName(name);
            v.setBpmn(bpmn);
            v.setStatus(Status.DRAFT);
            byId.put(v.getId(), v);
            return v;
        }

        public BpmnProcessVersion saveDraft(String db, String id, int rev, String name, String bpmn, String svg, List<BpmnProcessVersion.Issue> issues, String user) {
            throw new UnsupportedOperationException();
        }

        public synchronized BpmnProcessVersion claimForPublication(String db, String id, String user) {
            var v = byId.get(id);
            if (v.getStatus() != Status.DRAFT) throw new IllegalStateException("stato");
            v.setStatus(Status.PUBLISHING);
            v.setVersion(counters.merge(v.getProcessKey(), 1, Integer::sum));
            return copy(v);
        }

        public synchronized BpmnProcessVersion markPublished(String db, String id, String containerId, String user) {
            var v = byId.get(id);
            v.setStatus(Status.PUBLISHED);
            v.setContainerId(containerId);
            return copy(v);
        }

        public synchronized BpmnProcessVersion markFailed(String db, String id, String code, String detail, String user) {
            var v = byId.get(id);
            v.setStatus(Status.FAILED);
            v.setFailureCode(code);
            v.setFailureDetail(detail);
            return copy(v);
        }

        boolean respectStaleLimit;

        public synchronized List<BpmnProcessVersion> findStalePublishing(String db, Date olderThan) {
            if (respectStaleLimit) return List.of();
            return byId.values().stream().filter(v -> v.getStatus() == Status.PUBLISHING).map(this::copy).toList();
        }

        public synchronized Optional<BpmnProcessVersion> findById(String db, String id) {
            return Optional.ofNullable(byId.get(id)).map(this::copy);
        }

        public List<BpmnProcessVersion> findByProcessKey(String db, String key) { return List.of(); }

        public List<BpmnProcessVersion> findAllSummaries(String db) { return List.of(); }

        public Optional<BpmnProcessVersion> findLatestPublished(String db, String key) { return Optional.empty(); }
        public List<BpmnProcessVersion> findByContainerId(String db, String containerId) { return List.of(); }

        public synchronized BpmnProcessVersion markUnpublished(String db, String id, String user) {
            var v = byId.get(id);
            if (v.getStatus() != Status.PUBLISHED) {
                throw new BusinessRuleViolationException("stato " + v.getStatus(), "BPMN_PROCESS_INVALID_STATE");
            }
            v.setStatus(Status.UNPUBLISHED);
            v.setUnpublishedUser(user);
            return copy(v);
        }

        public synchronized BpmnProcessVersion markRepublished(String db, String id, String user) {
            var v = byId.get(id);
            if (v.getStatus() != Status.UNPUBLISHED) {
                throw new BusinessRuleViolationException("stato " + v.getStatus(), "BPMN_PROCESS_INVALID_STATE");
            }
            v.setStatus(Status.PUBLISHED);
            v.setUnpublishedUser(null);
            return copy(v);
        }

        BpmnProcessVersion copy(BpmnProcessVersion v) {
            var c = new BpmnProcessVersion();
            c.setId(v.getId()); c.setProcessKey(v.getProcessKey()); c.setName(v.getName()); c.setBpmn(v.getBpmn());
            c.setSvg(v.getSvg()); c.setStatus(v.getStatus()); c.setVersion(v.getVersion());
            c.setContainerId(v.getContainerId()); c.setUnpublishedUser(v.getUnpublishedUser()); c.setFailureCode(v.getFailureCode()); c.setFailureDetail(v.getFailureDetail());
            return c;
        }
    }
}
