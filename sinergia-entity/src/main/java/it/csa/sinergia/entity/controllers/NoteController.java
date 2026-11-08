package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.services.NoteService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users/profiles/notes")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_NOTE)
public class NoteController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public NoteController(NoteService service) {
        this.service = service;
    }

    private final NoteService service;

    /**
     * {@value ConstantsDoc#DOC_CREATE_NOTE}
     *
     * @param note {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_CREATE_NOTE)
    @Transactional
    public ResponseEntity<Object> createNote(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object note) {
        return new ResponseEntity<>(service.createNote(note), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_ITEM}
     * @param note   {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_NOTE)
    @Transactional
    public ResponseEntity<Object> updateNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_ITEM, required = true) @RequestHeader() String itemId,
                                             @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object note) {
        return new ResponseEntity<>(service.updateNote(itemId, note), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_NOTE)
    @Transactional
    public ResponseEntity<Object> getNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_ITEM, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.getNote(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_NOTE)
    @Transactional
    public ResponseEntity<Object> deleteNote(@Parameter(description = ConstantsDoc.DOC_USED_JCR_ITEM, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.deleteNote(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_NOTES}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_NOTES)
    @Transactional
    public ResponseEntity<Object> getAllNotes(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestBody Object search) {
        return new ResponseEntity<>(service.getAllNotes(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_COUNT_ALL_NOTES}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/search/count/")
    @Operation(description = ConstantsSwagger.SWAGGER_COUNT_ALL_NOTES)
    @Transactional
    public ResponseEntity<Object> countAllNotes(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestBody Object search) {
        return new ResponseEntity<>(service.countAllNotes(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SEARCH_ITEMS_NOTE}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/items/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_ITEMS_NOTE)
    @Transactional
    public ResponseEntity<Object> getSearchedNote(@Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(service.searchItems(search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_NOTE_ADD_PINNED}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/pin/")
    @Operation(description = ConstantsSwagger.SWAGGER_NOTE_ADD_PINNED)
    @Transactional
    public ResponseEntity<Object> addPinned(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.addPinned(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_NOTE_REMOVE_PINNED}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/unpin/")
    @Operation(description = ConstantsSwagger.SWAGGER_NOTE_REMOVE_PINNED)
    @Transactional
    public ResponseEntity<Object> removePinned(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.removePinned(itemId), HttpStatus.OK);
    }

}
