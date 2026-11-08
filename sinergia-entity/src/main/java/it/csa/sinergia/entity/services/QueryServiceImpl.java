package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_QUERY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class QueryServiceImpl implements QueryService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public QueryServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public LinkedHashMap<String, Object> getItemByIdForLog(String itemId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("collectionName", collectionName);
        return (LinkedHashMap<String, Object>) restTemplate.getForObject(ConstantsUrl.Framework.GET_ITEM_FOR_LOG.replace("{itemId}", itemId), new HttpHeaders(), null, queryParams, LinkedHashMap.class);
    }

}
