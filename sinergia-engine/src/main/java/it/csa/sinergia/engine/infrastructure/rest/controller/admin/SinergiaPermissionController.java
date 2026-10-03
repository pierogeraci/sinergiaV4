package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaPermissionUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaPermissionMapper;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPermissionDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/sinergiaentity")
@RequiredArgsConstructor
@Tag(name = "ZoonPermission Controller", description = "Gestione CRUD dei permessi Zoon")
public class SinergiaPermissionController {

    private final SecurityUtils securityUtils;
    private final SinergiaPermissionUseCase zoonPermissionUseCase;
    private final SinergiaPermissionMapper zoonPermissionMapper;

    @PostMapping("/{entityId}/permission")
    @Operation(summary = "Creazione zoonPermission a partire da una sinergiaEntity", description = "Crea un permesso Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Permesso creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPermissionDTO> createZoonPermission(@RequestBody SinergiaPermissionDTO zoonPermissionDTO,
                                                                  @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Permission");
        var zoonPermission = zoonPermissionMapper.inputRequestObj2DomainObj(zoonPermissionDTO);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaPermission createdZoonPermission = zoonPermissionUseCase.save(zoonPermission, entityId, tenantId, currentUser);
        return ResponseEntity.ok(zoonPermissionMapper.domainObj2InputRequestObj(createdZoonPermission));
    }

    @GetMapping("/{entityId}/permission/{id}")
    @Operation(summary = "Ricerca zoonPermission per ID a partire da una sinergiaEntity", description = "Recupera un permesso Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Permesso trovato con successo"),
            @ApiResponse(responseCode = "404", description = "Permesso non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPermissionDTO> findZoonPermissionById(@PathVariable ObjectId entityId,
                                                                    @PathVariable ObjectId id) {
        log.info("Finding Zoon Permission by ID");
        String tenantId = securityUtils.getRealmNameFromToken();
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        SinergiaPermission zoonPermission = zoonPermissionUseCase.findById(id, entityId, tenantId);
        return ResponseEntity.ok(zoonPermissionMapper.domainObj2InputRequestObj(zoonPermission));
    }

    @PutMapping("/{entityId}/permission/{id}")
    @Operation(summary = "Aggiornamento zoonPermission a partire da una sinergiaEntity", description = "Aggiorna un permesso Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Permesso aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPermissionDTO> updateZoonPermission(@RequestBody SinergiaPermissionDTO zoonPermissionDTO,
                                                                  @PathVariable ObjectId entityId,
                                                                  @PathVariable ObjectId id) {
        log.info("Updating Zoon Permission");
        var zoonPermission = zoonPermissionMapper.inputRequestObj2DomainObj(zoonPermissionDTO);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaPermission updatedZoonPermission = zoonPermissionUseCase.update(zoonPermission, entityId, tenantId, currentUser);
        return ResponseEntity.ok(zoonPermissionMapper.domainObj2InputRequestObj(updatedZoonPermission));
    }

    @DeleteMapping("/{entityId}/permission/{id}")
    @Operation(summary = "Cancellazione zoonPermission a partire da una sinergiaEntity", description = "Cancella un permesso Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Permesso cancellato con successo"),
            @ApiResponse(responseCode = "404", description = "Permesso non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonPermission(@PathVariable ObjectId entityId,
                                                     @PathVariable ObjectId id) {
        log.info("Deleting Zoon Permission with ID: {}", id);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        zoonPermissionUseCase.deleteById(id, entityId, tenantId, currentUser);
        return ResponseEntity.noContent().build();
    }


}
