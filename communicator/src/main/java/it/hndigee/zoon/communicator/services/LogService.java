package it.hndigee.zoon.communicator.services;

import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_LOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public interface LogService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity    {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     */
    void saveLogSystemInfo(String activity, String description);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    void saveLogSystemInfo(String activity, String description, String exceptionMessage);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    void saveLogSystemWarning(String activity, String description, String exceptionMessage);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    void saveLogSystemError(String activity, String description, String exceptionMessage);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity         {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL}
     * @param description      {@value ConstantsSwagger#SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL}
     * @param exceptionMessage {@value ConstantsSwagger#SWAGGER_FIELD_LOG_ADDITIONAL_DATA}
     */
    void saveLogSystemCritical(String activity, String description, String exceptionMessage);

}
