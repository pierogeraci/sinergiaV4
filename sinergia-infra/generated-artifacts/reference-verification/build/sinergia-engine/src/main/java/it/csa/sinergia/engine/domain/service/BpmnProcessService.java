package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.BpmnProcessUseCase;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessSummary;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnGatewayNormalizer;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnProcessIdentity;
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
            List<Integer> publishedVersions = versions.stream()
                    .filter(v -> v.getStatus() == Status.PUBLISHED && v.getVersion() != null)
                    .map(BpmnProcessVersion::getVersion).sorted(java.util.Comparator.reverseOrder()).toList();
            BpmnProcessVersion reference = draft != null ? draft : latest;
            result.add(new BpmnProcessSummary(key, reference.getName(),
                    draft == null ? null : draft.getId(), draft == null ? null : draft.getRevision(),
                    latest == null ? null : latest.getVersion(), latest == null ? null : latest.getStatus(),
                    published == null ? null : published.getVersion(),
                    published == null ? null : published.getContainerId(), publishedVersions));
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
        BpmnProcessVersion version = repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
        if (version.getStatus() == Status.DRAFT) {
            // Il contenuto per l'editor è sempre normalizzato (l'editor perde il default dei gateway se manca drools:dg).
            // Una bozza già salvata non cambia: la normalizzazione non è persistita finché l'utente non salva.
            try {
                var normalized = BpmnGatewayNormalizer.normalize(
                        BpmnProcessIdentity.apply(version.getBpmn(), version.getProcessKey(), version.getName()));
                version.setBpmn(normalized.bpmn());
                version.setValidationIssues(new ArrayList<>(normalized.issues()));
            } catch (BpmnGatewayNormalizer.InvalidXmlException e) {
                // Contenuto salvato non leggibile: si restituisce com'è, l'editor segnalerà l'errore.
            }
        }
        return version;
    }

    @Override
    public List<BpmnProcessVersion.Issue> validate(String bpmn) {
        requireSize(bpmn);
        if (bpmn == null || bpmn.isBlank()) {
            throw new BusinessRuleViolationException("BPMN obbligatorio",
                    BusinessExceptionErrorCode.BPMN_PROCESS_XML_INVALID_ERROR_CODE);
        }
        try {
            return BpmnGatewayNormalizer.normalize(bpmn).issues();
        } catch (BpmnGatewayNormalizer.InvalidXmlException e) {
            throw new BusinessRuleViolationException("Il BPMN non è XML valido",
                    BusinessExceptionErrorCode.BPMN_PROCESS_XML_INVALID_ERROR_CODE);
        }
    }

    @Override
    public BpmnProcessVersion createDraft(String tenantId, String processKey, String name, String bpmn, String user) {
        requireSize(bpmn);
        BpmnProcessVersion.requireValidProcessKey(processKey);
        var normalized = normalize(bpmn, processKey, name == null || name.isBlank() ? processKey : name);
        return repository.createDraft(tenantId, processKey, name, normalized.bpmn(), normalized.issues(), user);
    }

    @Override
    public BpmnProcessVersion saveDraft(String tenantId, String id, int expectedRevision, String name, String bpmn,
                                        String svg, String user) {
        requireSize(bpmn);
        requireSize(svg);
        BpmnProcessVersion draft = repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
        var normalized = normalize(bpmn, draft.getProcessKey(), name == null || name.isBlank() ? draft.getName() : name);
        return repository.saveDraft(tenantId, id, expectedRevision, name, normalized.bpmn(), svg, normalized.issues(), user);
    }

    /** Normalizza i gateway e allinea id e nome del processo a chiave e nome scelti nell'Admin. */
    private static BpmnGatewayNormalizer.Result normalize(String bpmn, String processKey, String name) {
        if (bpmn == null || bpmn.isBlank()) throw new IllegalArgumentException("bpmn obbligatorio");
        try {
            return BpmnGatewayNormalizer.normalize(BpmnProcessIdentity.apply(bpmn, processKey, name));
        } catch (BpmnGatewayNormalizer.InvalidXmlException e) {
            throw new BusinessRuleViolationException("Il BPMN non è XML valido",
                    BusinessExceptionErrorCode.BPMN_PROCESS_XML_INVALID_ERROR_CODE);
        }
    }

    private static void requireSize(String content) {
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessRuleViolationException("Contenuto troppo grande",
                    BusinessExceptionErrorCode.BPMN_PROCESS_TOO_LARGE_ERROR_CODE);
        }
    }
}
