package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaJobUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaJobMapper;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.domain.model.SinergiaJobResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaJobDTO;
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
@RequestMapping("/api/sinergiajob")
@RequiredArgsConstructor
@Tag(name = "ZoonJob Controller", description = "Gestione CRUD dei job Zoon")
public class SinergiaJobController {

    private final SinergiaJobUseCase zoonJobUseCase;
    private final SinergiaJobMapper zoonJobMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/")
    @Operation(summary = "Creazione ZoonJob", description = "Crea un job Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Jon creato con successo", content = @Content(schema = @Schema(implementation = SinergiaJobDTO.class))),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<SinergiaJobDTO> createZoonJob(@RequestBody SinergiaJobDTO zoonJobDTO, @PathVariable String entityId) {
        log.info("Creating Zoon Job with DTO: {}", zoonJobDTO);
        SinergiaJob zoonJob = zoonJobMapper.inputRequestObj2DomainObj(zoonJobDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaJobDTO createdZoonJob = zoonJobMapper.domainObj2InputRequestObj(
                zoonJobUseCase.create(zoonJob, new ObjectId(entityId), tenantId, currentUser)
        );

        return ResponseEntity.ok(createdZoonJob);
    }

    @GetMapping("/{entityId}/{id}")
    @Operation(summary = "Ricerca ZoonJob per ID", description = "Recupera un job Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Job trovato con successo", content = @Content(schema = @Schema(implementation = SinergiaJobDTO.class))),
            @ApiResponse(responseCode = "404", description = "Job non trovato", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<SinergiaJobDTO> findZoonJobById(@PathVariable String entityId, @PathVariable String id) {
        log.info("Finding Zoon Job with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaJob zoonJob = zoonJobUseCase.findById(new ObjectId(id), new ObjectId(entityId), tenantId);
        if (zoonJob == null) {
            return ResponseEntity.notFound().build();
        }
        SinergiaJobDTO zoonJobDTO = zoonJobMapper.domainObj2InputRequestObj(zoonJob);
        return ResponseEntity.ok(zoonJobDTO);
    }

    @DeleteMapping("/{entityId}/{id}")
    @Operation(summary = "Cancellazione ZoonJob", description = "Cancella un job Zoon identificato da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Job cancellato con successo"),
            @ApiResponse(responseCode = "404", description = "Job non trovato", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<Void> deleteZoonJob(@PathVariable String entityId, @PathVariable String id) {
        log.info("Deleting Zoon Job with ID: {}", id);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";
        String tenantId = securityUtils.getRealmNameFromToken();
        zoonJobUseCase.deleteById(new ObjectId(id), new ObjectId(entityId), tenantId, currentUser);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{entityId}/{id}")
    @Operation(summary = "Aggiornamento ZoonJob", description = "Aggiorna un job Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Job aggiornato con successo", content = @Content(schema = @Schema(implementation = SinergiaJobDTO.class))),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<SinergiaJobDTO> updateZoonJob(@RequestBody SinergiaJobDTO zoonJobDTO, @PathVariable String entityId, @PathVariable String id) {
        log.info("Updating Zoon Job with ID: {}", id);
        SinergiaJob zoonJob = zoonJobMapper.inputRequestObj2DomainObj(zoonJobDTO);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";
        String tenantId = securityUtils.getRealmNameFromToken();
        SinergiaJob updatedZoonJob = zoonJobUseCase.update(zoonJob, new ObjectId(entityId), tenantId, currentUser);
        SinergiaJobDTO updatedZoonJobDTO = zoonJobMapper.domainObj2InputRequestObj(updatedZoonJob);
        return ResponseEntity.ok(updatedZoonJobDTO);
    }

    @GetMapping("/")
    @Operation(summary = "Elenco di tutti i ZoonJob", description = "Recupera l'elenco di tutti i job Zoon")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Elenco dei job Zoon recuperato con successo", content = @Content(schema = @Schema(implementation = SinergiaJobDTO.class))),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<SinergiaJobResponseDTO>> findAllSinergiaJobs() {
        log.info("Retrieving all Zoon Jobs");
        String tenantId = securityUtils.getRealmNameFromToken();
        List<SinergiaJobResponseDTO> zoonJobList = zoonJobUseCase.findAll(tenantId);
        return ResponseEntity.ok(zoonJobList);
    }

}


