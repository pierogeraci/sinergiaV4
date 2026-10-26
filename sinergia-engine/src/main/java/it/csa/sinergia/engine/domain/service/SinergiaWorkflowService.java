package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.NodeDefinitionMapper;
import it.csa.sinergia.engine.infrastructure.mapper.TaskSummaryMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaNodeToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.kie.api.task.model.Status;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.TaskInstance;
import org.kie.server.api.model.instance.TaskSummary;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_INSTANCE_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TASK_ID;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.TASK_SUMMARY_COLLECTION_NAME;


@RequiredArgsConstructor
@Slf4j
public class SinergiaWorkflowService implements SinergiaWorkflowUseCase {

    /** Campo dell'item con il nome del nodo End raggiunto (esito finale filtrabile). */
    public static final String WORKFLOW_OUTCOME_FIELD = "workflowOutcome";

    @Value("${sinergia.engine.config.workflow.admin-user-id}")
    private String USER_ADMIN_ID;

    private final WorkflowEngineOutputPort workflowEngineOutputPort;

    private final MongoDbOutputPort<TaskSummaryDocument> mongoDbOutputPort;

    private final MongoDbOutputPort<?> mongoDbOutputPortItem;

    private final NodeDefinitionMapper nodeDefinitionMapper;

    private final TaskSummaryMapper taskSummaryMapper;

    private final SinergiaNodeToDocumentMapper zoonNodeToDocumentMapper;


    @Override
    public List<NodeDefinitionModel> getWorkflowNodes(String tenantId, String containerId, String processId) {

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (processId == null) {
            throw new IllegalArgumentException(PROCESS_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<List<NodeDefinition>> nodes = workflowEngineOutputPort.getProcessNodes(containerId, processId, tenantId);

        return nodes.map(nodeDefinitions -> nodeDefinitions.stream().map(nodeDefinitionMapper::domainObj2OutputObject).toList()).orElse(Collections.emptyList());

    }

    @Override
    public String getProcessImage(String tenantId, String containerId, Long processInstanceId) {

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (processInstanceId == null) {
            throw new IllegalArgumentException(PROCESS_INSTANCE_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<String> result = workflowEngineOutputPort.getProcessInstancesImage(containerId, processInstanceId, tenantId);
        if(result.isEmpty()){
            throw new ResourceNotFoundBusinessException("Process Image con containerId " + containerId + " e processInstanceId " + processInstanceId + "non trovato", RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE);
        }
        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(result.get().getBytes());


    }

    @Override
    public Map<String, String> signal(ObjectId itemId,  String tenantId, String itemCollection, String containerId, String processId, Long processInstanceId, Long taskId, List<SinergiaNode> zoonNodeDefinition, String assigneeProfileId, Map<String, Object> params, Map<String, Object> processVariables) {

        Map<String, String> nextTaskInfo = new HashMap<>();

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (processId == null) {
            throw new IllegalArgumentException(PROCESS_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (assigneeProfileId == null) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }

        SinergiaNode actualZoonNode = null;

        if (processInstanceId == null) {
            processInstanceId = workflowEngineOutputPort.startProcessInstance(containerId, processId, tenantId, processVariables);

            Optional<List<TaskSummary>> readyTasks = workflowEngineOutputPort.getReadyTasks(processInstanceId, 0, tenantId);

            if(readyTasks.isEmpty()){
                throw new ResourceNotFoundBusinessException("Nessun task pronto trovato", RESOURCE_TASK_NOT_FOUND_ERROR_CODE);
            }

            TaskSummaryDocument readyTaskSummaryDocument = getReadyTaskSummaryDocument(readyTasks.get(), processInstanceId, tenantId, assigneeProfileId);
            TaskSummaryDocument savedTask = mongoDbOutputPort.save(readyTaskSummaryDocument, tenantId, TASK_SUMMARY_COLLECTION_NAME);

            if (savedTask == null) {
                throw new TechnicalException("Failed to create SinergiaEntity", FAILED_CREATE_ZOON_ENTITY_ERROR_CODE, new Exception("InsertOneResult is null"));
            }

            taskId = savedTask.getTaskId();

            NodeDefinition nodeDefinition = this.getNodeDefinitionsByTaskId(tenantId, taskId);

            actualZoonNode = zoonNodeDefinition.stream()
                    .filter(n -> n.getUniqueId().equals(nodeDefinition.getUniqueId()))
                    .findFirst().orElseThrow(() -> {
                        return new ResourceNotFoundBusinessException("Node Definition not found", RESOURCE_NODE_DEFINITION_NOT_FOUND_ERROR_CODE);
                    });

            // Il nodo (con la sua policy) va sul riepilogo del task: senza, l'item creato non è
            // visibile né azionabile, perché lettura e azioni si autorizzano dalla policy del nodo.
            savedTask.setZoonWorkflowNode(zoonNodeToDocumentMapper.domainObj2OutputObject(actualZoonNode));

            assignTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, savedTask);

        } else {
            if (taskId == null) {
                throw new IllegalArgumentException(TASK_ID_NULL_ERROR_CODE);
            }

            Optional<TaskInstance> task = workflowEngineOutputPort.findTaskById(taskId, tenantId);

            if(task.isEmpty()) {
                throw new ResourceNotFoundBusinessException("TASK with ID " + taskId + " not found", RESOURCE_TASK_NOT_FOUND_ERROR_CODE);
            }

            TaskInstance taskInstance = task.get();

            // Le variabili si aggiornano prima di ogni completamento, così i gateway leggono i valori correnti.
            if (processVariables != null && !processVariables.isEmpty()
                    && !List.of(Status.Completed.name(), Status.Failed.name(), Status.Error.name(), Status.Exited.name(), Status.Obsolete.name()).contains(taskInstance.getStatus())) {
                workflowEngineOutputPort.setProcessVariables(containerId, processInstanceId, processVariables, tenantId);
            }

            SearchFilter filterProcessId = new SearchFilter("processId", SearchOperationType.EQ, SearchLogicalCondition.AND, processId);
            SearchFilter filterContainerId = new SearchFilter("containerId", SearchOperationType.EQ, SearchLogicalCondition.AND, containerId);
            SearchFilter filterProcessInstanceId = new SearchFilter("processInstanceId", SearchOperationType.EQ, SearchLogicalCondition.AND, processInstanceId);
            SearchFilter filterTaskId = new SearchFilter("taskId", SearchOperationType.EQ, SearchLogicalCondition.AND, taskId);
            SearchFilter filterTenantId = new SearchFilter("tenantId", SearchOperationType.EQ, SearchLogicalCondition.AND, tenantId);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterProcessId,filterContainerId,filterProcessInstanceId,filterTaskId,filterTenantId));

            TaskSummaryDocument savedTask = mongoDbOutputPort.search(searchCriteria, tenantId, TASK_SUMMARY_COLLECTION_NAME,TaskSummaryDocument.class).getItems().get(0);

            // SE IL TASK È RESERVED IL SIGNAL ASSEGNA IL TASK AL PROFILO INDICATO, LO AVVIA E LO COMPLETA SPOSTANDO IL WORKFLOW AL TASK SUCCESSIVO
            if(Status.Ready.name().equals(taskInstance.getStatus())) {

                if(!assigneeProfileId.equalsIgnoreCase(savedTask.getActualOwner())) {
                    assignTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, savedTask);
                }

                startTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, savedTask);
                completeTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, params, savedTask);
            }

            // SE IL TASK È RESERVED IL SIGNAL AVVIA IL TASK E LO COMPLETA SPOSTANDO IL WORKFLOW AL TASK SUCCESSIVO
            if(Status.Reserved.name().equals(taskInstance.getStatus())) {
                startTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, savedTask);
                completeTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, params, savedTask);
            }

            // SE IL TASK È INPROGRESS IL SIGNAL COMPLETA IL TASK SPOSTANDO IL WORKFLOW AL TASK SUCCESSIVO
            if(Status.InProgress.name().equals(taskInstance.getStatus())) {
                completeTask(itemId, tenantId, itemCollection, containerId, taskId, assigneeProfileId, params, savedTask);
            }
            
            // ALTRIMENTI IL TASK È IN UNO STATO NON VALIDO PER ESEGUIRE IL SIGNAL
            if(List.of(Status.Completed.name(), Status.Failed.name(), Status.Error.name(), Status.Exited.name(), Status.Obsolete.name()).contains(taskInstance.getStatus())) {
                throw new IllegalArgumentException(BUSINESS_RULE_INCOSISTENT_TASK_STATUS_ERROR_CODE);
            }

            Optional<List<TaskSummary>> readyTasks = workflowEngineOutputPort.getReadyTasks(processInstanceId, 0, tenantId);

            boolean processInstanceCompleted = workflowEngineOutputPort.isProcessInstanceCompleted(containerId, processInstanceId, tenantId);
            boolean processInstanceAborted = workflowEngineOutputPort.isProcessInstanceAborted(containerId, processInstanceId, tenantId);

            if (readyTasks.isEmpty() && !(processInstanceCompleted || processInstanceAborted)) {
                throw new ResourceNotFoundBusinessException("Nessun task pronto trovato", RESOURCE_TASK_NOT_FOUND_ERROR_CODE);
            }

            // 2) se il processo è finito, aggiorna la collection con le info di END e ritorna
            if (processInstanceCompleted || processInstanceAborted) {

                // end node runtime (potrebbe essere empty in caso di ABORT)
                Optional<org.kie.server.api.model.instance.NodeInstance> endInstOpt =
                        workflowEngineOutputPort.findCompletedEndNodeInstance(processInstanceId, tenantId);

                // definizione statica dell’end (se disponibile)
                Optional<org.kie.server.api.model.definition.NodeDefinition> endDefOpt = endInstOpt.isPresent()
                        ? workflowEngineOutputPort.findCompletedEndNodeDefinition(containerId, processInstanceId, tenantId)
                        : Optional.empty();


                // La policy di un item chiuso è quella del nodo End di configurazione, mai quella
                // dell'ultimo task. Senza nodo o senza policy la scheda resta senza policy: negata.
                SinergiaNode policyNode = resolveTerminalPolicyNode(
                        zoonNodeDefinition, processInstanceCompleted, endDefOpt.orElse(null)).orElse(null);
                if (policyNode == null || policyNode.getPolicyId() == null) {
                    log.warn("Item {}: nessuna policy End risolvibile (processo {}); l'item chiuso non sarà accessibile finché la configurazione non è corretta",
                            itemId, processInstanceCompleted ? "Completed" : "Aborted");
                }

                savedTask.asEndCard(savedTask, processInstanceCompleted ? "Completed" : "Aborted", endInstOpt.orElse(null), endDefOpt.orElse(null), assigneeProfileId,
                        toPolicyHolder(policyNode));

                mongoDbOutputPort.save(savedTask, tenantId, TASK_SUMMARY_COLLECTION_NAME);
                mongoDbOutputPortItem.replaceFieldValue(
                        itemId, "taskSummary", savedTask, null, null, tenantId, itemCollection, assigneeProfileId
                );

                // Esito finale: nome del nodo End raggiunto, filtrabile come campo dell'item.
                String outcomeName = endDefOpt.map(org.kie.server.api.model.definition.NodeDefinition::getName)
                        .filter(n -> !n.isBlank())
                        .orElse(processInstanceCompleted ? "Completed" : "Aborted");
                mongoDbOutputPortItem.replaceFieldValue(
                        itemId, "data." + WORKFLOW_OUTCOME_FIELD, outcomeName, null, null, tenantId, itemCollection, assigneeProfileId
                );

                nextTaskInfo.put(PROPERTY_INSTANCE_ID, String.valueOf(processInstanceId));
                nextTaskInfo.put(PROPERTY_TASK_ID, String.valueOf(taskId)); // opzionale: ultimo task gestito
                return nextTaskInfo;
            }

            // 3) altrimenti crea il task summary del task READY e aggiorna l’item
            TaskSummaryDocument nextTask = getReadyTaskSummaryDocument(readyTasks.get(), processInstanceId, tenantId, assigneeProfileId);
            nextTask.setId(savedTask.getId());

            nextTask.setActualOwner(assigneeProfileId);
            nextTask.setStatus(Status.Ready.name());
            // Policy del nuovo stato: nodo di configurazione con lo stesso uniqueId del task pronto.
            // Se il nodo non è configurato resta senza policy e l'accesso è negato (fail-closed).
            nextTask.setZoonWorkflowNode(resolveConfiguredNode(zoonNodeDefinition, tenantId, nextTask.getTaskId())
                    .map(zoonNodeToDocumentMapper::domainObj2OutputObject)
                    .orElse(null));
            mongoDbOutputPort.save(nextTask, tenantId, TASK_SUMMARY_COLLECTION_NAME);

            mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", nextTask, null, null, tenantId, itemCollection, assigneeProfileId);

        }

        nextTaskInfo.put(PROPERTY_INSTANCE_ID, String.valueOf(processInstanceId));
        nextTaskInfo.put(PROPERTY_TASK_ID, String.valueOf(taskId));

        return nextTaskInfo;
    }

    /**
     * Individua il nodo End di configurazione che governa l'item a processo concluso.
     * <ul>
     *   <li>Se KIE ha indicato il nodo End raggiunto, vale quello (corrispondenza per {@code uniqueId}).</li>
     *   <li>Con processo completato e nodo End non risolto: nessun nodo (accesso negato).</li>
     *   <li>Con processo annullato e nessun End raggiunto: il riferimento è la policy degli End
     *       configurati, ammessa solo se tutti ne hanno una e coincidono; altrimenti la scelta
     *       sarebbe ambigua e non si deduce nulla (accesso negato).</li>
     * </ul>
     */
    static Optional<SinergiaNode> resolveTerminalPolicyNode(List<SinergiaNode> configuredNodes, boolean completed, NodeDefinition endDefinition) {
        if (configuredNodes == null || configuredNodes.isEmpty()) {
            return Optional.empty();
        }
        if (endDefinition != null && endDefinition.getUniqueId() != null) {
            return configuredNodes.stream()
                    .filter(n -> endDefinition.getUniqueId().equals(n.getUniqueId()))
                    .findFirst();
        }
        if (completed) {
            return Optional.empty();
        }
        List<SinergiaNode> endNodes = configuredNodes.stream()
                .filter(n -> "EndNode".equals(n.getType()))
                .toList();
        if (endNodes.isEmpty() || endNodes.stream().anyMatch(n -> n.getPolicyId() == null)) {
            return Optional.empty();
        }
        if (endNodes.stream().map(SinergiaNode::getPolicyId).distinct().count() != 1) {
            return Optional.empty();
        }
        return Optional.of(endNodes.get(0));
    }

    private Optional<SinergiaNode> resolveConfiguredNode(List<SinergiaNode> configuredNodes, String tenantId, Long taskId) {
        if (configuredNodes == null || taskId == null) {
            return Optional.empty();
        }
        NodeDefinition definition = this.getNodeDefinitionsByTaskId(tenantId, taskId);
        Optional<SinergiaNode> node = configuredNodes.stream()
                .filter(n -> n.getUniqueId() != null && n.getUniqueId().equals(definition.getUniqueId()))
                .findFirst();
        if (node.isEmpty()) {
            log.warn("Task {} (nodo {}): nessun nodo configurato nel workflow; l'item resterà senza policy", taskId, definition.getUniqueId());
        }
        return node;
    }

    private static SinergiaNodeDocument toPolicyHolder(SinergiaNode node) {
        if (node == null) {
            return null;
        }
        SinergiaNodeDocument holder = new SinergiaNodeDocument();
        holder.setPolicyId(node.getPolicyId());
        holder.setPolicyName(node.getPolicyName());
        return holder;
    }

    private TaskSummaryDocument getReadyTaskSummaryDocument(List<TaskSummary> readyTasks, Long processInstanceId, String tenantId, String assigneeProfileId) {

        TaskSummaryDocument document;

        //Long taskId = readyTasks.map(taskSummaries -> taskSummaries.get(0).getId()).orElse(null);
        document = taskSummaryMapper.domainObj2OutputObject(readyTasks.get(0));

        document.setCreationUser(assigneeProfileId);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(assigneeProfileId);
        document.setModificationDate(Date.from(Instant.now()));
        document.setTenantId(tenantId);

        return document;
    }

    private void assignTask(ObjectId itemId, String tenantId, String itemCollection, String containerId, Long taskId, String assigneeProfileId, TaskSummaryDocument savedTask) {
        workflowEngineOutputPort.assignTask(containerId, taskId, USER_ADMIN_ID, tenantId);
        savedTask.setActualOwner(assigneeProfileId);
        savedTask.setStatus(Status.Reserved.name());
        mongoDbOutputPort.upsert(savedTask, tenantId, TASK_SUMMARY_COLLECTION_NAME);

        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", savedTask, null, null, tenantId, itemCollection, assigneeProfileId);
    }

    private void completeTask(ObjectId itemId, String tenantId, String itemCollection, String containerId, Long taskId, String assigneeProfileId, Map<String, Object> params, TaskSummaryDocument savedTask) {
        workflowEngineOutputPort.completeTask(containerId, taskId, USER_ADMIN_ID, params, tenantId);
        savedTask.setActualOwner(assigneeProfileId);
        savedTask.setStatus(Status.Completed.name());
        mongoDbOutputPort.upsert(savedTask, tenantId, TASK_SUMMARY_COLLECTION_NAME);
        //itemService.updateWorkflowInfo(itemId, tenantId, itemCollection, assigneeProfileId, savedTask);
        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", savedTask, null, null, tenantId, itemCollection, assigneeProfileId);
    }

    private void startTask(ObjectId itemId, String tenantId, String itemCollection, String containerId, Long taskId, String assigneeProfileId, TaskSummaryDocument savedTask) {
        workflowEngineOutputPort.startTask(containerId, taskId, USER_ADMIN_ID, tenantId);
        savedTask.setStatus(Status.InProgress.name());
        savedTask.setActualOwner(assigneeProfileId);
        mongoDbOutputPort.upsert(savedTask, tenantId, TASK_SUMMARY_COLLECTION_NAME);
        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", savedTask, null, null, tenantId, itemCollection, assigneeProfileId);
    }

    @Override
    public void assignTask(ObjectId itemId, String itemCollection, String containerId, Long taskId, SinergiaNode matchingZoonNode, String assigneeProfileId, String tenantId) {

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (taskId == null) {
            throw new IllegalArgumentException(TASK_ID_NULL_ERROR_CODE);
        }
        if (assigneeProfileId == null) {
            throw new IllegalArgumentException(PROFILE_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<TaskInstance> optionalTaskInstance = workflowEngineOutputPort.findTaskById(taskId, tenantId);
        if (!optionalTaskInstance.isPresent())
            throw new ResourceNotFoundBusinessException("TASK with ID " + taskId + " not found", RESOURCE_TASK_NOT_FOUND_ERROR_CODE);
        TaskInstance task = optionalTaskInstance.get();

        if (List.of(Status.Completed.name(), Status.Failed.name(), Status.Error.name(), Status.Exited.name(), Status.Obsolete.name()).contains(task.getStatus()))
            throw new IllegalArgumentException(BUSINESS_RULE_INCOSISTENT_TASK_STATUS_ERROR_CODE);

        //SE IL TASK NON È ANCORA ASSEGNATO, LO ASSEGNA, ALTRIMENTI ANDREBBE IN ERRORE
        if (!Status.Reserved.name().equals(task.getStatus())) {
            workflowEngineOutputPort.assignTask(containerId, taskId, USER_ADMIN_ID, tenantId);
        }

        SearchFilter filterProcessId = new SearchFilter("processId", SearchOperationType.EQ, SearchLogicalCondition.AND, task.getProcessId());
        SearchFilter filterContainerId = new SearchFilter("containerId", SearchOperationType.EQ, SearchLogicalCondition.AND, containerId);
        SearchFilter filterProcessInstanceId = new SearchFilter("processInstanceId", SearchOperationType.EQ, SearchLogicalCondition.AND, task.getProcessInstanceId());
        SearchFilter filterTaskId = new SearchFilter("taskId", SearchOperationType.EQ, SearchLogicalCondition.AND, taskId);
        SearchFilter filterTenantId = new SearchFilter("tenantId", SearchOperationType.EQ, SearchLogicalCondition.AND, tenantId);
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(List.of(filterProcessId,filterContainerId,filterProcessInstanceId,filterTaskId,filterTenantId));

        TaskSummaryDocument savedTask = mongoDbOutputPort.search(searchCriteria, tenantId, TASK_SUMMARY_COLLECTION_NAME,TaskSummaryDocument.class).getItems().get(0);
        savedTask.setActualOwner(assigneeProfileId);
        savedTask.setStatus(Status.Reserved.name());

        savedTask.setZoonWorkflowNode(zoonNodeToDocumentMapper.domainObj2OutputObject(matchingZoonNode));

        mongoDbOutputPort.upsert(savedTask,tenantId, TASK_SUMMARY_COLLECTION_NAME);
        //itemService.updateWorkflowInfo(itemId, tenantId, itemCollection, assigneeProfileId, savedTask);
        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", savedTask, null, null, tenantId, itemCollection, assigneeProfileId);


    }

    @Override
    public List<ContainerDefinitionModel> getContainerDefinitions(String tenantId) {

        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        // Use the /containers endpoint directly instead of deriving from process definitions.
        // findProcesses() requires QueryServicesClient which may not be available or may
        // return empty if the container has no BPM queries registered yet; listContainers()
        // is a base KIE Server operation that always reflects the actual running state.
        Optional<List<String>> containerIds = workflowEngineOutputPort.getRunningContainerIds(tenantId);
        return containerIds.map(ids -> ids.stream()
                .map(ContainerDefinitionModel::new)
                .toList())
                .orElse(Collections.emptyList());
    }

    @Override
    public List<ProcessDefinitionModel> getDeployedProcesses(String tenantId, String containerId) {

        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<List<ProcessDefinitionModel>> processDefinitions = workflowEngineOutputPort.getDeployedProcesses(tenantId);


        return processDefinitions.map(processDefinitionModels -> processDefinitionModels.stream()
                .filter(def -> def.getContainerId().equals(containerId))
                .toList()).orElse(Collections.emptyList());
    }

    @Override
    public String getProcessDefinitionImage(String tenantId, String containerId, String processId) {

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (processId == null) {
            throw new IllegalArgumentException(PROCESS_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<String> result = workflowEngineOutputPort.getProcessDefinitionImage(containerId, processId, tenantId);

        if(result.isEmpty()){
            throw new ResourceNotFoundBusinessException("Process Image con containerId " + containerId + " e processId " + processId + "non trovato", RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE);
        }
        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(result.get().getBytes());
    }

    @Override
    public NodeDefinition getNodeDefinitionsByTaskId(String tenantId, Long taskId) {

        if (taskId == null) {
            throw new IllegalArgumentException(TASK_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<NodeDefinition> nodeDefinitionByTaskId = workflowEngineOutputPort.findNodeDefinitionByTaskId(taskId, tenantId);

        if(nodeDefinitionByTaskId.isEmpty()){
            throw new ResourceNotFoundBusinessException("Node Definition for taskId " + taskId + " not found", RESOURCE_NODE_DEFINITION_NOT_FOUND_ERROR_CODE);
        }

        return nodeDefinitionByTaskId.get();
    }
}
