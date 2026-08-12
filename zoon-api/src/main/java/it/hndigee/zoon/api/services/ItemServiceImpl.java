package it.hndigee.zoon.api.services;

import it.hndigee.zoon.api.utils.*;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ItemServiceImpl implements ItemService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public ItemServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getItemByJcrUUID(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_BY_JCR_UUID, requestHeaders, Object.class);
    }

    @Override
    public Object getNewItemActionsPermissions(String entityType, String containerJcrUUID, String jcrUUIDOrigin, String textOrigin) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerJcrUUID);
        requestHeaders.set(ConstantsParameters.JCRUUID_ORIGIN, jcrUUIDOrigin);
        requestHeaders.set(ConstantsParameters.TEXT_ORIGIN, textOrigin);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_NEW_ITEM.replace("{entityType}", entityType), requestHeaders, Object.class);
    }

    @Override
    public Object runActionOnItem(String containerJcrUUID, Object dataItem, String actionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerJcrUUID);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ITEM_ACTION, dataItem, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemHistories(String itemJcrUUID, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.Core.SEARCH_ITEM_HISTORY, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemNotesAttachs(String itemJcrUUID, Boolean note, Boolean attachment) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.NOTE, String.valueOf(note));
        requestHeaders.set(ConstantsParameters.ATTACHMENT, String.valueOf(attachment));
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_NOTE_AND_ATTACHMENT, requestHeaders, Object.class);
    }

    @Override
    public Boolean createItemNote(String itemJcrUUID, Object note) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean updateItemNote(String itemJcrUUID, String jcrUUID, Object note) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Core.PUT_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemNote(String itemJcrUUID, String jcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_NOTE, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveItemAttach(String itemJcrUUID, MultipartFile file) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_ATTACHMENT, fileDTO, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemAttach(String itemJcrUUID, String jcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ATTACHMENT, requestHeaders, Boolean.class);
    }

    @Override
    public Object getItemsVersions(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ASSET_VERSIONS, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemTags(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_TAGS, requestHeaders, Object.class);
    }

    @Override
    public Boolean associateItemTag(String itemJcrUUID, String tagJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagJcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSOCIATE_ITEM_TAG, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveItemTag(String itemJcrUUID, String tag) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.TAG, tag);
        return restTemplate.postForObject(ConstantsUrl.Core.CREATE_ITEM_TAG, null, requestHeaders, Boolean.class);
    }

    @Override
    public Object deleteItemTag(String itemJcrUUID, String tagJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagJcrUUID);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_TAG, requestHeaders, Object.class);
    }

    @Override
    public Object getItemWorkflowImage(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_WORKFLOW_IMAGE, requestHeaders, byte[].class);
    }

    @Override
    public Object findItemsReferenceByFilters(String limit, String entityType, Object filters, String searchId, String search, String propertyName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME, propertyName);
        return restTemplate.postForObject(ConstantsUrl.Core.REFERENCE_SEARCH_PAGED, filters, requestHeaders, Object.class);
    }

    @Override
    public Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME_LIST, propertyNameList);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_AVAILABLE_VALUES, requestHeaders, Object.class);
    }

    @Override
    public Object lockAsset(String jcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Core.LOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object unlockAsset(String jcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.JCRUUID, jcrUUID);
        return restTemplate.putForObject(ConstantsUrl.Core.UNlOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object uploadFile(MultipartFile file) {
        HttpHeaders requestHeaders = new HttpHeaders();
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.UPLOAD_TEMPORARY_FILE, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public FileDTO downloadFile(String assetJcrUUID, String version) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, assetJcrUUID);
        requestHeaders.set(ConstantsParameters.VERSION, version);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public FileDTO downloadMultiFile(String itemJcrUUIDList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID_LIST, itemJcrUUIDList);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_MULTI_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public Boolean deleteItemAsset(String itemJcrUUID, String assetJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetJcrUUID);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemAssetsMulti(String itemJcrUUID, String assetJcrUUIDList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID_LIST, assetJcrUUIDList);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET_MULTI, requestHeaders, Boolean.class);
    }

    @Override
    public Object deleteItemAssetVersion(String version, String assetJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetJcrUUID);
        return restTemplate.deleteForObject(ConstantsUrl.Core.ASSET_DELETE_VERSION, requestHeaders, Object.class);
    }

    @Override
    public Object restoreItemAssetVersion(String version, String assetJcrUUID, String increaseType) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetJcrUUID);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSET_RESTORE_VERSION, null, requestHeaders, Object.class);
    }

    @Override
    public Object updateItemAssetVersion(String assetJcrUUID, MultipartFile file) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID, assetJcrUUID);
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.ASSET_UPDATE_VERSION, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemAssets(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_ASSET, requestHeaders, Object.class);
    }

    @Override
    public Object relatedItems(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);

        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_RELATED, requestHeaders, Object.class);
    }

    @Override
    public Object addFavorite(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);

        return restTemplate.postForObject(ConstantsUrl.Core.ITEM_ADD_FAVORITE, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeFavorite(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);

        return restTemplate.deleteForObject(ConstantsUrl.Core.ITEM_REMOVE_FAVORITE, requestHeaders, Object.class);
    }

    @Override
    public Object getCollaborators(String itemJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);

        return restTemplate.getForObject(ConstantsUrl.Core.GET_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object addCollaborator(String itemJcrUUID, String profileJcrUUIDList, String permission, Boolean notify, String text) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.PROFILE_JCRUUID_LIST, profileJcrUUIDList);
        requestHeaders.set(ConstantsParameters.PERMISSION, permission);
        requestHeaders.set(ConstantsParameters.NOTIFY, String.valueOf(notify));
        requestHeaders.set(ConstantsParameters.TEXT, text);

        return restTemplate.postForObject(ConstantsUrl.Core.ADD_COLLABORATORS, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeCollaborator(String itemJcrUUID, String structuredJcrUUID) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemJcrUUID);
        requestHeaders.set(ConstantsParameters.STRUCTURED_JCRUUID, structuredJcrUUID);

        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object executeRule(Object ruleDTO) {
        HttpHeaders requestHeaders = new HttpHeaders();

        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_RULE, ruleDTO, requestHeaders, Object.class);
    }

}
