package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.ZoonContentUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonContentMapper;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonContentDTO;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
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
public class ZoonContentController {

    private final ZoonContentUseCase zoonContentUseCase;
    private final ZoonContentMapper zoonContentMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/content")
    @Operation(summary = "Creazione zoonContent a partire da una zoonEntity", description = "Crea un contenuto Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonContentDTO> createZoonContent(@RequestBody ZoonContentDTO zoonContentDTO, @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Content");
        ZoonContent zoonContent = zoonContentMapper.inputRequestObj2DomainObj(zoonContentDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonContent content = zoonContentUseCase.create(zoonContent, entityId, tenantId, currentUser);
        ZoonContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/content/{id}")
    @Operation(summary = "Ricerca zoonContent per ID a partire da una zoonEntity", description = "Recupera un contenuto Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto trovato con successo"),
            @ApiResponse(responseCode = "404", description = "Contenuto non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonContentDTO> findZoonContentById(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Finding Zoon Content by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonContent content = zoonContentUseCase.findByIdAndEntityId(id, entityId, tenantId);
        ZoonContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/{entityId}/contents")
    @Operation(summary = "Recupera tutti i zoonContent associati a una zoonEntity", description = "Recupera tutti i contenuti Zoon associati a una specifica zoonEntity")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuti recuperati con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<ZoonContentDTO>> findAllZoonContentsByEntityId(@PathVariable ObjectId entityId) {
        log.info("Finding all Zoon Contents for Entity ID: {}", entityId);
        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonContent> contents = zoonContentUseCase.findAllByEntityId(entityId, tenantId);
        List<ZoonContentDTO> responseDTOs = contents.stream()
                .map(zoonContentMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(responseDTOs);
    }

    @PutMapping("/{entityId}/content")
    @Operation(summary = "Aggiornamento zoonContent a partire da una zoonEntity", description = "Aggiorna un contenuto Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contenuto aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonContentDTO> updateZoonContent(@RequestBody ZoonContentDTO zoonContentDTO, @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Content");
        ZoonContent zoonContent = zoonContentMapper.inputRequestObj2DomainObj(zoonContentDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonContent content = zoonContentUseCase.update(zoonContent, entityId, tenantId, currentUser);
        ZoonContentDTO responseDTO = zoonContentMapper.domainObj2InputRequestObj(content);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{entityId}/content/{id}")
    @Operation(summary = "Cancellazione zoonContent a partire da una zoonEntity", description = "Cancella un contenuto Zoon identificato da ID")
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
