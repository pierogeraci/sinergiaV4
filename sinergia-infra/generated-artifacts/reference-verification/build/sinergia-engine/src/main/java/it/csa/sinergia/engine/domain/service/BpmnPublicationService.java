package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase;
import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.application.outputport.BpmnContainerPort.ContainerState;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnSvgValidator;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnProcessIdentity;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnTechnicalGroupAssigner;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnTestStartAnalyzer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;

/**
 * Pubblica una bozza BPMN. La versione diventa PUBLISHED solo dopo aver verificato su KIE: container STARTED,
 * processo nel catalogo, immagine servita e istanza di prova avviata (con le variabili dichiarate) e rimossa.
 * Qualsiasi altro esito (errore, timeout) lascia la versione FAILED con codice e dettaglio, e il container
 * eventualmente creato viene rimosso.
 */
@Slf4j
@Service
public class BpmnPublicationService implements BpmnPublicationUseCase {

    public static final String FAILURE_BPMN_INVALID = "BPMN_INVALID";
    public static final String FAILURE_ARTIFACT_INSTALL = "ARTIFACT_INSTALL_FAILED";
    public static final String FAILURE_CONTAINER_NOT_STARTED = "CONTAINER_NOT_STARTED";
    public static final String FAILURE_CONTAINER_DEPLOY = "CONTAINER_DEPLOY_FAILED";
    public static final String FAILURE_PROCESS_NOT_IN_CATALOG = "PROCESS_NOT_IN_CATALOG";
    public static final String FAILURE_IMAGE_MISSING = "PROCESS_IMAGE_MISSING";
    public static final String FAILURE_INSTANCE_START = "TEST_INSTANCE_FAILED";
    public static final String FAILURE_INSTANCE_CLEANUP = "TEST_INSTANCE_NOT_REMOVED";
    public static final String FAILURE_TIMEOUT = "PUBLICATION_TIMEOUT";
    public static final String FAILURE_UNEXPECTED = "PUBLICATION_UNEXPECTED_ERROR";

    public static final String FAILURE_INTERRUPTED = "PUBLICATION_INTERRUPTED";
    private static final Duration STALE_GRACE = Duration.ofSeconds(30);

    static final String GROUP_ID = "it.csa.sinergia.process";
    /** Stati delle istanze KIE (ProcessInstance.STATE_*). */
    static final int INSTANCE_ACTIVE = 1, INSTANCE_COMPLETED = 2, INSTANCE_ABORTED = 3, INSTANCE_SUSPENDED = 4;
    private static final int DETAIL_MAX = 1500;
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "bpmn-publication");
        t.setDaemon(true);
        return t;
    });

    private final BpmnProcessRepository repository;
    private final BpmnContainerPort container;
    private final Duration timeout;
    private final Duration pollInterval;
    /** Gruppo tecnico aggiunto ai task umani del KJAR; null se disattivato dalla configurazione. */
    private final String technicalGroup;

    @Autowired
    public BpmnPublicationService(BpmnProcessRepository repository, BpmnContainerPort container,
                                  @Value("${sinergia.engine.config.bpmn.publication-timeout-seconds:180}") long timeoutSeconds,
                                  @Value("${sinergia.engine.config.bpmn.task-technical-group}") String technicalGroup) {
        this(repository, container, Duration.ofSeconds(timeoutSeconds), Duration.ofMillis(500), technicalGroup);
        if (this.technicalGroup == null) {
            log.warn("Gruppo tecnico dei task umani non configurato: i BPMN pubblicati non ricevono il gruppo automatico");
        }
    }

    public BpmnPublicationService(BpmnProcessRepository repository, BpmnContainerPort container,
                                  Duration timeout, Duration pollInterval) {
        this(repository, container, timeout, pollInterval, null);
    }

    public BpmnPublicationService(BpmnProcessRepository repository, BpmnContainerPort container,
                                  Duration timeout, Duration pollInterval, String technicalGroup) {
        this.repository = repository;
        this.container = container;
        this.timeout = timeout;
        this.pollInterval = pollInterval;
        // Valore non valido = errore all'avvio, non un task che non avanza dopo la pubblicazione.
        this.technicalGroup = technicalGroup == null || technicalGroup.isBlank()
                ? null : BpmnTechnicalGroupAssigner.requireValidGroup(technicalGroup);
    }

    /** Errore di un passo: codice stabile per la versione fallita + dettaglio. */
    private static final class StepFailure extends RuntimeException {
        final String code;

        StepFailure(String code, String detail, Throwable cause) {
            super(detail, cause);
            this.code = code;
        }
    }

    /** Stato condiviso col thread di pubblicazione, per ripulire anche dopo un timeout. */
    private static final class Run {
        volatile boolean containerTouched;
        /** Impostato dopo un timeout: il thread, quando termina, ripulisce da sé ciò che ha creato in ritardo. */
        volatile boolean abandoned;
        volatile Long instanceId;
    }

    @Override
    public BpmnProcessVersion publish(String tenantId, String id, String user) {
        BpmnProcessVersion current = repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
        switch (current.getStatus()) {
            case PUBLISHED, FAILED, UNPUBLISHED -> {
                return stripContent(current);
            }
            case PUBLISHING -> throw new BusinessRuleViolationException("Pubblicazione già in corso",
                    BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE);
            default -> {
            }
        }
        BpmnProcessVersion claimed = repository.claimForPublication(tenantId, id, user);
        String containerId = containerId(tenantId, claimed);
        Run run = new Run();
        Future<String> future = EXECUTOR.submit(() -> {
            try {
                execute(tenantId, claimed, containerId, run);
            } finally {
                // Una chiamata KIE non interrompibile può concludersi dopo il timeout, creando container o
                // istanza quando la pulizia del chiamante è già passata: la versione è FAILED, quindi si ripulisce qui.
                if (run.abandoned) {
                    cleanup(tenantId, containerId, run);
                }
            }
            return containerId;
        });
        try {
            future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            return stripContent(repository.markPublished(tenantId, id, containerId, user));
        } catch (TimeoutException e) {
            run.abandoned = true;
            future.cancel(true);
            cleanup(tenantId, containerId, run);
            return fail(tenantId, id, user, FAILURE_TIMEOUT,
                    "Pubblicazione non completata entro " + timeout.toSeconds() + " secondi");
        } catch (InterruptedException e) {
            run.abandoned = true;
            future.cancel(true);
            cleanup(tenantId, containerId, run);
            Thread.currentThread().interrupt();
            fail(tenantId, id, user, FAILURE_UNEXPECTED, "Pubblicazione interrotta");
            throw new IllegalStateException("Pubblicazione interrotta", e);
        } catch (ExecutionException e) {
            cleanup(tenantId, containerId, run);
            Throwable cause = e.getCause();
            if (cause instanceof StepFailure sf) {
                return fail(tenantId, id, user, sf.code, sf.getMessage());
            }
            log.error("Pubblicazione {} fallita in modo inatteso", id, cause);
            return fail(tenantId, id, user, FAILURE_UNEXPECTED, String.valueOf(cause));
        }
    }

    @Override
    public java.util.List<BpmnProcessVersion> recoverStalePublications(String tenantId, String user) {
        // Un tentativo vivo termina da solo entro il timeout: oltre timeout + margine è orfano.
        java.util.Date limit = new java.util.Date(System.currentTimeMillis() - timeout.toMillis() - STALE_GRACE.toMillis());
        java.util.List<BpmnProcessVersion> recovered = new java.util.ArrayList<>();
        for (BpmnProcessVersion stale : repository.findStalePublishing(tenantId, limit)) {
            try {
                if (stale.getVersion() != null) {
                    removeResidues(tenantId, containerId(tenantId, stale));
                }
                recovered.add(fail(tenantId, stale.getId(), user, FAILURE_INTERRUPTED,
                        "Pubblicazione interrotta da un riavvio del servizio: container e istanze residui rimossi"));
                log.warn("Pubblicazione {} (processo {}) riconciliata come FAILED", stale.getId(), stale.getProcessKey());
            } catch (RuntimeException e) {
                log.warn("Recupero della pubblicazione {} non riuscito, resta in corso: {}", stale.getId(), e.getMessage());
            }
        }
        return recovered;
    }

    /**
     * Serializzata: due richieste sulla stessa versione non devono creare o rimuovere il container l'una
     * all'altra (operazione amministrativa rara).
     */
    @Override
    public synchronized Republication republish(String tenantId, String id, String user) {
        BpmnProcessVersion v = repository.findById(tenantId, id).orElseThrow(() -> new ResourceNotFoundBusinessException(
                "Versione del processo non trovata", BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE));
        if (v.getStatus() != Status.PUBLISHED && v.getStatus() != Status.UNPUBLISHED) {
            throw new BusinessRuleViolationException("La versione è in stato " + v.getStatus()
                    + ": si ripubblicano solo versioni pubblicate o ritirate",
                    BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE);
        }
        String containerId = containerId(tenantId, v);
        // Il container registrato è quello a cui sono legate le istanze: se non coincide si rifiuta.
        if (!containerId.equals(v.getContainerId())) {
            throw republishFailed(v, "container registrato " + v.getContainerId() + " diverso da quello atteso " + containerId, null);
        }
        Optional<ContainerState> existing = container.findContainer(tenantId, containerId);
        boolean created = false;
        if (existing.isEmpty() || !existing.get().started()) {
            restoreContainer(tenantId, v, containerId, existing.isPresent());
            created = true;
        }
        if (v.getStatus() == Status.PUBLISHED) {
            if (created) {
                log.info("Versione {} del processo {}: container {} assente su KIE, ricreato", v.getVersion(),
                        v.getProcessKey(), containerId);
            }
            return new Republication(stripContent(v), created);
        }
        log.info("Versione {} del processo {} ripubblicata nel container {}", v.getVersion(), v.getProcessKey(), containerId);
        return new Republication(stripContent(repository.markRepublished(tenantId, id, user)), true);
    }

    /** Ricrea il container della versione e attende STARTED; se non ci riesce rimuove quanto creato e rifiuta. */
    private void restoreContainer(String tenant, BpmnProcessVersion v, String containerId, boolean staleExists) {
        String artifactId = artifactId(tenant, v);
        String version = version(v);
        boolean touched = false;
        try {
            if (!container.artifactInstalled(GROUP_ID, artifactId, version)) {
                // Artefatto assente (repository ripulito o diverso): si ricostruisce dal BPMN archiviato della versione.
                String bpmn = BpmnProcessIdentity.apply(v.getBpmn(), v.getProcessKey(), v.getName());
                container.installArtifact(new BpmnKjarBuilder(technicalGroup)
                        .build(bpmn, v.getSvg(), GROUP_ID, artifactId, version, tenant));
            }
            if (staleExists) {
                // Container presente ma non STARTED (es. FAILED): si ricrea invece di riusarlo.
                touched = true;
                container.disposeContainer(tenant, containerId);
            }
            touched = true;
            ContainerState declared = container.createContainer(tenant, containerId, GROUP_ID, artifactId, version);
            if (declared != null && "FAILED".equals(declared.status())) {
                throw new IllegalStateException("il server ha rifiutato il container: " + declared.message());
            }
            long deadline = System.currentTimeMillis() + timeout.toMillis();
            ContainerState last = null;
            while (System.currentTimeMillis() < deadline) {
                last = container.findContainer(tenant, containerId).orElse(null);
                if (last != null && last.started()) {
                    return;
                }
                if (last != null && "FAILED".equals(last.status())) {
                    throw new IllegalStateException("container in stato FAILED: " + last.message());
                }
                Thread.sleep(pollInterval.toMillis());
            }
            throw new IllegalStateException("container non STARTED entro " + timeout.toSeconds() + " secondi (stato: "
                    + (last == null ? "assente" : last.status()) + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            disposeQuietly(tenant, containerId, touched);
            throw republishFailed(v, "interrotta", e);
        } catch (RuntimeException e) {
            disposeQuietly(tenant, containerId, touched);
            throw republishFailed(v, e.getMessage(), e);
        }
    }

    private void disposeQuietly(String tenant, String containerId, boolean touched) {
        if (!touched) return;
        try {
            if (container.findContainer(tenant, containerId).isPresent()) {
                container.disposeContainer(tenant, containerId);
            }
        } catch (RuntimeException e) {
            log.warn("Pulizia container {} fallita: {}", containerId, e.getMessage());
        }
    }

    private static BusinessRuleViolationException republishFailed(BpmnProcessVersion v, String detail, Throwable cause) {
        log.warn("Ripubblicazione della versione {} del processo {} non riuscita: {}", v.getVersion(), v.getProcessKey(),
                detail, cause);
        return new BusinessRuleViolationException("Ripubblicazione non riuscita: " + detail,
                BusinessExceptionErrorCode.BPMN_PROCESS_REPUBLISH_FAILED_ERROR_CODE);
    }

    /** Come cleanup, ma verifica l'esito: se un residuo resta, lancia e la versione non viene chiusa. */
    private void removeResidues(String tenant, String containerId) {
        if (!container.containerExists(tenant, containerId)) {
            return;
        }
        for (Long instanceId : container.listActiveInstanceIds(tenant, containerId)) {
            container.abortInstance(tenant, containerId, instanceId);
        }
        container.disposeContainer(tenant, containerId);
        if (container.containerExists(tenant, containerId)) {
            throw new IllegalStateException("Container " + containerId + " ancora presente dopo la rimozione");
        }
    }

    private void execute(String tenant, BpmnProcessVersion v, String containerId, Run run) {
        BpmnKjarBuilder.BuildResult kjar;
        try {
            BpmnSvgValidator.requireValid(v.getSvg());
        } catch (IllegalArgumentException e) {
            throw new StepFailure(FAILURE_IMAGE_MISSING, e.getMessage(), e);
        }
        try {
            // Bozze salvate prima dell'allineamento possono avere ancora id/nome «default»: il processo pubblicato
            // ha sempre id = chiave e nome = nome della versione.
            String bpmn = BpmnProcessIdentity.apply(v.getBpmn(), v.getProcessKey(), v.getName());
            kjar = new BpmnKjarBuilder(technicalGroup).build(bpmn, v.getSvg(), GROUP_ID, artifactId(tenant, v), version(v), tenant);
        } catch (BpmnKjarBuilder.BuildException e) {
            throw new StepFailure(FAILURE_BPMN_INVALID, "Il BPMN contiene errori bloccanti: "
                    + e.getIssues().stream().map(i -> i.code() + (i.elementId() == null ? "" : "@" + i.elementId()))
                    .collect(java.util.stream.Collectors.joining(", ")), e);
        } catch (RuntimeException e) {
            throw new StepFailure(FAILURE_BPMN_INVALID, e.getMessage(), e);
        }
        if (!kjar.technicalGroupSkippedTaskIds().isEmpty()) {
            log.warn("Processo {}: GroupId da variabile nei task {}, gruppo tecnico '{}' non aggiunto; "
                            + "il valore a runtime deve includerlo perché il motore possa prendere in carico i task",
                    v.getProcessKey(), kjar.technicalGroupSkippedTaskIds(), technicalGroup);
        }
        try {
            container.installArtifact(kjar);
        } catch (RuntimeException e) {
            throw new StepFailure(FAILURE_ARTIFACT_INSTALL, e.getMessage(), e);
        }
        deployAndWait(tenant, containerId, kjar, run);

        var process = container.findProcess(tenant, containerId, kjar.processId()).orElseThrow(() -> new StepFailure(
                FAILURE_PROCESS_NOT_IN_CATALOG, "Il processo " + kjar.processId() + " non risulta nel catalogo del container "
                + containerId, null));
        try {
            String image = container.getProcessImage(tenant, containerId, kjar.processId());
            BpmnSvgValidator.requireValid(image);
        } catch (RuntimeException e) {
            throw new StepFailure(FAILURE_IMAGE_MISSING,
                    "Il container non serve un diagramma SVG valido del processo: " + e.getMessage(), e);
        }
        long instanceId;
        try {
            Map<String, Object> variables = defaults(process.variables());
            // Gli script che girano prima della prima attesa (avvisi RUNS_DURING_TEST_START) possono saltare
            // gli effetti esterni controllando questa variabile.
            variables.put(BpmnTestStartAnalyzer.TEST_START_VARIABLE, Boolean.TRUE);
            instanceId = container.startInstance(tenant, containerId, kjar.processId(), variables);
        } catch (RuntimeException e) {
            throw new StepFailure(FAILURE_INSTANCE_START, "Avvio dell'istanza di prova fallito: " + e.getMessage(), e);
        }
        run.instanceId = instanceId;
        try {
            // Un processo senza stati di attesa è già concluso al ritorno dell'avvio: non c'è niente da abortire.
            Integer state = container.findInstanceState(tenant, instanceId).orElseThrow(() -> new StepFailure(
                    FAILURE_INSTANCE_START, "Istanza di prova " + instanceId + " non trovata dopo l'avvio", null));
            if (state == INSTANCE_ACTIVE || state == INSTANCE_SUSPENDED) {
                container.abortInstance(tenant, containerId, instanceId);
                state = container.findInstanceState(tenant, instanceId).orElse(null);
                if (state == null || state != INSTANCE_ABORTED) {
                    throw new StepFailure(FAILURE_INSTANCE_CLEANUP,
                            "Istanza di prova ancora in stato " + state + " dopo l'abort", null);
                }
            } else if (state != INSTANCE_COMPLETED && state != INSTANCE_ABORTED) {
                throw new StepFailure(FAILURE_INSTANCE_START, "Istanza di prova in stato inatteso " + state, null);
            }
            run.instanceId = null;
            long active = container.countActiveInstances(tenant, containerId);
            if (active != 0) {
                throw new StepFailure(FAILURE_INSTANCE_CLEANUP, "Dopo la prova restano " + active + " istanze attive", null);
            }
        } catch (RuntimeException e) {
            if (e instanceof StepFailure) throw e;
            throw new StepFailure(FAILURE_INSTANCE_CLEANUP, "Rimozione dell'istanza di prova fallita: " + e.getMessage(), e);
        }
    }

    private void deployAndWait(String tenant, String containerId, BpmnKjarBuilder.BuildResult kjar, Run run) {
        try {
            var existing = container.findContainer(tenant, containerId);
            if (existing.isPresent() && !existing.get().started()) {
                // Residuo di un tentativo precedente: si ricrea invece di riusarlo.
                run.containerTouched = true;
                container.disposeContainer(tenant, containerId);
                existing = java.util.Optional.empty();
            }
            if (existing.isEmpty()) {
                run.containerTouched = true;
                ContainerState declared = container.createContainer(tenant, containerId, kjar);
                if (declared != null && "FAILED".equals(declared.status())) {
                    throw new StepFailure(FAILURE_CONTAINER_DEPLOY, "Il server ha rifiutato il container: " + declared.message(), null);
                }
            }
        } catch (StepFailure e) {
            throw e;
        } catch (RuntimeException e) {
            throw new StepFailure(FAILURE_CONTAINER_DEPLOY, "Distribuzione del container fallita: " + e.getMessage(), e);
        }
        // Una risposta positiva non basta: lo stato va riletto finché è STARTED (o definitivamente non lo è).
        ContainerState last = null;
        try {
            while (!Thread.currentThread().isInterrupted()) {
                last = container.findContainer(tenant, containerId).orElse(null);
                if (last != null && last.started()) {
                    return;
                }
                if (last != null && "FAILED".equals(last.status())) {
                    throw new StepFailure(FAILURE_CONTAINER_NOT_STARTED, "Container in stato FAILED: " + last.message(), null);
                }
                Thread.sleep(pollInterval.toMillis());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        throw new StepFailure(FAILURE_CONTAINER_NOT_STARTED, "Container non STARTED (stato: "
                + (last == null ? "assente" : last.status()) + ")", null);
    }

    /** Rimuove istanza di prova e container creati da questo tentativo; mai propaga errori. */
    private synchronized void cleanup(String tenant, String containerId, Run run) {
        if (run.instanceId != null) {
            try {
                container.abortInstance(tenant, containerId, run.instanceId);
            } catch (RuntimeException e) {
                log.warn("Pulizia istanza {} fallita: {}", run.instanceId, e.getMessage());
            }
        }
        if (run.containerTouched) {
            try {
                if (container.findContainer(tenant, containerId).isPresent()) {
                    container.disposeContainer(tenant, containerId);
                }
            } catch (RuntimeException e) {
                log.warn("Pulizia container {} fallita: {}", containerId, e.getMessage());
            }
        }
    }

    private BpmnProcessVersion fail(String tenant, String id, String user, String code, String detail) {
        String trimmed = detail == null ? null : detail.length() > DETAIL_MAX ? detail.substring(0, DETAIL_MAX) : detail;
        return stripContent(repository.markFailed(tenant, id, code, trimmed, user));
    }

    /** Valori neutri per le variabili dichiarate; i tipi non riconosciuti restano non valorizzati. */
    static Map<String, Object> defaults(Map<String, String> declared) {
        Map<String, Object> values = new HashMap<>();
        if (declared == null) return values;
        declared.forEach((name, type) -> {
            String simple = type == null ? "" : type.substring(type.lastIndexOf('.') + 1);
            switch (simple) {
                case "String" -> values.put(name, "");
                case "Integer", "int" -> values.put(name, 0);
                case "Long", "long" -> values.put(name, 0L);
                case "Double", "double", "Float", "float" -> values.put(name, 0.0);
                case "Boolean", "boolean" -> values.put(name, Boolean.FALSE);
                default -> {
                }
            }
        });
        return values;
    }

    static String version(BpmnProcessVersion v) {
        return "1.0." + v.getVersion();
    }

    static String artifactId(String tenant, BpmnProcessVersion v) {
        return (tenant + "." + v.getProcessKey()).replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    static String containerId(String tenant, BpmnProcessVersion v) {
        return artifactId(tenant, v) + "_" + version(v);
    }

    private static BpmnProcessVersion stripContent(BpmnProcessVersion v) {
        v.setBpmn(null);
        v.setSvg(null);
        return v;
    }
}
