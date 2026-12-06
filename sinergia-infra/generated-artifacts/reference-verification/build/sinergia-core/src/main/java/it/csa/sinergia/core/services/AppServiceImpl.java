package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;
import it.csa.sinergia.core.utils.ConstantsParameters;
import it.csa.sinergia.core.utils.ConstantsUrl;
import it.csa.sinergia.core.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
@SuppressWarnings("unchecked")
public class AppServiceImpl implements AppService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public AppServiceImpl(JcrEntityService jcrEntityService, RestTemplateB2B restTemplate) {
        this.jcrEntityService = jcrEntityService;
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    private final JcrEntityService jcrEntityService;

    // App Default code
    private final String APP_DEFAULT_CODE = "app-system";

    @Override
    public Object getAdminApp(String id) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.add(ConstantsParameters.ID, id);
        LinkedHashMap<String, Object> appDTO = (LinkedHashMap<String, Object>) restTemplate.getForObject(ConstantsUrl.UserManager.GET_ADMIN_APP, requestHeaders, Object.class);
        return addEntityLabelToApp(appDTO);
    }

    @Override
    public Object createApp(Object appObject) {
        return restTemplate.postForObject(ConstantsUrl.UserManager.POST_ADMIN_APP, appObject, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateAppAdmin(String id, Object appObject) {
        HttpHeaders requestHeader = new HttpHeaders();
        requestHeader.add(ConstantsParameters.ID, id);
        return restTemplate.putForObject(ConstantsUrl.UserManager.PUT_ADMIN_APP, appObject, requestHeader, Object.class);
    }

    @Override
    public Object updateAppClient(String code, Object appObject) {
        HttpHeaders requestHeader = new HttpHeaders();
        requestHeader.add(ConstantsParameters.CODE, code);
        return restTemplate.putForObject(ConstantsUrl.UserManager.UPDATE_CLIENT_APP, appObject, requestHeader, Object.class);
    }

    @Override
    public Object updateLastOpenApp(String code) {
        HttpHeaders requestHeader = new HttpHeaders();
        requestHeader.add(ConstantsParameters.CODE, code);
        return restTemplate.putForObject(ConstantsUrl.UserManager.UPDATE_LAST_OPEN_APP, null, requestHeader, Object.class);
    }

    @Override
    public Object deleteApp(String id) {
        HttpHeaders requestHeader = new HttpHeaders();
        requestHeader.add(ConstantsParameters.ID, id);
        return restTemplate.deleteForObject(ConstantsUrl.UserManager.DELETE_ADMIN_APP, requestHeader, Object.class);
    }

    @Override
    public Object getAllPagedApps(String search, String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = this.getHttpHeadersSearch(search, limit, offset, orderBy, type);
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ADMIN_APP_SEARCH_PAGED, requestHeaders, Object.class);
    }

    private HttpHeaders getHttpHeadersSearch(String search, String limit, String offset, String orderBy, String type) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        requestHeaders.set(ConstantsParameters.LIMIT, limit);
        requestHeaders.set(ConstantsParameters.OFFSET, offset);
        requestHeaders.set(ConstantsParameters.ORDER_BY, orderBy);
        requestHeaders.set(ConstantsParameters.TYPE, type);
        return requestHeaders;
    }

    private Object addEntityLabelToApp(LinkedHashMap<String, Object> appDTO) {
        List<LinkedHashMap<Object, Object>> listEntityJcr = (List<LinkedHashMap<Object, Object>>) jcrEntityService.getEntitiesCustomDefinition();

        List<LinkedHashMap<Object, Object>> entityListDTO = (List<LinkedHashMap<Object, Object>>) appDTO.get("entityList");

        for (LinkedHashMap<Object, Object> entityApp : entityListDTO) {
            Object key = entityApp.get("key");
            for (LinkedHashMap<Object, Object> entityJcr : listEntityJcr) {
                if (key.equals(entityJcr.get("key"))) {
                    Object label = entityJcr.get("labelMultilingual");
                    entityApp.put("labelMultilingual", label);
                    entityApp.put("subtitleMultilingual", entityJcr.get("subtitleMultilingual"));
                    break;
                }
            }
        }
        return appDTO;
    }

    @Override
    public Object getAppsByProfile() {

        List<LinkedHashMap<String, Object>> appProfileList = (List<LinkedHashMap<String, Object>>) restTemplate.getForObject(ConstantsUrl.UserManager.GET_CLIENT_APP_ALL, new HttpHeaders(), Object.class);

        // Recupera la lista degli entities visualizzabili per il profilo corrente
        List<LinkedHashMap<String, Object>> entityListVisible = (List<LinkedHashMap<String, Object>>) jcrEntityService.getEntitiesCustomDefinitionForProfile();

        // Valorizza la property labelMultilingual  per gli entities delle app ed elimina dalle apps gli entity non visualizzabili dal profilo corrente
        for (LinkedHashMap<String, Object> appProfileDTO : appProfileList) {

            // Aggiunge tutti gli entities visibili all'utente all'app di default
            if (appProfileDTO.get("code").equals(APP_DEFAULT_CODE)) {
                appProfileDTO.put("entityList", entityListVisible);
                break;
            }

            List<LinkedHashMap<Object, Object>> entityAppProfileListDTO = (List<LinkedHashMap<Object, Object>>) appProfileDTO.get("entityList");
            List<LinkedHashMap<Object, Object>> entitiesVerified = new ArrayList<>();

            for (LinkedHashMap<Object, Object> entityApp : entityAppProfileListDTO) {
                Object key = entityApp.get("key");

                for (LinkedHashMap<String, Object> entityVisible : entityListVisible) {
                    if (key.equals(entityVisible.get("key"))) {
                        Object label = entityVisible.get("labelMultilingual");
                        entityApp.put("labelMultilingual", label);
                        entityApp.put("subtitleMultilingual", entityVisible.get("subtitleMultilingual"));
                        // Il Client instrada il tab verso la vista gerarchica a cartelle in base a
                        // questo flag: senza il riporto qui, le app diverse da quella di default
                        // (che riusano entityListVisible così com'è) perderebbero l'informazione.
                        entityApp.put("sinergiaFolder", entityVisible.get("sinergiaFolder"));

                        entitiesVerified.add(entityApp);
                        break;
                    }
                }

                appProfileDTO.put("entityList", entitiesVerified);
            }
        }

        return appProfileList;
    }

}
