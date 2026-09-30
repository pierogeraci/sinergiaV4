package it.hndigee.zoon.client_ui.services;

import it.hndigee.zoon.client_ui.utils.ConstantsDoc;
import it.hndigee.zoon.client_ui.utils.ConstantsParameters;
import it.hndigee.zoon.client_ui.utils.ConstantsUrl;
import it.hndigee.zoon.client_ui.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_ZOON_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ConfigServiceImpl implements ConfigService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public ConfigServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Boolean setUserCurrentLanguage(String language) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.LANGUAGE, language);
        return restTemplate.putForObject(ConstantsUrl.Core.PUT_USER_LANGUAGE, null, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean setUserConfigNotifications(String notificationQuantityMax, String notificationQuantityValidity) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.NOTIFICATION_QUANTITY_MAX, notificationQuantityMax);
        requestHeaders.set(ConstantsParameters.NOTIFICATION_QUANTITY_VALIDITY, notificationQuantityValidity);
        return restTemplate.putForObject(ConstantsUrl.Core.UPDATE_USER_CONFIG_NOTIFICATION, null, requestHeaders, Boolean.class);
    }

    @Override
    public Object getUserConfig() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_USER_CONFIG, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getOrganizationLogo() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ORGANIZATION_LOGO, new HttpHeaders(), String.class);
    }

    @Override
    public Object getFilterConfigsActive() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_CONFIG_FILTER_ACTIVE, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getWidgetsConfigs() {
        return restTemplate.getForObject(ConstantsUrl.Core.GET_CONFIG_WIDGET, new HttpHeaders(), Object.class);
    }

}
