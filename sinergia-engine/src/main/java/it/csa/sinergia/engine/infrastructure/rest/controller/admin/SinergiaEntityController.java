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
import it.csa.sinergia.engine.domain.service.WorkflowConfigurationIntegrity;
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

import it.csa.sinergia.engine.application.inputport.EntityInstancesUseCase;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ENTITY_HAS_INSTANCES_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ID_NULL_DELETING_ZOON_ENTITY_ERROR_CODE;

@Slf4j
@RestController
@RequestMapping("/api/sinergiaentity")
@RequiredArgsConstructor
@Tag(name = "SinergiaEntity Controller", description = "Gestione CRUD delle entità Zoon")
public class SinergiaEntityController {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final EntityInstancesUseCase entityInstancesUseCase;
    private final SinergiaEntityMapper sinergiaEntityMapper;
    private final it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper sinergiaPropertyMapper;
    private final SecurityUtils securityUtils;
    private final SinergiaEntitySyncService sinergiaEntitySyncService;

    @PostMapping("/")
    @Operation(summary = "Creazione sinergiaEntity", description = "Crea un'entità Zoon con i dati forniti")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità creata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> createSinergiaEntity(@RequestBody SinergiaEntityDTO sinergiaEntityDTO) {
        log.info("Creating Zoon Entity with DTO: {}", sinergiaEntityDTO);
        SinergiaEntity sinergiaEntity = sinergiaEntityMapper.inputRequestObj2DomainObj(sinergiaEntityDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntityDTO createdSinergiaEntity = sinergiaEntityMapper.domainObj2InputRequestObj(sinergiaEntityUseCase.create(sinergiaEntity, tenantId, currentUser));
        return ResponseEntity.ok(createdSinergiaEntity);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ricerca sinergiaEntity per ID", description = "Recupera un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> findSinergiaEntityById(@PathVariable ObjectId id) {
        log.info("Finding Zoon Entity by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        it.csa.sinergia.engine.domain.model.SinergiaEntity found = sinergiaEntityUseCase.findById(id, tenantId);
        SinergiaEntityDTO updatedSinergiaEntityDTO = sinergiaEntityMapper.domainObj2InputRequestObj(found);
        // Campi di audit virtuali: solo in lettura per la configurazione, mai persistiti.
        it.csa.sinergia.engine.domain.utils.SystemProperties.forEntity(found).forEach(p ->
                updatedSinergiaEntityDTO.getProperties().add(sinergiaPropertyMapper.domainObj2InputRequestObj(p)));
        return ResponseEntity.ok(updatedSinergiaEntityDTO);
    }

    @GetMapping("/{id}/sync-status")
    @Operation(summary = "Recupera lo stato di sincronizzazione dell'entità")
    public ResponseEntity<SinergiaEntitySyncStatusDTO> getEntitySyncStatus(@PathVariable ObjectId id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        // Verifica che l'ID appartenga a una versione attuale e accessibile.
        SinergiaEntity entity = sinergiaEntityUseCase.findById(id, tenantId);
        return ResponseEntity.ok(sinergiaEntitySyncService.getStatus(id, entity.getEntityName(), tenantId));
    }

    @PutMapping("/{id}/sync/retry")
    @Operation(summary = "Riprova la sincronizzazione fallita dell'entità")
    public ResponseEntity<SinergiaEntitySyncStatusDTO> retryEntitySync(@PathVariable ObjectId id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        // Il retry accetta solo l'ID della versione corrente e non riscrive l'entità.
        SinergiaEntity entity = sinergiaEntityUseCase.findById(id, tenantId);
        return ResponseEntity.ok(sinergiaEntitySyncService.retry(
                id, entity.getEntityName(), tenantId, currentUser));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Aggiornamento sinergiaEntity", description = "Aggiorna un'entità Zoon con i dati forniti")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità aggiornata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SinergiaEntityDTO> updateSinergiaEntity(@PathVariable ObjectId id, @RequestBody SinergiaEntityDTO sinergiaEntityDTO) {
        log.info("Updating Zoon Entity with DTO: {}", sinergiaEntityDTO);
        SinergiaEntity sinergiaEntity = sinergiaEntityMapper.inputRequestObj2DomainObj(sinergiaEntityDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntity persisted = sinergiaEntityUseCase.findById(id, tenantId);
        WorkflowConfigurationIntegrity.requireUnchanged(persisted.getWorkflows(), sinergiaEntity.getWorkflows());
        sinergiaEntity.setId(id);
        sinergiaEntity.setWorkflows(persisted.getWorkflows());
        SinergiaEntityDTO updatedSinergiaEntityDTO = sinergiaEntityMapper.domainObj2InputRequestObj(sinergiaEntityUseCase.update(sinergiaEntity, tenantId, currentUser));
        return ResponseEntity.ok(updatedSinergiaEntityDTO);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancellazione sinergiaEntity", description = "Cancella un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità cancellata con successo"), @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<Void> deleteSinergiaEntity(@PathVariable ObjectId id,
            @RequestParam(defaultValue = "false") boolean deleteInstances) {
        log.info("Deleting Zoon Entity with ID: {}", id);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        if (id == null) {
            throw new BusinessRuleViolationException("ID cannot be null", BUSINESS_RULE_VIOLATION_ID_NULL_DELETING_ZOON_ENTITY_ERROR_CODE);
        }

        // Con istanze presenti l'eliminazione richiede la conferma esplicita della cascata.
        if (entityInstancesUseCase.countInstances(id, tenantId) > 0) {
            if (!deleteInstances) {
                throw new BusinessRuleViolationException("Entity " + id + " still has instances; confirm cascade deletion",
                        BUSINESS_RULE_VIOLATION_ENTITY_HAS_INSTANCES_ERROR_CODE);
            }
            entityInstancesUseCase.deleteInstances(id, tenantId, currentUser);
        }
        sinergiaEntityUseCase.deleteById(id, tenantId, currentUser);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/instances/count")
    @Operation(summary = "Numero di istanze di una sinergiaEntity", description = "Conta le istanze dell'entità e delle sue entità figlie, senza filtri autorizzativi")
    public ResponseEntity<Long> countSinergiaEntityInstances(@PathVariable ObjectId id) {
        String tenantId = securityUtils.getRealmNameFromToken();
        return ResponseEntity.ok(entityInstancesUseCase.countInstances(id, tenantId));
    }

    @PostMapping("/search")
    @Operation(summary = "Recupero tutte le sinergiaEntity filtrate e paginate", description = "Recupera tutte le entità Zoon con filtri e paginazione")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<SearchResults<SinergiaEntityDTO>> searchZoonEntities(@RequestBody SearchCriteria criteria) {
        String tenantId = securityUtils.getRealmNameFromToken();
        SearchResults<SinergiaEntity> searchResults = sinergiaEntityUseCase.search(criteria, tenantId);

        SearchResults<SinergiaEntityDTO> searchResultsDTO = new SearchResults<>();
        searchResultsDTO.setPageNumber(searchResults.getPageNumber());
        searchResultsDTO.setPageSize(searchResults.getPageSize());
        searchResultsDTO.setTotalElements(searchResults.getTotalElements());
        searchResultsDTO.setTotalPages(searchResults.getTotalPages());
        searchResultsDTO.setItems(searchResults.getItems().stream().map(sinergiaEntityMapper::domainObj2InputRequestObj).toList());

        return ResponseEntity.ok(searchResultsDTO);
    }

    @GetMapping("/")
    @Operation(summary = "Recupero tutte le sinergiaEntity", description = "Recupera tutte le entità Zoon")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> findAllZoonEntities(@RequestParam(name = "deliveryStatus", required = false) int[] status) {
        log.info("Finding all Zoon Entities");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> zoonEntities = sinergiaEntityUseCase.findAllByStatus(status, tenantId);
        sinergiaEntitySyncService.attachStatuses(zoonEntities, tenantId);

        return ResponseEntity.ok(zoonEntities);
    }

    @GetMapping("/{id}/")
    @Operation(summary = "Recupero tutte le sinergiaEntity da ID", description = "Recupera tutte le entità Zoon escludendo ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> findAllZoonEntitiesById(@PathVariable ObjectId id, @RequestParam(name = "deliveryStatus", required = false) int[] status) {
        log.info("Finding all Zoon Entities by ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> zoonEntities = sinergiaEntityUseCase.findAllByStatus(status, tenantId).stream().filter(entity -> !entity.getId().equals(id.toHexString())).toList();

        return ResponseEntity.ok(zoonEntities);
    }

    @GetMapping("/{id}/components")
    @Operation(summary = "Recupero i componenti di un'entità Zoon", description = "Recupera i componenti associati a un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Componenti trovati con successo", content = @Content(schema = @Schema(implementation = ComponentDTO.class))), @ApiResponse(responseCode = "404", description = "Nessun componente trovato per l'entità Zoon", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<ComponentDTO>> getComponentsByEntityId(@PathVariable ObjectId id,
            @RequestParam(name = "includeSystem", defaultValue = "false") boolean includeSystem,
            @RequestParam(name = "includeTableSystem", defaultValue = "false") boolean includeTableSystem) {
        log.info("Retrieving components for Zoon Entity with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ComponentDTO> components = sinergiaEntityUseCase.getComponentsByEntityId(id, tenantId);
        if (includeSystem) {
            // L'editor layout mantiene il catalogo storico. I permessi richiedono
            // esplicitamente anche i campi virtuali utilizzabili solo nelle tabelle.
            String entityHex = components.isEmpty() ? id.toHexString() : components.get(0).getEntityId();
            it.csa.sinergia.engine.domain.model.SinergiaEntity entity = sinergiaEntityUseCase.findById(id, tenantId);
            var systemProperties = includeTableSystem
                    ? it.csa.sinergia.engine.domain.utils.SystemProperties.forEntity(entity)
                    : it.csa.sinergia.engine.domain.utils.SystemProperties.forForm(entity);
            systemProperties.forEach(p -> {
                ComponentDTO c = new ComponentDTO();
                c.setId(p.getId().toHexString());
                c.setEntityId(entityHex);
                c.setName(p.getPropertyName());
                c.setEnLabel(p.getLabel().getEn());
                c.setContent(false);
                c.setProperties(true);
                c.setStructuredProperties(false);
                c.setSystemProperty(true);
                components.add(c);
            });
            components.sort(java.util.Comparator.comparing(ComponentDTO::getName, java.util.Comparator.nullsLast(String::compareTo)));
        }

        return ResponseEntity.ok(components);
    }

    @GetMapping("/contents")
    @Operation(summary = "Recupero tutte le sinergiaEntity di tipo sinergiaDoc", description = "Recupera tutte le entità Zoon di tipo sinergiaDoc")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Entità trovate con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityResponseDTO.class))), @ApiResponse(responseCode = "404", description = "Nessuna entità trovata", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<SinergiaEntityResponseDTO>> getContents() {
        log.info("Retrieving all Zoon Entities of type sinergiaDoc");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<SinergiaEntityResponseDTO> contents = sinergiaEntityUseCase.getContents(tenantId);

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
    public ResponseEntity<SinergiaEntityDTO> updateSinergiaEntityStatus(@PathVariable ObjectId id, @PathVariable("devStatus") int status) {
        log.info("Updating Zoon Entity status for ID: {} to status: {}", id, status);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.updateStatus(id, status, tenantId, currentUser);
        SinergiaEntityDTO updatedSinergiaEntityDTO = sinergiaEntityMapper.domainObj2InputRequestObj(updatedSinergiaEntity);
        return ResponseEntity.ok(updatedSinergiaEntityDTO);
    }

    @GetMapping("/{id}/components/multiple")
    @Operation(summary = "Recupero i componenti con molteplicità maggiore di uno di un'entità Zoon", description = "Recupera i componenti con molteplicità maggiore di uno associati a un'entità Zoon identificata da ID")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Componenti trovati con successo", content = @Content(schema = @Schema(implementation = ComponentDTO.class))), @ApiResponse(responseCode = "404", description = "Nessun componente trovato per l'entità Zoon", content = @Content), @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)})
    public ResponseEntity<List<ComponentDTO>> getComponentsMultipleByEntityId(@PathVariable ObjectId id) {
        log.info("Retrieving components for Zoon Entity with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();
        List<ComponentDTO> components = sinergiaEntityUseCase.getComponentsMultipleByEntityId(id, tenantId);

        return ResponseEntity.ok(components);
    }


}
