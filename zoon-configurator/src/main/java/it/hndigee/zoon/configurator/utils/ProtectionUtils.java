package it.hndigee.zoon.configurator.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;
import java.security.Key;

/**
 * {@value ConstantsDoc#DOC_CLASS_PROTECTION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
public class ProtectionUtils {

    /**
     * {@value ConstantsDoc#DOC_CRIPTO_TEXT}
     *
     * @param text {@value ConstantsDoc#DOC_FIELD_TO_CRIPT}
     * @return String
     */
    public static String criptaAES(String text) {
        SignatureAlgorithm algoritmSignature = SignatureAlgorithm.HS256;
        byte[] defaultKeyInBytes = DatatypeConverter.parseBase64Binary(Constants.DEFAULT_KEY.getValue());
        Key keySignature = new SecretKeySpec(defaultKeyInBytes, algoritmSignature.getJcaName());
        String infoCripted = Jwts.builder().setSubject(text).signWith(keySignature).compact();
        try {
            assert Jwts.parser().setSigningKey(defaultKeyInBytes).parseClaimsJws(infoCripted).getBody().getSubject()
                    .equals(text);
        } catch (JwtException e) {
            log.error(e.getMessage());
            return "";
        }
        return infoCripted;
    }

    /**
     * {@value ConstantsDoc#DOC_DECRIPTO_TEXT}
     *
     * @param text {@value ConstantsDoc#DOC_FIELD_TO_DECRIPT}
     * @return String
     */
    public static String deCriptaAES(String text) {
        Claims infoDecripted = Jwts.parser().setSigningKey(DatatypeConverter.parseBase64Binary(Constants.DEFAULT_KEY.getValue()))
                .parseClaimsJws(text).getBody();
        return infoDecripted.getSubject();
    }

}
