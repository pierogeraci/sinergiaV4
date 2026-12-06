package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;

import java.util.List;
import java.util.Optional;

/**
 * Archivio dei processi BPMN e delle loro versioni, per tenant (database).
 *
 * <p>Ogni transizione di stato è condizionale e atomica: se la versione non è nello stato atteso
 * l'operazione fallisce con {@code BPMN_PROCESS_INVALID_STATE}, senza modificare nulla.
 */
public interface BpmnProcessRepository {

    /** Crea la bozza. Una sola bozza per processo: se esiste già, {@code BPMN_PROCESS_DRAFT_ALREADY_EXISTS}. */
    BpmnProcessVersion createDraft(String databaseName, String processKey, String name, String bpmn,
                                   List<BpmnProcessVersion.Issue> issues, String user);

    /**
     * Aggiorna la bozza solo se la revisione corrisponde a {@code expectedRevision}
     * ({@code BPMN_PROCESS_DRAFT_REVISION_CONFLICT} altrimenti). Restituisce la bozza con la revisione nuova.
     */
    BpmnProcessVersion saveDraft(String databaseName, String id, int expectedRevision, String name, String bpmn,
                                 String svg, List<BpmnProcessVersion.Issue> issues, String user);

    /**
     * Bozza -> in pubblicazione, e assegna il numero di versione successivo del processo. La bozza passa
     * in pubblicazione una sola volta anche con richieste concorrenti.
     */
    BpmnProcessVersion claimForPublication(String databaseName, String id, String user);

    /** In pubblicazione -> pubblicata, con il container creato. */
    BpmnProcessVersion markPublished(String databaseName, String id, String containerId, String user);

    /** In pubblicazione -> fallita. La versione resta numerata e non viene riusata. */
    BpmnProcessVersion markFailed(String databaseName, String id, String failureCode, String failureDetail, String user);

    Optional<BpmnProcessVersion> findById(String databaseName, String id);

    /** Bozza (se presente) e versioni numerate, dalla più recente. */
    List<BpmnProcessVersion> findByProcessKey(String databaseName, String processKey);

    /** Tutte le versioni di tutti i processi, senza BPMN né SVG (elenchi leggeri). */
    List<BpmnProcessVersion> findAllSummaries(String databaseName);

    /** Versioni in pubblicazione, senza BPMN né SVG, non modificate dopo {@code olderThan}. */
    List<BpmnProcessVersion> findStalePublishing(String databaseName, java.util.Date olderThan);

    Optional<BpmnProcessVersion> findLatestPublished(String databaseName, String processKey);

    /** Versioni pubblicate (o ritirate) con l'esatto container KIE; il chiamante deve rifiutare ambiguità. */
    List<BpmnProcessVersion> findByContainerId(String databaseName, String containerId);

    /**
     * Pubblicata -> ritirata, da chiamare solo dopo aver rimosso il container da KIE. Il container resta
     * registrato sulla versione come storico. {@code BPMN_PROCESS_INVALID_STATE} se non è pubblicata.
     */
    BpmnProcessVersion markUnpublished(String databaseName, String id, String user);

    /**
     * Ritirata -> pubblicata, stessa versione e stesso container: da chiamare solo dopo aver verificato il
     * container STARTED su KIE. {@code BPMN_PROCESS_INVALID_STATE} se non è ritirata.
     */
    BpmnProcessVersion markRepublished(String databaseName, String id, String user);
}
