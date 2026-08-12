package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.ZoonPolicyUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonPolicyMapper;
import it.hndigee.zoonengine.domain.model.ZoonPolicy;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonPolicyDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ReferenceResponseDTO;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/zoonpolicy")
@RequiredArgsConstructor
@Tag(name = "Zoon Policy Controller", description = "Gestione delle policy")
public class ZoonPolicyController {

    private final ZoonPolicyUseCase zoonPolicyUseCase;
    private final ZoonPolicyMapper zoonPolicyMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/policy")
    @Operation(summary = "Creazione zoonPolicy a partire da una zoonEntity", description = "Crea una policy Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Policy creata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonPolicyDTO> createZoonPolicy(@RequestBody ZoonPolicyDTO zoonPolicyDTO, @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Policy");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonPolicy zoonPolicy = zoonPolicyMapper.inputRequestObj2DomainObj(zoonPolicyDTO);
        ZoonPolicy createdPolicy = zoonPolicyUseCase.create(zoonPolicy, entityId, tenantId, currentUser);
        ZoonPolicyDTO responseDTO = zoonPolicyMapper.domainObj2InputRequestObj(createdPolicy);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/policy/{id}")
    @Operation(summary = "Ricerca zoonPolicy per ID a partire da una zoonEntity", description = "Recupera una policy Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Policy trovata con successo"),
            @ApiResponse(responseCode = "404", description = "Policy non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonPolicyDTO> findZoonPolicyById(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Finding Zoon Policy by ID: {}", id);

        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonPolicy zoonPolicy = zoonPolicyUseCase.findByIdAndEntityId(id, entityId, tenantId);
        ZoonPolicyDTO responseDTO = zoonPolicyMapper.domainObj2InputRequestObj(zoonPolicy);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("")
    @Operation(summary = "Recupera tutte le zoonPolicy", description = "Recupera tutte le policy Zoon disponibili")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Policy recuperate con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<java.util.List<ZoonPolicyDTO>> findAllZoonPolicies() {
        log.info("Finding all Zoon Policies");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonPolicy> policies = zoonPolicyUseCase.findAll(tenantId);
        List<ZoonPolicyDTO> responseDTOs = policies.stream()
                .map(zoonPolicyMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/policy")
    @Operation(summary = "Aggiornamento zoonPolicy a partire da una zoonEntity", description = "Aggiorna una policy Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Policy aggiornata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonPolicyDTO> updateZoonPolicy(@RequestBody ZoonPolicyDTO zoonPolicyDTO, @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Policy");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonPolicy zoonPolicy = zoonPolicyMapper.inputRequestObj2DomainObj(zoonPolicyDTO);
        ZoonPolicy updatedPolicy = zoonPolicyUseCase.update(zoonPolicy, entityId, tenantId, currentUser, true);
        ZoonPolicyDTO responseDTO = zoonPolicyMapper.domainObj2InputRequestObj(updatedPolicy);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/policy/{id}")
    @Operation(summary = "Eliminazione zoonPolicy a partire da una zoonEntity", description = "Elimina una policy Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Policy eliminata con successo"),
            @ApiResponse(responseCode = "404", description = "Policy non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonPolicy(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Deleting Zoon Policy with ID: {}", id);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        zoonPolicyUseCase.deleteById(id, entityId, tenantId, currentUser);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{entityId}/policy/principal")
    @Operation(summary = "Recupera i riferimenti principali per una zoonPolicy", description = "Recupera i riferimenti principali per una zoonPolicy in base ai parametri forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Riferimenti recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<ReferenceResponseDTO>> getPrincipalReference(
            @RequestParam String principalType,
            @RequestParam(required = false) String policySourceType,
            @PathVariable ObjectId entityId) {
        log.info("Getting principal references for Zoon Policy");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<ReferenceResponseDTO> references = zoonPolicyUseCase.getPrincipalReference(principalType, policySourceType, entityId, tenantId);
        return ResponseEntity.ok(references);
    }
}
