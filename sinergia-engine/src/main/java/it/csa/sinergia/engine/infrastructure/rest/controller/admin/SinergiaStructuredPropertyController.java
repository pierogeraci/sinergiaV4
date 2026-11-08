package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaPropertyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaStructuredPropertyUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaPropertyMapper;
import it.csa.sinergia.engine.application.mapper.SinergiaStructuredPropertyMapper;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPropertyDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaStructuredPropertyDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/sinergiaentity")
@RequiredArgsConstructor
@Tag(name = "ZoonProperty Controller", description = "Gestione CRUD delle proprietà Zoon")
public class SinergiaStructuredPropertyController {

    private final SinergiaStructuredPropertyUseCase structuredPropertyUseCase;
    private final SinergiaStructuredPropertyMapper zoonStructuredPropertyMapper;
    private final SinergiaPropertyUseCase propertyUseCase;
    private final SinergiaPropertyMapper propertyMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/structuredproperty")
    @Operation(summary = "Creazione zoonStructuredProperty a partire da una sinergiaEntity", description = "Crea una proprietà strutturata Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà Strutturata creata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaStructuredPropertyDTO> createZoonStructuredProperty(@RequestBody SinergiaStructuredPropertyDTO zoonStructuredPropertyDTO, @PathVariable ObjectId entityId) {
        log.debug("Request to create ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaStructuredProperty zoonStructuredProperty = zoonStructuredPropertyMapper.inputRequestObj2DomainObj(zoonStructuredPropertyDTO);

        return ResponseEntity.ok(zoonStructuredPropertyMapper.domainObj2InputRequestObj(
                structuredPropertyUseCase.create(zoonStructuredProperty, entityId, tenantId, currentUser)
        ));
    }

    @GetMapping("/{entityId}/structuredproperty/{id}")
    @Operation(summary = "Recupera una zoonStructuredProperty per ID", description = "Recupera una proprietà strutturata Zoon utilizzando il suo ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà Strutturata recuperata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà Strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaStructuredPropertyDTO> getZoonStructuredProperty(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.debug("Request to get ZoonStructuredProperty");

        String tenantId = securityUtils.getRealmNameFromToken();

        return ResponseEntity.ok(zoonStructuredPropertyMapper.domainObj2InputRequestObj(
                structuredPropertyUseCase.findById(id, entityId, tenantId)
        ));
    }

    @PutMapping("/{entityId}/structuredproperty/{id}")
    @Operation(summary = "Aggiorna una zoonStructuredProperty esistente", description = "Aggiorna una proprietà strutturata Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà Strutturata aggiornata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "404", description = "Proprietà Strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaStructuredPropertyDTO> updateZoonStructuredProperty(@RequestBody SinergiaStructuredPropertyDTO zoonStructuredPropertyDTO, @PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.debug("Request to update ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaStructuredProperty zoonStructuredProperty = zoonStructuredPropertyMapper.inputRequestObj2DomainObj(zoonStructuredPropertyDTO);
        zoonStructuredProperty.setId(id);

        return ResponseEntity.ok(zoonStructuredPropertyMapper.domainObj2InputRequestObj(
                structuredPropertyUseCase.update(zoonStructuredProperty, entityId, tenantId, currentUser)
        ));
    }

    @DeleteMapping("/{entityId}/structuredproperty/{id}")
    @Operation(summary = "Elimina una zoonStructuredProperty per ID", description = "Elimina una proprietà strutturata Zoon utilizzando il suo ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà Strutturata eliminata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà Strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonStructuredProperty(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.debug("Request to delete ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        structuredPropertyUseCase.deleteById(id, entityId, tenantId, currentUser);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{entityId}/structuredproperty/{id}/assign")
    @Operation(summary = "Crea una sotto-proprietà", description = "Crea una nuova proprietà semplice all'interno della proprietà strutturata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sotto-proprietà creata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPropertyDTO> assignPropertyToStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId id, @RequestBody SinergiaPropertyDTO zoonPropertyDTO) {
        log.debug("Request to assign property to ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaProperty zoonProperty = propertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        SinergiaProperty subProperty = propertyUseCase.addSubProperty(zoonProperty, entityId, id, tenantId, currentUser);

        return ResponseEntity.ok(propertyMapper.domainObj2InputRequestObj(subProperty));
    }

    @PutMapping("/{entityId}/structuredproperty/{structuredId}/{propertyId}")
    @Operation(summary = "Modifica una sotto-proprietà", description = "Modifica di una proprietà semplice all'interno della proprietà strutturata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sotto-proprietà modificata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaPropertyDTO> updatePropertyInStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId structuredId, @PathVariable ObjectId propertyId, @RequestBody SinergiaPropertyDTO zoonPropertyDTO) {
        log.debug("Request to update property in ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaProperty zoonProperty = propertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        SinergiaProperty subProperty = propertyUseCase.updateSubProperty(zoonProperty, entityId, structuredId, tenantId, currentUser);

        return ResponseEntity.ok(propertyMapper.domainObj2InputRequestObj(subProperty));
    }

    @DeleteMapping("{entityId}/structuredproperty/{structuredId}/{propertyId}")
    @Operation(summary = "Elimina una sotto-proprietà", description = "Eliminazione di una proprietà semplice all'interno della proprietà strutturata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sotto-proprietà eliminata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaStructuredPropertyDTO> deletePropertyInStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId structuredId, @PathVariable ObjectId propertyId) {
        log.debug("Request to delete property in ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaStructuredProperty zoonStructuredProperty = propertyUseCase.removeSubProperty(propertyId, entityId, structuredId, tenantId, currentUser);
        return ResponseEntity.ok(zoonStructuredPropertyMapper.domainObj2InputRequestObj(zoonStructuredProperty));
    }
}
