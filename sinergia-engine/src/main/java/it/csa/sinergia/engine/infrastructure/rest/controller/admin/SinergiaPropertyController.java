package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaPropertyUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPropertyDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/sinergiaentity")
@RequiredArgsConstructor
@Tag(name = "ZoonProperty Controller", description = "Gestione CRUD delle proprietà Zoon")
public class SinergiaPropertyController {

    private final SinergiaPropertyUseCase zoonPropertyUseCase;
    private final SinergiaPropertyMapper zoonPropertyMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/property")
    @Operation(summary = "Creazione zoonProperty a partire da una sinergiaEntity", description = "Crea una proprietà Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà creata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPropertyDTO> createZoonProperty(@RequestBody SinergiaPropertyDTO zoonPropertyDTO,
                                                              @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Property");
        SinergiaProperty zoonProperty = zoonPropertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        //String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";


        String tenantId = securityUtils.getRealmNameFromToken();

        return ResponseEntity.ok(zoonPropertyMapper.domainObj2InputRequestObj(zoonPropertyUseCase.create(zoonProperty, entityId, tenantId, currentUser)));

    }

    @GetMapping("/{entityId}/property/{id}")
    @Operation(summary = "Ricerca zoonProperty per ID a partire da una sinergiaEntity", description = "Recupera una proprietà Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà trovata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPropertyDTO> findZoonPropertyById(@PathVariable ObjectId entityId,
                                                                @PathVariable ObjectId id) {
        log.info("Finding Zoon Property by ID: {}", id);

        String tenantId = securityUtils.getRealmNameFromToken();

        return ResponseEntity.ok(zoonPropertyMapper.domainObj2InputRequestObj(zoonPropertyUseCase.findById(id, entityId, tenantId)));
    }

    @GetMapping("/{entityId}/properties")
    @Operation(summary = "Ricerca tutte le zoonProperty a partire da una sinergiaEntity", description = "Recupera tutte le proprietà Zoon associate a una specifica sinergiaEntity")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà trovate con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà non trovate"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<SinergiaPropertyDTO>> findAllZoonPropertiesByEntityId(@PathVariable ObjectId entityId) {
        log.info("Finding all Zoon Properties for Entity ID: {}", entityId);

        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaProperty> properties = zoonPropertyUseCase.findAll(entityId, tenantId);
        return ResponseEntity.ok(properties.stream().map(zoonPropertyMapper::domainObj2InputRequestObj).toList());
    }

    @PutMapping("/{entityId}/property/{id}")
    @Operation(summary = "Aggiornamento zoonProperty a partire da una sinergiaEntity", description = "Aggiorna una proprietà Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà aggiornata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPropertyDTO> updateZoonProperty(@RequestBody SinergiaPropertyDTO zoonPropertyDTO,
                                                              @PathVariable ObjectId entityId,
                                                              @PathVariable ObjectId id) {
        log.info("Updating Zoon Property with ID: {}", id);
        SinergiaProperty zoonProperty = zoonPropertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        //String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";


        String tenantId = securityUtils.getRealmNameFromToken();

        return ResponseEntity.ok(zoonPropertyMapper.domainObj2InputRequestObj(zoonPropertyUseCase.update(zoonProperty, entityId, tenantId, currentUser)));
    }

    @DeleteMapping("/{entityId}/property/{id}")
    @Operation(summary = "Cancellazione zoonProperty a partire da una sinergiaEntity", description = "Cancella una proprietà Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà cancellata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonProperty(@PathVariable ObjectId entityId,
                                                   @PathVariable ObjectId id) {
        log.info("Deleting Zoon Property with ID: {}", id);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        zoonPropertyUseCase.deleteById(id, entityId, tenantId, currentUser);
        return ResponseEntity.noContent().build();
    }
}
