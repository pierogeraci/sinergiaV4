package it.csa.sinergia.engine.application.inputport;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public interface TagAndFavoriteUseCase {

    LinkedHashMap<String, Object> createTag(String tagText, String itemId, String tenantId, Map<String, Object> currentUserInfo, String collectionName);

    List<LinkedHashMap<String, Object>> getAllTagByProfile(String tenantId, Map<String, Object> currentUserInfo);

    Boolean deleteTag(String tagId, String tenantId);

    List<LinkedHashMap<String, Object>> getAllTagByProfileAndItem(String itemId, String tenantId, Map<String, Object> currentUserInfo);

    Boolean associateTagItem(String tagId, String itemId, String tenantId, Map<String, Object> currentUserInfo, String collectionName);

    Boolean removeAssociationTagItem(String tagId, String itemId, String tenantId, Map<String, Object> currentUserInfo);

    Boolean addFavorite(String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo);

    Boolean removeFavorite(String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo);
}
