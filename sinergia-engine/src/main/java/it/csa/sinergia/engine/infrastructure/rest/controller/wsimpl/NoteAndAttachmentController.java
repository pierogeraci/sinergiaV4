package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase;
import it.csa.sinergia.engine.application.mapper.FileDto2DomainFileMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.SearchDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.NOTE_ATTACHMENT_BOTH_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

@Slf4j
@RestController
@RequestMapping("/ws-impl")
@RequiredArgsConstructor
@Tag(name = "Note and Attachment Controller", description = "API per la gestione delle note")
public class NoteAndAttachmentController {

    private final NoteAndAttachmentUseCase noteAndAttachmentUseCase;
    private final SecurityUtils securityUtils;
    private final FileDto2DomainFileMapper fileDto2DomainFileMapper;

    @DeleteMapping("/attachment")
    public Boolean removeAttachment(@RequestHeader(X_TENANT_ID) String tenantId,
                                    @RequestParam String itemId,
                                    @RequestParam String attachmentId,
                                    @RequestParam String collectionName) {
        return noteAndAttachmentUseCase.removeAttachment(itemId, attachmentId, tenantId, collectionName);
    }

    @PostMapping("/note")
    @Operation(summary = "Create note", description = "Crea una nota associata a un item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Nota creata con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object createNote(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("itemId") String itemId,
            @RequestBody LinkedHashMap<String, Object> note,
            @RequestParam String collectionName) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.createNote(itemId, note, tenantId, currentUserInfo, collectionName);
    }

    @PutMapping("/note")
    @Operation(summary = "Update note", description = "Aggiorna una nota esistente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Nota aggiornata con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object updateNote(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("noteId") String noteId,
            @RequestParam(value = "itemId", required = false) String itemId,
            @RequestParam(value = "collectionName", required = false) String collectionName,
            @RequestBody LinkedHashMap<String, Object> note) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.updateNote(noteId, note, tenantId, currentUserInfo, itemId, collectionName);
    }

    @DeleteMapping("/note")
    @Operation(summary = "Remove note", description = "Elimina una nota da un item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Nota rimossa con successo", content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Object removeNote(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("itemId") String itemId,
            @RequestParam("noteId") String noteId,
            @RequestParam String collectionName) {
        return noteAndAttachmentUseCase.removeNote(itemId, noteId, tenantId, collectionName);
    }

    @PostMapping("/notes")
    @Operation(summary = "Create note", description = "Crea una nuova nota")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota creata con successo", content = @Content(schema = @Schema(implementation = Object.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Object createNote(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestBody LinkedHashMap<String, Object> note) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.createNote(note, tenantId, currentUserInfo);
    }

    @GetMapping("/notes")
    @Operation(summary = "Get note by id", description = "Recupera una nota tramite il suo id")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota recuperata con successo", content = @Content(schema = @Schema(implementation = Object.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Object getNoteById(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("itemId") String itemId) {
        return noteAndAttachmentUseCase.getNoteById(itemId, tenantId);
    }

    @PutMapping("/notes")
    @Operation(summary = "Update note", description = "Aggiorna una nota esistente")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota aggiornata con successo", content = @Content(schema = @Schema(implementation = Object.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Object updateNotes(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("itemId") String itemId,
            @RequestBody LinkedHashMap<String, Object> note) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.updateNote(itemId, note, tenantId, currentUserInfo, null, null);
    }

    @DeleteMapping("/notes")
    @Operation(summary = "Delete note", description = "Cancella una nota esistente")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota cancellata con successo", content = @Content(schema = @Schema(implementation = Boolean.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Boolean deleteNote(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("itemId") String itemId) {
        return noteAndAttachmentUseCase.deleteNote(itemId, tenantId);
    }

    @PostMapping("/notes/search/paged")
    @Operation(summary = "Search notes paginated", description = "Cerca le note con paginazione")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Note cercate con successo", content = @Content(schema = @Schema(implementation = SearchDTO.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<LinkedHashMap<String, Object>> getAllNotes(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestBody SearchCriteriaDTO criteria) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.getAllNote(criteria, tenantId, currentUserInfo);
    }

    @PostMapping("/notes/search/count")
    @Operation(summary = "Count all notes", description = "Conta tutte le note che soddisfano i criteri di ricerca")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Conteggio completato con successo", content = @Content(schema = @Schema(implementation = Long.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Long countAllNotes(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestBody SearchCriteriaDTO criteria) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.countAllNotes(criteria, tenantId, currentUserInfo);
    }

    @GetMapping("/notes/items/search/paged")
    @Operation(summary = "Search items paginated", description = "Cerca gli item con paginazione")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Item cercati con successo", content = @Content(schema = @Schema(implementation = SearchDTO.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public List<LinkedHashMap<String, Object>> searchItems(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam(required = false) String search) throws CloneNotSupportedException {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.searchItems(search, tenantId, currentUserInfo);
    }

    @PutMapping("/notes/pin")
    @Operation(summary = "Add pinned note", description = "Aggiunge una nota tra i preferiti")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota aggiunta ai preferiti con successo", content = @Content(schema = @Schema(implementation = Boolean.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Boolean addPinned(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("itemId") String itemId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.addPinned(itemId, tenantId, currentUserInfo);
    }

    @PutMapping("/notes/unpin")
    @Operation(summary = "Remove pinned note", description = "Rimuove una nota dai preferiti")
    @ApiResponses(value = {@ApiResponse(responseCode = CODE_201, description = "Nota rimossa dai preferiti con successo", content = @Content(schema = @Schema(implementation = Boolean.class))), @ApiResponse(responseCode = "409", description = "Dati Incongruenti", content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))})
    public Boolean removePinned(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam("itemId") String itemId) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        return noteAndAttachmentUseCase.removePinned(itemId, tenantId, currentUserInfo);
    }

    @PostMapping("/attachment")
    @Operation(summary = "Create attachment", description = "Aggiunge un allegato a un item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Allegato creato con successo", content = @Content(schema = @Schema(implementation = FileDTO.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public Boolean createAttachment(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestParam String collectionName,
            @RequestParam("itemId") String itemId,
            @RequestBody FileDTO fileDTO) {
        Map<String, Object> currentUserInfo = createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser);
        FileModel fileModel = fileDto2DomainFileMapper.inputRequestObj2DomainObj(fileDTO);
        return noteAndAttachmentUseCase.createAttachment(itemId, fileModel, tenantId, currentUserInfo, collectionName);
    }

    @GetMapping("/notesAndAttachments")
    @Operation(summary = "Get all notes and attachments", description = "Recupera tutte le note e allegati per un item")
    @ApiResponses(value = {
            @ApiResponse(responseCode = CODE_201, description = "Note e allegati recuperati con successo", content = @Content(schema = @Schema(implementation = List.class))),
            @ApiResponse(responseCode = CODE_409, description = DESCRIPTION_CODE_409, content = @Content(schema = @Schema(implementation = BusinessRuleViolationException.class)))
    })
    public List<LinkedHashMap<String, Object>> getAllNotesAndAttachment(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestParam("itemId") String itemId,
            @RequestParam("note") boolean note,
            @RequestParam("attachment") boolean attachment,
            @RequestParam("collectionName") String collectionName) {

        if (!note && !attachment) {
            throw new IllegalArgumentException(NOTE_ATTACHMENT_BOTH_NULL_ERROR_CODE);
        }

        return noteAndAttachmentUseCase.getNotesAndAttachments(itemId, note, attachment, tenantId, collectionName);
    }

}
