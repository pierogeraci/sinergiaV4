package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** L'elenco dei processi conta solo le versioni ancora pubblicate: ritirate e fallite non compaiono. */
class BpmnProcessListTest {

    private static BpmnProcessVersion version(int n, Status status) {
        var v = new BpmnProcessVersion();
        v.setProcessKey("sinergia.processo");
        v.setName("Processo");
        v.setVersion(n);
        v.setStatus(status);
        v.setContainerId("master.sinergia.processo_1.0." + n);
        return v;
    }

    @Test
    void unpublishedVersionsAreNotListedAsPublished() {
        var repo = mock(BpmnProcessRepository.class);
        when(repo.findAllSummaries("master")).thenReturn(List.of(version(1, Status.FAILED),
                version(2, Status.UNPUBLISHED), version(3, Status.UNPUBLISHED), version(4, Status.PUBLISHED)));

        var row = new BpmnProcessService(repo).listProcesses("master").get(0);
        assertEquals(List.of(4), row.publishedVersions());
        assertEquals(4, row.latestPublishedVersion());
        assertEquals(4, row.latestVersion());
    }

    @Test
    void severalPublishedVersionsAreListedNewestFirstAndNoneWhenAllRetired() {
        var repo = mock(BpmnProcessRepository.class);
        when(repo.findAllSummaries("master")).thenReturn(List.of(version(2, Status.PUBLISHED),
                version(3, Status.PUBLISHED), version(4, Status.UNPUBLISHED)));
        var row = new BpmnProcessService(repo).listProcesses("master").get(0);
        assertEquals(List.of(3, 2), row.publishedVersions());

        when(repo.findAllSummaries("master")).thenReturn(List.of(version(2, Status.UNPUBLISHED)));
        var retired = new BpmnProcessService(repo).listProcesses("master").get(0);
        assertEquals(List.of(), retired.publishedVersions());
        assertNull(retired.latestPublishedVersion());
    }
}
