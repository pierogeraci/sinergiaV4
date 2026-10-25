package it.csa.sinergia.engine.domain.model;

/**
 * Riga dell'elenco dei processi: stato della bozza (se c'è), ultima versione numerata e ultima pubblicata.
 * {@code publishedVersions} elenca tutte le versioni attualmente pubblicate (dalla più recente): quelle
 * ritirate o fallite non compaiono. Gli id delle versioni sono quelli dell'archivio.
 */
public record BpmnProcessSummary(
        String processKey,
        String name,
        String draftId,
        Integer draftRevision,
        Integer latestVersion,
        BpmnProcessVersion.Status latestVersionStatus,
        Integer latestPublishedVersion,
        String latestPublishedContainerId,
        java.util.List<Integer> publishedVersions) {
}
