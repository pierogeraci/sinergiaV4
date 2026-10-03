package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaEntityMapper;
import it.csa.sinergia.engine.domain.service.SinergiaEntitySyncService;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.SinergiaEntitySyncStatusDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ID_NULL_DELETING_ZOON_ENTITY_ERROR_CODE;

@Slf4j
@RestController
@RequestMapping("/api/zoonentity")
@RequiredArgsConstructor
@Tag(name = "ZoonEntity Controller", description = "Gestione CRUD delle entità Zoon")
public class SinergiaEntityController {

    private final SinergiaEntityUseCase zoonEntityUseCase;
    private final SinergiaEntityMapper zoonEntityMapper;
    private final SecurityUtils securityUtils;
    private final SinergiaEntitySyncService zoonEntitySyncService;

    @PostMapping("/")
    @Operation(summary = "Creazione zoonEntity", description = "Crea un'entità Zoon con i dati forniti")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità creata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> createZoonEntity(@RequestBody SinergiaEntityDTO zoonEntityDTO) {
        log.info("Creating Zoon Entity with DTO: {}", zoonEntityDTO);
        SinergiaEntity zoonEntity = zoonEntityMapper.inputRequestObj2DomainObj(zoonEntityDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntityDTO createdZoonEntity = zoonEntityMapper.domainObj2InputRequestObj(zoonEntityUseCase.create(zoonEntity, tenantId, currentUser));
        return ResponseEntity.ok(createdZoonEntity);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ricerca zoonEntity per ID", description = "Recupera un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> findZoonEntityById(@PathVariable ObjectId id) {
        log.info("Finding Zoon Entity by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntityDTO updatedZoonEntityDTO = zoonEntityMapper.domainObj2InputRequestObj(zoonEntityUseCase.findById(id, tenantId));
        return ResponseEntity.ok(updatedZoonEntityDTO);
    }

    @GetMapping("/{id}/sync-status")
    @Operation(summary = "Recupera lo stato di sincronizzazione dell'entità")
    public ResponseEntity<SinergiaEntitySyncStatusDTO> getEntitySyncStatus(@PathVariable ObjectId id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        // Verifica che l'ID appartenga a una versione attuale e accessibile.
        SinergiaEntity entity = zoonEntityUseCase.findById(id, tenantId);
        return ResponseEntity.ok(zoonEntitySyncService.getStatus(id, entity.getEntityName(), tenantId));
    }

    @PutMapping("/{id}/sync/retry")
    @Operation(summary = "Riprova la sincronizzazione fallita dell'entità")
    public ResponseEntity<SinergiaEntitySyncStatusDTO> retryEntitySync(@PathVariable ObjectId id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        // Il retry accetta solo l'ID della versione corrente e non riscrive l'entità.
        SinergiaEntity entity = zoonEntityUseCase.findById(id, tenantId);
        return ResponseEntity.ok(zoonEntitySyncService.retry(
                id, entity.getEntityName(), tenantId, currentUser));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Aggiornamento zoonEntity", description = "Aggiorna un'entità Zoon con i dati forniti")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità aggiornata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> updateZoonEntity(@PathVariable ObjectId id, @RequestBody SinergiaEntityDTO zoonEntityDTO) {
        log.info("Updating Zoon Entity with DTO: {}", zoonEntityDTO);
        SinergiaEntity zoonEntity = zoonEntityMapper.inputRequestObj2DomainObj(zoonEntityDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntityDTO updatedZoonEntityDTO = zoonEntityMapper.domainObj2InputRequestObj(zoonEntityUseCase.update(zoonEntity, tenantId, currentUser));
        return ResponseEntity.ok(updatedZoonEntityDTO);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancellazione zoonEntity", description = "Cancella un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità cancellata con successo"), @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<Void> deleteZoonEntity(@PathVariable ObjectId id) {
        log.info("Deleting Zoon Entity with ID: {}", id);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        if (id == null) {
            throw new BusinessRuleViolationException("ID cannot be null", BUSINESS_RULE_VIOLATION_ID_NULL_DELETING_ZOON_ENTITY_ERROR_CODE);
        }

        zoonEntityUseCase.deleteById(id, tenantId, currentUser);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/search")
    @Operation(summary = "Recupero tutte le zoonEntity filtrate e paginate", description = "Recupera tutte le entità Zoon con filtri e paginazione")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SearchResults<SinergiaEntityDTO>> searchZoonEntities(@RequestBody SearchCriteria criteria) {
        String tenantId = securityUtils.getRealmNameFromToken();
        SearchResults<SinergiaEntity> searchResults = zoonEntityUseCase.search(criteria, tenantId);

        SearchResults<SinergiaEntityDTO> searchResultsDTO = new SearchResults<>();
        searchResultsDTO.setPageNumber(searchResults.getPageNumber());
        searchResultsDTO.setPageSize(searchResults.getPageSize());
        searchResultsDTO.setTotalElements(searchResults.getTotalElements());
        searchResultsDTO.setTotalPages(searchResults.getTotalPages());
        searchResultsDTO.setItems(searchResults.getItems().stream().map(zoonEntityMapper::domainObj2InputRequestObj).toList());

        return ResponseEntity.ok(searchResultsDTO);
    }

    @GetMapping("/")
    @Operation(summary = "Recupero tutte le zoonEntity", description = "Recupera tutte le entità Zoon")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> findAllZoonEntities(@RequestParam(name = "deliveryStatus", required = false) int[] status) {
        log.info("Finding all Zoon Entities");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> zoonEntities = zoonEntityUseCase.findAllByStatus(status, tenantId);
        zoonEntitySyncService.attachStatuses(zoonEntities, tenantId);

        return ResponseEntity.ok(zoonEntities);
    }

    @GetMapping("/{id}/")
    @Operation(summary = "Recupero tutte le zoonEntity da ID", description = "Recupera tutte le entità Zoon escludendo ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> findAllZoonEntitiesById(@PathVariable ObjectId id, @RequestParam(name = "deliveryStatus", required = false) int[] status) {
        log.info("Finding all Zoon Entities by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> zoonEntities = zoonEntityUseCase.findAllByStatus(status, tenantId).stream().filter(entity -> !entity.getId().equals(id.toHexString())).toList();

        return ResponseEntity.ok(zoonEntities);
    }

    @GetMapping("/{id}/components")
    @Operation(summary = "Recupero i componenti di un'entità Zoon", description = "Recupera i componenti associati a un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Componenti trovati con successo", content = @Content(schema = @Schema(implementation = ComponentDTO.class))), @ApiResponse(responseCode = "404", description = "Nessun componente trovato per l'entità Zoon", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<ComponentDTO>> getComponentsByEntityId(@PathVariable ObjectId id) {
        log.info("Retrieving components for Zoon Entity with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ComponentDTO> components = zoonEntityUseCase.getComponentsByEntityId(id, tenantId);

        return ResponseEntity.ok(components);
    }

    @GetMapping("/contents")
    @Operation(summary = "Recupero tutte le zoonEntity di tipo zoonDoc", description = "Recupera tutte le entità Zoon di tipo zoonDoc")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityResponseDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> getContents() {
        log.info("Retrieving all Zoon Entities of type zoonDoc");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> contents = zoonEntityUseCase.getContents(tenantId);

        // FIX (Piero Geraci): un elenco vuoto non è una violazione di regola di business.
        // In precedenza veniva lanciata BusinessRuleViolationException (HTTP 409
        // NO_CONTENTS_FOUND_ERROR_CODE) quando non esistevano contenuti, causando un
        // errore in UI su database vuoto. Come da Linee Guida di Sviluppo ("restituisce
        // dati sotto forma di oggetti, collezioni (anche vuote) o Optional") ora si
        // restituisce HTTP 200 con lista vuota.
        return ResponseEntity.ok(contents);
    }

    @PutMapping({"/{id}/deliverystatus/{devStatus}"})
    @Operation(summary = "Aggiorna lo stato di un'entità Zoon", description = "Aggiorna lo stato di un'entità Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stato aggiornato con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<SinergiaEntityDTO> updateZoonEntityStatus(@PathVariable ObjectId id, @PathVariable("devStatus") int status) {
        log.info("Updating Zoon Entity status for ID: {} to status: {}", id, status);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntity updatedZoonEntity = zoonEntityUseCase.updateStatus(id, status, tenantId, currentUser);
        SinergiaEntityDTO updatedZoonEntityDTO = zoonEntityMapper.domainObj2InputRequestObj(updatedZoonEntity);
        return ResponseEntity.ok(updatedZoonEntityDTO);
    }

    @GetMapping("/{id}/components/multiple")
    @Operation(summary = "Recupero i componenti con molteplicità maggiore di uno di un'entità Zoon", description = "Recupera i componenti con molteplicità maggiore di uno associati a un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Componenti trovati con successo", content = @Content(schema = @Schema(implementation = ComponentDTO.class))), @ApiResponse(responseCode = "404", description = "Nessun componente trovato per l'entità Zoon", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<ComponentDTO>> getComponentsMultipleByEntityId(@PathVariable ObjectId id) {
        log.info("Retrieving components for Zoon Entity with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ComponentDTO> components = zoonEntityUseCase.getComponentsMultipleByEntityId(id, tenantId);

        return ResponseEntity.ok(components);
    }


}
