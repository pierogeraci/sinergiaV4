package it.hndigee.zoon.user.manager.utils;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.dto.TokenContentDTO;
import it.hndigee.zoon.zoon_utils.utils.BaseUtils;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import java.lang.reflect.Field;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Component
public class Utils extends BaseUtils {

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

    private static <T> Boolean isFieldOfClass(String type, Class<T> classType) {
        Field[] fields = classType.getDeclaredFields();
        for (Field field : fields) {
            if (type.equals(field.getName())) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

    public static String getMultilingualText(String text) {
        if (isValidJSON(text)) {
            return text;
        } else {
            return new Multilingual("ERRORE DELIVERY", "DELIVERY ERROR").toString();
        }
    }

    public static Boolean isValidJSON(String text) {
        try {
            JsonParser.parseString(text);
            return Boolean.TRUE;
        } catch (JsonSyntaxException jse) {
            return Boolean.FALSE;
        }
    }

    public static String mapRSQLAdminApp(String token, String search) {
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        assert tokenContentDTO != null;
        if (ObjectUtils.isEmpty(search)) {
            search = "";
        } else {
            search = "(" + search + ");";
        }
        search = search + "(idOrganization==" + tokenContentDTO.getIdOrganization() + ")";

        Pattern patternGeneral = Pattern.compile(Constants.REGEX_RSQL_GENERAL.getValue());
        Matcher matcherGeneral = patternGeneral.matcher(search);
        if (matcherGeneral.find()) {
            String general = matcherGeneral.group();
            String generalValue = matcherGeneral.group().replace("general==", "").replace("(", "").replace(")", "").toLowerCase().replace("'", "''");
            String newGeneral = "((nameMultilingual == '%" + generalValue + "%'),(descriptionMultilingual == '%" + generalValue + "%'),(code == '%" + generalValue + "%'))";
            search = search.replace(general, newGeneral);
        }
        return search;
    }

    public static boolean isSuperAdmin(User user) {
        return user.getUsername().equalsIgnoreCase("admin");
    }

}
