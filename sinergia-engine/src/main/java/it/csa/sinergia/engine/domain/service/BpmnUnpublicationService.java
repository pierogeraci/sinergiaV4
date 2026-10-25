package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.BpmnUnpublicationUseCase;
import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.application.outputport.BpmnProcessUsagePort;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessUsage;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Ritira dalla pubblicazione una versione BPMN rimuovendo il suo container da KIE.
 *
 * <p>Rifiutato se un workflow di un'entità corrente punta al container (gli item nuovi non potrebbero più
 * avviarlo) o se su KIE esistono istanze attive o sospese (si interromperebbero lavorazioni in corso).
 * L'artefatto nel repository Maven resta: i numeri di versione non vengono mai riusati.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BpmnUnpublicationService implements BpmnUnpublicationUseCase {

    private final BpmnProcessRepository repository;
    private final BpmnContainerPort container;
    private final BpmnProcessUsagePort usagePort;

    @Override
    public BpmnProcessUsage usage(String tenantId, String id) {
        BpmnProcessVersion version = load(tenantId, id);
        if (version.getStatus() != Status.PUBLISHED) {
            throw invalidState(version);
        }
        return usageOf(tenantId, version.getContainerId());
    }

    @Override
    public BpmnProcessVersion unpublish(String tenantId, String id, String user) {
        BpmnProcessVersion version = load(tenantId, id);
        if (version.getStatus() == Status.UNPUBLISHED) {
            return stripContent(version);
        }
        if (version.getStatus() != Status.PUBLISHED) {
            throw invalidState(version);
        }
        String containerId = version.getContainerId();
        BpmnProcessUsage usage = usageOf(tenantId, containerId);
        if (!usage.entityWorkflows().isEmpty()) {
            throw new BusinessRuleViolationException("La versione è usata dai workflow di " + usage.entityWorkflows().size()
                    + " entità", BusinessExceptionErrorCode.BPMN_PROCESS_IN_USE_ERROR_CODE);
        }
        if (usage.activeInstances() > 0) {
            throw new BusinessRuleViolationException("La versione ha " + usage.activeInstances() + " istanze attive",
                    BusinessExceptionErrorCode.BPMN_PROCESS_HAS_ACTIVE_INSTANCES_ERROR_CODE);
        }
        if (usage.containerPresent()) {
            try {
                container.disposeContainer(tenantId, containerId);
            } catch (RuntimeException e) {
                log.warn("Rimozione del container {} rifiutata: {}", containerId, e.getMessage());
                throw new BusinessRuleViolationException("Rimozione del container non riuscita",
                        BusinessExceptionErrorCode.BPMN_PROCESS_UNPUBLISH_FAILED_ERROR_CODE);
            }
            // Una risposta positiva non basta: l'assenza va confermata dall'elenco dei container.
            if (container.containerExists(tenantId, containerId)) {
                throw new BusinessRuleViolationException("Container ancora presente dopo la rimozione",
                        BusinessExceptionErrorCode.BPMN_PROCESS_UNPUBLISH_FAILED_ERROR_CODE);
            }
        }
        log.info("Versione {} del processo {} ritirata: container {} rimosso", version.getVersion(),
                version.getProcessKey(), containerId);
        return stripContent(repository.markUnpublished(tenantId, id, user));
    }

    /** Un container già assente (rimosso fuori da Sinergia) non ha istanze: il ritiro allinea solo lo stato. */
    private BpmnProcessUsage usageOf(String tenantId, String containerId) {
        List<BpmnProcessUsage.EntityWorkflowReference> references =
                usagePort.findCurrentEntityWorkflows(tenantId, containerId);
        boolean present = container.containerExists(tenantId, containerId);
        long active = present ? container.countActiveInstances(tenantId, containerId) : 0;
        return new BpmnProcessUsage(containerId, present, active, references);
    }

    private BpmnProcessVersion load(String tenantId, String id) {
        return repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
    }

    private static BusinessRuleViolationException invalidState(BpmnProcessVersion version) {
        return new BusinessRuleViolationException("La versione è in stato " + version.getStatus()
                + " invece di " + Status.PUBLISHED, BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE);
    }

    private static BpmnProcessVersion stripContent(BpmnProcessVersion v) {
        v.setBpmn(null);
        v.setSvg(null);
        return v;
    }
}
