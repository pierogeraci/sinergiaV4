package it.hndigee.zoon.core.utils;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import it.hndigee.zoon.zoon_utils.utils.BaseUtils;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@value ConstantsDoc#CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

@Slf4j
@Component
public class Utils extends BaseUtils {

    public static String getMultilingualText(String text) {
        if (isValidJSON(text)) {
            return text;
        } else {
            return "{\"" + Multilingual.IT + "\":\"ERRORE DELIVERY\", \"" + Multilingual.EN + "\":\"DELIVERY ERROR\"}";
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

    public static String getBaseUrl(String baseUrl) {
        return baseUrl + "/zoon";
    }

}
