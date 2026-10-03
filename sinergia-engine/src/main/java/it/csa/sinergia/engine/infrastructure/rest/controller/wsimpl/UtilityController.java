package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.UtilityUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.LocalizationsDescriptor;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.OthersToDoChartDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@RestController
@RequestMapping("/ws-impl")
@Tag(name = "UtilityController", description = "API utilitarie generali")
@RequiredArgsConstructor
public class UtilityController {

    private final UtilityUseCase utilityUseCase;

    @GetMapping(value = "/workflow/image/{itemId}", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Immagine workflow", description = "Restituisce l'immagine del workflow dato il itemId")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Immagine restituita con successo", content = @Content),
            @ApiResponse(responseCode = "409", description = "Errore di sistema", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public ResponseEntity<byte[]> getWorkflowImage(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @PathVariable String itemId,
            @RequestParam String collectionName) {
        return ResponseEntity.ok(utilityUseCase.getWorkflowImage(itemId, tenantId, collectionName));
    }

    @GetMapping("/translations")
    @Operation(summary = "Recupera tutte le traduzioni", description = "Restituisce tutte le traduzioni del sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Traduzioni restituite con successo", content = @Content(schema = @Schema(implementation = LocalizationsDescriptor.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante il recupero", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public LocalizationsDescriptor getAllTranslations(@RequestHeader(X_TENANT_ID) String tenantId) {
        return utilityUseCase.getAllTranslations(tenantId);
    }

    @GetMapping("/othersToDoChart")
    @Operation(summary = "ToDo chart", description = "Restituisce la lista di attività ToDo degli altri")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lista restituita con successo", content = @Content(schema = @Schema(implementation = OthersToDoChartDTO.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante l'elaborazione", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<OthersToDoChartDTO> getOthersToDoChart(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return utilityUseCase.getOthersToDoChart(tenantId, currentUserInfo);
    }

    @GetMapping("/myActionToDoChart")
    @Operation(summary = "ToDo chart personale", description = "Restituisce la lista di attività ToDo del profilo corrente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lista restituita con successo", content = @Content(schema = @Schema(implementation = OthersToDoChartDTO.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante l'elaborazione", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<OthersToDoChartDTO> getMyActionToDoChart(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return utilityUseCase.getMyActionToDoChart(tenantId, currentUserInfo);
    }

}
