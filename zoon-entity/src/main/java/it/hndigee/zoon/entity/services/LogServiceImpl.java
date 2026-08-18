package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.config.ConfigUrlProperties;
import it.hndigee.zoon.entity.model.dto.MyUserLogDTO;
import it.hndigee.zoon.entity.repository.EntityRepository;
import it.hndigee.zoon.entity.utils.Constants;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsMultilingual;
import it.hndigee.zoon.entity.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_LOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class LogServiceImpl implements LogService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate  {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     * @param urlProperties {@value ConstantsDoc#DOC_USED_CONFIG_PROPERTIES}
     */
    @Autowired
    public LogServiceImpl(RestTemplate restTemplate, ConfigUrlProperties urlProperties, EntityRepository entityRepository, BuildProperties buildProperties) {
        this.restTemplate = restTemplate;
        this.urlProperties = urlProperties;
        this.entityRepository = entityRepository;
        this.buildProperties = buildProperties;
    }

    private final RestTemplate restTemplate;

    private final ConfigUrlProperties urlProperties;

    private final EntityRepository entityRepository;

    private final BuildProperties buildProperties;

    @Override
    public void saveLogUser(Multilingual activity, Multilingual description, LinkedHashMap<String, Object> item) {
        try {
            String entityColor = this.getColorItemByentityName((String) item.get("entityName"), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
            saveLogUser(activity, description, (String) item.get(ConstantsParameters.ITEM_ID), (String) item.get(ConstantsParameters.PROPERTY_TITLE), (String) item.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME), entityColor, new Multilingual((LinkedHashMap<String, Object>) item.get(ConstantsParameters.PROPERTY_STATE)));
        } catch (Exception ex) {
            log.error("Error in saving user logs", ex);
        }
    }

    @Override
    public void saveLogUserAction(LinkedHashMap<String, Object> logMap) {
        try {
            Multilingual activity = ConstantsMultilingual.MSG_LOG_GENERIC_ACTION_SUCCESS;
            Multilingual description = ConstantsMultilingual.MSG_LOG_ACTION_SUCCESS.build(new Multilingual((LinkedHashMap<String, Object>) logMap.get("actionNameMultilingual")));

            saveLogUser(activity, description, (String) logMap.get("itemId"), (String) logMap.get("title"), (String) logMap.get("entityName"), (String) logMap.get("entityColor"), new Multilingual((LinkedHashMap<String, Object>) logMap.get("stateMultilingual")));
        } catch (Exception ex) {
            log.error("Error in saving user logs", ex);
        }
    }

    private void saveLogUser(Multilingual activity, Multilingual description, String itemId, String title, String entityName, String entityColor, Multilingual workflowState) {
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();

        MyUserLogDTO myUserLogDTO = new MyUserLogDTO();
        myUserLogDTO.setLevel(Constants.LEVEL_INFO.getValue());
        myUserLogDTO.setSystem(buildProperties.getName());
        myUserLogDTO.setActivityMultilingual(activity.toString());
        myUserLogDTO.setDescriptionMultilingual(description.toString());
        myUserLogDTO.setAdditionalData("{\"" + ConstantsParameters.PROPERTY_TITLE + "\":\"" + title + "\",\"" + ConstantsParameters.PROPERTY_ENTITY_JCR_NAME + "\":\"" + entityName + "\",\"" + ConstantsParameters.PROPERTY_ENTITY_COLOR + "\":\"" + entityColor + "\"}");
        // Normalise: ensure both "it" and "en" keys are always present so the
        // Angular Storia tab never gets undefined for the active language.
        Multilingual normalisedState = new Multilingual(
                workflowState.getIt() != null ? workflowState.getIt() : workflowState.getEn(),
                workflowState.getEn() != null ? workflowState.getEn() : workflowState.getIt()
        );
        myUserLogDTO.setAdditionalDataMultilingual("{\"" + ConstantsParameters.PROPERTY_STATE + "\":" + normalisedState.toString() + "}");
        // TODO sostituire con titleUser
        String nominative = buildNominative(authInfo.getFirstname(), authInfo.getLastname(), authInfo.getUsername());
        myUserLogDTO.setAdditionalUserData("{\"" + ConstantsParameters.PROPERTY_NOMINATIVE + "\":\"" + nominative + "\"}");
        myUserLogDTO.setAdditionalUserDataMultilingual("{\"" + ConstantsParameters.PROPERTY_ROLE + "\": \"" + authInfo.getTitleRole() + "\"}");
        myUserLogDTO.setIdDataAssociated(itemId);
        myUserLogDTO.setIdOwner(frameworkServerConfig.getIdOrganization());
        myUserLogDTO.setIdUserProfile(authInfo.getIdProfile());
        myUserLogDTO.setUsername(authInfo.getUsername());
        this.saveUserLogManager(myUserLogDTO);
    }

    private void saveUserLogManager(MyUserLogDTO myUserLogDTO) {
        restTemplate.exchange(urlProperties.getLogManager().concat(Constants.URL_LOG_USERS.getValue()), HttpMethod.POST, new HttpEntity<>(myUserLogDTO, new HttpHeaders()), Object.class);
    }

    private String getColorItemByentityName(String entityType, Long idOrganization) {
        return entityRepository.getByNameEqualsAndIdOwnerEquals(entityType, idOrganization).getColor();
    }

    /**
     * Builds a display name from first/last name, falling back to username when either part is null.
     */
    private static String buildNominative(String firstname, String lastname, String username) {
        String first = (firstname != null && !firstname.isBlank()) ? firstname.trim() : "";
        String last  = (lastname  != null && !lastname.isBlank())  ? lastname.trim()  : "";
        String full  = (first + " " + last).trim();
        if (!full.isEmpty()) {
            return full;
        }
        return (username != null && !username.isBlank()) ? username.trim() : "";
    }

}
