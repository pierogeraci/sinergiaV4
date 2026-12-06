package it.csa.sinergia.engine.infrastructure.jbpmn;

import it.csa.sinergia.engine.application.outputport.BpmnContainerPort;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder.BuildResult;
import it.csa.sinergia.engine.infrastructure.workflow.KieServicesClientFactory;
import lombok.RequiredArgsConstructor;
import org.kie.server.api.model.KieContainerResource;
import org.kie.server.api.model.KieContainerStatus;
import org.kie.server.api.model.ReleaseId;
import org.kie.server.api.model.ServiceResponse;
import org.kie.server.api.model.definition.ProcessDefinition;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.ProcessServicesClient;
import org.kie.server.client.QueryServicesClient;
import org.kie.server.client.UIServicesClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pubblicazione dei processi su KIE Server (REST) con KJAR installato nel repository Maven letto da KIE. */
@Component
@RequiredArgsConstructor
public class KieBpmnContainerAdapter implements BpmnContainerPort {

    /** Stati attivi delle istanze KIE: 1 = ACTIVE, 4 = SUSPENDED. */
    private static final List<Integer> ACTIVE = List.of(1, 4);

    private final KieServicesClientFactory clientFactory;

    @Value("${sinergia.engine.config.bpmn.maven-repository:${user.home}/.m2/repository}")
    private String mavenRepository;

    @Override
    public void installArtifact(BuildResult kjar) {
        Path dir = artifactDir(kjar.groupId(), kjar.artifactId(), kjar.version());
        try {
            Files.createDirectories(dir);
            writeOnce(dir.resolve(kjar.artifactId() + "-" + kjar.version() + ".jar"), kjar.jarBytes());
            writeOnce(dir.resolve(kjar.artifactId() + "-" + kjar.version() + ".pom"),
                    kjar.pomXml().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Installazione dell'artefatto fallita: " + e.getMessage(), e);
        }
    }

    private Path artifactDir(String groupId, String artifactId, String version) {
        Path root = Path.of(mavenRepository).toAbsolutePath().normalize();
        Path dir = root.resolve(groupId.replace('.', '/')).resolve(artifactId).resolve(version).normalize();
        if (!dir.startsWith(root)) {
            throw new IllegalStateException("Percorso dell'artefatto fuori dal repository Maven");
        }
        return dir;
    }

    /** Un artefatto già presente identico è un nuovo tentativo; diverso significa versione non immutabile. */
    private static void writeOnce(Path target, byte[] content) throws IOException {
        if (Files.exists(target)) {
            if (!Arrays.equals(Files.readAllBytes(target), content)) {
                throw new IllegalStateException("Artefatto diverso già presente: " + target.getFileName());
            }
            return;
        }
        Path temp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, content);
            // Senza REPLACE_EXISTING: se un altro tentativo ha scritto nel frattempo, il rename fallisce
            // (FileAlreadyExists/AtomicMoveNotSupported) e si riconfronta il contenuto.
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (FileAlreadyExistsException e) {
            writeOnce(target, content);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Override
    public Optional<ContainerState> findContainer(String tenantId, String containerId) {
        ServiceResponse<KieContainerResource> response = kie(tenantId).getContainerInfo(containerId);
        if (response.getType() != ServiceResponse.ResponseType.SUCCESS || response.getResult() == null) {
            return Optional.empty();
        }
        return Optional.of(state(response.getResult()));
    }

    @Override
    public boolean containerExists(String tenantId, String containerId) {
        ServiceResponse<org.kie.server.api.model.KieContainerResourceList> response =
                kie(tenantId).listContainers();
        if (response == null || response.getType() != ServiceResponse.ResponseType.SUCCESS || response.getResult() == null) {
            throw new IllegalStateException("Elenco dei container non disponibile: "
                    + (response == null ? "nessuna risposta" : response.getMsg()));
        }
        var list = response.getResult().getContainers();
        return list != null && list.stream().anyMatch(c -> containerId.equals(c.getContainerId()));
    }

    @Override
    public boolean artifactInstalled(String groupId, String artifactId, String version) {
        Path dir = artifactDir(groupId, artifactId, version);
        return Files.isRegularFile(dir.resolve(artifactId + "-" + version + ".jar"))
                && Files.isRegularFile(dir.resolve(artifactId + "-" + version + ".pom"));
    }

    @Override
    public ContainerState createContainer(String tenantId, String containerId, String groupId, String artifactId,
                                          String version) {
        KieContainerResource resource = new KieContainerResource(containerId,
                new ReleaseId(groupId, artifactId, version));
        ServiceResponse<KieContainerResource> response = kie(tenantId).createContainer(containerId, resource);
        if (response.getType() != ServiceResponse.ResponseType.SUCCESS) {
            return new ContainerState("FAILED", response.getMsg());
        }
        return state(response.getResult());
    }

    @Override
    public void disposeContainer(String tenantId, String containerId) {
        ServiceResponse<Void> response = kie(tenantId).disposeContainer(containerId);
        if (response.getType() != ServiceResponse.ResponseType.SUCCESS) {
            throw new IllegalStateException("Rimozione del container fallita: " + response.getMsg());
        }
    }

    @Override
    public Optional<ProcessInfo> findProcess(String tenantId, String containerId, String processId) {
        List<ProcessDefinition> definitions = kie(tenantId).getServicesClient(QueryServicesClient.class)
                .findProcessesByContainerId(containerId, 0, 200);
        if (definitions == null || definitions.stream().noneMatch(d -> processId.equals(d.getId()))) {
            return Optional.empty();
        }
        ProcessDefinition detail = kie(tenantId).getServicesClient(ProcessServicesClient.class)
                .getProcessDefinition(containerId, processId);
        return Optional.of(new ProcessInfo(processId,
                detail == null || detail.getProcessVariables() == null ? Map.of() : detail.getProcessVariables()));
    }

    @Override
    public String getProcessImage(String tenantId, String containerId, String processId) {
        try {
            return kie(tenantId).getServicesClient(UIServicesClient.class).getProcessImage(containerId, processId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public long startInstance(String tenantId, String containerId, String processId, Map<String, Object> variables) {
        return kie(tenantId).getServicesClient(ProcessServicesClient.class).startProcess(containerId, processId, variables);
    }

    @Override
    public void abortInstance(String tenantId, String containerId, long instanceId) {
        kie(tenantId).getServicesClient(ProcessServicesClient.class).abortProcessInstance(containerId, instanceId);
    }

    @Override
    public List<Long> listActiveInstanceIds(String tenantId, String containerId) {
        // Tutte le pagine: una lista troncata farebbe sembrare inutilizzato un workflow con istanze attive.
        QueryServicesClient query = kie(tenantId).getServicesClient(QueryServicesClient.class);
        List<Long> ids = new java.util.ArrayList<>();
        for (int page = 0; ; page++) {
            var found = query.findProcessInstancesByContainerId(containerId, ACTIVE, page, INSTANCE_PAGE_SIZE);
            if (found == null || found.isEmpty()) {
                return ids;
            }
            found.forEach(i -> ids.add(i.getId()));
            if (found.size() < INSTANCE_PAGE_SIZE) {
                return ids;
            }
        }
    }

    private static final int INSTANCE_PAGE_SIZE = 500;

    @Override
    public Optional<Integer> findInstanceState(String tenantId, long instanceId) {
        try {
            var instance = kie(tenantId).getServicesClient(QueryServicesClient.class).findProcessInstanceById(instanceId);
            return instance == null ? Optional.empty() : Optional.ofNullable(instance.getState());
        } catch (org.kie.server.api.exception.KieServicesHttpException e) {
            if (e.getHttpCode() != null && e.getHttpCode() == 404) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public long countActiveInstances(String tenantId, String containerId) {
        Long count = kie(tenantId).getServicesClient(QueryServicesClient.class)
                .countProcessInstancesByContainerId(containerId, ACTIVE);
        if (count == null) {
            throw new IllegalStateException("Il server KIE non ha restituito il conteggio delle istanze");
        }
        return count;
    }

    private KieServicesClient kie(String tenantId) {
        return clientFactory.getClientForTenant(tenantId);
    }

    private static ContainerState state(KieContainerResource r) {
        KieContainerStatus status = r.getStatus();
        String message = r.getMessages() == null ? null : r.getMessages().toString();
        return new ContainerState(status == null ? null : status.name(), message);
    }
}
