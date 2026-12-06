package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.services.NoteAndAttachmentService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_NOTES_AND_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/entities/items/notesAndAttachments")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_NOTES_AND_ATTACHMENTS)
public class NoteAndAttachmentController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public NoteAndAttachmentController(NoteAndAttachmentService service) {
        this.service = service;
    }

    private final NoteAndAttachmentService service;

    /**
     * {@value ConstantsDoc#DOC_GET_NOTES_AND_ATTACHMENTS_BY_ITEM_AND_USER}
     *
     * @param itemId     {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note       {@value ConstantsDoc#DOC_USED_ACTIVE_NOTE}
     * @param attachment {@value ConstantsDoc#DOC_USED_ACTIVE_ATTACHMENT}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_NOTES_AND_ATTACHMENTS_BY_ITEM_AND_USER)
    public ResponseEntity<Object> getNotesAndAttachmentsByitemId(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ACTIVE_NOTE, required = true) @RequestHeader() Boolean note,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ACTIVE_ATTACHMENT, required = true) @RequestHeader() Boolean attachment,
                                                                 @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getNotesAndAttachmentsByItemAndUser(itemId, note, attachment, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note   {@value ConstantsDoc#DOC_USED_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/notes/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_NOTE)
    public ResponseEntity<Boolean> createNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.DOC_USED_NOTE, required = true) @RequestBody Object note,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.createNote(itemId, note, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param noteId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note   {@value ConstantsDoc#DOC_USED_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notes/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_NOTE)
    public ResponseEntity<Boolean> updateNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String noteId,
                                              @Parameter(description = ConstantsDoc.DOC_USED_NOTE, required = true) @RequestBody Object note,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME) @RequestHeader(required = false) String collectionName) {
        return new ResponseEntity<>(service.updateNote(itemId, noteId, note, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/attachments/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ATTACHMENT)
    public ResponseEntity<Boolean> saveAttachment(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                  @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object file) {
        return new ResponseEntity<>(service.saveAttachment(itemId, collectionName, file), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_REMOVE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param noteId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/notes/")
    @Operation(description = ConstantsSwagger.SWAGGER_REMOVE_NOTE)
    public ResponseEntity<Boolean> deleteNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String noteId,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteNote(itemId, noteId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param noteId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/attachments/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ATTACHMENT)
    public ResponseEntity<Boolean> deleteAttachment(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String noteId,
                                                     @RequestHeader("collectionName") String collectionName) {
        return new ResponseEntity<>(service.deleteAttachment(itemId, noteId, collectionName), HttpStatus.OK);
    }

}
