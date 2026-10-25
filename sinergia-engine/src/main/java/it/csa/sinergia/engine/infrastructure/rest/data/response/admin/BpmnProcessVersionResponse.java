package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;

import java.util.Date;
import java.util.List;

/** Versione di un processo. {@code bpmn} e {@code svg} sono presenti solo nel dettaglio, non negli elenchi. */
public record BpmnProcessVersionResponse(
        String id,
        String processKey,
        String name,
        BpmnProcessVersion.Status status,
        Integer version,
        int revision,
        String bpmn,
        String svg,
        List<BpmnProcessVersion.Issue> validationIssues,
        String containerId,
        String failureCode,
        String failureDetail,
        String creationUser,
        Date creationDate,
        String modificationUser,
        Date modificationDate,
        Date publishedDate,
        Date unpublishedDate,
        String unpublishedUser) {

    public static BpmnProcessVersionResponse from(BpmnProcessVersion v) {
        return new BpmnProcessVersionResponse(v.getId(), v.getProcessKey(), v.getName(), v.getStatus(), v.getVersion(),
                v.getRevision(), v.getBpmn(), v.getSvg(), v.getValidationIssues(), v.getContainerId(),
                v.getFailureCode(), v.getFailureDetail(), v.getCreationUser(), v.getCreationDate(),
                v.getModificationUser(), v.getModificationDate(), v.getPublishedDate(),
                v.getUnpublishedDate(), v.getUnpublishedUser());
    }
}
