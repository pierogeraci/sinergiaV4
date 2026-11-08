package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.BpmnProcessUsagePort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.BpmnProcessUsage.EntityWorkflowReference;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Ritiro dalla pubblicazione: bloccato da workflow di entità correnti e da istanze attive. */
class BpmnUnpublicationServiceTest {

    static final String TENANT = "tenant_a";
    static final String CONTAINER = "tenant_a.approval_1.0.1";

    BpmnPublicationServiceTest.InMemoryRepository repo;
    BpmnPublicationServiceTest.FakeKie kie;
    List<EntityWorkflowReference> references;
    BpmnUnpublicationService service;
    String id;

    @BeforeEach
    void setup() {
        repo = new BpmnPublicationServiceTest.InMemoryRepository();
        kie = new BpmnPublicationServiceTest.FakeKie();
        references = new ArrayList<>();
        BpmnProcessUsagePort usage = (db, containerId) -> CONTAINER.equals(containerId) ? references : List.of();
        service = new BpmnUnpublicationService(repo, kie, usage);
        id = publishedVersion();
    }

    private String publishedVersion() {
        String draft = repo.createDraft(TENANT, "approval", "Approvazione", "<x/>", List.of(), "admin").getId();
        repo.claimForPublication(TENANT, draft, "admin");
        repo.markPublished(TENANT, draft, CONTAINER, "admin");
        kie.containers.put(CONTAINER, "STARTED");
        return draft;
    }

    @Test
    void unusedVersionIsUnpublishedAndContainerRemoved() {
        var usage = service.usage(TENANT, id);
        assertTrue(usage.unpublishable());
        assertTrue(usage.containerPresent());

        BpmnProcessVersion v = service.unpublish(TENANT, id, "admin");
        assertEquals(Status.UNPUBLISHED, v.getStatus());
        assertEquals(CONTAINER, v.getContainerId(), "il container resta come storico");
        assertFalse(kie.containers.containsKey(CONTAINER));
        assertEquals("admin", v.getUnpublishedUser());
    }

    @Test
    void versionUsedByACurrentEntityWorkflowIsRefused() {
        references.add(new EntityWorkflowReference("e1", "project", "Progetto", "wfProject1"));
        var usage = service.usage(TENANT, id);
        assertFalse(usage.unpublishable());
        assertEquals("wfProject1", usage.entityWorkflows().get(0).workflowName());

        var e = assertThrows(BusinessRuleViolationException.class, () -> service.unpublish(TENANT, id, "admin"));
        assertEquals("BPMN_PROCESS_IN_USE", e.getErrorCode());
        assertTrue(kie.containers.containsKey(CONTAINER), "il container non deve essere toccato");
        assertEquals(Status.PUBLISHED, repo.findById(TENANT, id).orElseThrow().getStatus());
    }

    @Test
    void versionWithActiveInstancesIsRefused() {
        kie.activeAfterAbort = 2;
        assertEquals(2, service.usage(TENANT, id).activeInstances());
        var e = assertThrows(BusinessRuleViolationException.class, () -> service.unpublish(TENANT, id, "admin"));
        assertEquals("BPMN_PROCESS_HAS_ACTIVE_INSTANCES", e.getErrorCode());
        assertTrue(kie.containers.containsKey(CONTAINER));
        assertFalse(kie.calls.contains("dispose"));
    }

    @Test
    void containerAlreadyRemovedOutsideSinergiaOnlyAlignsTheStatus() {
        kie.containers.clear();
        assertEquals(Status.UNPUBLISHED, service.unpublish(TENANT, id, "admin").getStatus());
        assertFalse(kie.calls.contains("dispose"));
    }

    @Test
    void repeatedUnpublishReturnsTheRetiredVersion() {
        service.unpublish(TENANT, id, "admin");
        assertEquals(Status.UNPUBLISHED, service.unpublish(TENANT, id, "admin").getStatus());
    }

    @Test
    void draftOrFailedVersionsCannotBeUnpublished() {
        String draft = repo.createDraft(TENANT, "other", "Altro", "<x/>", List.of(), "admin").getId();
        var e = assertThrows(BusinessRuleViolationException.class, () -> service.unpublish(TENANT, draft, "admin"));
        assertEquals("BPMN_PROCESS_INVALID_STATE", e.getErrorCode());
        assertThrows(BusinessRuleViolationException.class, () -> service.usage(TENANT, draft));
    }
}
