package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.mapper.FileDto2DomainFileMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl")
@RequiredArgsConstructor
@Tag(name = "File Controller", description = "Gestione caricamento e download dei file")
public class FileController {

    private final FileUseCase fileUseCase;
    private final FileDto2DomainFileMapper fileDto2DomainFileMapper;

    @PostMapping("/upload")
    @Operation(summary = "Upload file", description = "Carica un file nel sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "File caricato con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante il caricamento", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object upload(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestBody FileDTO fileDTO) {
        FileModel fileModel = fileDto2DomainFileMapper.inputRequestObj2DomainObj(fileDTO);
        fileModel.setTenantId(tenantId);
        fileModel.setCreationProfile(currentProfile);
        return fileUseCase.uploadFile(fileModel);
    }

    @GetMapping("/download")
    @Operation(summary = "Download file", description = "Scarica un file in base all'ID e versione")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "File scaricato con successo", content = @Content(schema = @Schema(implementation = FileDTO.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante il download", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public FileDTO download(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("entityId") String entityId,
            @RequestParam("version") String version) {
        return fileUseCase.downloadFile(entityId, version, tenantId);
    }

    @GetMapping("/downloadMultiFile")
    @Operation(summary = "Download file multiplo", description = "Scarica file multipli dati gli ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "File multipli scaricati con successo", content = @Content(schema = @Schema(implementation = FileDTO.class))),
            @ApiResponse(responseCode = "409", description = "Errore durante il download multiplo", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public FileDTO downloadMultiFile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("entityId") String entityIds) {
        return fileUseCase.downloadMultiFile(entityIds, tenantId);
    }
}
