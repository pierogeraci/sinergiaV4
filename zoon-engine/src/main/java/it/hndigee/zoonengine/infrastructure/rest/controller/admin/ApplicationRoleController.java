package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonApplicationRoleMapper;
import it.hndigee.zoonengine.domain.model.ZoonApplicationRole;
import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleResponseDTO;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonApplicationRoleDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/applicationrole")
@RequiredArgsConstructor
@Tag(name = "ApplicationRole Controller", description = "Gestione CRUD degli Application Role Zoon")
public class ApplicationRoleController {

    private final ZoonApplicationRoleUseCase applicationRoleUseCase;
    private final ZoonApplicationRoleMapper applicationRoleMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/")
    @Operation(summary = "Creazione Application Role", description = "Crea un Application Role con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Role creato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonApplicationRoleDTO> createApplicationRole(@RequestBody ZoonApplicationRoleDTO applicationRoleDTO) {
        log.info("Creating Application Role with DTO: {}", applicationRoleDTO);
        ZoonApplicationRole applicationRole = applicationRoleMapper.inputRequestObj2DomainObj(applicationRoleDTO);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonApplicationRoleDTO createdApplicationRoleDTO = applicationRoleMapper.domainObj2InputRequestObj(
                applicationRoleUseCase.create(applicationRole, tenantId, currentUser)
        );
        return ResponseEntity.ok(createdApplicationRoleDTO);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recupero Application Role", description = "Recupera un Application Role con l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Role recuperato con successo"),
            @ApiResponse(responseCode = "404", description = "Application Role non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonApplicationRoleDTO> getApplicationRole(@PathVariable ObjectId id) {
        log.info("Retrieving Application Role with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonApplicationRoleDTO applicationRoleDTO = applicationRoleMapper.domainObj2InputRequestObj(
                applicationRoleUseCase.findById(id, tenantId));
        return ResponseEntity.ok(applicationRoleDTO);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Aggiornamento Application Role", description = "Aggiorna un Application Role con l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Role aggiornato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "404", description = "Application Role non trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonApplicationRoleDTO> updateApplicationRole(@PathVariable ObjectId id, @RequestBody ZoonApplicationRoleDTO applicationRoleDTO) {
        log.info("Updating Application Role with ID: {} and DTO: {}", id, applicationRoleDTO);
        ZoonApplicationRole applicationRole = applicationRoleMapper.inputRequestObj2DomainObj(applicationRoleDTO);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();
        ZoonApplicationRoleDTO updatedApplicationRoleDTO = applicationRoleMapper.domainObj2InputRequestObj(
                applicationRoleUseCase.update(applicationRole, tenantId, currentUser));
        return ResponseEntity.ok(updatedApplicationRoleDTO);
    }


    @DeleteMapping("/{id}")
    @Operation(summary = "Cancellazione Application Role", description = "Cancella un Application Role con l'ID fornito")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Role cancellato con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteApplicationRole(@PathVariable ObjectId id) {
        log.info("Deleting Application Role with ID: {}", id);
        String tenantId = securityUtils.getRealmNameFromToken();
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        applicationRoleUseCase.deleteById(id, tenantId, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/search")
    @Operation(summary = "Ricerca Application Role", description = "Cerca Application Roles in base ai criteri specificati")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Roles trovati con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SearchResults<ZoonApplicationRoleDTO>> searchApplicationRoles(@RequestBody SearchCriteria criteria) {
        log.info("Searching Application Roles with criteria: {}", criteria);
        String tenantId = securityUtils.getRealmNameFromToken();

        SearchResults<ZoonApplicationRole> searchResults = applicationRoleUseCase.search(criteria, tenantId);
        SearchResults<ZoonApplicationRoleDTO> searchResultsDTO = new SearchResults<>();
        searchResultsDTO.setTotalElements(searchResults.getTotalElements());
        searchResultsDTO.setTotalPages(searchResults.getTotalPages());
        searchResultsDTO.setPageNumber(searchResults.getPageNumber());
        searchResultsDTO.setPageSize(searchResults.getPageSize());
        searchResultsDTO.setItems(
                searchResults.getItems().stream()
                        .map(applicationRoleMapper::domainObj2InputRequestObj)
                        .toList()
        );

        return ResponseEntity.ok(searchResultsDTO);
    }

    @GetMapping("/")
    @Operation(summary = "Recupero tutti gli Application Role", description = "Recupera tutti gli Application Role")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Application Roles recuperati con successo"),
            @ApiResponse(responseCode = "404", description = "Nessun Application Role trovato"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<ZoonApplicationRoleResponseDTO>> findApplicationRoles() {
        log.info("Retrieving all Application Roles");
        String tenantId = securityUtils.getRealmNameFromToken();

        List<ZoonApplicationRoleResponseDTO> applicationRoles = applicationRoleUseCase.findAll(tenantId);

        return ResponseEntity.ok(applicationRoles);
    }

}
