package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.application.outputport.WorkflowEngineOutputPort;
import it.csa.sinergia.engine.domain.exception.BaseSinergiaBusinessException;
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
import it.csa.sinergia.engine.domain.service.bpmn.BpmnDiagramSvgRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.kie.api.task.model.Status;
import org.kie.server.api.model.definition.NodeDefinition;
import org.kie.server.api.model.instance.TaskInstance;
import org.kie.server.api.model.instance.TaskSummary;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Set;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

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

    /** Attese fra i tentativi di lettura dell'End raggiunto (solo processo completato, chiusura in corso). */
    private long[] endNodeLookupRetryDelaysMs = {250L, 750L};

    private final WorkflowEngineOutputPort workflowEngineOutputPort;

    private final MongoDbOutputPort<TaskSummaryDocument> mongoDbOutputPort;

    private final MongoDbOutputPort<?> mongoDbOutputPortItem;

    private final NodeDefinitionMapper nodeDefinitionMapper;

    private final TaskSummaryMapper taskSummaryMapper;

    private final SinergiaNodeToDocumentMapper zoonNodeToDocumentMapper;

    private final BpmnProcessRepository bpmnProcessRepository;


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
    public String getProcessImage(
            String tenantId,
            String containerId,
            String processId,
            Long processInstanceId,
            String itemNodeId,
            String itemTaskStatus) {

        if (containerId == null) {
            throw new IllegalArgumentException(CONTAINER_ID_NULL_ERROR_CODE);
        }
        if (processInstanceId == null) {
            throw new IllegalArgumentException(PROCESS_INSTANCE_ID_NULL_ERROR_CODE);
        }
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        Optional<String> result;
        try {
            result = workflowEngineOutputPort.getProcessInstancesImage(containerId, processInstanceId, tenantId);
        } catch (RuntimeException e) {
            if (!isRecoverableImageLookupFailure(e)) {
                throw e;
            }
            log.info("Immagine KIE non recuperabile per il container {}; uso BPMN archiviato", containerId);
            result = Optional.empty();
        }
        if (result.isPresent()) {
            return Base64.getEncoder().encodeToString(result.get().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        // KIE può non avere l'SVG nel KJAR. Recupera solo la copia archiviata con l'esatto
        // container/versione; non ricostruisce né modifica il pacchetto distribuito.
        List<BpmnProcessVersion> matches = bpmnProcessRepository.findByContainerId(tenantId, containerId).stream()
                .filter(v -> processId == null || processId.isBlank() || processId.equals(v.getProcessKey()))
                .toList();
        if (matches.size() != 1) {
            throw new ResourceNotFoundBusinessException(
                        "Versione archiviata non univoca per container/processo",
                        RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE);
        }
        BpmnProcessVersion published = matches.get(0);
        String archivedSvg = published.getSvg();
        if (archivedSvg == null || archivedSvg.isBlank()) {
            archivedSvg = new BpmnDiagramSvgRenderer().render(published.getBpmn(), processId);
        }

        List<String> activeNodeIds;
        try {
            activeNodeIds = workflowEngineOutputPort.findActiveNodeInstances(processInstanceId, tenantId).stream()
                    .map(org.kie.server.api.model.instance.NodeInstance::getNodeId)
                    .filter(Objects::nonNull)
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new))
                    .stream().toList();
        } catch (RuntimeException e) {
            if (!isMissingKieModule(e) || !isActiveTaskStatus(itemTaskStatus) || isBlank(itemNodeId)) throw e;
            activeNodeIds = List.of();
        }

        if (activeNodeIds.isEmpty() && isActiveTaskStatus(itemTaskStatus) && !isBlank(itemNodeId)) {
            activeNodeIds = List.of(itemNodeId);
        } else if (!activeNodeIds.isEmpty()
                && !BpmnDiagramStateRenderer.canMark(archivedSvg, activeNodeIds)
                && isActiveTaskStatus(itemTaskStatus)
                && !isBlank(itemNodeId)
                && BpmnDiagramStateRenderer.canMark(archivedSvg, List.of(itemNodeId))) {
            // KIE can report an internal numeric node id; the item snapshot keeps the BPMN uniqueId
            // for the current human task and is used only when it maps into this exact version.
            activeNodeIds = List.of(itemNodeId);
        }
        if (activeNodeIds.isEmpty()) {
            boolean completed = workflowEngineOutputPort.isProcessInstanceCompleted(containerId, processInstanceId, tenantId);
            boolean aborted = workflowEngineOutputPort.isProcessInstanceAborted(containerId, processInstanceId, tenantId);
            if (completed) {
                String endNodeId = workflowEngineOutputPort.findCompletedEndNodeInstance(processInstanceId, tenantId)
                        .map(org.kie.server.api.model.instance.NodeInstance::getNodeId).orElse(null);
                if (endNodeId != null && BpmnDiagramStateRenderer.canMark(archivedSvg, List.of(endNodeId))) {
                    activeNodeIds = List.of(endNodeId);
                } else if ("Completed".equalsIgnoreCase(itemTaskStatus)
                        && !isBlank(itemNodeId)
                        && BpmnDiagramStateRenderer.canMark(archivedSvg, List.of(itemNodeId))) {
                    activeNodeIds = List.of(itemNodeId);
                }
                return encodeSvg(BpmnDiagramStateRenderer.render(archivedSvg, activeNodeIds, "completed"));
            }
            if (aborted) {
                return encodeSvg(BpmnDiagramStateRenderer.render(archivedSvg, List.of(), "aborted"));
            }
            throw new ResourceNotFoundBusinessException("Stato corrente del workflow non disponibile",
                    RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE);
        }
        return encodeSvg(BpmnDiagramStateRenderer.render(archivedSvg, activeNodeIds, "active"));

    }

    private static boolean isRecoverableImageLookupFailure(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof BaseSinergiaBusinessException businessException
                    && TECHNICAL_ERROR_FAILED_RETRIVE_PROCESSED_IMAGE_ERROR_CODE.equals(businessException.getErrorCode())) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && (message.contains("Could not find SVG image file")
                    || message.contains("Cannot find KieModule"))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isActiveTaskStatus(String status) {
        return status != null && Set.of("Created", "Ready", "Reserved", "InProgress", "Suspended")
                .contains(status);
    }

    private static boolean isMissingKieModule(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && (message.contains("Cannot find KieModule")
                    || message.contains("Container not found")
                    || message.contains("is not instantiated"))) {
                return true;
            }
        }
        return false;
    }

    private static String encodeSvg(String svg) {
        return Base64.getEncoder().encodeToString(svg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Decorazione della copia d'archivio: i nodi correnti derivano solo dall'istanza KIE richiesta. */
    static final class BpmnDiagramStateRenderer {
        private static final String SVG_NS = "http://www.w3.org/2000/svg";

        static String render(String svg, List<String> currentNodeIds, String state) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setNamespaceAware(true);
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
                factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
                factory.setXIncludeAware(false);
                factory.setExpandEntityReferences(false);
                var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(svg)));
                Element root = document.getDocumentElement();
                if (!SVG_NS.equals(root.getNamespaceURI()) || !"svg".equals(root.getLocalName())) {
                    throw new IllegalArgumentException("Il diagramma archiviato non è SVG");
                }
                Set<String> ids = new HashSet<>(currentNodeIds == null ? List.of() : currentNodeIds);
                Set<String> markedIds = new HashSet<>();
                var groups = document.getElementsByTagNameNS(SVG_NS, "g");
                for (int i = 0; i < groups.getLength(); i++) {
                    Element group = (Element) groups.item(i);
                    String nodeId = group.getAttribute("bpmn2nodeid");
                    if (nodeId.isBlank()) nodeId = group.getAttribute("data-element-id");
                    if (nodeId.isBlank()) nodeId = group.getAttribute("id");
                    if (ids.contains(nodeId)) {
                        group.setAttribute("data-sinergia-state", state);
                        String oldClass = group.getAttribute("class");
                        group.setAttribute("class", (oldClass + " sinergia-current-node").trim());
                        markedIds.add(nodeId);
                    }
                }
                if (!markedIds.containsAll(ids)) {
                    throw new IllegalStateException("I nodi runtime non corrispondono al diagramma archiviato");
                }
                if ("aborted".equals(state)) {
                    Element label = document.createElementNS(SVG_NS, "text");
                    label.setAttribute("x", "12");
                    label.setAttribute("y", "24");
                    label.setAttribute("fill", "#9f1239");
                    label.setAttribute("font-family", "sans-serif");
                    label.setAttribute("font-size", "16");
                    label.setAttribute("font-weight", "600");
                    label.setTextContent("Workflow interrotto");
                    root.appendChild(label);
                }
                Element style = document.createElementNS(SVG_NS, "style");
                style.setTextContent(".sinergia-current-node[data-sinergia-state='active']{filter:drop-shadow(0 0 5px #007cf8)}"
                        + ".sinergia-current-node[data-sinergia-state='completed']{filter:drop-shadow(0 0 5px #16803c)}");
                root.insertBefore(style, root.getFirstChild());
                TransformerFactory transformerFactory = TransformerFactory.newInstance();
                transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                var transformer = transformerFactory.newTransformer();
                transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
                StringWriter output = new StringWriter();
                transformer.transform(new DOMSource(document), new StreamResult(output));
                return output.toString();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Il diagramma BPMN archiviato non è leggibile", e);
            }
        }

        static boolean canMark(String svg, List<String> nodeIds) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setNamespaceAware(true);
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
                factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
                factory.setXIncludeAware(false);
                factory.setExpandEntityReferences(false);
                var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(svg)));
                Set<String> presentIds = new HashSet<>();
                var groups = document.getElementsByTagNameNS(SVG_NS, "g");
                for (int i = 0; i < groups.getLength(); i++) {
                    Element group = (Element) groups.item(i);
                    String nodeId = group.getAttribute("bpmn2nodeid");
                    if (nodeId.isBlank()) nodeId = group.getAttribute("data-element-id");
                    if (nodeId.isBlank()) nodeId = group.getAttribute("id");
                    if (!nodeId.isBlank()) presentIds.add(nodeId);
                }
                return presentIds.containsAll(nodeIds);
            } catch (Exception e) {
                return false;
            }
        }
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

            if (readyTasks.orElse(List.of()).isEmpty()) {
                // Nessun task umano subito dopo l'avvio: processo già concluso o in attesa non umana.
                return startWithoutHumanTask(itemId, tenantId, itemCollection, containerId, processId, processInstanceId, zoonNodeDefinition, assigneeProfileId);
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

            if (readyTasks.orElse(List.of()).isEmpty() && !(processInstanceCompleted || processInstanceAborted)) {
                // Attesa non umana (timer, segnale...): KIE ha già avanzato, l'item passa allo stato di attesa.
                reconcileActive(itemId, tenantId, itemCollection, containerId, processId, processInstanceId, zoonNodeDefinition, assigneeProfileId, savedTask);
                nextTaskInfo.put(PROPERTY_INSTANCE_ID, String.valueOf(processInstanceId));
                nextTaskInfo.put(PROPERTY_TASK_ID, String.valueOf(savedTask.getTaskId()));
                return nextTaskInfo;
            }

            // 2) se il processo è finito, aggiorna la collection con le info di END e ritorna
            if (processInstanceCompleted || processInstanceAborted) {
                closeItem(itemId, tenantId, itemCollection, containerId, processInstanceId, processInstanceCompleted, zoonNodeDefinition, assigneeProfileId, savedTask);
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


    @SuppressWarnings("unchecked")
    private Optional<it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument> findItem(ObjectId itemId, String tenantId, String itemCollection) {
        return ((MongoDbOutputPort<it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument>) mongoDbOutputPortItem)
                .findById(itemId, tenantId, itemCollection, it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument.class);
    }

    /** Stato di un item che attende un evento non umano (timer, segnale, messaggio): nessun task associato. */
    public static final String WAITING_STATUS = "Waiting";
    public static final long WAITING_TASK_ID = 0L;

    private static final java.util.Set<String> CONTAINER_NODE_TYPES = java.util.Set.of(
            "SubProcessNode", "CompositeContextNode", "CompositeNode", "EventSubProcessNode", "ForEachNode", "DynamicNode", "StartNode");

    private record ReconciliationLockKey(String tenantId, Long processInstanceId) {}

    private final java.util.concurrent.ConcurrentHashMap<ReconciliationLockKey, Object> instanceLocks = new java.util.concurrent.ConcurrentHashMap<>();

    private Map<String, String> startWithoutHumanTask(ObjectId itemId, String tenantId, String itemCollection, String containerId, String processId,
                                                      Long processInstanceId, List<SinergiaNode> nodes, String assigneeProfileId) {
        TaskSummaryDocument base = new TaskSummaryDocument();
        base.setProcessInstanceId(processInstanceId);
        base.setProcessId(processId);
        base.setContainerId(containerId);
        base.setCorrelationKey(String.valueOf(processInstanceId));
        base.setCreationUser(assigneeProfileId);
        base.setCreationDate(Date.from(Instant.now()));
        base.setModificationUser(assigneeProfileId);
        base.setModificationDate(Date.from(Instant.now()));
        base.setTenantId(tenantId);
        base.setTaskId(WAITING_TASK_ID);
        base.setStatus(WAITING_STATUS);
        TaskSummaryDocument saved = mongoDbOutputPort.save(base, tenantId, TASK_SUMMARY_COLLECTION_NAME);
        boolean completed = workflowEngineOutputPort.isProcessInstanceCompleted(containerId, processInstanceId, tenantId);
        boolean aborted = workflowEngineOutputPort.isProcessInstanceAborted(containerId, processInstanceId, tenantId);
        if (completed || aborted) {
            closeItem(itemId, tenantId, itemCollection, containerId, processInstanceId, completed, nodes, assigneeProfileId, saved);
        } else {
            reconcileActive(itemId, tenantId, itemCollection, containerId, processId, processInstanceId, nodes, assigneeProfileId, saved);
        }
        Map<String, String> info = new HashMap<>();
        info.put(PROPERTY_INSTANCE_ID, String.valueOf(processInstanceId));
        info.put(PROPERTY_TASK_ID, String.valueOf(saved.getTaskId()));
        return info;
    }

    /**
     * Riallinea il riepilogo dell'item allo stato reale dell'istanza KIE. Idempotente: non scrive se
     * lo stato coincide, quindi può essere chiamata alla lettura, da un evento di KIE o più volte
     * per lo stesso evento. Gli item già chiusi non cambiano mai.
     *
     * @return true se il riepilogo è stato modificato
     */
    @Override
    public boolean reconcile(ObjectId itemId, String tenantId, String itemCollection, List<SinergiaNode> nodes, String actorProfileId) {
        if (tenantId == null || itemId == null || itemCollection == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument item = findItem(itemId, tenantId, itemCollection)
                .orElse(null);
        TaskSummaryDocument summary = item == null ? null : item.getTaskSummary();
        if (summary == null || summary.getProcessInstanceId() == null || summary.getContainerId() == null
                || TaskSummaryDocument.isEndCard(summary)) {
            return false;
        }
        String actor = actorProfileId != null ? actorProfileId
                : summary.getActualOwner() != null ? summary.getActualOwner() : item.getCreationUser();
        Long pid = summary.getProcessInstanceId();
        ReconciliationLockKey lockKey = new ReconciliationLockKey(tenantId, pid);
        synchronized (instanceLocks.computeIfAbsent(lockKey, k -> new Object())) {
            boolean completed = workflowEngineOutputPort.isProcessInstanceCompleted(summary.getContainerId(), pid, tenantId);
            boolean aborted = workflowEngineOutputPort.isProcessInstanceAborted(summary.getContainerId(), pid, tenantId);
            if (completed || aborted) {
                closeItem(itemId, tenantId, itemCollection, summary.getContainerId(), pid, completed, nodes, actor, summary);
                return true;
            }
            return reconcileActive(itemId, tenantId, itemCollection, summary.getContainerId(), summary.getProcessId(), pid, nodes, actor, summary);
        }
    }

    /** Istanza attiva: task umano corrente oppure, senza task, il nodo di attesa corrente. */
    private boolean reconcileActive(ObjectId itemId, String tenantId, String itemCollection, String containerId, String processId, Long processInstanceId,
                                    List<SinergiaNode> nodes, String actor, TaskSummaryDocument current) {
        List<TaskSummary> tasks = workflowEngineOutputPort.findActiveTasks(processInstanceId, tenantId);
        if (!tasks.isEmpty()) {
            TaskSummary task = tasks.stream().min(java.util.Comparator.comparing(TaskSummary::getId)).orElseThrow();
            if (current.getTaskId() != null && current.getTaskId().equals(task.getId())) {
                return false;
            }
            TaskSummaryDocument next = getReadyTaskSummaryDocument(List.of(task), processInstanceId, tenantId, actor);
            next.setId(current.getId());
            next.setActualOwner(actor);
            next.setZoonWorkflowNode(resolveConfiguredNode(nodes, tenantId, next.getTaskId())
                    .map(zoonNodeToDocumentMapper::domainObj2OutputObject).orElse(null));
            mongoDbOutputPort.save(next, tenantId, TASK_SUMMARY_COLLECTION_NAME);
            mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", next, null, null, tenantId, itemCollection, actor);
            return true;
        }
        org.kie.server.api.model.instance.NodeInstance waitNode = workflowEngineOutputPort.findActiveNodeInstances(processInstanceId, tenantId).stream()
                .filter(n -> n.getNodeType() == null || !CONTAINER_NODE_TYPES.contains(n.getNodeType()))
                .max(java.util.Comparator.comparing(n -> Optional.ofNullable(n.getDate()).orElse(new Date(0L))))
                .orElse(null);
        if (waitNode == null) {
            log.warn("Item {}: istanza {} attiva senza task né nodo di attesa riconoscibile", itemId, processInstanceId);
            return false;
        }
        NodeDefinition definition = workflowEngineOutputPort.findNodeDefinition(containerId, processId, waitNode, tenantId).orElse(null);
        String uniqueId = definition != null ? definition.getUniqueId() : null;
        if (current.getTaskId() != null && current.getTaskId() == WAITING_TASK_ID
                && current.getZoonWorkflowNode() != null && uniqueId != null
                && uniqueId.equals(current.getZoonWorkflowNode().getUniqueId())
                && java.util.Objects.equals(current.getName(), waitNode.getName())) {
            return false;
        }
        Optional<SinergiaNode> configured = nodes == null || uniqueId == null ? Optional.empty()
                : nodes.stream().filter(n -> uniqueId.equals(n.getUniqueId())).findFirst();
        if (configured.isEmpty()) {
            log.warn("Item {}: nodo di attesa '{}' ({}) non configurato nel workflow; l'item resterà senza policy", itemId, waitNode.getName(), uniqueId);
        }
        Date now = Date.from(Instant.now());
        current.setTaskId(WAITING_TASK_ID);
        current.setName(waitNode.getName());
        current.setSubject("In attesa");
        current.setDescription("Waiting at node: " + waitNode.getNodeType());
        current.setStatus(WAITING_STATUS);
        current.setPriority(null);
        current.setSkipable(Boolean.FALSE);
        current.setActualOwner(actor);
        current.setActivationTime(waitNode.getDate() != null ? waitNode.getDate() : now);
        current.setExpirationTime(null);
        current.setModificationUser(actor);
        current.setModificationDate(now);
        current.setZoonWorkflowNode(configured.map(zoonNodeToDocumentMapper::domainObj2OutputObject).orElse(null));
        mongoDbOutputPort.save(current, tenantId, TASK_SUMMARY_COLLECTION_NAME);
        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", current, null, null, tenantId, itemCollection, actor);
        return true;
    }

    public static final String RULE_ERROR_STATUS = "RuleError";

    @Override
    public void markRuleTaskFailure(ObjectId itemId, String tenantId, String itemCollection, String message) {
        it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument item = findItem(itemId, tenantId, itemCollection).orElse(null);
        TaskSummaryDocument summary = item == null ? null : item.getTaskSummary();
        if (summary == null || TaskSummaryDocument.isEndCard(summary)) {
            return;
        }
        String text = message == null ? "Errore sconosciuto" : message.length() > 500 ? message.substring(0, 500) : message;
        summary.setStatus(RULE_ERROR_STATUS);
        summary.setSubject("Regola non riuscita");
        summary.setDescription(text);
        summary.setModificationDate(Date.from(Instant.now()));
        mongoDbOutputPort.save(summary, tenantId, TASK_SUMMARY_COLLECTION_NAME);
        mongoDbOutputPortItem.replaceFieldValue(itemId, "taskSummary", summary, null, null, tenantId, itemCollection,
                summary.getActualOwner());
    }

    /**
     * Invia un segnale alla sola istanza dell'item e riallinea subito l'item. Un item senza
     * istanza attiva, o già chiuso, non può ricevere segnali.
     */
    @Override
    public void sendSignal(ObjectId itemId, String tenantId, String itemCollection, String signalName, Object payload, List<SinergiaNode> nodes, String actorProfileId) {
        if (signalName == null || !signalName.matches("[A-Za-z0-9_.-]{1,100}")) {
            throw new IllegalArgumentException("Nome del segnale non valido: ammessi lettere, numeri, '_', '.', '-' (max 100)");
        }
        it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument item = findItem(itemId, tenantId, itemCollection)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Item non trovato: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));
        TaskSummaryDocument summary = item.getTaskSummary();
        if (summary == null || summary.getProcessInstanceId() == null || summary.getContainerId() == null
                || TaskSummaryDocument.isEndCard(summary)) {
            throw new IllegalArgumentException(BUSINESS_RULE_INCOSISTENT_TASK_STATUS_ERROR_CODE);
        }
        workflowEngineOutputPort.signalProcessInstance(summary.getContainerId(), summary.getProcessInstanceId(), signalName, payload, tenantId);
        reconcile(itemId, tenantId, itemCollection, nodes, actorProfileId);
    }

    /**
     * Chiude l'item a processo concluso: scheda di fine con la policy del nodo End, esito finale.
     * Condiviso da avanzamento, riconciliazione e callback di KIE.
     */
    private void closeItem(ObjectId itemId, String tenantId, String itemCollection, String containerId, Long processInstanceId,
                           boolean processInstanceCompleted, List<SinergiaNode> zoonNodeDefinition, String assigneeProfileId,
                           TaskSummaryDocument savedTask) {
        // end node runtime (potrebbe essere empty in caso di ABORT)
        Optional<org.kie.server.api.model.instance.NodeInstance> endInstOpt =
                findReachedEndNode(processInstanceId, tenantId, processInstanceCompleted);

        // definizione statica dell’end (se disponibile)
        Optional<org.kie.server.api.model.definition.NodeDefinition> endDefOpt = endInstOpt.isPresent()
                ? workflowEngineOutputPort.findCompletedEndNodeDefinition(containerId, processInstanceId, tenantId)
                : Optional.empty();

        // UniqueId BPMN dell'End raggiunto: dalla definizione oppure, se questa non è disponibile,
        // dallo storico KIE, dove nodeId è lo stesso UniqueId (non l'id numerico interno).
        String reachedEndUniqueId = endDefOpt
                .map(org.kie.server.api.model.definition.NodeDefinition::getUniqueId)
                .filter(id -> !id.isBlank())
                .or(() -> endInstOpt
                        .map(org.kie.server.api.model.instance.NodeInstance::getNodeId)
                        .filter(id -> !id.isBlank()))
                .orElse(null);

        // La policy di un item chiuso è quella del nodo End di configurazione, mai quella
        // dell'ultimo task. Senza nodo o senza policy la scheda resta senza policy: negata.
        SinergiaNode policyNode = resolveTerminalPolicyNode(
                zoonNodeDefinition, processInstanceCompleted, reachedEndUniqueId).orElse(null);
        if (policyNode == null || policyNode.getPolicyId() == null) {
            log.warn("Item {}: nessuna policy End risolvibile (processo {}, {}); l'item chiuso non sarà accessibile finché la configurazione non è corretta",
                    itemId, processInstanceCompleted ? "Completed" : "Aborted",
                    describeMissingEndPolicy(processInstanceId, processInstanceCompleted, endInstOpt.isPresent(), reachedEndUniqueId, policyNode));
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
                .or(() -> endInstOpt.map(org.kie.server.api.model.instance.NodeInstance::getName).filter(n -> !n.isBlank()))
                .orElse(processInstanceCompleted ? "Completed" : "Aborted");
        mongoDbOutputPortItem.replaceFieldValue(
                itemId, "data." + WORKFLOW_OUTCOME_FIELD, outcomeName, null, null, tenantId, itemCollection, assigneeProfileId
        );

    }

    /**
     * Cerca nello storico KIE l'End raggiunto. Con processo completato lo storico può non essere
     * ancora consultabile nell'istante in cui lo stato risulta Completed: si ritenta un numero
     * limitato di volte. Con processo annullato l'assenza di un End è normale e non si ritenta.
     * Vale solo per la chiusura in corso: le schede di fine già salvate non vengono riesaminate.
     */
    private Optional<org.kie.server.api.model.instance.NodeInstance> findReachedEndNode(Long processInstanceId, String tenantId,
                                                                                         boolean processInstanceCompleted) {
        Optional<org.kie.server.api.model.instance.NodeInstance> end =
                workflowEngineOutputPort.findCompletedEndNodeInstance(processInstanceId, tenantId);
        if (end.isPresent() || !processInstanceCompleted) {
            return end;
        }
        for (long delay : endNodeLookupRetryDelaysMs) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
            end = workflowEngineOutputPort.findCompletedEndNodeInstance(processInstanceId, tenantId);
            if (end.isPresent()) {
                log.info("Istanza {}: End raggiunto disponibile nello storico KIE dopo un nuovo tentativo", processInstanceId);
                return end;
            }
        }
        return Optional.empty();
    }

    private static String describeMissingEndPolicy(Long processInstanceId, boolean completed, boolean endFound,
                                                   String reachedEndUniqueId, SinergiaNode policyNode) {
        if (completed && !endFound) {
            return "End raggiunto non trovato nello storico KIE per l'istanza " + processInstanceId;
        }
        if (reachedEndUniqueId == null) {
            return completed ? "End raggiunto senza identificativo BPMN" : "End configurati assenti, senza policy o con policy diverse";
        }
        if (policyNode == null) {
            return "End " + reachedEndUniqueId + " non presente nella configurazione del workflow";
        }
        return "End " + reachedEndUniqueId + " configurato senza policy";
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
    static Optional<SinergiaNode> resolveTerminalPolicyNode(List<SinergiaNode> configuredNodes, boolean completed, String reachedEndUniqueId) {
        if (configuredNodes == null || configuredNodes.isEmpty()) {
            return Optional.empty();
        }
        if (reachedEndUniqueId != null && !reachedEndUniqueId.isBlank()) {
            return configuredNodes.stream()
                    .filter(n -> reachedEndUniqueId.equals(n.getUniqueId()))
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
        holder.setPolicyKey(node.getPolicyKey());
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
