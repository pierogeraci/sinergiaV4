package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import it.csa.sinergia.client_doc.utils.ConstantsUrl;
import it.csa.sinergia.client_doc.utils.RestTemplateB2B;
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
