package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaContentUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaContentMapper;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaContentDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/content")
@RequiredArgsConstructor
@Tag(name = "ZoonContent Controller", description = "Gestione Zoon Content")
public class SinergiaContentController {

    private final SinergiaContentUseCase zoonContentUseCase;
    private final SinergiaContentMapper zoonContentMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/content")
    @Operation(summary = "Creazione zoonContent a partire da una sinergiaEntity", description = "Crea un contenuto Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaContentDTO> createZoonContent(@RequestBody SinergiaContentDTO zoonContentDTO, @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Content");
        SinergiaContent zoonContent = zoonContentMapper.inputRequestObj2DomainObj(zoonContentDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaContent content = zoonContentUseCase.create(zoonContent, entityId, tenantId, currentUser);
        SinergiaContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/content/{id}")
    @Operation(summary = "Ricerca zoonContent per ID a partire da una sinergiaEntity", description = "Recupera un contenuto Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto trovato con successo"),
            @ApiResponse(responseCode = "404", description = "Contenuto non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaContentDTO> findZoonContentById(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Finding Zoon Content by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaContent content = zoonContentUseCase.findByIdAndEntityId(id, entityId, tenantId);
        SinergiaContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/contents")
    @Operation(summary = "Recupera tutti i zoonContent associati a una sinergiaEntity", description = "Recupera tutti i contenuti Zoon associati a una specifica sinergiaEntity")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuti recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<SinergiaContentDTO>> findAllZoonContentsByEntityId(@PathVariable ObjectId entityId) {
        log.info("Finding all Zoon Contents for Entity ID: {}", entityId);
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaContent> contents = zoonContentUseCase.findAllByEntityId(entityId, tenantId);
        List<SinergiaContentDTO> responseDTOs = contents.stream()
                .map(zoonContentMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/content")
    @Operation(summary = "Aggiornamento zoonContent a partire da una sinergiaEntity", description = "Aggiorna un contenuto Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaContentDTO> updateZoonContent(@RequestBody SinergiaContentDTO zoonContentDTO, @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Content");
        SinergiaContent zoonContent = zoonContentMapper.inputRequestObj2DomainObj(zoonContentDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaContent content = zoonContentUseCase.update(zoonContent, entityId, tenantId, currentUser);
        SinergiaContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/content/{id}")
    @Operation(summary = "Cancellazione zoonContent a partire da una sinergiaEntity", description = "Cancella un contenuto Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto cancellato con successo"),
            @ApiResponse(responseCode = "404", description = "Contenuto non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonContent(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Deleting Zoon Content with ID: {}", id);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        zoonContentUseCase.deleteById(id, entityId, tenantId, currentUser);
        return ResponseEntity.ok().build();
    }
}
