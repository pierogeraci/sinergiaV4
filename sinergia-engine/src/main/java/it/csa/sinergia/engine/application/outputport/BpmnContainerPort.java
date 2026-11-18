package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder;

import java.util.Map;
import java.util.Optional;

/**
 * Accesso al server dei workflow (KIE) per pubblicare una versione di processo. Ogni metodo fallisce con
 * un'eccezione se il server non risponde o rifiuta: un esito positivo va sempre verificato con una lettura.
 */
public interface BpmnContainerPort {

    /** Stato del container come lo riporta il server (es. STARTED, FAILED, CREATING). */
    record ContainerState(String status, String message) {
        public boolean started() {
            return "STARTED".equals(status);
        }
    }

    /** Processo presente nel catalogo del container, con le variabili che il server ha letto dal BPMN. */
    record ProcessInfo(String processId, Map<String, String> variables) {
    }

    /** Rende disponibile il KJAR al server. Idempotente: stessi byte = nessuna modifica; byte diversi = errore. */
    void installArtifact(BpmnKjarBuilder.BuildResult kjar);

    /** Vero se il KJAR (jar e pom) di questa versione è già nel repository Maven letto dal server. */
    boolean artifactInstalled(String groupId, String artifactId, String version);

    Optional<ContainerState> findContainer(String tenantId, String containerId);

    /**
     * Conferma affidabile dell'esistenza del container, dall'elenco del server. A differenza di
     * {@link #findContainer} lancia un'eccezione se il server non risponde: l'assenza è sempre confermata.
     */
    boolean containerExists(String tenantId, String containerId);

    /** Chiede la creazione del container (il server compila il BPMN) e restituisce lo stato dichiarato. */
    default ContainerState createContainer(String tenantId, String containerId, BpmnKjarBuilder.BuildResult kjar) {
        return createContainer(tenantId, containerId, kjar.groupId(), kjar.artifactId(), kjar.version());
    }

    /** Come sopra, per un artefatto già installato nel repository Maven (es. ripubblicazione della stessa versione). */
    ContainerState createContainer(String tenantId, String containerId, String groupId, String artifactId, String version);

    void disposeContainer(String tenantId, String containerId);

    Optional<ProcessInfo> findProcess(String tenantId, String containerId, String processId);

    /** Immagine SVG servita dal container, o null se assente. */
    String getProcessImage(String tenantId, String containerId, String processId);

    long startInstance(String tenantId, String containerId, String processId, Map<String, Object> variables);

    void abortInstance(String tenantId, String containerId, long instanceId);

    /**
     * Stato dell'istanza come lo riporta il server (1 attiva, 2 completata, 3 abortita, 4 sospesa), vuoto se
     * il server non la conosce. Un processo senza stati di attesa termina già durante l'avvio.
     */
    Optional<Integer> findInstanceState(String tenantId, long instanceId);

    /** Identificativi delle istanze attive (o sospese) del container. */
    java.util.List<Long> listActiveInstanceIds(String tenantId, String containerId);

    /** Numero di istanze attive del container. */
    long countActiveInstances(String tenantId, String containerId);
}
