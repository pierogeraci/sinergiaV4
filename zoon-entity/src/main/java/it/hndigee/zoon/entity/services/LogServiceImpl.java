package it.hndigee.zoon.entity.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Map;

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

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public void saveLogUser(Multilingual activity, Multilingual description, LinkedHashMap<String, Object> item) {
        try {
            String entityColor = this.getColorItemByentityName((String) item.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
            saveLogUser(activity, description, (String) item.get(ConstantsParameters.ITEM_ID), (String) item.get(ConstantsParameters.PROPERTY_TITLE), (String) item.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME), entityColor, toMultilingual(item.get(ConstantsParameters.PROPERTY_STATE)));
        } catch (Exception ex) {
            log.error("Error in saving user logs", ex);
        }
    }

    @Override
    public void saveLogUserAction(LinkedHashMap<String, Object> logMap) {
        try {
            Multilingual activity = ConstantsMultilingual.MSG_LOG_GENERIC_ACTION_SUCCESS;
            Multilingual description = ConstantsMultilingual.MSG_LOG_ACTION_SUCCESS.build(toMultilingual(logMap.get("actionNameMultilingual")));

            saveLogUser(activity, description, (String) logMap.get(ConstantsParameters.ITEM_ID), (String) logMap.get(ConstantsParameters.PROPERTY_TITLE), (String) logMap.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME), (String) logMap.get("entityColor"), toMultilingual(logMap.get("stateMultilingual")));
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
        if (title == null || title.isBlank()) {
            // Il titolo mostrato nella Storia arriva solo da qui: se manca la voce resta muta,
            // quindi va segnalato invece di finire nel log come valore vuoto silenzioso.
            log.warn("Log utente senza titolo per l'item {} (entity {})", itemId, entityName);
        }
        LinkedHashMap<String, Object> additionalData = new LinkedHashMap<>();
        additionalData.put(ConstantsParameters.PROPERTY_TITLE, blankToNull(title));
        additionalData.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, blankToNull(entityName));
        additionalData.put(ConstantsParameters.PROPERTY_ENTITY_COLOR, blankToNull(entityColor));
        myUserLogDTO.setAdditionalData(toJsonObject(additionalData));
        // Normalise: ensure both "it" and "en" keys are always present so the
        // Angular Storia tab never gets undefined for the active language.
        Multilingual normalisedState = new Multilingual(
                workflowState.getIt() != null ? workflowState.getIt() : workflowState.getEn(),
                workflowState.getEn() != null ? workflowState.getEn() : workflowState.getIt()
        );
        myUserLogDTO.setAdditionalDataMultilingual("{\"" + ConstantsParameters.PROPERTY_STATE + "\":" + normalisedState.toString() + "}");
        // TODO sostituire con titleUser
        String nominative = buildNominative(authInfo.getFirstname(), authInfo.getLastname(), authInfo.getUsername());
        LinkedHashMap<String, Object> additionalUserData = new LinkedHashMap<>();
        additionalUserData.put(ConstantsParameters.PROPERTY_NOMINATIVE, blankToNull(nominative));
        myUserLogDTO.setAdditionalUserData(toJsonObject(additionalUserData));
        LinkedHashMap<String, Object> additionalUserDataMultilingual = new LinkedHashMap<>();
        // titleRole è assente in modalità local (nessun campo label nel DB dei ruoli):
        // si aggiunge la chiave solo quando il valore è presente per evitare role:null
        // nei log, che causerebbe TypeError nel template Angular durante la storia.
        String titleRole = blankToNull(authInfo.getTitleRole());
        if (titleRole != null) {
            additionalUserDataMultilingual.put(ConstantsParameters.PROPERTY_ROLE, titleRole);
        }
        myUserLogDTO.setAdditionalUserDataMultilingual(toJsonObject(additionalUserDataMultilingual));
        myUserLogDTO.setIdDataAssociated(itemId);
        myUserLogDTO.setIdOwner(frameworkServerConfig.getIdOrganization());
        myUserLogDTO.setIdUserProfile(authInfo.getIdProfile());
        myUserLogDTO.setUsername(authInfo.getUsername());
        this.saveUserLogManager(myUserLogDTO);
    }

    /**
     * Converte in {@link Multilingual} un valore multilingua arrivato da un altro microservizio,
     * che può mancare del tutto (item senza workflow, azione senza etichetta).
     *
     * <p>Senza questa conversione un valore assente faceva fallire l'intera registrazione del log,
     * e l'attività dell'utente spariva dalla Storia.</p>
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Multilingual toMultilingual(Object value) {
        if (value instanceof LinkedHashMap) {
            return new Multilingual((LinkedHashMap) value);
        }
        if (value instanceof Map) {
            return new Multilingual(new LinkedHashMap<>((Map<String, Object>) value));
        }
        if (value instanceof String) {
            return Multilingual.mapFromJsonString((String) value);
        }
        return new Multilingual();
    }

    /**
     * Serializza una mappa in un oggetto JSON valido.
     *
     * <p>La concatenazione manuale usata in precedenza trasformava un valore nullo nella stringa
     * {@code "null"} — è così che nella Storia compariva un titolo "null" — e rompeva il JSON al
     * primo apice doppio in un titolo, facendo rifiutare l'intero log dal log-manager.</p>
     */
    private static String toJsonObject(Map<String, Object> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            // Non deve mai accadere: la mappa contiene solo stringhe e null.
            log.error("Error serializing log additional data", ex);
            return "{}";
        }
    }

    /**
     * @return la stringa se valorizzata, altrimenti {@code null}, così che il campo venga
     * serializzato come {@code null} JSON e non come testo vuoto o come la stringa "null".
     */
    private static String blankToNull(String value) {
        return (value != null && !value.isBlank()) ? value : null;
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
