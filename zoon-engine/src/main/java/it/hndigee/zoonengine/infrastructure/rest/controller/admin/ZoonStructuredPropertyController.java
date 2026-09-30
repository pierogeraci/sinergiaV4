package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoonengine.application.inputport.ZoonPropertyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonStructuredPropertyUseCase;
import it.hndigee.zoonengine.application.mapper.ZoonPropertyMapper;
import it.hndigee.zoonengine.application.mapper.ZoonStructuredPropertyMapper;
import it.hndigee.zoonengine.domain.model.ZoonProperty;
import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonPropertyDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonStructuredPropertyDTO;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/zoonentity")
@RequiredArgsConstructor
@Tag(name = "ZoonProperty Controller", description = "Gestione CRUD delle proprietà Zoon")
public class ZoonStructuredPropertyController {

    private final ZoonStructuredPropertyUseCase structuredPropertyUseCase;
    private final ZoonStructuredPropertyMapper zoonStructuredPropertyMapper;
    private final ZoonPropertyUseCase propertyUseCase;
    private final ZoonPropertyMapper propertyMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/structuredproperty")
    @Operation(summary = "Creazione zoonStructuredProperty a partire da una zoonEntity", description = "Crea una proprietà strutturata Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Proprietà Strutturata creata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonStructuredPropertyDTO> createZoonStructuredProperty(@RequestBody ZoonStructuredPropertyDTO zoonStructuredPropertyDTO, @PathVariable ObjectId entityId) {
        log.debug("Request to create ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonStructuredProperty zoonStructuredProperty = zoonStructuredPropertyMapper.inputRequestObj2DomainObj(zoonStructuredPropertyDTO);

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
    public ResponseEntity<ZoonStructuredPropertyDTO> getZoonStructuredProperty(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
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
    public ResponseEntity<ZoonStructuredPropertyDTO> updateZoonStructuredProperty(@RequestBody ZoonStructuredPropertyDTO zoonStructuredPropertyDTO, @PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.debug("Request to update ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonStructuredProperty zoonStructuredProperty = zoonStructuredPropertyMapper.inputRequestObj2DomainObj(zoonStructuredPropertyDTO);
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
    public ResponseEntity<ZoonPropertyDTO> assignPropertyToStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId id, @RequestBody ZoonPropertyDTO zoonPropertyDTO) {
        log.debug("Request to assign property to ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonProperty zoonProperty = propertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        ZoonProperty subProperty = propertyUseCase.addSubProperty(zoonProperty, entityId, id, tenantId, currentUser);

        return ResponseEntity.ok(propertyMapper.domainObj2InputRequestObj(subProperty));
    }

    @PutMapping("/{entityId}/structuredproperty/{structuredId}/{propertyId}")
    @Operation(summary = "Modifica una sotto-proprietà", description = "Modifica di una proprietà semplice all'interno della proprietà strutturata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sotto-proprietà modificata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonPropertyDTO> updatePropertyInStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId structuredId, @PathVariable ObjectId propertyId, @RequestBody ZoonPropertyDTO zoonPropertyDTO) {
        log.debug("Request to update property in ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonProperty zoonProperty = propertyMapper.inputRequestObj2DomainObj(zoonPropertyDTO);
        ZoonProperty subProperty = propertyUseCase.updateSubProperty(zoonProperty, entityId, structuredId, tenantId, currentUser);

        return ResponseEntity.ok(propertyMapper.domainObj2InputRequestObj(subProperty));
    }

    @DeleteMapping("{entityId}/structuredproperty/{structuredId}/{propertyId}")
    @Operation(summary = "Elimina una sotto-proprietà", description = "Eliminazione di una proprietà semplice all'interno della proprietà strutturata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sotto-proprietà eliminata con successo"),
            @ApiResponse(responseCode = "404", description = "Proprietà strutturata non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<ZoonStructuredPropertyDTO> deletePropertyInStructured(@PathVariable ObjectId entityId, @PathVariable ObjectId structuredId, @PathVariable ObjectId propertyId) {
        log.debug("Request to delete property in ZoonStructuredProperty");

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        ZoonStructuredProperty zoonStructuredProperty = propertyUseCase.removeSubProperty(propertyId, entityId, structuredId, tenantId, currentUser);
        return ResponseEntity.ok(zoonStructuredPropertyMapper.domainObj2InputRequestObj(zoonStructuredProperty));
    }
}
