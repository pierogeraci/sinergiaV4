package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.AssetUseCase;
import it.csa.sinergia.engine.application.mapper.FileDto2DomainFileMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.VersionDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl")
@RequiredArgsConstructor
@Tag(name = "Asset Controller", description = "Gestione degli Asset e delle relative operazioni")
public class AssetController {

    private final AssetUseCase assetUseCase;
    private final FileDto2DomainFileMapper fileDto2DomainFileMapper;

    @GetMapping("/jcr/entities/asset-content/")
    @Operation(summary = "Disponibilità tab Documenti", description = "Verifica se l'entità contiene un documento/asset embedded")
    public boolean hasEmbeddedSinergiaDocContent(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader("entityName") String entityName) {
        return assetUseCase.hasEmbeddedSinergiaDocContent(entityName, tenantId);
    }

    @PutMapping("/item/asset/version/new")
    @Operation(summary = "Nuova versione asset", description = "Crea una nuova versione di un asset")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Versione creata con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object newAssetVersion(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam String itemId,
            @RequestParam String increaseType,
            @RequestParam String collectionName,
            @RequestBody FileDTO fileDTO) {
        FileModel fileModel = fileDto2DomainFileMapper.inputRequestObj2DomainObj(fileDTO);
        fileModel.setTenantId(tenantId);
        fileModel.setCreationProfile(currentProfile);
        fileModel.setItemId(itemId);
        fileModel.setIncreaseType(increaseType);
        return assetUseCase.uploadAssetNewVersion(fileModel, collectionName);
    }

    @GetMapping("/item/asset/versions")
    @Operation(summary = "Versioni dell'item", description = "Restituisce le versioni di un asset")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Versioni restituite con successo", content = @Content(schema = @Schema(implementation = VersionDTO.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<VersionDTO> getItemVersions(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        return assetUseCase.getItemVersions(itemId, collectionName, tenantId);
    }

    @PutMapping("/item/asset/version/restore")
    @Operation(summary = "Ripristina versione", description = "Ripristina una versione precedente dell'asset")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Versione ripristinata con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object restoreAssetVersion(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam String itemId,
            @RequestParam String increaseType,
            @RequestParam String version,
            @RequestParam String collectionName) {
        return assetUseCase.restoreVersionAsset(itemId, version, increaseType, collectionName, tenantId, currentProfile);
    }

    @DeleteMapping("/item/asset/version")
    @Operation(summary = "Elimina versione asset", description = "Elimina una versione di un asset")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Versione eliminata con successo", content = @Content(schema = @Schema(implementation = Boolean.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean deleteAssetVersion(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam String itemId,
            @RequestParam String version,
            @RequestParam String collectionName) {
        return assetUseCase.deleteItemVersion(itemId, version, collectionName, tenantId, currentProfile);
    }

    @PutMapping("/item/asset/principal")
    @Operation(summary = "Documento principale", description = "Imposta il documento principale dell'item")
    public Object setPrincipalAsset(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam String itemId,
            @RequestParam String assetId,
            @RequestParam String collectionName) {
        return assetUseCase.setPrincipalAsset(itemId, assetId, collectionName, tenantId);
    }

    @PutMapping("/item/asset/lock")
    @Operation(summary = "Blocca asset", description = "Blocca un asset versionabile")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Asset bloccato con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object lockVersionableAsset(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        return assetUseCase.lockVersionableAsset(itemId, collectionName, tenantId, currentProfile);
    }

    @PutMapping("/item/asset/unlock")
    @Operation(summary = "Sblocca asset", description = "Sblocca un asset versionabile")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Asset sbloccato con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object unlockVersionableAsset(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam String itemId,
            @RequestParam String collectionName) {
        return assetUseCase.unlockVersionableAsset(itemId, collectionName, tenantId, currentProfile);
    }

    @GetMapping("/asset")
    @Operation(summary = "Recupera asset", description = "Recupera gli asset associati a un item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Asset recuperati con successo", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public LinkedHashMap<String, Object> getAssets(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestParam("itemId") String itemId,
            @RequestParam("collectionName") String collectionName) {
        return assetUseCase.getAssets(itemId, collectionName, tenantId, currentProfile);
    }

    /**
     * Endpoint richiamato dal core tramite GET_ITEM_ASSETS per ottenere tutti gli asset di un item.
     * itemId e collectionName arrivano come header HTTP (impostati da RestTemplateB2B nel core).
     */
    @GetMapping("/jcr/entities/users/profiles/items/assets/all/")
    @Operation(summary = "Tutti gli asset dell'item", description = "Restituisce tutti gli asset committati di un item con i relativi permessi per entità asset")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Asset restituiti con successo", content = @Content(schema = @Schema(implementation = LinkedHashMap.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public LinkedHashMap<String, Object> getAllItemAssets(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader("itemId") String itemId,
            @RequestHeader("collectionName") String collectionName) {
        return assetUseCase.getAssets(itemId, collectionName, tenantId, currentProfile);
    }


}
