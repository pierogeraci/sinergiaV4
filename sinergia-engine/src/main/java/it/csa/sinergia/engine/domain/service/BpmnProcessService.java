package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.BpmnProcessUseCase;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessSummary;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BpmnProcessService implements BpmnProcessUseCase {

    /** Limite per BPMN e per SVG (in caratteri): il documento Mongo non può superare 16 MB. */
    static final int MAX_CONTENT_LENGTH = 4_000_000;

    private final BpmnProcessRepository repository;

    @Override
    public List<BpmnProcessSummary> listProcesses(String tenantId) {
        Map<String, List<BpmnProcessVersion>> byProcess = new LinkedHashMap<>();
        for (BpmnProcessVersion v : repository.findAllSummaries(tenantId)) {
            byProcess.computeIfAbsent(v.getProcessKey(), k -> new ArrayList<>()).add(v);
        }
        List<BpmnProcessSummary> result = new ArrayList<>();
        byProcess.forEach((key, versions) -> {
            BpmnProcessVersion draft = versions.stream().filter(v -> v.getStatus() == Status.DRAFT).findFirst().orElse(null);
            BpmnProcessVersion latest = versions.stream().filter(v -> v.getVersion() != null)
                    .max(java.util.Comparator.comparingInt(BpmnProcessVersion::getVersion)).orElse(null);
            BpmnProcessVersion published = versions.stream()
                    .filter(v -> v.getStatus() == Status.PUBLISHED && v.getVersion() != null)
                    .max(java.util.Comparator.comparingInt(BpmnProcessVersion::getVersion)).orElse(null);
            BpmnProcessVersion reference = draft != null ? draft : latest;
            result.add(new BpmnProcessSummary(key, reference.getName(),
                    draft == null ? null : draft.getId(), draft == null ? null : draft.getRevision(),
                    latest == null ? null : latest.getVersion(), latest == null ? null : latest.getStatus(),
                    published == null ? null : published.getVersion(),
                    published == null ? null : published.getContainerId()));
        });
        return result;
    }

    @Override
    public List<BpmnProcessVersion> listVersions(String tenantId, String processKey) {
        List<BpmnProcessVersion> versions = repository.findByProcessKey(tenantId, processKey);
        versions.forEach(v -> {
            v.setBpmn(null);
            v.setSvg(null);
        });
        return versions;
    }

    @Override
    public BpmnProcessVersion get(String tenantId, String id) {
        return repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
    }

    @Override
    public BpmnProcessVersion createDraft(String tenantId, String processKey, String name, String bpmn, String user) {
        requireSize(bpmn);
        return repository.createDraft(tenantId, processKey, name, bpmn, user);
    }

    @Override
    public BpmnProcessVersion saveDraft(String tenantId, String id, int expectedRevision, String name, String bpmn,
                                        String svg, String user) {
        requireSize(bpmn);
        requireSize(svg);
        // Controlli e problemi rilevati sono gestiti dai passi successivi: qui si salva il contenuto così com'è.
        return repository.saveDraft(tenantId, id, expectedRevision, name, bpmn, svg, List.of(), user);
    }

    private static void requireSize(String content) {
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessRuleViolationException("Contenuto troppo grande",
                    BusinessExceptionErrorCode.BPMN_PROCESS_TOO_LARGE_ERROR_CODE);
        }
    }
}
