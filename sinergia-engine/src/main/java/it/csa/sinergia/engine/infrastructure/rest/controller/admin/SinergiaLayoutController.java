package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaLayoutUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaLayoutMapper;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaLayoutDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/sinergialayout")
@RequiredArgsConstructor
@Tag(name = "Zoon Layout Controller", description = "Gestione delle layout")
public class SinergiaLayoutController {

    private final SinergiaLayoutUseCase zoonLayoutUseCase;
    private final SinergiaLayoutMapper zoonLayoutMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/layout")
    @Operation(summary = "Creazione zoonLayout a partire da una sinergiaEntity", description = "Crea un layout Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaLayoutDTO> createZoonLayout(@RequestBody SinergiaLayoutDTO zoonLayoutDTO, @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Layout");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaLayout zoonLayout = zoonLayoutMapper.inputRequestObj2DomainObj(zoonLayoutDTO);
        SinergiaLayout createdLayout = zoonLayoutUseCase.create(zoonLayout, entityId, tenantId, currentUser);
        SinergiaLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(createdLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/layout/{id}")
    @Operation(summary = "Ricerca zoonLayout per ID a partire da una sinergiaEntity", description = "Recupera un layout Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout trovato con successo"),
            @ApiResponse(responseCode = "404", description = "Layout non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaLayoutDTO> findZoonLayoutById(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Finding Zoon Layout by ID: {}", id);

        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaLayout zoonLayout = zoonLayoutUseCase.findByIdAndEntityId(id, entityId, tenantId);

        SinergiaLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(zoonLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("")
    @Operation(summary = "Recupera tutti i zoonLayout", description = "Recupera tutti i layout Zoon disponibili")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<java.util.List<SinergiaLayoutDTO>> findAllZoonPolicies() {
        log.info("Finding all Zoon Layouts");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaLayout> policies = zoonLayoutUseCase.findAll(tenantId);
        List<SinergiaLayoutDTO> responseDTOs = policies.stream()
                .map(zoonLayoutMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/layout")
    @Operation(summary = "Aggiornamento zoonLayout a partire da una sinergiaEntity", description = "Aggiorna un layout Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Layout aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaLayoutDTO> updateZoonLayout(@RequestBody SinergiaLayoutDTO zoonLayoutDTO, @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Layout");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaLayout zoonLayout = zoonLayoutMapper.inputRequestObj2DomainObj(zoonLayoutDTO);
        SinergiaLayout updatedLayout = zoonLayoutUseCase.update(zoonLayout, entityId, tenantId, currentUser, true);
        SinergiaLayoutDTO responseDTO = zoonLayoutMapper.domainObj2InputRequestObj(updatedLayout);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/layout/{id}")
    @Operation(summary = "Eliminazione zoonLayout a partire da una sinergiaEntity", description = "Elimina un layout Zoon identificata da ID")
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
