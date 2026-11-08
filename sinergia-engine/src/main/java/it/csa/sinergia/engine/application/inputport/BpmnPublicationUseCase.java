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

    /**
     * Riconcilia le versioni rimaste in pubblicazione oltre il timeout (es. servizio fermato a metà):
     * rimuove istanze e container residui su KIE e porta la versione a FAILED. Una versione il cui
     * residuo non si riesce a rimuovere resta in pubblicazione e viene ritentata alla chiamata successiva.
     * Restituisce le versioni portate a FAILED.
     */
    java.util.List<BpmnProcessVersion> recoverStalePublications(String tenantId, String user);
}
