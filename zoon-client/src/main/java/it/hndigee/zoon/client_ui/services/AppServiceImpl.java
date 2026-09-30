package it.hndigee.zoon.client_ui.services;

import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.client_ui.utils.ConstantsUrl;
import it.hndigee.zoon.client_ui.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class AppServiceImpl implements AppService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public AppServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getAppsUserProfile() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_APP, new HttpHeaders(), Object.class);
    }

}
