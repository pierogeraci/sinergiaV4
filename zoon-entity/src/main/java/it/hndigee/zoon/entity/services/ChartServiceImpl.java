package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_CHART}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ChartServiceImpl implements ChartService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public ChartServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getUserProfileToDoChart() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_CHART_TODO_LIST, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getUserProfileToDoOthersChart() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_CHART_TODO_LIST_OTHER, new HttpHeaders(), Object.class);
    }

}
