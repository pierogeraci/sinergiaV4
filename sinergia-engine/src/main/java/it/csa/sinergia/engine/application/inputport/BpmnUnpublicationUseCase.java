package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.BpmnProcessUsage;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;

/** Ritiro di una versione pubblicata: rimozione del container da KIE, solo se nessuno la usa. */
public interface BpmnUnpublicationUseCase {

    /** Chi usa la versione pubblicata: workflow di entità correnti e istanze attive su KIE. */
    BpmnProcessUsage usage(String tenantId, String id);

    /**
     * Ritira la versione: rifiutato con {@code BPMN_PROCESS_IN_USE} se un workflow di un'entità corrente usa
     * il container, con {@code BPMN_PROCESS_HAS_ACTIVE_INSTANCES} se su KIE ci sono istanze attive o sospese.
     * Il container viene rimosso e la rimozione verificata prima di segnare la versione come ritirata.
     * Ripetibile: una versione già ritirata viene restituita invariata.
     */
    BpmnProcessVersion unpublish(String tenantId, String id, String user);
}
