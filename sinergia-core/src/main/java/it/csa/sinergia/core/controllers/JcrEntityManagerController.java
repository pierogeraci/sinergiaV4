package it.csa.sinergia.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.core.aop.annotations.TrackTime;
import it.csa.sinergia.core.services.JcrEntityService;
import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.core.utils.ConstantsParameters;
import it.csa.sinergia.core.utils.ConstantsSwagger;
import it.csa.sinergia.utils.model.FileDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/entities")
@Tag(name = ConstantsDoc.CLASS_ITEM)
public class JcrEntityManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public JcrEntityManagerController(JcrEntityService service) {
        this.service = service;
    }

    private final JcrEntityService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_LIST_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/actions/")
    @Operation(description = ConstantsDoc.METHOD_GET_LIST_ENTITY_ACTIONS)
    public ResponseEntity<Object> getEntityActions(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType) {
        return new ResponseEntity<>(service.getEntityActions(entityType), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ENTITY_ACTIONS}
     *
     * @param entityType {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param actionName {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param parameters {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/actions/execute/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_ENTITY_ACTIONS)
    public ResponseEntity<Object> executeEntityAction(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                      @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                      @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody Object parameters) {
        return new ResponseEntity<>(service.executeEntityActions(entityType, actionName, parameters), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_CUSTOM_DEFINITION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITIES_CUSTOM_DEFINITION)
    public ResponseEntity<Object> getEntitiesCustomDefinition() {
        return new ResponseEntity<>(service.getEntitiesCustomDefinition(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_PROFILES_CUSTOM_DEFINITION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITIES_PROFILES_CUSTOM_DEFINITION)
    public ResponseEntity<Object> getEntitiesCustomDefinitionForProfile() {
        return new ResponseEntity<>(service.getEntitiesCustomDefinitionForProfile(), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/users/profiles/searchable/")
    @Operation(description = "Recupera le entità ricercabili autorizzate per il profilo")
    public ResponseEntity<Object> getSearchableEntitiesForProfile() {
        return new ResponseEntity<>(service.getSearchableEntitiesForProfile(), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/users/profiles/reference-search/")
    @Operation(description = "Recupera le entità destinazione della ricerca per referenza autorizzate per il profilo")
    public ResponseEntity<Object> getReferenceSearchEntitiesForProfile() {
        return new ResponseEntity<>(service.getReferenceSearchEntitiesForProfile(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_USER_TAG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/tags/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_USER_TAG)
    public ResponseEntity<Object> getAllUserProfileTags() {
        return new ResponseEntity<>(service.getAllUserProfileTags(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_USER_TAG}
     *
     * @param tag {@value ConstantsDoc#FIELD_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/tags/")
    @Operation(description = ConstantsDoc.METHOD_POST_USER_TAG)
    public ResponseEntity<Boolean> saveUserProfileTag(@Parameter(description = ConstantsDoc.FIELD_TAG, required = true) @RequestHeader() String tag,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.saveUserProfileTag(tag, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_USER_TAG}
     *
     * @param tagId {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/tags/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_USER_TAG)
    public ResponseEntity<Boolean> deleteUserProfileTag(@Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader() String tagId) {
        return new ResponseEntity<>(service.deleteUserProfileTag(tagId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITIES_WIDGET_CONFIG}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/widgets/")
    @Operation(description = ConstantsDoc.METHOD_GET_ENTITIES_WIDGET_CONFIG)
    public ResponseEntity<Object> getWidgetsConfig() {
        return new ResponseEntity<>(service.getWidgetsConfig(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ENTITIES_CONFIG}
     *
     * @param entityTypes {@value ConstantsDoc#FIELD_ENTITY_TYPE_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/config/")
    @Operation(description = ConstantsDoc.METHOD_GET_ENTITIES_CONFIG)
    public ResponseEntity<Object> getUserProfileEntitiesConfig(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE_LIST, required = true) @RequestHeader() String entityTypes) {
        return new ResponseEntity<>(service.getUserProfileEntitiesConfig(entityTypes), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_QUERY}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/search/paged/")
    @Operation(description = ConstantsDoc.METHOD_POST_QUERY)
    public ResponseEntity<Object> findPagedItemsByFilters(@Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                          @Parameter(description = ConstantsDoc.FIELD_FILTERS, required = true) @RequestBody() Object search) {
        return new ResponseEntity<>(service.findPagedItemsByFilters(collectionName, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/versions/")
    @Operation(description = ConstantsDoc.METHOD_GET_ASSET_VERSION_LIST)
    public ResponseEntity<Object> getItemVersions(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getItemsVersions(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_MULTI_ITEM_ACTION}
     *
     * @param actionName  {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param jcrUUIDList {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/actions/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_MULTI_ITEM_ACTION)
    public ResponseEntity<Object> runActionOnItems(@Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                   @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID_LIST, required = true) @RequestBody() List<String> jcrUUIDList) {
        return new ResponseEntity<>(service.runActionOnItems(actionName, jcrUUIDList, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param fileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/assets/upload/")
    @Operation(description = ConstantsDoc.METHOD_UPLOAD_TEMPORARY_FILE)
    public ResponseEntity<Object> uploadFile(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestBody Object fileDTO) {
        return new ResponseEntity<>(service.uploadFile(fileDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/files/download/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_DOWNLOAD)
    public ResponseEntity<Object> downloadFile(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version) {
        return new ResponseEntity<>(service.downloadFile(itemId, version), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemJcrUUIDList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/files/download/multi/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_MULTI_DOWNLOAD)
    public ResponseEntity<Object> downloadMultiFile(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID_LIST, required = true) @RequestHeader() String itemJcrUUIDList) {
        return new ResponseEntity<>(service.downloadMultiFile(itemJcrUUIDList), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param actionName  {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param containerId {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param dataItem    {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/actions/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_ITEM_ACTION)
    public ResponseEntity<Object> runItemAction(@Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                @Parameter(description = ConstantsDoc.FIELD_CONTAINER_JCR_UUID) @RequestHeader() String containerId,
                                                @Parameter(description = ConstantsDoc.PROCESS_ID, required = false) @RequestHeader(required = false, defaultValue = "") String processId,
                                                @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT) @Valid @RequestBody Object dataItem) {
        return new ResponseEntity<>(service.runItemAction(dataItem, actionName, containerId, processId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_CHART}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/todolist/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_TO_DO_CHART)
    public ResponseEntity<Object> getUserProfileToDoChart() {
        return new ResponseEntity<>(service.getUserProfileToDoChart(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/todolist/others/")
    @Operation(description = ConstantsDoc.METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART)
    public ResponseEntity<Object> getUserProfileToDoOthersChart() {
        return new ResponseEntity<>(service.getUserProfileToDoOthersChart(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM)
    public ResponseEntity<Object> getItemByJcrUUID(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getItemById(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType    {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerId   {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param jcrUUIDOrigin {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin    {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/{entityType}/new/")
    @Operation(description = ConstantsDoc.METHOD_GET_NEW_ITEM)
    public ResponseEntity<Object> getNewItemActionsPermissions(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @PathVariable() String entityType,
                                                               @Parameter(description = ConstantsDoc.FIELD_CONTAINER_JCR_UUID, required = false) @RequestHeader(required = false) String containerId,
                                                               @Parameter(description = ConstantsDoc.FIELD_JCR_UUID_ORIGIN) @RequestHeader(required = false) String jcrUUIDOrigin,
                                                               @Parameter(description = ConstantsDoc.FIELD_TEXT_ORIGIN) @RequestHeader(required = false) String textOrigin,
                                                               @Parameter(description = "Id dell'item padre nella gerarchia a cartelle") @RequestHeader(required = false) String parentId) {
        return new ResponseEntity<>(service.getNewItemActionsPermissions(entityType, containerId, jcrUUIDOrigin, textOrigin, parentId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/tags/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_TAG_LIST)
    public ResponseEntity<Object> getAllTagsByItemJcrUUID(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId) {
        return new ResponseEntity<>(service.getAllTagsByItemJcrUUID(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag    {@value ConstantsDoc#FIELD_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/tags/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_TAG)
    public ResponseEntity<Object> createTagItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                @Parameter(description = ConstantsDoc.FIELD_TAG, required = true) @RequestHeader(ConstantsParameters.TAG) String tag,
                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = false) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(service.createTagItem(itemId, tag, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/tags/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_TAG)
    public ResponseEntity<Object> removeAssociationTagItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                           @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.TAG_JCRUUID) String tagId) {
        return new ResponseEntity<>(service.removeAssociationTagItem(itemId, tagId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagId  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/tags/")
    @Operation(description = ConstantsDoc.METHOD_ASSOCIATE_ITEM_TAG)
    public ResponseEntity<Object> associateTagItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                   @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.TAG_JCRUUID) String tagId,
                                                   @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = false) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(service.associateTagItem(itemId, tagId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/workflow/")
    @Operation(description = ConstantsDoc.METHOD_GET_WORKFLOW_IMAGE)
    public ResponseEntity<Object> getWorkflowImageByItemId(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                           @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getWorkflowImageByItemId(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note       {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/notesAttachs/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_NOTE_AND_ATTACHMENT)
    public ResponseEntity<Object> getAllItemNotesAttachs(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                        @Parameter(description = ConstantsDoc.FIELD_ACTIVE_NOTES, required = true) @RequestHeader(ConstantsParameters.NOTE) Boolean note,
                                                        @Parameter(description = ConstantsDoc.FIELD_ACTIVE_ATTACHMENTS, required = true) @RequestHeader(ConstantsParameters.ATTACHMENT) Boolean attachment,
                                                        @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(service.getAllItemNotesAttachs(itemId, note, attachment, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/notes/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_NOTE)
    public ResponseEntity<Boolean> createItemNote(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                  @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(service.createItemNote(itemId, note, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note   {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/notes/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ITEM_NOTE)
    public ResponseEntity<Boolean> updateItemNote(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                  @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String noteId,
                                                  @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME) @RequestHeader(value = ConstantsParameters.COLLECTION_NAME, required = false) String collectionName) {
        return new ResponseEntity<>(service.updateItemNote(itemId, noteId, note, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/notes/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_NOTE)
    public ResponseEntity<Boolean> deleteNoteItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                  @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String noteId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(service.deleteNoteItem(itemId, noteId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param fileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/attachs/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_ATTACHMENT)
    public ResponseEntity<Boolean> saveAttachmentItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody FileDTO fileDTO) {
        return new ResponseEntity<>(service.saveAttachmentItem(itemId, collectionName, fileDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param itemId {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/attachs/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_ATTACHMENT)
    public ResponseEntity<Boolean> deleteAttachmentItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.ITEM_ID) String itemId,
                                                        @Parameter(description = ConstantsDoc.FIELD_ATTACHMENT_JCR_UUID, required = true) @RequestHeader(ConstantsParameters.NOTE_ID) String noteId,
                                                        @RequestHeader(ConstantsParameters.COLLECTION_NAME) String collectionName) {
        return new ResponseEntity<>(service.deleteAttachmentItem(itemId, noteId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REFERENCE_SEARCH_PAGED}
     *
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param searchId     {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @param filters      {@value ConstantsDoc#FIELD_CUSTOM_FILTERS}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/reference/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_REFERENCE_SEARCH_PAGED)
    public ResponseEntity<Object> findItemsWeakReferenceByFilters(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                  @Parameter(description = ConstantsDoc.FIELD_SEARCH_ID) @RequestHeader() String searchId,
                                                                  @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader() String search,
                                                                  @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME) @RequestHeader() String propertyName,
                                                                  @Parameter(description = ConstantsDoc.FIELD_CUSTOM_FILTERS, required = true) @RequestBody() Object filters) {
        return new ResponseEntity<>(service.findItemsWeakReferenceByFilters(entityType, filters, searchId, propertyName, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_AVAILABLE_VALUES}
     *
     * @param propertyNameList {@value ConstantsDoc#FIELD_PROPERTY_NAME_LIST}
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param itemId           {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/properties/available/values/")
    @Operation(description = ConstantsDoc.METHOD_GET_AVAILABLE_VALUES)
    public ResponseEntity<Object> findAvailableValuesByFilters(@Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME_LIST, required = true) @RequestHeader() String propertyNameList,
                                                               @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                               @Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID) @RequestHeader(required = false) String itemId,
                                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.findAvailableValuesByFilters(entityType, propertyNameList, itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/histories/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_HISTORY_SEARCH)
    public ResponseEntity<Object> getAllItemHistoriesByItemJcrUUID(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                   @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader() String search) {
        return new ResponseEntity<>(service.getAllItemHistoriesByItemJcrUUID(itemId, search), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemId  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/assets/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET)
    public ResponseEntity<Object> deleteAssetItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                  @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                  @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteAssetItem(itemId, assetId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemId      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetIdList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/assets/multi/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_MULTI_ASSET)
    public ResponseEntity<Object> deleteMultiAssetsItem(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                        @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID_LIST, required = true) @RequestHeader() String assetIdList,
                                                        @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteMultiAssetsItem(itemId, assetIdList, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/assets/version/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET_VERSION)
    public ResponseEntity<Object> deleteAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                     @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                     @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteAssetVersion(version, assetId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param assetId      {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/assets/restore/version/")
    @Operation(description = ConstantsDoc.METHOD_RESTORE_ASSET_VERSION)
    public ResponseEntity<Object> restoreAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                      @Parameter(description = ConstantsDoc.FIELD_INCREASE_TYPE, required = true) @RequestHeader() String increaseType,
                                                      @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.restoreAssetVersion(version, assetId, increaseType, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetId      {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @param file         {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/assets/update/version/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_ASSET_VERSION)
    public ResponseEntity<Object> updateAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetId,
                                                     @Parameter(description = ConstantsDoc.FIELD_INCREASE_TYPE, required = true) @RequestHeader() String increaseType,
                                                     @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object file) {
        return new ResponseEntity<>(service.updateAssetVersion(assetId, file, increaseType, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_ASSETS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/assets/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_ASSETS)
    public ResponseEntity<Object> getAllItemAssetsByItemJcrUUID(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getAllItemAssetsByItemId(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/relatedItems/")
    @Operation(description = ConstantsDoc.METHOD_GET_RELATED_ITEMS)
    public ResponseEntity<Object> relatedItems(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.relatedItems(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * Figli diretti di un item nella gerarchia a cartelle (Fase 3).
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    /**
     * Item di primo livello (senza padre) di una entità cartella: punto di ingresso dell'albero.
     *
     * @param entityName nome dell'entità cartella (es. Archivio)
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/roots/{entityName}")
    @Operation(description = "Restituisce gli item di primo livello (senza padre) di una entità cartella")
    public ResponseEntity<Object> getHierarchyRoots(@PathVariable String entityName,
                                                     @RequestParam(defaultValue = "0") int pageNumber,
                                                     @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyRoots(entityName, pageNumber, pageSize), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/children/{parentId}")
    @Operation(description = "Restituisce i figli diretti di un item nella gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchyChildren(@PathVariable String parentId,
                                                       @RequestParam(defaultValue = "0") int pageNumber,
                                                       @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyChildren(parentId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Sottoalbero radicato in un item della gerarchia a cartelle (Fase 3).
     *
     * @param nodeId id del nodo radice del sottoalbero
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/subtree/{nodeId}")
    @Operation(description = "Restituisce l'intero sottoalbero radicato in un item della gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchySubtree(@PathVariable String nodeId,
                                                      @RequestParam(defaultValue = "0") int pageNumber,
                                                      @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchySubtree(nodeId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Breadcrumb dalla radice all'item, con i titoli risolti in ordine (Fase 3).
     *
     * @param itemId id dell'item
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/breadcrumb/{itemId}")
    @Operation(description = "Restituisce il percorso dalla radice all'item, con i titoli risolti in ordine")
    public ResponseEntity<Object> getHierarchyBreadcrumb(@PathVariable String itemId) {
        return new ResponseEntity<>(service.getHierarchyBreadcrumb(itemId), HttpStatus.OK);
    }

    @GetMapping(value = "/users/profiles/items/hierarchy/creationOptions/{parentId}")
    @Operation(description = "Restituisce i tipi di entità che l'utente corrente può creare come figli diretti di un item nella gerarchia a cartelle")
    public ResponseEntity<Object> getHierarchyCreationOptions(@PathVariable String parentId) {
        return new ResponseEntity<>(service.getHierarchyCreationOptions(parentId), HttpStatus.OK);
    }

    @GetMapping(value = "/users/profiles/items/hierarchy/contentTypes/{parentId}")
    @Operation(description = "Restituisce i tipi di entità effettivamente presenti (con conteggio) fra i figli diretti di una cartella")
    public ResponseEntity<Object> getHierarchyContentTypes(@PathVariable String parentId) {
        return new ResponseEntity<>(service.getHierarchyContentTypes(parentId), HttpStatus.OK);
    }

    /**
     * Tipi di contenuto con conteggio fra i figli diretti di più cartelle, in una sola richiesta.
     *
     * @param parentIds id delle cartelle
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/hierarchy/childCounts")
    @Operation(description = "Restituisce, per ogni cartella richiesta, i tipi di entità presenti fra i figli diretti con il relativo conteggio")
    public ResponseEntity<Object> getHierarchyChildCounts(@RequestBody java.util.List<String> parentIds) {
        return new ResponseEntity<>(service.getHierarchyChildCounts(parentIds), HttpStatus.OK);
    }

    /**
     * Pagina di figli diretti con indicazione esplicita di altre pagine.
     *
     * @param parentId id dell'item padre
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/childrenPage/{parentId}")
    @Operation(description = "Restituisce una pagina di figli diretti con l'indicazione esplicita di altre pagine")
    public ResponseEntity<Object> getHierarchyChildrenPage(@PathVariable String parentId,
                                                           @RequestParam(defaultValue = "0") int pageNumber,
                                                           @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyChildrenPage(parentId, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Una pagina di radici per ogni entità cartella richiesta, in una sola chiamata.
     *
     * @param entityNames nomi delle entità cartella
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/hierarchy/rootsPages")
    @Operation(description = "Restituisce una pagina di radici per ogni entità cartella richiesta, con l'indicazione esplicita di altre pagine")
    public ResponseEntity<Object> getHierarchyRootsPages(@RequestBody java.util.List<String> entityNames,
                                                         @RequestParam(defaultValue = "0") int pageNumber,
                                                         @RequestParam(defaultValue = "50") int pageSize) {
        return new ResponseEntity<>(service.getHierarchyRootsPages(entityNames, pageNumber, pageSize), HttpStatus.OK);
    }

    /**
     * Sposta un item nella gerarchia a cartelle sotto un nuovo padre (o alla radice se assente).
     *
     * @param itemId id dell'item da spostare
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/hierarchy/move/{itemId}")
    @Operation(description = "Sposta un item nella gerarchia a cartelle sotto un nuovo padre, o alla radice se newParentId è assente")
    public ResponseEntity<Object> moveHierarchyItem(@PathVariable String itemId,
                                                    @RequestParam(required = false) String newParentId,
                                                    @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.moveHierarchyItem(itemId, newParentId, collectionName), HttpStatus.OK);
    }

    /** Collega un item non cartella a un'altra cartella, senza cambiare il padre principale. */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/hierarchy/links/{itemId}")
    @Operation(description = "Collega un item non cartella a un'altra cartella, senza cambiare il padre principale")
    public ResponseEntity<Object> linkHierarchyItem(@PathVariable String itemId, @RequestParam String folderId) {
        return new ResponseEntity<>(service.linkHierarchyItem(itemId, folderId), HttpStatus.OK);
    }

    /** Rimuove il collegamento fra un item e una cartella. */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/hierarchy/links/{itemId}")
    @Operation(description = "Rimuove il collegamento fra un item e una cartella")
    public ResponseEntity<Object> unlinkHierarchyItem(@PathVariable String itemId, @RequestParam String folderId) {
        return new ResponseEntity<>(service.unlinkHierarchyItem(itemId, folderId), HttpStatus.OK);
    }

    /** Altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale. */
    @TrackTime
    @GetMapping(value = "/users/profiles/items/hierarchy/linkedFolders/{itemId}")
    @Operation(description = "Restituisce le altre cartelle, visibili al profilo, in cui l'item è presente oltre a quella principale")
    public ResponseEntity<Object> getHierarchyLinkedFolders(@PathVariable String itemId) {
        return new ResponseEntity<>(service.getHierarchyLinkedFolders(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/users/profiles/items/favorites/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_FAVORITE)
    public ResponseEntity<Object> saveItemUserProfileFavorite(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.addFavorite(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_FAVORITE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/users/profiles/items/favorites/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_FAVORITE)
    public ResponseEntity<Object> deleteItemUserProfileFavorite(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.removeFavorite(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_COLLABORATORS}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/items/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_COLLABORATORS)
    public ResponseEntity<Object> getItemCollaborators(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                       @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getCollaborators(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * Profili con cui l'item può essere condiviso.
     */
    @TrackTime
    @GetMapping(value = "/items/collaborators/profiles/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_COLLABORATORS)
    public ResponseEntity<Object> getItemShareableProfiles(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                           @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getShareableProfiles(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_COLLABORATORS}
     *
     * @param itemId        {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileIdList {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission    {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify        {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text          {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/items/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_COLLABORATORS)
    public ResponseEntity<Object> addItemCollaborator(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                      @Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID_LIST, required = true) @RequestHeader() String profileIdList,
                                                      @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_PERMISSION, required = true) @RequestHeader() String permission,
                                                      @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_NOTIFY, required = true) @RequestHeader() Boolean notify,
                                                      @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_TEXT) @RequestHeader() String text,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.addCollaborators(itemId, profileIdList, permission, notify, text, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemId       {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredId {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/items/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_COLLABORATOR)
    public ResponseEntity<Object> removeItemCollaborator(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemId,
                                                         @Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() String structuredId,
                                                         @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.removeCollaborator(itemId, structuredId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/rules/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_RULE)
    public ResponseEntity<Object> executeRule(@Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object ruleDTO) {
        return new ResponseEntity<>(service.executeRule(ruleDTO), HttpStatus.OK);
    }

    /** Imposta il documento principale dell'item. */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/assets/principal/")
    @Operation(description = "Set the main document of the item")
    public ResponseEntity<Object> setPrincipalAsset(@RequestHeader() String itemId,
                                                    @RequestHeader() String assetId,
                                                    @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.setPrincipalAsset(itemId, assetId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_LOCK}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/assets/lock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_LOCK)
    public ResponseEntity<Object> lockAsset(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                            @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.lockAsset(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_UNLOCK}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/users/profiles/items/assets/unlock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_UNLOCK)
    public ResponseEntity<Object> unlockAsset(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.unlockAsset(itemId, collectionName), HttpStatus.OK);
    }

}
