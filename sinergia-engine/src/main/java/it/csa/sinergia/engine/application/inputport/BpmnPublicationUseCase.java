package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;

/** Pubblicazione di una bozza BPMN: distribuzione su KIE e verifica reale prima di dichiararla pubblicata. */
public interface BpmnPublicationUseCase {

    /**
     * Pubblica la bozza. Una versione già pubblicata o fallita viene restituita invariata (nessun nuovo
     * container, nessun nuovo artefatto); una in pubblicazione da un'altra richiesta è un conflitto.
     * L'esito è nello stato della versione restituita: PUBLISHED solo con container STARTED, processo a
     * catalogo e istanza di prova avviata e rimossa.
     */
    BpmnProcessVersion publish(String tenantId, String id, String user);
}
