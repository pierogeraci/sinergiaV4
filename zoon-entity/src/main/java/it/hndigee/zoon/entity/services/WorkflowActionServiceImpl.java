package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.dto.RuleDTO;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsResponse;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ACTION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class WorkflowActionServiceImpl implements WorkflowActionService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public WorkflowActionServiceImpl(RestTemplateB2B restTemplate, LogService mylog) {
        this.restTemplate = restTemplate;
        this.mylog = mylog;
    }

    private final RestTemplateB2B restTemplate;

    private final LogService mylog;

    @Override
    public List<LinkedHashMap<String, Object>> runActionOnItems(String actionName, List<String> itemIdList, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("actionName", actionName);
        queryParams.put("collectionName", collectionName);
        LinkedHashMap<String, Object> objectDTO = new LinkedHashMap<>();
        objectDTO.put("itemIdList", itemIdList);
        List<LinkedHashMap<String, Object>> responseList = (List<LinkedHashMap<String, Object>>) restTemplate.postForObject(ConstantsUrl.Framework.EXECUTE_ACTION_MULTI, objectDTO, new HttpHeaders(), null, queryParams, List.class);

        if (responseList == null) {
            responseList = new ArrayList<>();
        }
        for (LinkedHashMap<String, Object> response : responseList) {
            mylog.saveLogUserAction((LinkedHashMap<String, Object>) response.get("log"));
            response.remove("log");
        }
        if (responseList.size() == 0) {
            throw new TechnicalException();
        }
        if (responseList.size() != itemIdList.size()) {
            throw new PreconditionFailedException(ConstantsResponse.PARTIAL_MULTI_ACTION_EXCEPTION.getCode(), ConstantsResponse.PARTIAL_COLLABORATOR_EXCEPTION.getMessageMultilingual());
        }
        return responseList;
    }

    @Override
    public LinkedHashMap<String, Object> runActionOnItemDetail(String actionName, Object item, String containerId, String processId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("containerId", containerId);
        queryParams.put("actionName", actionName);
        queryParams.put("processId", processId);
        LinkedHashMap<String, Object> response = (LinkedHashMap<String, Object>) restTemplate.postForObject(ConstantsUrl.Framework.EXECUTE_ACTION, item, new HttpHeaders(), null, queryParams, LinkedHashMap.class);
        mylog.saveLogUserAction((LinkedHashMap<String, Object>) response.get("log"));
        response.remove("log");
        return response;
    }

    @Override
    public Object executeRule(RuleDTO ruleDTO) {
        return restTemplate.postForObject(ConstantsUrl.Framework.EXECUTE_RULE, ruleDTO, new HttpHeaders(), Object.class);
    }

}
