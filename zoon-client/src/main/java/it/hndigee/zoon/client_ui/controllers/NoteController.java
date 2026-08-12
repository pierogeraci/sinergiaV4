package it.hndigee.zoon.client_ui.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.client_ui.aop.annotations.TrackTime;
import it.hndigee.zoon.client_ui.services.NoteService;
import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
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
@RequestMapping("/clients/notes")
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
    public ResponseEntity<Object> getAllNotes(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestBody() Object search) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllNotes(search)), HttpStatus.OK);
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
    public ResponseEntity<Object> countAllNotes(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestBody() Object search) {
        return new ResponseEntity<>(new ResultResponse(null, service.countAllNotes(search)), HttpStatus.OK);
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
    public ResponseEntity<Object> getNoteByJcrUUID(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.getNoteById(itemId)), HttpStatus.OK);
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
    public ResponseEntity<Object> deleteNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_SUCCESS_DELETE_NOTE, service.deleteNote(itemId)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_NOTE}
     *
     * @param note {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_POST_NOTE)
    public ResponseEntity<Object> createNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody() Object note) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_SUCCESS_CREATE_NOTE, service.createNote(note)), HttpStatus.OK);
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
    public ResponseEntity<Object> updateNote(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId,
                                             @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody() Object note) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_SUCCESS_UPDATE_NOTE, service.updateNote(itemId, note)), HttpStatus.OK);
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
    public ResponseEntity<Object> searchItems(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader() String search) {
        return new ResponseEntity<>(new ResultResponse(null, service.searchItems(search)), HttpStatus.OK);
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
    public ResponseEntity<Object> addPinned(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.addPinned(itemId)), HttpStatus.OK);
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
    public ResponseEntity<Object> removePinned(HttpServletRequest request, @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(new ResultResponse(null, service.removePinned(itemId)), HttpStatus.OK);
    }

}
