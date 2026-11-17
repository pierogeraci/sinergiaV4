package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ASSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AssetService {

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_ASSETS}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return List
     */
    Object getAllAssets(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_DELETE_ASSET_BY_JCR_UUID}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param assetId
     * @param collectionName
     * @return Boolean
     */
    Boolean deleteAssetById(String itemId, String assetId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_DELETE_ASSET_MULTI}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param itemIdList     {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Boolean
     */
    Boolean deleteAssetMulti(String itemId, List<String> itemIdList, String collectionName);


    /**
     * {@value ConstantsDoc#DOC_DELETE_ASSET_VERSION}
     *
     * @param assetId   {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @param version        {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @param collectionName
     * @return Object
     */
    Object deleteAssetVersion(String assetId, String version, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_RESTORE_ASSET_VERSION}
     *
     * @param assetId        {@value ConstantsDoc#DOC_FIELD_ID}
     * @param version        {@value ConstantsDoc#DOC_USED_ASSET_VERSION}
     * @param increaseType   {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @param collectionName
     * @return Object
     */
    Object restoreAssetVersion(String assetId, String version, String increaseType, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_UPDATE_ASSET_VERSION}
     *
     * @param assetId        {@value ConstantsDoc#DOC_FIELD_ID}
     * @param file           {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @param increaseType   {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @param collectionName
     * @return Object
     */
    Object updateAssetVersion(String assetId, Object file, String increaseType, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param file    {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Object
     */
    Object upload(Object file);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param collectionName
     * @return Object
     */
    Object setPrincipal(String itemId, String assetId, String collectionName);

    /**
     * Lock asset.
     */
    Object lock(String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param collectionName
     * @return Object
     */
    Object unlock(String itemId, String collectionName);
}
