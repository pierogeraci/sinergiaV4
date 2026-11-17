package it.csa.sinergia.engine.infrastructure.workflow;


import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.ProcessDefinitionModel;
import it.csa.sinergia.engine.infrastructure.mapper.ProcessDefinitionModelToJbpmProcessDefinition;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.kie.api.task.model.Status;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.definition.ProcessDefinition;
import org.kie.server.api.model.instance.ProcessInstance;
import org.kie.server.api.model.instance.TaskInstance;
import org.kie.server.api.model.instance.TaskSummary;
import org.kie.server.client.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@Component
@Slf4j
public class JbpmWorkflowEngine implements WorkflowEngineOutputPort {

    @Value("${sinergia.engine.config.bpmn.kie-query-page-size}")
    private Integer pageSize;

    /** Gruppo tecnico aggiunto ai task umani in pubblicazione: citato nella diagnostica dei rifiuti KIE. */
    @Value("${sinergia.engine.config.bpmn.task-technical-group:}")
    private String technicalGroup;

    private final KieServicesClientFactory kieServicesClientFactory;
    private final ProcessDefinitionModelToJbpmProcessDefinition processDefinitionMapper;


    public JbpmWorkflowEngine(KieServicesClientFactory kieServicesClientFactory, ProcessDefinitionModelToJbpmProcessDefinition processDefinitionMapper) {
        this.kieServicesClientFactory = kieServicesClientFactory;
        this.processDefinitionMapper = processDefinitionMapper;
    }

    @Override
    public Long startProcessInstance(String containerId, String processId, String tenantId, Map<String, Object> variables) {

        Long processInstanceId = -1L;

        try {
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            ProcessServicesClient processServicesClient = kieServicesClient.getServicesClient(ProcessServicesClient.class);
            processInstanceId = (variables == null || variables.isEmpty())
                    ? processServicesClient.startProcess(containerId, processId)
                    : processServicesClient.startProcess(containerId, processId, variables);

        } catch (Exception e) {
            log.error("Failed to start process instance caused by {}", e.getMessage(), e);
            throw new TechnicalException("Failed to start process instance caused by : " + e.getMessage(), TECHNICAL_ERROR_FAILED_START_PROCESS_ERROR_CODE, e);
        }
        return processInstanceId;
    }

    @Override
    public void setProcessVariables(String containerId, Long processInstanceId, Map<String, Object> variables, String tenantId) {
        if (variables == null || variables.isEmpty()) {
            return;
        }
        try {
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            ProcessServicesClient processServicesClient = kieServicesClient.getServicesClient(ProcessServicesClient.class);
            processServicesClient.setProcessVariables(containerId, processInstanceId, variables);
        } catch (Exception e) {
            log.error("Failed to set process variables on instance {} caused by {}", processInstanceId, e.getMessage(), e);
            throw new TechnicalException("Failed to set process variables caused by : " + e.getMessage(), TECHNICAL_ERROR_FAILED_START_PROCESS_ERROR_CODE, e);
        }
    }

    @Override
    public Optional<ProcessInstance> getProcessInstanceById(String containerId, Long processInstanceId, String tenantId){
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            ProcessServicesClient processServicesClient = kieServicesClient.getServicesClient(ProcessServicesClient.class);
            ProcessInstance processInstance = processServicesClient.getProcessInstance(containerId, processInstanceId);
            return Optional.of(processInstance);
        }catch(Exception ex){
            if (ex.getMessage() != null && ex.getMessage().contains("Unable to find process instance with id")) {
                return Optional.empty();
            }
            throw new TechnicalException("Failed to retrive process instance with id = " + processInstanceId + " on container " + containerId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<List<TaskSummary>> getReadyTasks(Long processInstanceId, int page, String tenantId){

        List<String> statusFilterList = List.of(Status.Ready.name());

        List<TaskSummary> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            result = userTaskServicesClient.findTasksByStatusByProcessInstanceId(processInstanceId, statusFilterList, page, pageSize);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the ready task list on process instance with id = " + processInstanceId + " caused by " + ex.getMessage(),TECHNICAL_ERROR_FAILED_RETRIVE_READY_TASK_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<List<TaskSummary>> getReservedTasks(Long processInstanceId, int page, String tenantId) {
        List<String> stati = List.of(Status.Reserved.name());

        List<TaskSummary> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            result =   userTaskServicesClient.findTasksByStatusByProcessInstanceId(processInstanceId, stati, page, 10);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the reserved task list on process instance with id = " + processInstanceId + " caused by " + ex.getMessage(),TECHNICAL_ERROR_FAILED_RETRIVE_RESERVED_TASK_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<List<TaskSummary>> getInProgressTasks(Long processInstanceId, int page, String tenantId) {
        List<String> stati = List.of(Status.InProgress.name());

        List<TaskSummary> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            result = userTaskServicesClient.findTasksByStatusByProcessInstanceId(processInstanceId, stati, 0, 10);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the in progress task list on process instance with id = " + processInstanceId + " caused by " + ex.getMessage(),TECHNICAL_ERROR_FAILED_RETRIVE_INPROGRESS_TASK_ERROR_CODE, ex);
        }
    }
    /**
     * KIE rifiuta le operazioni sul task (403, "does not have permissions") quando l'utente tecnico del tenant non è
     * potential owner: di norma perché non possiede il gruppo tecnico aggiunto in pubblicazione, o perché il processo
     * è stato pubblicato prima dell'aggiunta automatica e il task ha solo gruppi di business.
     */
    void logIfTechnicalGroupDenied(String operation, String containerId, Long taskId, Exception e) {
        if (!isPermissionDenied(e)) return;
        log.error("KIE ha negato '{}' sul task {} del container {} all'utente tecnico del tenant: l'utente KIE deve "
                        + "possedere il gruppo tecnico '{}' (sinergia.engine.config.bpmn.task-technical-group) e il "
                        + "processo deve essere stato pubblicato con l'aggiunta automatica del gruppo",
                operation, taskId, containerId, StringUtils.isBlank(technicalGroup) ? "<non configurato>" : technicalGroup);
    }

    static boolean isPermissionDenied(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            String message = t.getMessage();
            if (message != null && (message.contains("does not have permissions")
                    || message.contains("PermissionDeniedException") || message.contains("Error code: 403"))) {
                return true;
            }
            if (t.getClass().getSimpleName().equals("PermissionDeniedException")) return true;
        }
        return false;
    }

    @Override
    public String assignTask(String containerId, Long taskId, String userId, String tenantId) {
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            userTaskServicesClient.claimTask(containerId, taskId, userId);
        }catch (Exception e){
            logIfTechnicalGroupDenied("Claim", containerId, taskId, e);
            log.error("Failed to assignTask instance caused by {}", e.getMessage(), e);
            throw new TechnicalException("Failed to assignTask instance caused by : " + e.getMessage(), TECHNICAL_ERROR_FAILED_ASSIGN_TASK_ERROR_CODE, e);
        }
        return "task + "+ taskId + " assigned";
    }

    @Override
    public String startTask(String containerId, Long taskId, String userId, String tenantId) {

        try {
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            userTaskServicesClient.startTask(containerId, taskId, userId);
        }catch (Exception e){
            logIfTechnicalGroupDenied("Start", containerId, taskId, e);
            log.error("Failed to startTask instance caused by {}", e.getMessage(), e);
            throw new TechnicalException("Failed to startTask instance caused by : " + e.getMessage(), TECHNICAL_ERROR_FAILED_START_TASK_ERROR_CODE,e);
        }
        return "task + "+ taskId + " started";
    }


    @Override
    public String completeTask(String containerId, Long taskId, String userId, Map<String, Object> params, String tenantId) {

        try {
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            userTaskServicesClient.completeTask(containerId, taskId, userId, params);
        }catch (Exception e){
            logIfTechnicalGroupDenied("Complete", containerId, taskId, e);
            log.error("Failed to completeTask instance caused by {}", e.getMessage(), e);
            throw new TechnicalException("Failed to completeTask instance caused by : " + e.getMessage(), TECHNICAL_ERROR_FAILED_COMPLETE_TASK_ERROR_CODE,e);
        }
        return "task + "+ taskId + " completed";
    }

    @Override
    public Optional<List<TaskSummary>> getCompletedTasks(Long processInstanceId, int page, String tenantId) {
        List<String> stati = List.of(Status.Completed.name());

        List<TaskSummary> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            result =   userTaskServicesClient.findTasksByStatusByProcessInstanceId(processInstanceId, stati, page, 10);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the Completed task list on process instance with id = " + processInstanceId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_COMPLETED_TASK_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<List<ProcessInstance>> findProcessInstances(String containerId, String tenantId) {

        List<ProcessInstance> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            ProcessServicesClient processServicesClient = kieServicesClient.getServicesClient(ProcessServicesClient.class);
            result = processServicesClient.findProcessInstances(containerId,0,Integer.MAX_VALUE);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the  process instance  id  with container = " + containerId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ID_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<TaskInstance> findTaskById(Long taskId, String tenantId) {

        TaskInstance result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UserTaskServicesClient userTaskServicesClient = kieServicesClient.getServicesClient(UserTaskServicesClient.class);
            result =   userTaskServicesClient.findTaskById(taskId);
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the task with id = " + taskId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_TASK_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<List<NodeDefinition>> getProcessNodes(String containerId, String processId, String tenantId) {

        List<NodeDefinition> result;
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            ProcessServicesClient processServicesClient = kieServicesClient.getServicesClient(ProcessServicesClient.class);
            ProcessDefinition processDefinition = processServicesClient.getProcessDefinition(containerId, processId);
            result  = processDefinition.getNodes().stream().toList();
            return Optional.of(result);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the processed Nodes list on process  with id = " + processId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE, ex);
        }
    }



    @Override
    public Optional<String> getProcessInstancesImage(String containerId, Long processInstanceId, String tenantId)  {
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UIServicesClient uiServicesClient = kieServicesClient.getServicesClient(UIServicesClient.class);
            String processInstanceImage = uiServicesClient.getProcessInstanceImage(containerId, processInstanceId);
            return StringUtils.isEmpty(processInstanceImage) ? Optional.empty() : Optional.of(processInstanceImage);
        } catch (Exception ex) {
            if (exceptionChainContains(ex, "Could not find SVG image file")
                    || exceptionChainContains(ex, "Cannot find KieModule")) {
                log.info("Immagine KIE non disponibile per il container {}; recupero dalla versione archiviata", containerId);
                return Optional.empty();
            }
            throw new TechnicalException("Failed to retrive the Process Image on process instance with id = " + processInstanceId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_IMAGE_ERROR_CODE, ex);
        }
    }

    private static boolean exceptionChainContains(Throwable error, String expected) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null && current.getMessage().contains(expected)) return true;
        }
        return false;
    }

    @Override
    public Optional<String> getProcessDefinitionImage(String containerId, String processId, String tenantId)  {
        try{
            KieServicesClient kieServicesClient = this.kieServicesClientFactory.getClientForTenant(tenantId);
            UIServicesClient uiServicesClient = kieServicesClient.getServicesClient(UIServicesClient.class);
            String processInstanceImage = uiServicesClient.getProcessImage(containerId, processId);
            return StringUtils.isEmpty(processInstanceImage) ? Optional.empty() : Optional.of(processInstanceImage);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrive the Process Image on process instance with id = " + processId + " caused by " + ex.getMessage(), TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_IMAGE_ERROR_CODE, ex);
        }
    }


    @Override
    public Optional<List<String>> getRunningContainerIds(String tenantId) {
        try {
            KieServicesClient kieClient = kieServicesClientFactory.getClientForTenant(tenantId);
            var response = kieClient.listContainers();
            if (response == null || response.getResult() == null) {
                log.warn("getRunningContainerIds: risposta KIE Server nulla per tenant '{}'", tenantId);
                return Optional.of(List.of());
            }
            List<String> ids = response.getResult().getContainers().stream()
                    .filter(c -> c.getStatus() != null &&
                                 "STARTED".equalsIgnoreCase(c.getStatus().toString()))
                    .map(c -> c.getContainerId())
                    .distinct()
                    .toList();
            log.debug("getRunningContainerIds tenant '{}': {} container(s): {}", tenantId, ids.size(), ids);
            return Optional.of(ids);
        } catch (Exception ex) {
            log.error("Errore recupero container KIE: {}", ex.getMessage(), ex);
            return Optional.of(List.of());
        }
    }

    @Override
    public Optional<List<ProcessDefinitionModel>> getDeployedProcesses(String tenantId) {
        try {
            KieServicesClient kieClient = kieServicesClientFactory.getClientForTenant(tenantId);
            QueryServicesClient queryServicesClient = kieClient.getServicesClient(QueryServicesClient.class);
            List<ProcessDefinition> allDefinitions = queryServicesClient.findProcesses(0, Integer.MAX_VALUE);

            // Chiave = container + processo: lo stesso id di processo in container diversi
            // (versioni pubblicate dall'editor BPMN) non deve far sparire quello nuovo.
            Map<String, ProcessDefinition> latestDefinitions = allDefinitions.stream()
                    .collect(Collectors.toMap(
                            def -> def.getContainerId() + "\u0000" + def.getId(),
                            Function.identity(),
                            (existing, replacement) -> existing.getVersion().compareTo(replacement.getVersion())  >= 0 ? existing : replacement
                    ));

            return Optional.of(new ArrayList<>(latestDefinitions.values().stream().map(processDefinitionMapper::outputObj2DomainObj).toList()));
        } catch (Exception ex) {
            log.error("Errore recupero process definitions: {}", ex.getMessage(), ex);
            throw new TechnicalException("Errore recupero process definitions: " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_ACTIVE_PROCESSES_ERROR_CODE, ex);
        }
    }

    @Override
    public boolean isProcessInstanceCompleted(String containerId, Long processInstanceId, String tenantId) {
        try {
            return resolveProcessState(containerId, processInstanceId, tenantId)
                    .map(state -> state == org.kie.api.runtime.process.ProcessInstance.STATE_COMPLETED)
                    .orElse(false); // stato non risolvibile (purgato/inesistente) → non possiamo dire che sia completed
        } catch (Exception ex) {
            log.error("Failed to check COMPLETED for process {}: {}", processInstanceId, ex.getMessage(), ex);
            throw new TechnicalException(
                    "Failed to check COMPLETED for process id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ERROR_CODE,
                    ex
            );
        }
    }

    @Override
    public boolean isProcessInstanceAborted(String containerId, Long processInstanceId, String tenantId) {
        try {
            return resolveProcessState(containerId, processInstanceId, tenantId)
                    .map(state -> state == org.kie.api.runtime.process.ProcessInstance.STATE_ABORTED)
                    .orElse(false); // stato non risolvibile → non possiamo dire che sia aborted
        } catch (Exception ex) {
            log.error("Failed to check ABORTED for process {}: {}", processInstanceId, ex.getMessage(), ex);
            throw new TechnicalException(
                    "Failed to check ABORTED for process id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ERROR_CODE,
                    ex
            );
        }
    }

    /**
     * Ritorna la NodeDefinition (statica) corrispondente al task runtime indicato.
     * Match primario su uniqueId (NodeInstance.uniqueId ⇆ NodeDefinition.uniqueId), fallback su id.
     */
    @Override
    public Optional<org.kie.server.api.model.definition.NodeDefinition> findNodeDefinitionByTaskId(Long taskId, String tenantId) {
        try {
            KieServicesClient kie = kieServicesClientFactory.getClientForTenant(tenantId);

            // 1) Task runtime
            UserTaskServicesClient taskClient = kie.getServicesClient(UserTaskServicesClient.class);
            org.kie.server.api.model.instance.TaskInstance task = taskClient.findTaskById(taskId);

            Long processInstanceId = task.getProcessInstanceId();
            Long workItemId       = task.getWorkItemId();
            String containerId    = task.getContainerId();
            String processId      = task.getProcessId();

            if (processInstanceId == null || containerId == null || processId == null) {
                return Optional.empty();
            }

            // 2) NodeInstance della user-task (bridge affidabile via workItemId)
            QueryServicesClient queryClient = kie.getServicesClient(QueryServicesClient.class);
            org.kie.server.api.model.instance.NodeInstance nodeInstance =
                    queryClient.findNodeInstanceByWorkItemId(processInstanceId, workItemId);

            if (nodeInstance == null) {
                // Fallback: cerca tra i nodi attivi matchando per workItemId o (nome + tipo)
                List<org.kie.server.api.model.instance.NodeInstance> activeNodes =
                        queryClient.findActiveNodeInstances(processInstanceId, 0, 200);
                final String taskName = task.getName();
                nodeInstance = activeNodes.stream()
                        .filter(n -> (n.getWorkItemId() != null && n.getWorkItemId().equals(workItemId))
                                || (taskName != null && taskName.equals(n.getName())
                                && "HumanTaskNode".equalsIgnoreCase(n.getNodeType())))
                        .findFirst()
                        .orElse(null);
                if (nodeInstance == null) return Optional.empty();
            }

            // 3) Carica la definizione di processo e matcha nodeId ↔︎ id
            ProcessServicesClient procClient = kie.getServicesClient(ProcessServicesClient.class);
            org.kie.server.api.model.definition.ProcessDefinition procDef =
                    procClient.getProcessDefinition(containerId, processId);

            if (procDef == null || procDef.getNodes() == null) return Optional.empty();

            final org.kie.server.api.model.instance.NodeInstance nodeInstanceFinal = nodeInstance;
            String runtimeNodeId = nodeInstanceFinal.getNodeId();
            return procDef.getNodes().stream()
                    .filter(nd -> runtimeNodeId != null && runtimeNodeId.equals(nd.getId()))
                    .findFirst()
                    .or(() -> procDef.getNodes().stream()
                            .filter(nd -> nd.getName() != null && nd.getName().equals(nodeInstanceFinal.getName())
                                    && nd.getType() != null && nd.getType().equals(nodeInstanceFinal.getNodeType()))
                            .findFirst());

        } catch (Exception ex) {
            log.error("Failed to resolve node definition for task {}: {}", taskId, ex.getMessage(), ex);
            throw new TechnicalException(
                    "Failed to resolve node definition for task " + taskId + " caused by: " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE,
                    ex
            );
        }
    }

    @Override
    public Optional<org.kie.server.api.model.definition.NodeDefinition> findCompletedEndNodeDefinition(String containerId, Long processInstanceId, String tenantId) {
        try {
            KieServicesClient kie = kieServicesClientFactory.getClientForTenant(tenantId);

            Optional<org.kie.server.api.model.instance.NodeInstance> endOpt =
                    findCompletedEndNodeInstance(processInstanceId, tenantId);
            if (endOpt.isEmpty()) return Optional.empty();

            org.kie.server.api.model.instance.NodeInstance endInst = endOpt.get();

            // Recupero processId dalla history (fallback: runtime)
            String processId = null;
            QueryServicesClient query = kie.getServicesClient(QueryServicesClient.class);
            org.kie.server.api.model.instance.ProcessInstance hist =
                    query.findProcessInstanceById(processInstanceId);
            if (hist != null) {
                processId = hist.getProcessId();
            }
            if (processId == null) {
                try {
                    ProcessServicesClient proc = kie.getServicesClient(ProcessServicesClient.class);
                    org.kie.server.api.model.instance.ProcessInstance runtime =
                            proc.getProcessInstance(containerId, processInstanceId);
                    if (runtime != null) {
                        processId = runtime.getProcessId();
                    }
                } catch (Exception ignore) {
                    // istanza non più nel runtime: ok, restiamo senza fallback
                }
            }
            if (processId == null) return Optional.empty();

            // Carico la definizione e matcheo il nodo
            ProcessServicesClient proc = kie.getServicesClient(ProcessServicesClient.class);
            org.kie.server.api.model.definition.ProcessDefinition procDef =
                    proc.getProcessDefinition(containerId, processId);
            if (procDef == null || procDef.getNodes() == null) return Optional.empty();

            return matchEndDefinition(endInst, procDef.getNodes(), processInstanceId);

        } catch (Exception ex) {
            log.error("Failed to resolve end node definition for process instance {}: {}", processInstanceId, ex.getMessage(), ex);
            throw new TechnicalException(
                    "Failed to resolve end node definition for process instance id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE, ex
            );
        }
    }

    /**
     * Collega l'End raggiunto alla sua definizione. Nello storico KIE {@code nodeId} è lo UniqueId
     * BPMN del nodo (testo), mentre {@code NodeDefinition.id} è l'identificativo numerico interno:
     * il confronto va fatto su {@code uniqueId}. Il ripiego su nome e tipo vale solo se il nome è
     * valorizzato e individua un unico nodo; un risultato ambiguo non viene mai scelto.
     */
    static Optional<org.kie.server.api.model.definition.NodeDefinition> matchEndDefinition(
            org.kie.server.api.model.instance.NodeInstance endInst,
            Collection<org.kie.server.api.model.definition.NodeDefinition> nodes,
            Long processInstanceId) {
        if (endInst == null || nodes == null || nodes.isEmpty()) {
            return Optional.empty();
        }
        final String endNodeId = endInst.getNodeId();
        if (endNodeId != null && !endNodeId.isBlank()) {
            List<org.kie.server.api.model.definition.NodeDefinition> byUniqueId = nodes.stream()
                    .filter(nd -> endNodeId.equals(nd.getUniqueId()))
                    .toList();
            if (byUniqueId.size() == 1) {
                return Optional.of(byUniqueId.get(0));
            }
            if (byUniqueId.size() > 1) {
                log.warn("Istanza {}: più nodi con uniqueId {} nella definizione; End non risolto", processInstanceId, endNodeId);
                return Optional.empty();
            }
        }
        final String endNodeName = endInst.getName();
        final String endNodeType = endInst.getNodeType();
        if (endNodeName == null || endNodeName.isBlank() || endNodeType == null) {
            return Optional.empty();
        }
        List<org.kie.server.api.model.definition.NodeDefinition> byNameAndType = nodes.stream()
                .filter(nd -> endNodeName.equals(nd.getName()) && endNodeType.equals(nd.getType()))
                .toList();
        if (byNameAndType.size() == 1) {
            return Optional.of(byNameAndType.get(0));
        }
        if (byNameAndType.size() > 1) {
            log.warn("Istanza {}: più nodi End chiamati '{}'; End non risolto", processInstanceId, endNodeName);
        }
        return Optional.empty();
    }

    @Override
    public Optional<org.kie.server.api.model.instance.NodeInstance> findCompletedEndNodeInstance(Long processInstanceId, String tenantId) {
        try {
            KieServicesClient kie = kieServicesClientFactory.getClientForTenant(tenantId);
            QueryServicesClient query = kie.getServicesClient(QueryServicesClient.class);

            List<org.kie.server.api.model.instance.NodeInstance> completed =
                    query.findCompletedNodeInstances(processInstanceId, 0, 200);

            org.kie.server.api.model.instance.NodeInstance endInst = completed.stream()
                    // end node della definizione
                    .filter(n -> n.getNodeType() != null && "EndNode".equalsIgnoreCase(n.getNodeType()))
                    // FIX: filtra per processInstanceId (oppure elimina questa riga: è già implicito nella query)
                    .filter(n -> n.getProcessInstanceId() != null && n.getProcessInstanceId().equals(processInstanceId))
                    // se mai ci fossero più end-node completati, prendi il più recente
                    .max(java.util.Comparator.comparing(n -> java.util.Optional.ofNullable(n.getDate()).orElse(new java.util.Date(0L))))
                    .orElse(null);

            return java.util.Optional.ofNullable(endInst);

        } catch (Exception ex) {
            log.error("Failed to retrieve completed end node for process instance {}: {}", processInstanceId, ex.getMessage(), ex);
            throw new TechnicalException(
                    "Failed to retrieve completed end node for process instance id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE, ex
            );
        }
    }

    /**
     * Ritorna lo stato dell'istanza se determinabile:
     * - prova prima dallo storico (vale anche per terminate)
     * - fallback al runtime (attive/sospese)
     * - se non trovata né nello storico né nel runtime → Optional.empty()
     */
    private Optional<Integer> resolveProcessState(String containerId, Long processInstanceId, String tenantId) {
        try {
            KieServicesClient kie = kieServicesClientFactory.getClientForTenant(tenantId);

            // 1) Storico (copre COMPLETED/ABORTED/…)
            QueryServicesClient queryClient = kie.getServicesClient(QueryServicesClient.class);
            org.kie.server.api.model.instance.ProcessInstance hist =
                    queryClient.findProcessInstanceById(processInstanceId);
            if (hist != null) {
                return Optional.ofNullable(hist.getState());
            }

            // 2) Runtime (copre ACTIVE/SUSPENDED/…); se non esiste, eccezione "Unable to find..."
            ProcessServicesClient procClient = kie.getServicesClient(ProcessServicesClient.class);
            try {
                org.kie.server.api.model.instance.ProcessInstance runtime =
                        procClient.getProcessInstance(containerId, processInstanceId);
                if (runtime != null) {
                    return Optional.ofNullable(runtime.getState());
                }
            } catch (Exception runtimeEx) {
                String msg = runtimeEx.getMessage();
                if (msg != null && msg.contains("Unable to find process instance with id")) {
                    // Non attiva e non presente nello storico (purgata? ) → stato non determinabile
                    return Optional.empty();
                }
                throw runtimeEx;
            }

            return Optional.empty();
        } catch (Exception ex) {
            throw new TechnicalException(
                    "Failed to resolve process instance state for id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ERROR_CODE,
                    ex
            );
        }
    }

    @Override
    public List<org.kie.server.api.model.instance.NodeInstance> findActiveNodeInstances(Long processInstanceId, String tenantId) {
        try {
            QueryServicesClient query = kieServicesClientFactory.getClientForTenant(tenantId).getServicesClient(QueryServicesClient.class);
            List<org.kie.server.api.model.instance.NodeInstance> found = query.findActiveNodeInstances(processInstanceId, 0, 200);
            return found == null ? List.of() : found;
        } catch (Exception ex) {
            throw new TechnicalException("Failed to retrieve active nodes for process instance id = " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE, ex);
        }
    }

    @Override
    public Optional<NodeDefinition> findNodeDefinition(String containerId, String processId, org.kie.server.api.model.instance.NodeInstance nodeInstance, String tenantId) {
        try {
            ProcessServicesClient proc = kieServicesClientFactory.getClientForTenant(tenantId).getServicesClient(ProcessServicesClient.class);
            ProcessDefinition definition = proc.getProcessDefinition(containerId, processId);
            if (definition == null || definition.getNodes() == null) {
                return Optional.empty();
            }
            String nodeId = nodeInstance.getNodeId();
            Optional<NodeDefinition> byId = definition.getNodes().stream()
                    .filter(nd -> nodeId != null && nodeId.equals(nd.getId())).findFirst();
            if (byId.isPresent()) {
                return byId;
            }
            return definition.getNodes().stream()
                    .filter(nd -> nodeInstance.getName() != null && nodeInstance.getName().equals(nd.getName())
                            && nodeInstance.getNodeType() != null && nodeInstance.getNodeType().equals(nd.getType()))
                    .findFirst();
        } catch (Exception ex) {
            throw new TechnicalException("Failed to resolve node definition caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_NODE_ERROR_CODE, ex);
        }
    }

    @Override
    public void signalProcessInstance(String containerId, Long processInstanceId, String signalName, Object payload, String tenantId) {
        try {
            ProcessServicesClient proc = kieServicesClientFactory.getClientForTenant(tenantId).getServicesClient(ProcessServicesClient.class);
            proc.signalProcessInstance(containerId, processInstanceId, signalName, payload);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to signal process instance " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_START_PROCESS_ERROR_CODE, ex);
        }
    }

    @Override
    public void completeWorkItem(String containerId, Long processInstanceId, Long workItemId, Map<String, Object> results, String tenantId) {
        try {
            ProcessServicesClient proc = kieServicesClientFactory.getClientForTenant(tenantId).getServicesClient(ProcessServicesClient.class);
            proc.completeWorkItem(containerId, processInstanceId, workItemId, results == null ? new java.util.HashMap<>() : results);
        } catch (Exception ex) {
            throw new TechnicalException("Failed to complete work item " + workItemId + " of process instance " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_START_PROCESS_ERROR_CODE, ex);
        }
    }

    @Override
    public List<TaskSummary> findActiveTasks(Long processInstanceId, String tenantId) {
        List<TaskSummary> tasks = new ArrayList<>();
        tasks.addAll(getReadyTasks(processInstanceId, 0, tenantId).orElse(List.of()));
        tasks.addAll(getReservedTasks(processInstanceId, 0, tenantId).orElse(List.of()));
        tasks.addAll(getInProgressTasks(processInstanceId, 0, tenantId).orElse(List.of()));
        return tasks;
    }

    @Override
    public Map<String, String> getProcessVariables(Long processInstanceId, String tenantId) {
        try {
            QueryServicesClient query = kieServicesClientFactory.getClientForTenant(tenantId).getServicesClient(QueryServicesClient.class);
            List<org.kie.server.api.model.instance.VariableInstance> vars = query.findVariablesCurrentState(processInstanceId);
            Map<String, String> result = new java.util.HashMap<>();
            if (vars != null) {
                for (org.kie.server.api.model.instance.VariableInstance v : vars) {
                    result.put(v.getVariableName(), v.getValue());
                }
            }
            return result;
        } catch (Exception ex) {
            throw new TechnicalException("Failed to read variables of process instance " + processInstanceId + " caused by " + ex.getMessage(),
                    TECHNICAL_ERROR_FAILED_RETRIVE_PROCESS_ERROR_CODE, ex);
        }
    }
}
