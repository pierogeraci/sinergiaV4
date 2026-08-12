package it.hndigee.zoon.entity.utils;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import it.hndigee.zoon.zoon_utils.utils.BaseUtils;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

@Slf4j
@Component
public class Utils extends BaseUtils {

    /**
     * @param orderBy   {@value ConstantsDoc#DOC_USED_ORDER_BY}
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
     * @param text {@value ConstantsDoc#DOC_FIELD_TO_CONTROL_JSON}
     * @return Boolean
     */
    public static Boolean isValidJSON(String text) {
        if (text == null || text.equals("")) {
            return Boolean.FALSE;
        }
        try {
            JsonParser.parseString(text);
            return Boolean.TRUE;
        } catch (JsonSyntaxException jse) {
            return Boolean.FALSE;
        }
    }

    /**
     * @param translations {@value ConstantsDoc#DOC_USED_TRANSLATIONS}
     * @param key          {@value ConstantsDoc#DOC_USED_KEY}
     * @return String
     */
    public static Multilingual getLabelFromKey(LinkedHashMap<String, Multilingual> translations, String key) {
        Multilingual multilingual = new Multilingual();
        if (translations != null) {
            multilingual = translations.get(key);
        }
        if (multilingual == null) {
            multilingual = new Multilingual();
        }
        return multilingual;
    }

    /**
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return String
     */
    public static String getPathFromEntityType(String entityType) {
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < entityType.length(); i++) {
            char ch = entityType.charAt(i);
            if (Character.isUpperCase(ch)) {
                path.append("-");
            }
            path.append(Character.toLowerCase(ch));
        }
        return path.toString();
    }
}
