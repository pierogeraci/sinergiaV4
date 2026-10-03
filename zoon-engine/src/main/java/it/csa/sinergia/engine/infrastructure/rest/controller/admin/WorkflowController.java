package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.WorkflowUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaWorkflowMapper;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaWorkflowDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/sinergiaworkflow")
@RequiredArgsConstructor
@Tag(name = "Workflow Controller", description = "Gestione dei workflow")
public class WorkflowController {

    private final WorkflowUseCase workflowUseCase;
    private final SinergiaWorkflowMapper zoonWorkflowMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/workflow")
    @Operation(summary = "Creazione zoonWorkflow a partire da una sinergiaEntity", description = "Crea un workflow Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaWorkflowDTO> createZoonWorkflow(@RequestBody SinergiaWorkflowDTO zoonWorkflowDTO, @PathVariable ObjectId entityId) {
        log.info("Creazione zoonWorkflow per entityId: {}", entityId);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaWorkflow zoonWorkflow = zoonWorkflowMapper.inputRequestObj2DomainObj(zoonWorkflowDTO);
        SinergiaWorkflow createdWorkflow = workflowUseCase.create(zoonWorkflow, entityId, tenantId, currentUser);
        SinergiaWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(createdWorkflow);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/workflow/{workflowId}")
    @Operation(summary = "Recupera uno zoonWorkflow per ID", description = "Recupera un workflow Zoon utilizzando l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow recuperato con successo"),
            @ApiResponse(responseCode = "404", description = "Workflow non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaWorkflowDTO> getZoonWorkflowById(@PathVariable ObjectId entityId, @PathVariable ObjectId workflowId) {
        log.info("Recupero zoonWorkflow per entityId: {} e workflowId: {}", entityId, workflowId);

        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaWorkflow zoonWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, tenantId);
        SinergiaWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(zoonWorkflow);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/workflows")
    @Operation(summary = "Recupera tutti gli zoonWorkflow per una sinergiaEntity", description = "Recupera tutti i workflow Zoon associati a una specifica sinergiaEntity")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflows recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<SinergiaWorkflowDTO>> getAllZoonWorkflowsByEntityId(@PathVariable ObjectId entityId) {
        log.info("Recupero tutti gli zoonWorkflow per entityId: {}", entityId);

        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaWorkflow> workflows = workflowUseCase.getAllWorkflowsByEntityId(entityId, tenantId);
        List<SinergiaWorkflowDTO> responseDTOs = workflows.stream()
                .map(zoonWorkflowMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @GetMapping("/")
    @Operation(summary = "Recupera tutti gli zoonWorkflow", description = "Recupera tutti i workflow Zoon presenti nel sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflows recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<SinergiaWorkflowDTO>> getAllZoonWorkflows() {
        log.info("Recupero tutti gli zoonWorkflow");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaWorkflow> workflows = workflowUseCase.findAll(tenantId);
        List<SinergiaWorkflowDTO> responseDTOs = workflows.stream()
                .map(zoonWorkflowMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/workflow")
    @Operation(summary = "Aggiorna uno zoonWorkflow esistente", description = "Aggiorna un workflow Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "404", description = "Workflow non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaWorkflowDTO> updateZoonWorkflow(@RequestBody SinergiaWorkflowDTO zoonWorkflowDTO, @PathVariable ObjectId entityId) {
        log.info("Aggiornamento zoonWorkflow per entityId: {}", entityId);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaWorkflow zoonWorkflow = zoonWorkflowMapper.inputRequestObj2DomainObj(zoonWorkflowDTO);
        SinergiaWorkflow updatedWorkflow = workflowUseCase.update(zoonWorkflow, entityId, tenantId, currentUser, true);
        SinergiaWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(updatedWorkflow);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/workflow/{workflowId}")
    @Operation(summary = "Elimina uno zoonWorkflow per ID", description = "Elimina un workflow Zoon utilizzando l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow eliminato con successo"),
            @ApiResponse(responseCode = "404", description = "Workflow non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ObjectId> deleteZoonWorkflowById(@PathVariable ObjectId entityId, @PathVariable ObjectId workflowId) {
        log.info("Eliminazione zoonWorkflow per entityId: {} e workflowId: {}", entityId, workflowId);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ObjectId deletedWorkflowId = workflowUseCase.deleteById(workflowId, entityId, tenantId, currentUser);

        return ResponseEntity.ok(deletedWorkflowId);
    }

}
