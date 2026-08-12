package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_JCR_AUTH}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@SuppressWarnings("unchecked")
@Slf4j
@Service
public class JcrAuthServiceImpl implements JcrAuthService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public JcrAuthServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public String loginJcrAuth(String usernameAdmin, String passwordAdmin) {
        LinkedHashMap<String, String> loginMap = new LinkedHashMap<>();
        loginMap.put("userName", usernameAdmin);
        loginMap.put("password", passwordAdmin);
        loginMap.put("workspace", "default");
        LinkedHashMap<String, String> tokenResponse = restTemplate.postForObject(ConstantsUrl.Framework.LOGIN, loginMap, new HttpHeaders(), LinkedHashMap.class);
        assert tokenResponse != null;
        return tokenResponse.get("token");
    }

    @Override
    public void logoutJcrAuth() {
        try {
            restTemplate.getForObject(ConstantsUrl.Framework.LOGOUT, new HttpHeaders(), Void.class);
        } catch (Exception e) {
            log.error(ConstantsDoc.DOC_LOGOUT_DOCUMENTALE);
        }
    }
}
