package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.core.utils.ConstantsParameters;
import it.csa.sinergia.core.utils.ConstantsUrl;
import it.csa.sinergia.core.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class AdminServiceImpl implements AdminService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public AdminServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getMenuAdmin() {
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_MENU_ADMIN, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getRoles() {
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ADMIN_AVAILABLE_ROLES, new HttpHeaders(), Object.class);
    }

    @Override
    public Object pinMenu(String id) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ID, id);
        return restTemplate.postForObject(ConstantsUrl.UserManager.PIN_MENU_ADMIN, null, httpHeaders, Object.class);
    }

    @Override
    public Object unpinMenu(String id) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add(ConstantsParameters.ID, id);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.UNPIN_MENU_ADMIN, httpHeaders, Object.class);
    }

}
