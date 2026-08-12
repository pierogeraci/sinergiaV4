package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_TAG_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class TagServiceImpl implements TagService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public TagServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getAllTagsByProfile() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ALL_TAGS, new HttpHeaders(), Object.class);
    }

    @Override
    public Object deleteTag(String tagId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("tagId", tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_TAG, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object createTag(String tag, String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("tag", tag);
        queryParams.put("collectionName", collectionName);
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_TAG, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getAllTagsByUserProfileItem(String itemId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ALL_ITEM_TAGS, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object associateTagItem(String tagId, String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("tagId", tagId);
        queryParams.put("collectionName", collectionName);
        return restTemplate.putForObject(ConstantsUrl.Framework.ASSOCIATE_ITEM_TAG, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object removeAssociationTagItem(String itemId, String tagId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("tagId", tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.REMOVE_ITEM_TAG, new HttpHeaders(), null, queryParams, Object.class);
    }

}
