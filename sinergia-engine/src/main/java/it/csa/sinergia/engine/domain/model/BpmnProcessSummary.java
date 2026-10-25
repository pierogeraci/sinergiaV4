package it.csa.sinergia.engine.domain.model;

/**
 * Riga dell'elenco dei processi: stato della bozza (se c'è), ultima versione numerata e ultima pubblicata.
 * Gli id delle versioni sono quelli dell'archivio.
 */
public record BpmnProcessSummary(
        String processKey,
        String name,
        String draftId,
        Integer draftRevision,
        Integer latestVersion,
        BpmnProcessVersion.Status latestVersionStatus,
        Integer latestPublishedVersion,
        String latestPublishedContainerId) {
}
