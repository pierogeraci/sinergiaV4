package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.mapper.ContainerDefinitionDto2ModelMapper;
import it.csa.sinergia.engine.application.mapper.ProcessDefinitionDto2DomainProcess;
import it.csa.sinergia.engine.application.mapper.WorkflowNodeDto2DomainNodeMapper;
import it.csa.sinergia.engine.domain.model.NodeDefinitionModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.WorkflowRequestDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ContainerDefinitionDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ProcessDefinitionDto;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.WorkflowNodeResponseDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import it.csa.sinergia.engine.infrastructure.workflow.KieServicesClientFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Slf4j
@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
@Tag(name = "ZoonWorkflow Controller", description = "Gestione Zoon Workflow")
public class SinergiaWorkflowController {

    private final SinergiaWorkflowUseCase zoonWorkflowUseCase;
    private final WorkflowNodeDto2DomainNodeMapper nodeDto2DomainNodeMapper;
    private final ProcessDefinitionDto2DomainProcess processDefinitionDto2DomainProcess;
    private final ContainerDefinitionDto2ModelMapper containerDefinitionDto2ModelMapper;
    private final SecurityUtils securityUtils;
    private final KieServicesClientFactory kieServicesClientFactory;

    /*@PostMapping("/nodes")
    @Operation(summary = "Recupera i workflow nodes mock", description = "Recupera una lista mock di workflow nodes")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Mock nodes restituiti con successo", content = @Content(schema = @Schema(implementation = WorkflowNodeResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<WorkflowNodeResponseDto>> getMockWorkflowNodes() {
        WorkflowNodeResponseDto endNode = new WorkflowNodeResponseDto();
        endNode.setNodeId(2L);
        endNode.setName("EndNode");
        endNode.setUniqueId("_2EEBF5D4-500B-4D96-A29F-49E5B048FF3C");
        endNode.setType("EndNode");

        WorkflowNodeResponseDto startNode = new WorkflowNodeResponseDto();
        startNode.setNodeId(1L);
        startNode.setName("StartNode");
        startNode.setUniqueId("_A93AD82B-9A13-4C9C-826F-B5A54298FD05");
        startNode.setType("StartNode");

        return ResponseEntity.ok(List.of(endNode, startNode));
    }*/

    @PostMapping("/nodes")
    @Operation(summary = "Recupera i workflow nodes del processo", description = "Recupera i workflow nodes del processo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = NodeDefinitionModel.class))),
            @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    
    public ResponseEntity<List<WorkflowNodeResponseDto>> getWorkflowNodes(@RequestBody WorkflowRequestDto request) {
        log.info("Finding workflow nodes");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<NodeDefinitionModel> nodes = zoonWorkflowUseCase.getWorkflowNodes(tenantId, request.getContainerId(), request.getProcessId());
        List<WorkflowNodeResponseDto> list = nodes.stream().map(nodeDto2DomainNodeMapper::domainObj2InputRequestObj).toList();

        return ResponseEntity.ok(list);
    }


    @GetMapping("/containers")
    /*@Operation(summary = "Recupera le definizioni dei container", description = "Recupera le definizioni dei container")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Container trovati con successo", content = @Content(schema = @Schema(implementation = ContainerDefinitionDto.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<ContainerDefinitionDto>> getContainerDefinitions() {
        ContainerDefinitionDto dto1 = new ContainerDefinitionDto();
        dto1.setContainerId("Zoon_1.0.0-SNAPSHOT");
        dto1.setContainerName("Zoon");

        ContainerDefinitionDto dto2 = new ContainerDefinitionDto();
        dto2.setContainerId("testProject_1.0.0-SNAPSHOT");
        dto2.setContainerName("testProject");

        ContainerDefinitionDto dto3 = new ContainerDefinitionDto();
        dto3.setContainerId("TestContainer_1.0.0-SNAPSHOT");
        dto3.setContainerName("TestContainer");

        List<ContainerDefinitionDto> mockContainers = List.of(dto1, dto2, dto3);

        return ResponseEntity.ok(mockContainers);
    }*/
    @Operation(summary = "Recupera le definizioni dei container", description = "Recupera le definizioni dei container")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Container trovati con successo", content = @Content(schema = @Schema(implementation = ProcessDefinitionDto.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<ContainerDefinitionDto>> getContainerDefinitions() {
        log.info("Finding container definitions");
        String tenantId = securityUtils.getRealmNameFromToken();
        return ResponseEntity.ok(zoonWorkflowUseCase.getContainerDefinitions(tenantId).stream().map(containerDefinitionDto2ModelMapper::domainObj2InputRequestObj).toList());
    }


    @PostMapping("/processes")
    /*@Operation(summary = "Recupera i processi deployati  per container ID ", description = "Recupera i processi deployati per container ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Processi trovati con successo", content = @Content(schema = @Schema(implementation = ProcessDefinitionDto.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<ProcessDefinitionDto>> getDeployedProcesses(@RequestBody WorkflowRequestDto request) {
        log.info("Finding deployed processes for container ID: {}", request.getContainerId());

        ProcessDefinitionDto mockProcess = new ProcessDefinitionDto();
        mockProcess.setProcessId("TestContainer.TestProcess");
        mockProcess.setProcessName("TestProcess");
        mockProcess.setVersion("1.0");
        mockProcess.setPackageName("org.jbpm");
        mockProcess.setContainerId("TestContainer_1.0.0-SNAPSHOT");
    
        return ResponseEntity.ok(List.of(mockProcess));
    }*/
    @Operation(summary = "Recupera i processi deployati  per container ID ", description = "Recupera i processi deployati per container ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Processi trovati con successo", content = @Content(schema = @Schema(implementation = ProcessDefinitionDto.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })

    public ResponseEntity<List<ProcessDefinitionDto>> getDeployedProcesses(@RequestBody WorkflowRequestDto request) {
        log.info("Finding deployed processes for container ID: {}", request.getContainerId());
        String tenantId = securityUtils.getRealmNameFromToken();
        return ResponseEntity.ok(zoonWorkflowUseCase.getDeployedProcesses(tenantId, request.getContainerId()).stream().map(processDefinitionDto2DomainProcess::domainObj2InputRequestObj).toList());
    }

    @PostMapping("/processes/image")
    @Operation(summary = "Recupera l'immagine del processo", description = "Recupera l'immagine del processo dato il container ID e il process ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Immagine del processo trovata con successo", content = @Content),
            @ApiResponse(responseCode = "404", description = "Processo non trovato", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<String> getProcessImage(@RequestBody WorkflowRequestDto request) {
        log.info("Finding process image for container ID: {} and process ID: {}", request.getContainerId(), request.getProcessId());
        String tenantId = securityUtils.getRealmNameFromToken();
        return ResponseEntity.ok(zoonWorkflowUseCase.getProcessDefinitionImage(tenantId, request.getContainerId(), request.getProcessId()));
    }

    @DeleteMapping("/cache")
    @Operation(
        summary = "Invalida la cache dei client KIE",
        description = "Svuota la cache in-memory dei client KIE Server per tutti i tenant, " +
                      "forzando la riscoperta dei container al prossimo utilizzo. " +
                      "Chiamare dopo il deploy di nuovi container su KIE Server."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Cache invalidata con successo", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<Void> refreshKieCache() {
        log.info("Richiesta di invalidazione cache KIE da parte di: {}", securityUtils.getRealmNameFromToken());
        kieServicesClientFactory.clearCache();
        return ResponseEntity.noContent().build();
    }
}
