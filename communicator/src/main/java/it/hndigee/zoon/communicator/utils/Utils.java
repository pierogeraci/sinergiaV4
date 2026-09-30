package it.hndigee.zoon.communicator.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */

@Slf4j
@Component
public class Utils {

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

}
