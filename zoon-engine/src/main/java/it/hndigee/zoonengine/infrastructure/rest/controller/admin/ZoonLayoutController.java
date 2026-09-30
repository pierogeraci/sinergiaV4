package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.ZoonLayoutUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonLayoutMapper;
import it.hndigee.zoonengine.domain.model.ZoonLayout;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonLayoutDTO;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/zoonlayout")
@RequiredArgsConstructor
@Tag(name = "Zoon Layout Controller", description = "Gestione delle layout")
public class ZoonLayoutController {

    private final ZoonLayoutUseCase zoonLayoutUseCase;
    private final ZoonLayoutMapper zoonLayoutMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/layout")
    @Operation(summary = "Creazione zoonLayout a partire da una zoonEntity", description = "Crea un layout Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonLayoutDTO> createZoonLayout(@RequestBody ZoonLayoutDTO zoonLayoutDTO, @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Layout");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonLayout zoonLayout = zoonLayoutMapper.inputRequestObj2DomainObj(zoonLayoutDTO);
        ZoonLayout createdLayout = zoonLayoutUseCase.create(zoonLayout, entityId, tenantId, currentUser);
        ZoonLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(createdLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/layout/{id}")
    @Operation(summary = "Ricerca zoonLayout per ID a partire da una zoonEntity", description = "Recupera un layout Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout trovato con successo"),
            @ApiResponse(responseCode = "404", description = "Layout non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonLayoutDTO> findZoonLayoutById(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Finding Zoon Layout by ID: {}", id);

        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonLayout zoonLayout = zoonLayoutUseCase.findByIdAndEntityId(id, entityId, tenantId);

        ZoonLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(zoonLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("")
    @Operation(summary = "Recupera tutti i zoonLayout", description = "Recupera tutti i layout Zoon disponibili")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<java.util.List<ZoonLayoutDTO>> findAllZoonPolicies() {
        log.info("Finding all Zoon Layouts");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonLayout> policies = zoonLayoutUseCase.findAll(tenantId);
        List<ZoonLayoutDTO> responseDTOs = policies.stream()
                .map(zoonLayoutMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/layout")
    @Operation(summary = "Aggiornamento zoonLayout a partire da una zoonEntity", description = "Aggiorna un layout Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonLayoutDTO> updateZoonLayout(@RequestBody ZoonLayoutDTO zoonLayoutDTO, @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Layout");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonLayout zoonLayout = zoonLayoutMapper.inputRequestObj2DomainObj(zoonLayoutDTO);
        ZoonLayout updatedLayout = zoonLayoutUseCase.update(zoonLayout, entityId, tenantId, currentUser, true);
        ZoonLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(updatedLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/layout/{id}")
    @Operation(summary = "Eliminazione zoonLayout a partire da una zoonEntity", description = "Elimina un layout Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout eliminato con successo"),
            @ApiResponse(responseCode = "404", description = "Layout non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonLayout(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Deleting Zoon Layout with ID: {}", id);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        zoonLayoutUseCase.deleteById(id, entityId, tenantId, currentUser);

        return ResponseEntity.noContent().build();
    }
}
