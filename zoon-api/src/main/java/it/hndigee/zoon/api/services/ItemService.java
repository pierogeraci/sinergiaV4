package it.hndigee.zoon.api.services;

import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ItemService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getItemByJcrUUID(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_NEW_ITEM}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param containerJcrUUID {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param jcrUUIDOrigin    {@value ConstantsDoc#FIELD_JCR_UUID_ORIGIN}
     * @param textOrigin       {@value ConstantsDoc#FIELD_TEXT_ORIGIN}
     * @return Object
     */
    Object getNewItemActionsPermissions(String entityType, String containerJcrUUID, String jcrUUIDOrigin, String textOrigin);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_ITEM_ACTION}
     *
     * @param containerJcrUUID {@value ConstantsDoc#FIELD_CONTAINER_JCR_UUID}
     * @param dataItem         {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @param actionName       {@value ConstantsDoc#FIELD_ACTION_NAME}
     * @return Object
     */
    Object runActionOnItem(String containerJcrUUID, Object dataItem, String actionName);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_HISTORY_SEARCH}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param search      {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object getAllItemHistories(String itemJcrUUID, String search);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_NOTE_AND_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_ACTIVE_NOTES}
     * @param attachment  {@value ConstantsDoc#FIELD_ACTIVE_ATTACHMENTS}
     * @return Object
     */
    Object getAllItemNotesAttachs(String itemJcrUUID, Boolean note, Boolean attachment);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_NOTE}
     * @return Boolean
     */
    Boolean createItemNote(String itemJcrUUID, Object note);

    /**
     * {@value ConstantsDoc#METHOD_PUT_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_NOTE}
     * @return Boolean
     */
    Boolean updateItemNote(String itemJcrUUID, String jcrUUID, Object note);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_NOTE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteItemNote(String itemJcrUUID, String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param file        {@value ConstantsDoc#FIELD_FILE}
     * @return Integer
     */
    Boolean saveItemAttach(String itemJcrUUID, MultipartFile file);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_ATTACHMENT}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param jcrUUID     {@value ConstantsDoc#FIELD_ATTACHMENT_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteItemAttach(String itemJcrUUID, String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_ASSET_VERSION_LIST}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getItemsVersions(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_TAG_LIST}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getAllItemTags(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ASSOCIATE_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagJcrUUID  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Boolean
     */
    Boolean associateItemTag(String itemJcrUUID, String tagJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_POST_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tag         {@value ConstantsDoc#FIELD_TAG}
     * @return Boolean
     */
    Boolean saveItemTag(String itemJcrUUID, String tag);

    /**
     * {@value ConstantsDoc#METHOD_REMOVE_ASSOCIATION_ITEM_TAG}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param tagJcrUUID  {@value ConstantsDoc#FIELD_TAG_JCR_UUID}
     * @return Boolean
     */
    Object deleteItemTag(String itemJcrUUID, String tagJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_WORKFLOW_IMAGE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getItemWorkflowImage(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_REFERENCE_SEARCH_PAGED}
     *
     * @param limit        {@value ConstantsDoc#FIELD_LIMIT}
     * @param entityType   {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param search       {@value ConstantsDoc#FIELD_FILTERS}
     * @param searchId     {@value ConstantsDoc#FIELD_SEARCH_ID}
     * @param propertyName {@value ConstantsDoc#FIELD_PROPERTY_NAME}
     * @param filters      {@value ConstantsDoc#FIELD_CUSTOM_FILTERS}
     * @return Object
     */
    Object findItemsReferenceByFilters(String limit, String entityType, Object search, String searchId, String filters, String propertyName);

    /**
     * {@value ConstantsDoc#METHOD_GET_AVAILABLE_VALUES}
     *
     * @param entityType       {@value ConstantsDoc#FIELD_ENTITY_TYPE}
     * @param propertyNameList {@value ConstantsDoc#FIELD_PROPERTY_NAME_LIST}
     * @param itemJcrUUID      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_LOCK}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return Object
     */
    Object lockAsset(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_UNLOCK}
     *
     * @param jcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return Object
     */
    Object unlockAsset(String jcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_UPLOAD_TEMPORARY_FILE}
     *
     * @param file {@value ConstantsDoc#FIELD_FILE}
     * @return Object
     */
    Object uploadFile(MultipartFile file);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_DOWNLOAD}
     *
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @return FileDTO
     */
    FileDTO downloadFile(String assetJcrUUID, String version);

    /**
     * {@value ConstantsDoc#METHOD_ASSET_MULTI_DOWNLOAD}
     *
     * @param itemJcrUUIDList {@value ConstantsDoc#FIELD_ITEM_JCR_UUID_LIST}
     * @return FileDTO
     */
    FileDTO downloadMultiFile(String itemJcrUUIDList);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET}
     *
     * @param itemJcrUUID  {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return Boolean
     */
    Boolean deleteItemAsset(String itemJcrUUID, String assetJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_MULTI_ASSET}
     *
     * @param itemJcrUUID      {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param assetJcrUUIDList {@value ConstantsDoc#FIELD_ASSET_JCR_UUID_LIST}
     * @return Boolean
     */
    Boolean deleteItemAssetsMulti(String itemJcrUUID, String assetJcrUUIDList);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @return Object
     */
    Object deleteItemAssetVersion(String version, String assetJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_RESTORE_ASSET_VERSION}
     *
     * @param version      {@value ConstantsDoc#FIELD_ASSET_VERSION}
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param increaseType {@value ConstantsDoc#FIELD_INCREASE_TYPE}
     * @return Object
     */
    Object restoreItemAssetVersion(String version, String assetJcrUUID, String increaseType);

    /**
     * {@value ConstantsDoc#METHOD_UPDATE_ASSET_VERSION}
     *
     * @param assetJcrUUID {@value ConstantsDoc#FIELD_ASSET_JCR_UUID}
     * @param file         {@value ConstantsDoc#FIELD_FILE}
     * @return Object
     */
    Object updateItemAssetVersion(String assetJcrUUID, MultipartFile file);

    /**
     * {@value ConstantsDoc#METHOD_GET_ALL_ITEM_ASSET}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getAllItemAssets(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_RELATED_ITEMS}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return object
     */
    Object relatedItems(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_FAVORITE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object addFavorite(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_FAVORITE}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object removeFavorite(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_GET_ITEM_COLLABORATORS}
     *
     * @param itemJcrUUID {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @return Object
     */
    Object getCollaborators(String itemJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_ADD_ITEM_COLLABORATORS}
     *
     * @param itemJcrUUID        {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param profileJcrUUIDList {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID_LIST}
     * @param permission         {@value ConstantsDoc#FIELD_COLLABORATOR_PERMISSION}
     * @param notify             {@value ConstantsDoc#FIELD_COLLABORATOR_NOTIFY}
     * @param text               {@value ConstantsDoc#FIELD_COLLABORATOR_TEXT}
     * @return Object
     */
    Object addCollaborator(String itemJcrUUID, String profileJcrUUIDList, String permission, Boolean notify, String text);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_ITEM_COLLABORATOR}
     *
     * @param itemJcrUUID       {@value ConstantsDoc#FIELD_ITEM_JCR_UUID}
     * @param structuredJcrUUID {@value ConstantsDoc#FIELD_STRUCTURED_JCR_UUID}
     * @return Object
     */
    Object removeCollaborator(String itemJcrUUID, String structuredJcrUUID);

    /**
     * {@value ConstantsDoc#METHOD_EXECUTE_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return Object
     */
    Object executeRule(Object ruleDTO);

}
