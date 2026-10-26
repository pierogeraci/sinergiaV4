package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.BpmnProcessSummary;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;

import java.util.List;

/** Gestione di bozze e versioni dei processi BPMN. Validazione e pubblicazione sono aggiunte nei passi successivi. */
public interface BpmnProcessUseCase {

    List<BpmnProcessSummary> listProcesses(String tenantId);

    /** Bozza (se presente) e versioni numerate di un processo, senza BPMN né SVG. */
    List<BpmnProcessVersion> listVersions(String tenantId, String processKey);

    /** Versione completa, con BPMN e SVG. */
    BpmnProcessVersion get(String tenantId, String id);

    /** Valida il contenuto BPMN senza creare o aggiornare una bozza. */
    List<Issue> validate(String bpmn);

    BpmnProcessVersion createDraft(String tenantId, String processKey, String name, String bpmn, String user);

    BpmnProcessVersion saveDraft(String tenantId, String id, int expectedRevision, String name, String bpmn,
                                 String svg, String user);
}
