package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.CollaboratorUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

/**
 * Condivisione di un item con altri profili. Contratto storico atteso da sinergia-entity:
 * GET restituisce la lista, POST/DELETE una mappa con "response" (esito) e "data" (etichetta
 * multilingua del profilo, usata per il log utente).
 */
@RestController
@RequestMapping("/ws-impl/collaborator")
@RequiredArgsConstructor
@Tag(name = "Collaborator Controller", description = "Condivisione degli item con altri profili")
public class CollaboratorController {

    private final CollaboratorUseCase collaboratorUseCase;

    @GetMapping
    @Operation(summary = "Elenco condivisioni", description = "Profili con cui l'item è condiviso")
    public List<LinkedHashMap<String, Object>> getCollaborators(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> info = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return collaboratorUseCase.getCollaborators(itemId, collectionName, tenantId, info);
    }

    @PostMapping
    @Operation(summary = "Aggiungi condivisione", description = "Condivide l'item con un profilo (read/modify)")
    public LinkedHashMap<String, Object> addCollaborator(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam String profileId,
            @RequestParam String permission,
            @RequestParam String collectionName) {
        Map<String, Object> info = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return collaboratorUseCase.addCollaborator(itemId, collectionName, profileId, permission, tenantId, info);
    }

    @DeleteMapping
    @Operation(summary = "Rimuovi condivisione", description = "Revoca una condivisione dell'item")
    public LinkedHashMap<String, Object> removeCollaborator(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam("structureJcrUUID") String structuredId,
            @RequestParam String collectionName) {
        Map<String, Object> info = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return collaboratorUseCase.removeCollaborator(itemId, collectionName, structuredId, tenantId, info);
    }

    @GetMapping("/profiles")
    @Operation(summary = "Profili condivisibili", description = "Profili attivi con cui l'item può essere condiviso")
    public List<LinkedHashMap<String, Object>> getShareableProfiles(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        Map<String, Object> info = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return collaboratorUseCase.getShareableProfiles(itemId, collectionName, tenantId, info);
    }
}
