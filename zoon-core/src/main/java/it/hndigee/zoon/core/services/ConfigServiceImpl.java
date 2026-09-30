package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.model.dto.UserConfigDTO;
import it.hndigee.zoon.core.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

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
    public Object getOrganizationLogo() {
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        return restTemplate.getForObject(ConstantsUrl.UserManager.GET_ORGANIZATION_LOGO.replace("{idOrganization}", String.valueOf(idOrganization)), new HttpHeaders(), String.class);
    }

    @Override
    public Boolean configUserSetCurrentLanguage(String language) {
        UserConfigDTO objectDTO = this.getUserConfig();
        if (objectDTO != null) {
            objectDTO.setApplicationLanguage(language);
            restTemplate.putForObject(ConstantsUrl.Configurator.PUT_USER_CONFIG.replace("{id}", String.valueOf(objectDTO.getId())), objectDTO, new HttpHeaders(), Object.class);
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    @Override
    public Boolean configUserSetNotifications(String notificationQuantityMax, String notificationQuantityValidity) {
        UserConfigDTO objectDTO = this.getUserConfig();
        if (objectDTO != null) {
            objectDTO.setNotificationQuantityMax(Long.valueOf(notificationQuantityMax));
            objectDTO.setNotificationQuantityValidity(Long.valueOf(notificationQuantityValidity));
            restTemplate.putForObject(ConstantsUrl.Configurator.PUT_USER_CONFIG.replace("{id}", String.valueOf(objectDTO.getId())), objectDTO, new HttpHeaders(), Object.class);
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    @Override
    public UserConfigDTO getUserConfig() {
        Long idUser = RequestContext.getContext().getAuthInfo().getIdUser();
        UserConfigDTO objectDTO;
        try {
            var responseMap = restTemplate.getForObject(ConstantsUrl.Configurator.GET_USER_CONFIG.replace("{idUser}", String.valueOf(idUser)), new HttpHeaders(), LinkedHashMap.class);
            assert responseMap != null;
            objectDTO = new UserConfigDTO();
            objectDTO.setId(Long.valueOf((Integer) responseMap.get("id")));
            objectDTO.setApplicationLanguage((String) responseMap.get("applicationLanguage"));
            objectDTO.setIdUser(Long.valueOf((Integer) responseMap.get("idUser")));
            objectDTO.setNotificationQuantityMax(Long.valueOf((Integer) responseMap.get("notificationQuantityMax")));
            objectDTO.setNotificationQuantityValidity(Long.valueOf((Integer) responseMap.get("notificationQuantityValidity")));
        } catch (NotFoundException ex) {
            // Registro la configurazione di DEFAULT dell'Utente, se configurazione non trovata
            objectDTO = new UserConfigDTO();
            objectDTO.setApplicationLanguage(Multilingual.IT);
            objectDTO.setIdUser(idUser);
            objectDTO.setNotificationQuantityMax(ConstantsParameters.DEFAULT_QTA_USER_NOTIFY);
            objectDTO.setNotificationQuantityValidity(ConstantsParameters.DEFAULT_VALITY_USER_NOTIFY_IN_MONTHS);
            var responseMap = restTemplate.postForObject(ConstantsUrl.Configurator.POST_USER_CONFIG, objectDTO, new HttpHeaders(), LinkedHashMap.class);
            assert responseMap != null;
            objectDTO.setId(Long.valueOf((Integer) responseMap.get("id")));
        }
        return objectDTO;
    }

    @Override
    public FrameworkServerConfigDTO getFrameworkServerConfig() {
        return this.getFrameworkServerConfigByOrganization(String.valueOf(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()));
    }

    @Override
    public FrameworkServerConfigDTO getFrameworkServerConfigByOrganization(String idOrganization) {
        FrameworkServerConfigDTO frameworkServerConfigDTO = restTemplate.getForObject(ConstantsUrl.Configurator.GET_FRAMEWORK_CONFIG_BY_ID_ORGANIZATION.replace("{idOrganization}", idOrganization), new HttpHeaders(), FrameworkServerConfigDTO.class);
        return mapFrameworkServerConfigDTO(frameworkServerConfigDTO);
    }

    @Override
    public FrameworkServerConfigDTO getFrameworkServerConfigByDomainUrl(String domainUrl) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.DOMAIN_URL, domainUrl);
        FrameworkServerConfigDTO frameworkServerConfigDTO = restTemplate.getForObject(ConstantsUrl.Configurator.GET_FRAMEWORK_CONFIG_BY_DOMAIN_URL, requestHeaders, FrameworkServerConfigDTO.class);
        return mapFrameworkServerConfigDTO(frameworkServerConfigDTO);
    }

    @Override
    public List<FrameworkServerConfigDTO> getAllFrameworkServerConfig() {
        FrameworkServerConfigDTO[] frameworkServerConfigDTOS = restTemplate.getForObject(ConstantsUrl.Configurator.GET_ALL_FRAMEWORK_CONFIG, new HttpHeaders(), FrameworkServerConfigDTO[].class);
        List<FrameworkServerConfigDTO> frameworkServerConfigDTOList = new ArrayList<>();
        for (FrameworkServerConfigDTO frameworkServerConfigDTO : frameworkServerConfigDTOS) {
            frameworkServerConfigDTOList.add(mapFrameworkServerConfigDTO(frameworkServerConfigDTO));
        }
        return frameworkServerConfigDTOList;
    }

    private FrameworkServerConfigDTO mapFrameworkServerConfigDTO(FrameworkServerConfigDTO frameworkServerConfigDTO) {
        frameworkServerConfigDTO.setPasswordAdmin(ProtectionUtils.deCriptaAES(frameworkServerConfigDTO.getPasswordAdmin()));
        return frameworkServerConfigDTO;
    }

    @Override
    public Object saveMailTemplateAttachment(Object objectDTO) {
        return restTemplate.postForObject(ConstantsUrl.Configurator.POST_TEMPLATE_ATTACHMENT, objectDTO, new HttpHeaders(), Object.class);
    }

    @Override
    public Boolean configUserSetEntityTableVisibleColumns(String entityType, Object entityTableConfig) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        return restTemplate.postForObject(ConstantsUrl.UserManager.SET_ENTITY_VISIBLE_COLUMN, entityTableConfig, requestHeaders, Boolean.class);
    }

    @Override
    public Object getFilterConfigsActive() {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ID_ORGANIZATION, String.valueOf(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()));
        return restTemplate.getForObject(ConstantsUrl.Configurator.GET_CONFIG_FILTER_ACTIVE, requestHeaders, Object.class);
    }

}
