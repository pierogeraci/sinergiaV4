package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.services.AssetService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_ASSETS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/entities/users/profiles/items/assets")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_ASSETS)
public class AssetController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public AssetController(AssetService service) {
        this.service = service;
    }

    private final AssetService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param file {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/upload/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ASSET)
    @Transactional
    public ResponseEntity<Object> uploadFile(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object file) {
        return new ResponseEntity<>(service.upload(file), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param itemId  {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param assetId {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ASSET)
    @Transactional
    public ResponseEntity<Boolean> deleteAssetByJcrUUID(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                        @Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() String assetId,
                                                        @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteAssetById(itemId, assetId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param itemId     {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param itemIdList {@value ConstantsDoc#DOC_USED_ITEM_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/multi/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ASSET_MULTI)
    @Transactional
    public ResponseEntity<Boolean> deleteAssetMulti(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                                    @Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() List<String> itemIdList,
                                                    @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteAssetMulti(itemId, itemIdList, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_ASSET_VERSION}
     *
     * @param assetId {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param version {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/version/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ASSET_VERSION)
    @Transactional
    public ResponseEntity<Object> deleteAssetVersion(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() String assetId,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                     @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.deleteAssetVersion(assetId, version, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_RESTORE_ASSET_VERSION}
     *
     * @param assetId      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param increaseType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param version      {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/restore/version/")
    @Operation(description = ConstantsSwagger.SWAGGER_RESTORE_ASSET_VERSION)
    @Transactional
    public ResponseEntity<Object> restoreAssetVersion(@Parameter(description = ConstantsDoc.DOC_FIELD_ID, required = true) @RequestHeader() String assetId,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String increaseType,
                                                      @Parameter(description = ConstantsDoc.DOC_USED_ASSET_VERSION, required = true) @RequestHeader() String version,
                                                      @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.restoreAssetVersion(assetId, version, increaseType, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE_ASSET_VERSION}
     *
     * @param assetId      {@value ConstantsDoc#DOC_FIELD_ID}
     * @param increaseType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param file         {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/update/version/")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_ASSET_VERSION)
    @Transactional
    public ResponseEntity<Object> updateAssetVersion(@Parameter(description = ConstantsDoc.DOC_FIELD_ID, required = true) @RequestHeader() String assetId,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_FILTERS, required = true) @RequestHeader() String increaseType,
                                                     @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object file,
                                                     @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.updateAssetVersion(assetId, file, increaseType, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/all/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ALL_ASSETS)
    public ResponseEntity<Object> getAllAssets(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                               @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.getAllAssets(itemId, collectionName), HttpStatus.OK);
    }

    /** Imposta il documento principale dell'item. */
    @TrackTime
    @PutMapping(value = "/principal/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ASSET)
    public ResponseEntity<Object> setPrincipalAsset(@RequestHeader() String itemId,
                                                    @RequestHeader() String assetId,
                                                    @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.setPrincipal(itemId, assetId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/lock/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ASSET)
    public ResponseEntity<Object> lockAsset(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                            @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.lock(itemId, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/unlock/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ASSET)
    public ResponseEntity<Object> unlockAsset(@Parameter(description = ConstantsDoc.DOC_USED_JCR_UUID_ITEM, required = true) @RequestHeader() String itemId,
                                              @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName) {
        return new ResponseEntity<>(service.unlock(itemId, collectionName), HttpStatus.OK);
    }

}
