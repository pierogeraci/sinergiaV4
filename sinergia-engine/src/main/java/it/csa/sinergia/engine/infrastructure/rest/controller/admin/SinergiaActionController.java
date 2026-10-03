package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaActionUseCase;
import it.csa.sinergia.engine.application.mapper.SinergiaActionMapper;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaActionDTO;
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
@Tag(name = "ZoonAction Controller", description = "Gestione CRUD delle azioni Zoon")
public class SinergiaActionController {

    private final SinergiaActionUseCase zoonActionUseCase;
    private final SinergiaActionMapper zoonActionMapper;
    private final SecurityUtils securityUtils;

    @PostMapping("/{entityId}/action")
    @Operation(summary = "Creazione zoonAction a partire da una sinergiaEntity", description = "Crea un'azione Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Azione creata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaActionDTO> createZoonAction(@RequestBody SinergiaActionDTO zoonActionDTO,
                                                          @PathVariable ObjectId entityId) {
        log.info("Creating Zoon Action");
        SinergiaAction zoonAction = zoonActionMapper.inputRequestObj2DomainObj(zoonActionDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaAction saved = zoonActionUseCase.save(zoonAction, entityId, tenantId, currentUser);

        return ResponseEntity.ok(zoonActionMapper.domainObj2InputRequestObj(saved));
    }

    @GetMapping("/{entityId}/action/{id}")
    @Operation(summary = "Ricerca zoonAction per ID a partire da una sinergiaEntity", description = "Recupera un'azione Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Azione trovata con successo"),
            @ApiResponse(responseCode = "404", description = "Azione non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaActionDTO> findZoonActionById(@PathVariable ObjectId entityId,
                                                            @PathVariable ObjectId id) {
        log.info("Finding Zoon Action by ID");
        SinergiaAction zoonAction = zoonActionUseCase.findById(id, entityId, securityUtils.getRealmNameFromToken());
        return ResponseEntity.ok(zoonActionMapper.domainObj2InputRequestObj(zoonAction));
    }

    @PutMapping("/{entityId}/action")
    @Operation(summary = "Aggiornamento zoonAction a partire da una sinergiaEntity", description = "Aggiorna un'azione Zoon con i dati forniti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Azione aggiornata con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SinergiaActionDTO> updateZoonAction(@RequestBody SinergiaActionDTO zoonActionDTO,
                                                          @PathVariable ObjectId entityId) {
        log.info("Updating Zoon Action");
        SinergiaAction zoonAction = zoonActionMapper.inputRequestObj2DomainObj(zoonActionDTO);

        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();
        String tenantId = securityUtils.getRealmNameFromToken();

        SinergiaAction updated = zoonActionUseCase.update(zoonAction, entityId, tenantId, currentUser);

        return ResponseEntity.ok(zoonActionMapper.domainObj2InputRequestObj(updated));
    }

    @DeleteMapping("/{entityId}/action/{id}")
    @Operation(summary = "Cancellazione zoonAction a partire da una sinergiaEntity", description = "Cancella un'azione Zoon identificata da ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Azione cancellata con successo"),
            @ApiResponse(responseCode = "404", description = "Azione non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteZoonAction(@PathVariable ObjectId entityId, @PathVariable ObjectId id) {
        log.info("Deleting Zoon Action with ID: {}", id);
        String currentUser = securityUtils.getCurrentUserInfo().get("preferred_username").toString();

        String tenantId = securityUtils.getRealmNameFromToken();
        zoonActionUseCase.deleteById(id, entityId, tenantId, currentUser);
        return ResponseEntity.noContent().build();
    }


}
