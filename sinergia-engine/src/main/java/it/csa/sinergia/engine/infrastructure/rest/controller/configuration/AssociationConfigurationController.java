package it.csa.sinergia.engine.infrastructure.rest.controller.configuration;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.AssociationConfigurationUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.AssociationConfigurationDTO;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TYPE_NOT_NULL_ERROR_CODE;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/associationConfiguration")
@RequiredArgsConstructor
@Tag(name = "AssociationConfiguration Controller", description = "Lettura delle configurazioni della associazioni di tipo di dato")
public class AssociationConfigurationController {

    private final AssociationConfigurationUseCase associationConfigurationUseCase;



    @GetMapping("/")
    @Operation(summary = "Ricerca tutte le associazioni", description = "Recupera tuttte le configurazioni della associazioni di tipo di dato")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public List<AssociationConfigurationDTO> findAllAssociationConfiguration() {
        log.info("finding All Association Configuration");
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO
        return associationConfigurationUseCase.findAllAssociationConfiguration(tenantId);
    }

    @GetMapping("/{type}")
    @Operation(summary = "Ricerca le associazioni per type", description = "Recupera tuttte le configurazioni della associazioni di tipo di dato per Type")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public AssociationConfigurationDTO findAssociationConfigurationByType(@PathVariable String type) {
        log.info("finding Association Configuration By Type: {}", type);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO

        if (type == null) {
            throw new BusinessRuleViolationException("type cannot be null", TYPE_NOT_NULL_ERROR_CODE);
        }

        return associationConfigurationUseCase.findAssociationConfigurationByType(type,tenantId);
    }

}
