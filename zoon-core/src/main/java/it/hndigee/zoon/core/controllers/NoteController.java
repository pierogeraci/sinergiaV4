package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.services.NoteService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/notes")
@Tag(name = ConstantsDoc.CLASS_NOTE)
public class NoteController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public NoteController(NoteService service) {
        this.service = service;
    }

    private final NoteService service;

    /**
     * {@value ConstantsDoc#METHOD_SEARCH_PAGED_NOTE}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_SEARCH_PAGED_NOTE)
    public ResponseEntity<Object> getAllNotes(@Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestBody() Object search) {
        return new ResponseEntity<>(service.getAllNotes(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_COUNT_NOTE}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/count/")
    @Operation(description = ConstantsDoc.METHOD_COUNT_NOTE)
    public ResponseEntity<Object> countAllNotes(@Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestBody() Object search) {
        return new ResponseEntity<>(service.countAllNotes(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NOTE_BY_JCR_UUID}
     *
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_GET_NOTE_BY_JCR_UUID)
    public ResponseEntity<Object> getNote(@Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.getNote(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTE_BY_JCR_UUID}
     *
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_NOTE_BY_JCR_UUID)
    public ResponseEntity<Object> deleteNote(@Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.deleteNote(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_NOTE}
     *
     * @param note {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_POST_NOTE)
    public ResponseEntity<Object> createNote(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody() Object note) {
        return new ResponseEntity<>(service.createNote(note), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_PUT_NOTE)
    public ResponseEntity<Object> updateNote(@Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId,
                                             @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody() Object note) {
        return new ResponseEntity<>(service.updateNote(itemId, note), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_NOTE_SEARCH_ITEMS}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/items/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_NOTE_SEARCH_ITEMS)
    public ResponseEntity<Object> searchItems(@Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader() String search) {
        return new ResponseEntity<>(service.searchItems(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_NOTE_ADD_PINNED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/pin/")
    @Operation(description = ConstantsDoc.METHOD_NOTE_ADD_PINNED)
    public ResponseEntity<Object> addPinned(@Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.addPinned(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_NOTE_REMOVE_PINNED}
     *
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/unpin/")
    @Operation(description = ConstantsDoc.METHOD_NOTE_REMOVE_PINNED)
    public ResponseEntity<Object> removePinned(@Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.removePinned(itemId), HttpStatus.OK);
    }
}
