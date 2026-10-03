package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.TagAndFavoriteUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl/tag")
@RequiredArgsConstructor
@Tag(name = "Tag Controller", description = "Tag management API")
public class TagAndFavoriteController {

    private final TagAndFavoriteUseCase tagAndFavoriteUseCase;
    private final SecurityUtils securityUtils;

    @PostMapping
    @Operation(summary = "Create Tag", description = "Crea Tag")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Tag creato con successo", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public LinkedHashMap<String, Object> createTag(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("tag") String tag,
            @RequestParam("itemId") String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.createTag(tag, itemId, tenantId, currentUserInfo, collectionName);
    }

    @GetMapping
    @Operation(summary = "Get all tag by profile", description = "Ottieni tutti i tag per profilo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Tag ottenuto con successo", content = @Content(schema = @Schema(implementation = List.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<LinkedHashMap<String, Object>> getAllTagByProfile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.getAllTagByProfile(tenantId, currentUserInfo);
    }


    @DeleteMapping
    @Operation(summary = "Delete Tag", description = "Cancella Tag")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Tag cancellato con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean deleteTag(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("tagId") String tagId) {
        return tagAndFavoriteUseCase.deleteTag(tagId, tenantId);
    }

    @GetMapping("/item")
    @Operation(summary = "Get all tag by profile and item", description = "Ottieni tutti i tag per profilo e item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Tag ottenuti con successo", content = @Content(schema = @Schema(implementation = List.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<LinkedHashMap<String, Object>> getAllTagByProfileAndItem(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("itemId") String itemId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.getAllTagByProfileAndItem(itemId, tenantId, currentUserInfo);
    }

    @PutMapping("/item")
    @Operation(summary = "Associate tag item", description = "Associa elemento tag")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Tag associato con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean associateTagItem(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("tagId") String tagId,
            @RequestParam("itemId") String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.associateTagItem(tagId, itemId, tenantId, currentUserInfo, collectionName);
    }

    @DeleteMapping("/item")
    @Operation(summary = "Remove association tag item", description = "Rimuovi associazione item tag ")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Associazione cancellata con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean removeAssociationTagItem(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("tagId") String tagId,
            @RequestParam("itemId") String itemId) {
        // L'identità del chiamante serve a risolvere il permesso di rimozione tag sull'item:
        // senza di essa la rimozione non sarebbe autorizzabile lato server.
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.removeAssociationTagItem(tagId, itemId, tenantId, currentUserInfo);
    }

    @PostMapping("/favorite")
    @Operation(summary = "Aggiungi preferito", description = "Aggiunge un item ai preferiti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Preferito aggiunto con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean addFavorite(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.addFavorite(itemId, tenantId, collectionName, currentUserInfo);
    }

    @DeleteMapping("/favorite")
    @Operation(summary = "Rimuovi preferito", description = "Rimuove un item dai preferiti")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Preferito rimosso con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean removeFavorite(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return tagAndFavoriteUseCase.removeFavorite(itemId, tenantId, collectionName, currentUserInfo);
    }

}
