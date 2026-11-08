package it.csa.sinergia.log.manager.utils;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import it.csa.sinergia.log.manager.exceptions.PreconditionFailedException;
import it.csa.sinergia.log.manager.model.ConfigLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;

/**
 * {@value ConstantsDoc#DOC_CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */

@Slf4j
@Component
public class Utils {

    /**
     * {@value ConstantsDoc#DOC_ACTIVE_LEVEL}
     *
     * @param level     {@value ConstantsDoc#DOC_USED_LOG_LEVEL}
     * @param configLog {@value ConstantsDoc#DOC_USED_CONFIG_LOG}
     * @return Boolean
     */
    public static Boolean checkActiveLevel(String level, ConfigLog configLog) {
        if (configLog == null) {
            throw new PreconditionFailedException();
        }
        switch (level.toUpperCase()) {
            case ConstantsParameters.LEVEL_INFO: {
                return configLog.getFlagActiveLevelInfo().equalsIgnoreCase(Constants.IS_ACTIVE.getValue());
            }
            case ConstantsParameters.LEVEL_WARNING: {
                return configLog.getFlagActiveLevelWarning().equalsIgnoreCase(Constants.IS_ACTIVE.getValue());
            }
            case ConstantsParameters.LEVEL_ERROR: {
                return configLog.getFlagActiveLevelError().equalsIgnoreCase(Constants.IS_ACTIVE.getValue());
            }
            case ConstantsParameters.LEVEL_CRITICAL: {
                return configLog.getFlagActiveLevelCritical().equalsIgnoreCase(Constants.IS_ACTIVE.getValue());
            }
            default: {
                throw new PreconditionFailedException();
            }
        }
    }

    /**
     * @param type      {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param <T>       {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @param classType {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @return Boolean
     */
    public static <T> Boolean isParametersValid(String orderBy, String type, Class<T> classType) {
        try {
            if (isFieldOfClass(orderBy, classType) &&
                    (type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_ASC) || type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_DESC))) {
                return Boolean.TRUE;
            }
            return Boolean.FALSE;
        } catch (Exception ie) {
            return Boolean.FALSE;
        }
    }

    /**
     * @param limit     {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset    {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy   {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type      {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param <T>       {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @param classType {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @return Boolean
     */
    public static <T> Boolean isParametersValid(Integer limit, Integer offset, String orderBy, String type, Class<T> classType) {
        try {
            if (limit > 0 && offset >= 0 && isFieldOfClass(orderBy, classType) &&
                    (type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_ASC) || type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_DESC))) {
                return Boolean.TRUE;
            }
            return Boolean.FALSE;
        } catch (Exception ie) {
            return Boolean.FALSE;
        }
    }

    /**
     * @param type      {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param <T>       {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @param classType {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @return Boolean
     */
    private static <T> Boolean isFieldOfClass(String type, Class<T> classType) {
        Field[] fields = classType.getDeclaredFields();
        for (Field field : fields) {
            if (type.equals(field.getName())) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

    /**
     * @param msgCode {@value ConstantsDoc#DOC_FIELD_ID}
     * @return String
     */
    public static String getMultilingualMessage(String msgCode) {
        try {
            Field constantsDocField = ConstantsDoc.class.getField(msgCode);
            Field constantsDoc_OtherField = ConstantsDoc_Other.class.getField(msgCode);
            return "{\"" + Constants.MS_LANG_CURR.getValue() + "\":\"" + constantsDocField.get(null) + "\", \"" + Constants.MS_LANG_OTHER.getValue() + "\":\"" + constantsDoc_OtherField.get(null) + "\"}";
        } catch (NoSuchFieldException nsfe) {
            return "{\"" + Constants.MS_LANG_CURR.getValue() + "\":\"" + msgCode + "\", \"" + Constants.MS_LANG_OTHER.getValue() + "\":\"" + msgCode + "\"}";
        } catch (IllegalAccessException ie) {
            return "{\"" + Constants.MS_LANG_CURR.getValue() + "\":\"\", \"" + Constants.MS_LANG_OTHER.getValue() + "\":\"\"}";
        }
    }

    /**
     * @param msgCode {@value ConstantsDoc#DOC_FIELD_ID}
     * @return String
     */
    public static String getJSONMessage(String msgCode) {
        if (isValidJSON(msgCode)) {
            return msgCode;
        }
        throw new PreconditionFailedException();
    }

    /**
     * @param text {@value ConstantsDoc#DOC_FIELD_TO_CONTROL_JSON}
     * @return Boolean
     */
    public static Boolean isValidJSON(String text) {
        try {
            JsonParser.parseString(text);
            return Boolean.TRUE;
        } catch (JsonSyntaxException jse) {
            return Boolean.FALSE;
        }
    }

}