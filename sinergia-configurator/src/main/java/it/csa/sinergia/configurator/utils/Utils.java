package it.csa.sinergia.configurator.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;

/**
 * {@value ConstantsDoc#DOC_CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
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

}
