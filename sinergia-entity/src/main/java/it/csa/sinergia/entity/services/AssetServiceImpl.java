package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsMultilingual;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ASSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class AssetServiceImpl implements AssetService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param queryService {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public AssetServiceImpl(LogService mylog, QueryService queryService, RestTemplateB2B restTemplate) {
        this.mylog = mylog;
        this.queryService = queryService;
        this.restTemplate = restTemplate;
    }

    private final LogService mylog;

    private final QueryService queryService;

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getAllAssets(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ALL_ASSET, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Boolean deleteAssetById(String itemId, String assetId, String collectionName) {
        deleteAsset(itemId, assetId, collectionName);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteAssetMulti(String itemId, List<String> assetIdList, String collectionName) {
        // Recupero tutte le Label Multilingua utilizzate nel Documentale
        for (String assetId : assetIdList) {
            deleteAsset(itemId, assetId, collectionName);
        }
        return Boolean.TRUE;
    }

    private void deleteAsset(String itemId, String assetId, String collectionName) {
        LinkedHashMap<String, Object> itemForLog = queryService.getItemByIdForLog(itemId, collectionName);
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("containerId", itemId);
        queryParams.put("itemId", assetId);
        restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_ASSET, new HttpHeaders(), null, queryParams, Object.class);
        mylog.saveLogUser(ConstantsMultilingual.MSG_LOG_DELETE_ASSET, ConstantsMultilingual.MSG_LOG_DELETE_ASSET, itemForLog);
    }

    @Override
    public Object deleteAssetVersion(String assetId, String version, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", assetId);
        queryParams.put("version", version);
        queryParams.put("collectionName", collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_ASSET_VERSION, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object restoreAssetVersion(String assetId, String version, String increaseType, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", assetId);
        queryParams.put("version", version);
        queryParams.put("increaseType", increaseType);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.RESTORE_ASSET_VERSION, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object updateAssetVersion(String assetId, Object file, String increaseType, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", assetId);
        queryParams.put("increaseType", increaseType);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.UPDATE_ASSET_VERSION, file, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object upload(Object file) {
        return restTemplate.postForObject(ConstantsUrl.Framework.UPLOAD_TEMPORARY_FILE, file, new HttpHeaders(), Object.class);
    }

    @Override
    public Object setPrincipal(String itemId, String assetId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("assetId", assetId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.PRINCIPAL_ASSET, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object lock(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.LOCK_ASSET, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object unlock(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.UNLOCK_ASSET, null, new HttpHeaders(), null, queryParams, Object.class);
    }

}
