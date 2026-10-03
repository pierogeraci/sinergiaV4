package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.SinergiaAppServiceUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@Slf4j
@RestController
@RequestMapping("/client-admin/apps")
@RequiredArgsConstructor
@Tag(name = "Application Controller", description = "Gestione delle Applicazioni Zoon")
public class AppController {

    private final SinergiaAppServiceUseCase zoonAppServiceUseCase;

    @GetMapping(value = "/roles/")
    @Operation(summary = "Metodo che recupera l'elenco delle Definizioni di Ruoli", description = "Metodo che recupera l'elenco delle Definizioni di Ruoli")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recupero Ruolo con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> getRoles() {
        return zoonAppServiceUseCase.getRoles();
    }

    @GetMapping(value = "/entities/")
    @Operation(summary = "Metodo che recupera l'elenco delle Entità", description = "Metodo che recupera l'elenco delle Entità")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recupero Entità con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> getEntities() {
        return zoonAppServiceUseCase.getEntities();
    }

    @GetMapping(value = "/")
    @Operation(summary = "Retrieves the identified App", description = "Retrieves the identified App")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recupero App con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> getAppById(@Parameter(required = true) @RequestHeader() String id) {
        return zoonAppServiceUseCase.getAppById(id);
    }

    @PostMapping(value = "/")
    @Operation(summary = "Create an App", description = "Create an App")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Creazione App avvenuta con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> createApp(@Parameter(required = true) @RequestBody Object object) {
        return zoonAppServiceUseCase.createApp(object);
    }

    @PutMapping(value = "/")
    @Operation(summary = "Updates the identified App", description = "Updates the identified App")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Updates App avvenuta con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> updateApp(@Parameter(required = true) @RequestHeader() String id,
                                            @Parameter(required = true) @RequestBody Object object) {
        return zoonAppServiceUseCase.updateApp(object, id);
    }

    @DeleteMapping(value = "/")
    @Operation(summary = "Delete the identified App", description = "Delete the identified App")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Delete App avvenuta con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteApp(@Parameter(required = true) @RequestHeader() String id) {
        zoonAppServiceUseCase.deleteApp(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/search/paged/")
    @Operation(summary = "Retrieve all Apps", description = "Retrieve all Apps")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recupero Apps avvenuta con successo"),
            @ApiResponse(responseCode = "400", description = "Errore di validazione dei dati"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Object> getAllPagedAppByUserProfile(@Parameter(required = true) @RequestHeader() String limit,
                                                              @Parameter(required = true) @RequestHeader() String offset,
                                                              @Parameter(required = true) @RequestHeader() String orderBy,
                                                              @Parameter(required = true) @RequestHeader() String type,
                                                              @Parameter(required = true) @RequestHeader() String search) {
        return zoonAppServiceUseCase.getAllAppsPaged(limit, offset, orderBy, type, search);
    }

}


