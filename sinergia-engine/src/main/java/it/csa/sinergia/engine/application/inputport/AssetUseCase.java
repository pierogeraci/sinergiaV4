package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.VersionDTO;

import java.util.LinkedHashMap;
import java.util.List;

public interface AssetUseCase {
    boolean hasEmbeddedSinergiaDocContent(String entityName, String tenantId);

    Boolean uploadAssetNewVersion(FileModel fileModel, String collectionName);

    List<VersionDTO> getItemVersions(String itemId, String collectionName, String tenantId);

    Object restoreVersionAsset(String itemId, String version, String increaseType, String collectionName, String tenantId, String currentUser);

    Boolean deleteItemVersion(String itemId, String version, String collectionName, String tenantId, String currentUser);

    Boolean setPrincipalAsset(String itemId, String assetId, String collectionName, String tenantId);

    Object lockVersionableAsset(String itemId, String collectionName, String tenantId, String currentUser);

    Object unlockVersionableAsset(String jcrUUID, String collectionName, String tenantId, String currentUser);

    LinkedHashMap<String, Object> getAssets(
            String itemId,
            String collectionName,
            String tenantId,
            String currentProfileId);
}
