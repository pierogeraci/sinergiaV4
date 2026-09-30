package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.WorkflowUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonWorkflowMapper;
import it.hndigee.zoonengine.domain.model.ZoonWorkflow;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonWorkflowDTO;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/zoonworkflow")
@RequiredArgsConstructor
@Tag(name = "Workflow Controller", description = "Gestione dei workflow")
public class WorkflowController {

    private final WorkflowUseCase workflowUseCase;
    private final ZoonWorkflowMapper zoonWorkflowMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/workflow")
    @Operation(summary = "Creazione zoonWorkflow a partire da una zoonEntity", description = "Crea un workflow Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonWorkflowDTO> createZoonWorkflow(@RequestBody ZoonWorkflowDTO zoonWorkflowDTO, @PathVariable ObjectId entityId) {
        log.info("Creazione zoonWorkflow per entityId: {}", entityId);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonWorkflow zoonWorkflow = zoonWorkflowMapper.inputRequestObj2DomainObj(zoonWorkflowDTO);
        ZoonWorkflow createdWorkflow = workflowUseCase.create(zoonWorkflow, entityId, tenantId, currentUser);
        ZoonWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(createdWorkflow);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/workflow/{workflowId}")
    @Operation(summary = "Recupera uno zoonWorkflow per ID", description = "Recupera un workflow Zoon utilizzando l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflow recuperato con successo"),
            @ApiResponse(responseCode = "404", description = "Workflow non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonWorkflowDTO> getZoonWorkflowById(@PathVariable ObjectId entityId, @PathVariable ObjectId workflowId) {
        log.info("Recupero zoonWorkflow per entityId: {} e workflowId: {}", entityId, workflowId);

        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonWorkflow zoonWorkflow = workflowUseCase.findByIdAndEntityId(workflowId, entityId, tenantId);
        ZoonWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(zoonWorkflow);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/workflows")
    @Operation(summary = "Recupera tutti gli zoonWorkflow per una zoonEntity", description = "Recupera tutti i workflow Zoon associati a una specifica zoonEntity")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Workflows recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<ZoonWorkflowDTO>> getAllZoonWorkflowsByEntityId(@PathVariable ObjectId entityId) {
        log.info("Recupero tutti gli zoonWorkflow per entityId: {}", entityId);

        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonWorkflow> workflows = workflowUseCase.getAllWorkflowsByEntityId(entityId, tenantId);
        List<ZoonWorkflowDTO> responseDTOs = workflows.stream()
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
    public ResponseEntity<List<ZoonWorkflowDTO>> getAllZoonWorkflows() {
        log.info("Recupero tutti gli zoonWorkflow");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonWorkflow> workflows = workflowUseCase.findAll(tenantId);
        List<ZoonWorkflowDTO> responseDTOs = workflows.stream()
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
    public ResponseEntity<ZoonWorkflowDTO> updateZoonWorkflow(@RequestBody ZoonWorkflowDTO zoonWorkflowDTO, @PathVariable ObjectId entityId) {
        log.info("Aggiornamento zoonWorkflow per entityId: {}", entityId);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonWorkflow zoonWorkflow = zoonWorkflowMapper.inputRequestObj2DomainObj(zoonWorkflowDTO);
        ZoonWorkflow updatedWorkflow = workflowUseCase.update(zoonWorkflow, entityId, tenantId, currentUser, true);
        ZoonWorkflowDTO responseDTO = zoonWorkflowMapper.domainObj2InputRequestObj(updatedWorkflow);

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
