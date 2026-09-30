package it.hndigee.zoon.api.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.api.aop.annotations.TrackTime;
import it.hndigee.zoon.api.services.ItemService;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/v1/api/users/profiles/items")
@Tag(name = ConstantsDoc.CLASS_ITEM)
public class ItemManagerController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public ItemManagerController(ItemService service) {
        this.service = service;
    }

    private final ItemService service;

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM)
    public ResponseEntity<ResultResponse> getItemByJcrUUID(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemByJcrUUID(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerJcrUUID {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param jcrUUIDOrigin    {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin       {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{entityType}/new/")
    @Operation(description = ConstantsDoc.METHOD_GET_NEW_ITEM)
    public ResponseEntity<ResultResponse> getNewItemActionsPermissions(@Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @PathVariable() String entityType,
                                                                       @Parameter(description = ConstantsDoc.FIELD_CONTAINER_JCR_UUID, required = true) @RequestHeader() String containerJcrUUID,
                                                                       @Parameter(description = ConstantsDoc.FIELD_JCR_UUID_ORIGIN) @RequestHeader(required = false) String jcrUUIDOrigin,
                                                                       @Parameter(description = ConstantsDoc.FIELD_TEXT_ORIGIN) @RequestHeader(required = false) String textOrigin) {
        return new ResponseEntity<>(new ResultResponse(null, service.getNewItemActionsPermissions(entityType, containerJcrUUID, jcrUUIDOrigin, textOrigin)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/versions/")
    @Operation(description = ConstantsDoc.METHOD_GET_ASSET_VERSION_LIST)
    public ResponseEntity<Object> getItemVersions(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemsVersions(itemJcrUUID)), HttpStatus.OK);

    }

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param containerJcrUUID {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param actionName       {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @param dataItem         {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/actions/")
    @Operation(description = ConstantsDoc.METHOD_EXECUTE_ITEM_ACTION)
    public ResponseEntity<ResultResponse> runActionOnItem(@Parameter(description = ConstantsDoc.FIELD_CONTAINER_JCR_UUID) @RequestHeader(required = false) String containerJcrUUID,
                                                          @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                          @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody Object dataItem) {
        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_RESULT_ACTION_OK, service.runActionOnItem(containerJcrUUID, dataItem, actionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search      {@value ConstantsDoc#FIELD_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/histories/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_HISTORY_SEARCH)
    public ResponseEntity<ResultResponse> getAllItemHistories(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                              @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemHistories(itemJcrUUID, search)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment  {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/notesAttachs/all/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_NOTE_AND_ATTACHMENT)
    public ResponseEntity<ResultResponse> getAllItemNotesAttachs(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ACTIVE_NOTES, required = true) @RequestHeader() Boolean note,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ACTIVE_ATTACHMENTS, required = true) @RequestHeader() Boolean attachment) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemNotesAttachs(itemJcrUUID, note, attachment)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_NOTE)
    public ResponseEntity<ResultResponse> createItemNote(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note) {
        return new ResponseEntity<>(new ResultResponse(null, service.createItemNote(itemJcrUUID, note)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PUT_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_NOTE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_PUT_ITEM_NOTE)
    public ResponseEntity<ResultResponse> updateItemNote(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                         // TODO rinominare jcrUUID in noteJcrUUID
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String jcrUUID,
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE, required = true) @RequestBody Object note) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateItemNote(itemJcrUUID, jcrUUID, note)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/notes/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_NOTE)
    public ResponseEntity<ResultResponse> deleteItemNote(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                         // TODO rinominare jcrUUID in noteJcrUUID
                                                         @Parameter(description = ConstantsDoc.FIELD_NOTE_JCR_UUID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemNote(itemJcrUUID, jcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param file        {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/attachs/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_ATTACHMENT)
    public ResponseEntity<ResultResponse> saveItemAttach(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                         @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestBody MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveItemAttach(itemJcrUUID, file)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/attachs/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_ATTACHMENT)
    public ResponseEntity<ResultResponse> deleteItemAttach(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                           // TODO rinominare jcrUUID in attachmentJcrUUID
                                                           @Parameter(description = ConstantsDoc.FIELD_ATTACHMENT_JCR_UUID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAttach(itemJcrUUID, jcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_TAG_LIST)
    public ResponseEntity<ResultResponse> getAllItemTags(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemTags(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagJcrUUID  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_ASSOCIATE_ITEM_TAG)
    public ResponseEntity<ResultResponse> associateItemTag(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                           @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader() String tagJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.associateItemTag(itemJcrUUID, tagJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag         {@value ConstantsDoc#FIELD_TAG}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_TAG)
    public ResponseEntity<ResultResponse> saveItemTag(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                      @Parameter(description = ConstantsDoc.FIELD_TAG, required = true) @RequestHeader() String tag) {
        return new ResponseEntity<>(new ResultResponse(null, service.saveItemTag(itemJcrUUID, tag)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagJcrUUID  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/tags/")
    @Operation(description = ConstantsDoc.METHOD_REMOVE_ASSOCIATION_ITEM_TAG)
    public ResponseEntity<ResultResponse> deleteItemTag(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                        @Parameter(description = ConstantsDoc.FIELD_TAG_JCR_UUID, required = true) @RequestHeader() String tagJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemTag(itemJcrUUID, tagJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/workflow/")
    @Operation(description = ConstantsDoc.METHOD_GET_WORKFLOW_IMAGE)
    public ResponseEntity<ResultResponse> getItemWorkflowImage(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getItemWorkflowImage(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_REFERENCE_SEARCH_PAGED}
     *
     * @param limit        {@value ConstantsDoc#FIELD_LIMIT}
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @param searchId     {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param filters      {@value ConstantsDoc#FIELD_CUSTOM_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/reference/search/")
    @Operation(description = ConstantsDoc.METHOD_GET_REFERENCE_SEARCH_PAGED)
    public ResponseEntity<ResultResponse> findItemsReferenceByFilters(@Parameter(description = ConstantsDoc.FIELD_LIMIT, required = true) @RequestHeader() String limit,
                                                                      @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                      @Parameter(description = ConstantsDoc.FIELD_SEARCH_ID) @RequestHeader(required = false) String searchId,
                                                                      @Parameter(description = ConstantsDoc.FIELD_FILTERS) @RequestHeader(required = false) String search,
                                                                      @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME) @RequestHeader() String propertyName,
                                                                      @Parameter(description = ConstantsDoc.FIELD_CUSTOM_FILTERS, required = true) @RequestBody() Object filters) {
        return new ResponseEntity<>(new ResultResponse(null, service.findItemsReferenceByFilters(limit, entityType, filters, searchId, search, propertyName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_AVAILABLE_VALUES}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#FIELD_PROPERTY_NAME_LIST}
     * @param itemJcrUUID      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/properties/available/values/")
    @Operation(description = ConstantsDoc.METHOD_GET_AVAILABLE_VALUES)
    public ResponseEntity<ResultResponse> findAvailableValuesByFilters(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID) @RequestHeader(required = false) String itemJcrUUID,
                                                                       @Parameter(description = ConstantsDoc.FIELD_ENTITY_TYPE, required = true) @RequestHeader() String entityType,
                                                                       @Parameter(description = ConstantsDoc.FIELD_PROPERTY_NAME_LIST, required = true) @RequestHeader() String propertyNameList) {
        return new ResponseEntity<>(new ResultResponse(null, service.findAvailableValuesByFilters(entityType, propertyNameList, itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_LOCK}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/lock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_LOCK)
    // TODO rinominare jcrUUID in assetJcrUUID
    public ResponseEntity<ResultResponse> lockAsset(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.lockAsset(jcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_UNLOCK}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/unlock/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_UNLOCK)
    // TODO rinominare jcrUUID in assetJcrUUID
    public ResponseEntity<ResultResponse> unlockAsset(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.unlockAsset(jcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/assets/upload/")
    @Operation(description = ConstantsDoc.METHOD_UPLOAD_TEMPORARY_FILE)
    public ResponseEntity<ResultResponse> uploadFile(@Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestBody MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.uploadFile(file)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ASSETS_ACTIONS}
     *
     * @param file             {@value ConstantsDoc#FIELD_FILE}
     * @param containerJcrUUID {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param dataItem         {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @param actionName       {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/assets/actions/", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(description = ConstantsDoc.METHOD_POST_ITEM_ASSETS_ACTIONS)
    public ResponseEntity<ResultResponse> uploadFileAndRunAction(@Parameter(description = ConstantsDoc.FIELD_CONTAINER_JCR_UUID) @RequestHeader(required = false) String containerJcrUUID,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                                 @Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestParam("dataItem") Object dataItem,
                                                                 @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestPart("file") MultipartFile file
    ) throws IOException {

        LinkedHashMap jsonResponseUpload = (LinkedHashMap) service.uploadFile(file);

        ObjectMapper mapper = new ObjectMapper();

        LinkedHashMap dataItemMap = mapper.readValue((String) dataItem, LinkedHashMap.class);

        LinkedHashMap data = (LinkedHashMap) dataItemMap.get("data");
        LinkedHashMap zoonFileAsset = (LinkedHashMap) data.get("zoonFileAsset");
        LinkedHashMap asset = (LinkedHashMap) zoonFileAsset.get("asset");
        ArrayList assetList = (ArrayList) asset.get("assetList");
        assetList.add(jsonResponseUpload);

        String dataItemAsset = new Gson().toJson(dataItemMap);

        return new ResponseEntity<>(new ResultResponse(Multilingual.MSG_RESULT_ACTION_OK, service.runActionOnItem(containerJcrUUID, dataItemAsset, actionName)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version     {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_DOWNLOAD)
    // TODO rinominare jcrUUID in assetJcrUUID
    public ResponseEntity<byte[]> downloadFile(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                               @Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION) @RequestHeader(required = false) String version) {

        FileDTO fileDTO = service.downloadFile(itemJcrUUID, version);
        if (fileDTO != null) {
            try {
                HttpHeaders responseHeaders = new HttpHeaders();
                responseHeaders.set("charset", "utf-8");
                responseHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                responseHeaders.setContentLength(fileDTO.getFileContent().length);
                responseHeaders.set("Content-disposition", "attachment; filename=" + fileDTO.getName() + "." + fileDTO.getExtension());
                return new ResponseEntity<>(fileDTO.getFileContent(), responseHeaders, HttpStatus.OK);
            } catch (Exception e) {
                throw new NotFoundException();
            }
        }
        throw new NotFoundException();

    }

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemJcrUUIDList {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/files/download/multi/")
    @Operation(description = ConstantsDoc.METHOD_ASSET_MULTI_DOWNLOAD)
    public ResponseEntity<byte[]> downloadMultiFile(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID_LIST, required = true) @RequestHeader() String itemJcrUUIDList) {

        FileDTO fileDTO = service.downloadMultiFile(itemJcrUUIDList);
        if (fileDTO != null) {
            try {
                HttpHeaders responseHeaders = new HttpHeaders();
                responseHeaders.set("charset", "utf-8");
                responseHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                responseHeaders.setContentLength(fileDTO.getFileContent().length);
                responseHeaders.set("Content-disposition", "attachment; filename=" + fileDTO.getName() + "." + fileDTO.getExtension());
                return new ResponseEntity<>(fileDTO.getFileContent(), responseHeaders, HttpStatus.OK);
            } catch (Exception e) {
                throw new NotFoundException();
            }
        }
        throw new NotFoundException();
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemJcrUUID  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET)
    public ResponseEntity<ResultResponse> deleteItemAsset(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                          @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAsset(itemJcrUUID, assetJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemJcrUUID      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetJcrUUIDList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/multi/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_MULTI_ASSET)
    public ResponseEntity<ResultResponse> deleteItemAssetsMulti(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                                @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID_LIST, required = true) @RequestHeader() String assetJcrUUIDList) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAssetsMulti(itemJcrUUID, assetJcrUUIDList)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/assets/version/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> deleteItemAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                                 @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.deleteItemAssetVersion(version, assetJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/assets/restore/version/")
    @Operation(description = ConstantsDoc.METHOD_RESTORE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> restoreItemAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                                  @Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetJcrUUID,
                                                                  @Parameter(description = ConstantsDoc.FIELD_INCREASE_TYPE, required = true) @RequestHeader() String increaseType) {
        return new ResponseEntity<>(new ResultResponse(null, service.restoreItemAssetVersion(version, assetJcrUUID, increaseType)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param file         {@value ConstantsDoc#FIELD_FILE}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/assets/update/version/")
    @Operation(description = ConstantsDoc.METHOD_UPDATE_ASSET_VERSION)
    public ResponseEntity<ResultResponse> updateItemAssetVersion(@Parameter(description = ConstantsDoc.FIELD_ASSET_JCR_UUID, required = true) @RequestHeader() String assetJcrUUID,
                                                                 @Parameter(description = ConstantsDoc.FIELD_FILE, required = true) @RequestBody MultipartFile file) {
        return new ResponseEntity<>(new ResultResponse(null, service.updateItemAssetVersion(assetJcrUUID, file)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_ITEM_ASSET}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/assets/")
    @Operation(description = ConstantsDoc.METHOD_GET_ALL_ITEM_ASSET)
    public ResponseEntity<ResultResponse> getAllItemAssets(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getAllItemAssets(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/relatedItems/")
    @Operation(description = ConstantsDoc.METHOD_GET_RELATED_ITEMS)
    public ResponseEntity<ResultResponse> relatedItems(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.relatedItems(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_FAVORITE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/favorites/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_FAVORITE)
    public ResponseEntity<ResultResponse> saveItemUserProfileFavorite(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.addFavorite(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_FAVORITE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/favorites/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_FAVORITE)
    public ResponseEntity<ResultResponse> deleteItemUserProfileFavorite(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.removeFavorite(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_COLLABORATORS}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_GET_ITEM_COLLABORATORS)
    public ResponseEntity<ResultResponse> getItemCollaborators(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.getCollaborators(itemJcrUUID)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_COLLABORATORS}
     *
     * @param itemJcrUUID        {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileJcrUUIDList {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission         {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify             {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text               {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_ADD_ITEM_COLLABORATORS)
    public ResponseEntity<ResultResponse> addItemCollaborators(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                               @Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID_LIST, required = true) @RequestHeader() String profileJcrUUIDList,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_PERMISSION, required = true) @RequestHeader() String permission,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_NOTIFY, required = true) @RequestHeader() Boolean notify,
                                                               @Parameter(description = ConstantsDoc.FIELD_COLLABORATOR_TEXT) @RequestHeader(required = false) String text) {
        return new ResponseEntity<>(new ResultResponse(null, service.addCollaborator(itemJcrUUID, profileJcrUUIDList, permission, notify, text)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemJcrUUID       {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredJcrUUID {@value ConstantsDoc#FIELD_STRUCTURED_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/collaborators/")
    @Operation(description = ConstantsDoc.METHOD_DELETE_ITEM_COLLABORATOR)
    public ResponseEntity<ResultResponse> removeItemCollaborators(@Parameter(description = ConstantsDoc.FIELD_ITEM_JCR_UUID, required = true) @RequestHeader() String itemJcrUUID,
                                                                  @Parameter(description = ConstantsDoc.FIELD_STRUCTURED_JCR_UUID, required = true) @RequestHeader() String structuredJcrUUID) {
        return new ResponseEntity<>(new ResultResponse(null, service.removeCollaborator(itemJcrUUID, structuredJcrUUID)), HttpStatus.OK);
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
    public ResponseEntity<ResultResponse> executeRule(@Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() Object ruleDTO) {

        return new ResponseEntity<>(new ResultResponse(null, service.executeRule(ruleDTO)), HttpStatus.OK);

    }


}
