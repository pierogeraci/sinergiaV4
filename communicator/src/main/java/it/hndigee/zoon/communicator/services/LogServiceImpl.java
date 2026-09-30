package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.config.ConfigUrlProperties;
import it.hndigee.zoon.communicator.model.dto.MyLogSystemDTO;
import it.hndigee.zoon.communicator.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_LOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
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
    public LogServiceImpl(RestTemplate restTemplate, ConfigUrlProperties urlProperties) {
        this.restTemplate = restTemplate;
        this.urlProperties = urlProperties;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    RestTemplate restTemplate;

    /**
     * {@value ConstantsDoc#DOC_USED_CONFIG_PROPERTIES}
     */
    ConfigUrlProperties urlProperties;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity    {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     */
    @Override
    public void saveLogSystemInfo(String activity, String description) throws RestClientException {
        try {
            MyLogSystemDTO objectDTO = this.newMyLogSystemDTO(activity, description);
            objectDTO.setLevel(Constants.LEVEL_INFO.getValue());
            this.saveLogManager(objectDTO);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("ERROR in LogManager registration: saveLogSystemInfo {}", e.getMessage());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    @Override
    public void saveLogSystemInfo(String activity, String description, String exceptionMessage) throws RestClientException {
        try {
            MyLogSystemDTO objectDTO = this.newMyLogSystemDTO(activity, description, exceptionMessage);
            objectDTO.setLevel(Constants.LEVEL_INFO.getValue());
            this.saveLogManager(objectDTO);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("ERROR in LogManager registration: saveLogSystemInfo {}", e.getMessage());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    @Override
    public void saveLogSystemWarning(String activity, String description, String exceptionMessage) throws RestClientException {
        try {
            MyLogSystemDTO objectDTO = this.newMyLogSystemDTO(activity, description, exceptionMessage);
            objectDTO.setLevel(Constants.LEVEL_WARNING.getValue());
            this.saveLogManager(objectDTO);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("ERROR in LogManager registration: saveLogSystemWarning {}", e.getMessage());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    @Override
    public void saveLogSystemError(String activity, String description, String exceptionMessage) throws RestClientException {
        try {
            MyLogSystemDTO objectDTO = this.newMyLogSystemDTO(activity, description, exceptionMessage);
            objectDTO.setLevel(Constants.LEVEL_ERROR.getValue());
            this.saveLogManager(objectDTO);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("ERROR in LogManager registration: saveLogSystemError {}", e.getMessage());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    @Override
    public void saveLogSystemCritical(String activity, String description, String exceptionMessage) throws RestClientException {
        try {
            MyLogSystemDTO objectDTO = this.newMyLogSystemDTO(activity, description, exceptionMessage);
            objectDTO.setLevel(Constants.LEVEL_CRITICAL.getValue());
            this.saveLogManager(objectDTO);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("ERROR in LogManager registration: saveLogSystemCritical {}", e.getMessage());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_CREATE_SYS_LOG}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     * @return MySystemLogDTO
     */
    private MyLogSystemDTO newMyLogSystemDTO(String activity, String description, String exceptionMessage) {
        MyLogSystemDTO objectDTO = new MyLogSystemDTO();
        objectDTO.setUsername(ConstantsParameters.MS_NAME);
        objectDTO.setActivityMultilingual(Utils.getMultilingualMessage(activity));
        objectDTO.setDescriptionMultilingual(Utils.getMultilingualMessage(description));
        objectDTO.setAdditionalData("{\"exceptionMessage\":\"" + exceptionMessage + "\"}");
        // Default INFO
        objectDTO.setLevel(Constants.LEVEL_INFO.getValue());
        objectDTO.setSystem(ConstantsParameters.MS_NAME);
        return objectDTO;
    }

    /**
     * {@value ConstantsDoc#DOC_CREATE_SYS_LOG}
     *
     * @param activity    {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @return MySystemLogDTO
     */
    private MyLogSystemDTO newMyLogSystemDTO(String activity, String description) {
        MyLogSystemDTO objectDTO = new MyLogSystemDTO();
        objectDTO.setUsername(ConstantsParameters.MS_NAME);
        objectDTO.setActivityMultilingual(Utils.getMultilingualMessage(activity));
        objectDTO.setDescriptionMultilingual(Utils.getMultilingualMessage(description));
        // Default INFO
        objectDTO.setLevel(Constants.LEVEL_INFO.getValue());
        objectDTO.setSystem(ConstantsParameters.MS_NAME);
        return objectDTO;
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_CLASS_DTO_LOG_SYSTEM}
     */
    private void saveLogManager(MyLogSystemDTO objectDTO) throws RestClientException {
        restTemplate.exchange(urlProperties.getLogManagerSystem(), HttpMethod.POST, new HttpEntity<>(objectDTO, new HttpHeaders()), Object.class);
    }

}
