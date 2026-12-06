package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.dto.RuleDTO;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import it.csa.sinergia.utils.exceptions.TechnicalException;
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
    public LinkedHashMap<String, Object> runActionOnItems(String actionName, List<String> itemIdList, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("actionName", actionName);
        queryParams.put("collectionName", collectionName);
        LinkedHashMap<String, Object> objectDTO = new LinkedHashMap<>();
        objectDTO.put("itemIdList", itemIdList);
        // L'engine restituisce un riepilogo (status, conteggi, results, failures); le versioni
        // precedenti restituivano la sola lista dei risultati riusciti. Leggere la risposta come
        // Object permette di accettare entrambe le forme invece di fallire in deserializzazione.
        Object engineResponse = restTemplate.postForObject(ConstantsUrl.Framework.EXECUTE_ACTION_MULTI, objectDTO, new HttpHeaders(), null, queryParams, Object.class);
        int requestedCount = itemIdList != null ? itemIdList.size() : 0;
        LinkedHashMap<String, Object> summary = normalizeMultiActionResponse(engineResponse, requestedCount);

        Object results = summary.get(RESULTS);
        if (results instanceof List<?>) {
            for (Object result : (List<?>) results) {
                if (result instanceof Map<?, ?>) {
                    Map<String, Object> resultMap = (Map<String, Object>) result;
                    Object logMap = resultMap.remove("log");
                    if (logMap instanceof Map<?, ?>) {
                        mylog.saveLogUserAction(new LinkedHashMap<>((Map<String, Object>) logMap));
                    }
                }
            }
        }
        if (!COMPLETED.equals(summary.get(STATUS))) {
            log.warn("Multi action '{}' on '{}': status {}, {} of {} items succeeded, failures {}",
                    actionName, collectionName, summary.get(STATUS), summary.get(SUCCEEDED_COUNT),
                    summary.get(REQUESTED_COUNT), summary.get(FAILURES));
        }
        return summary;
    }

    /**
     * Riporta la risposta dell'engine alla forma di riepilogo, ricalcolando lo stato dai conteggi
     * quando assente o incoerente. Una risposta non interpretabile è un errore tecnico.
     */
    static LinkedHashMap<String, Object> normalizeMultiActionResponse(Object engineResponse, int requestedCount) {
        List<Object> results;
        List<Object> failures = new ArrayList<>();
        int requested = requestedCount;
        if (engineResponse instanceof Map<?, ?>) {
            Map<?, ?> map = (Map<?, ?>) engineResponse;
            Object rawResults = map.get(RESULTS);
            if (rawResults != null && !(rawResults instanceof List<?>)) {
                throw new TechnicalException();
            }
            results = rawResults != null ? new ArrayList<>((List<?>) rawResults) : new ArrayList<>();
            if (map.get(FAILURES) instanceof List<?>) {
                failures.addAll((List<?>) map.get(FAILURES));
            }
            if (map.get(REQUESTED_COUNT) instanceof Number) {
                requested = Math.max(requested, ((Number) map.get(REQUESTED_COUNT)).intValue());
            }
        } else if (engineResponse instanceof List<?>) {
            results = new ArrayList<>((List<?>) engineResponse);
        } else {
            throw new TechnicalException();
        }
        int succeeded = results.size();
        requested = Math.max(requested, succeeded);
        int failed = requested - succeeded;
        String status = failed == 0 && succeeded > 0 ? COMPLETED : succeeded == 0 ? "FAILED" : "PARTIAL";

        LinkedHashMap<String, Object> summary = new LinkedHashMap<>();
        summary.put(STATUS, status);
        summary.put(REQUESTED_COUNT, requested);
        summary.put(SUCCEEDED_COUNT, succeeded);
        summary.put("failedCount", failed);
        summary.put(RESULTS, results);
        summary.put(FAILURES, failures);
        return summary;
    }

    private static final String STATUS = "status";
    private static final String COMPLETED = "COMPLETED";
    private static final String RESULTS = "results";
    private static final String FAILURES = "failures";
    private static final String REQUESTED_COUNT = "requestedCount";
    private static final String SUCCEEDED_COUNT = "succeededCount";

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
