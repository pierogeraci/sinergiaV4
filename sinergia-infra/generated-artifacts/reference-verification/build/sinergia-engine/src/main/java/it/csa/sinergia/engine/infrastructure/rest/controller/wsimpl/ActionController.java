package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.ActionUseCase;
import it.csa.sinergia.engine.application.mapper.ItemDTO2ItemMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.RuleBean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.commons.compiler.CompileException;
import org.codehaus.commons.nullanalysis.NotNull;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl")
@Tag(name = "Action Controller", description = "Gestione delle Action e delle relative operazioni")
@RequiredArgsConstructor
public class ActionController {

    private final ActionUseCase actionUseCase;
    private final ItemDTO2ItemMapper itemDTO2ItemMapper;

    @PostMapping("/rules")
    @Operation(summary = "Esegui regola", description = "Esegue una regola generica")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Regola eseguita con successo", content = @Content),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object executeRule(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestBody @NotNull RuleBean ruleBean) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        return actionUseCase.executeRule(ruleBean, tenantId);
    }

    @PostMapping("/item/execute/action")
    @Operation(summary = "Esegui azione su singolo item", description = "Esegue un'azione su un singolo item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Azione eseguita", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object executeSingleAction(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String actionName,
            @RequestParam String containerId,
            @RequestParam(required = false, defaultValue = "") String processId,
            @RequestBody ItemDTO itemDTO) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        Item item = itemDTO2ItemMapper.inputRequestObj2DomainObj(itemDTO);
        item.setContexVariable(tenantId, containerId, processId, currentUserInfo);
        return actionUseCase.executeSingleAction(actionName, item);
    }

    @GetMapping("/item/actions")
    @Operation(summary = "Azioni disponibili", description = "Restituisce la lista delle azioni per un'entità")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Azioni ottenute", content = @Content(schema = @Schema(implementation = List.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<LinkedHashMap<String, Object>> getEntityActions(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String entityType) {
        return actionUseCase.getEntityActions(entityType, tenantId);
    }

    @PostMapping("/item/actions/execute")
    @Operation(summary = "Esegui azione su entità", description = "Esegue un'azione su una specifica entità")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Azione eseguita", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object executeEntityAction(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String actionName,
            @RequestParam String entityType,
            @RequestBody LinkedHashMap<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        return actionUseCase.executeEntityAction(actionName, entityType, parameters, tenantId);
    }


    @PostMapping("/item/execute/action/multi")
    @Operation(summary = "Esegui azione multipla", description = "Esegue un'azione su più item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Azione multipla eseguita", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object executeMultiAction(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String actionName,
            @RequestParam String collectionName,
            @RequestBody LinkedHashMap<String, Object> objectDTO) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        // Come per l'azione singola, l'autorizzazione va valutata sull'utente che chiama:
        // l'identità salvata sul documento è quella dell'ultimo che lo ha modificato.
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        Object rawIds = objectDTO != null ? objectDTO.get("itemIdList") : null;
        List<String> itemIdList = new java.util.ArrayList<>();
        if (rawIds instanceof List<?>) {
            for (Object id : (List<?>) rawIds) {
                itemIdList.add(id != null ? id.toString() : null);
            }
        }
        return actionUseCase.executeMultiAction(actionName, itemIdList, tenantId, collectionName, currentUserInfo);
    }


}
