package it.hndigee.zoon.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.entity.aop.annotations.TrackTime;
import it.hndigee.zoon.entity.services.TagService;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_TAG_JCR}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/tags")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_TAG_JCR)
public class TagManagerController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public TagManagerController(TagService service) {
        this.service = service;
    }

    private final TagService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL_TAGS_BY_JCR_UUID_USER}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_TAGS_BY_USER)
    public ResponseEntity<Object> getAllTagsByProfile() {
        return new ResponseEntity<>(service.getAllTagsByProfile(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_TAG}
     *
     * @param tag {@value ConstantsDoc#DOC_USED_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_TAG)
    public ResponseEntity<Object> createTag(@Parameter(description = ConstantsDoc.DOC_USED_TAG, required = true) @RequestHeader() String tag,
                                            @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.createTag(tag, null, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param tagId {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_TAG)
    public ResponseEntity<Object> deleteTag(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String tagId) {
        return new ResponseEntity<>(service.deleteTag(tagId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_ITEM_GET_USER_PROFILE_TAG}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_TAG_PROFILE_ITEM)
    public ResponseEntity<Object> getAllTagsByUserProfileItem(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(service.getAllTagsByUserProfileItem(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_PUT_TAG_PROFILE_ITEM}
     *
     * @param tagId  {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_PUT_TAG_PROFILE_ITEM)
    public ResponseEntity<Object> associateTagItem(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_TAG, required = true) @RequestHeader() String tagId,
                                                   @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.associateTagItem(tagId, itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE_TAG_ITEM}
     *
     * @param tag    {@value ConstantsDoc#DOC_USED_TAG}
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_TAG_ITEM)
    @Transactional
    public ResponseEntity<Object> createTagItem(@Parameter(description = ConstantsDoc.DOC_USED_TAG, required = true) @RequestHeader() String tag,
                                                @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.createTag(tag, itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_ITEM_REMOVE_TAG}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param tagId  {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_REMOVE_TAG)
    public ResponseEntity<Object> removeAssociationTagItem(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                           @Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_TAG, required = true) @RequestHeader() String tagId) {
        return new ResponseEntity<>(service.removeAssociationTagItem(itemId, tagId), HttpStatus.OK);
    }

}
