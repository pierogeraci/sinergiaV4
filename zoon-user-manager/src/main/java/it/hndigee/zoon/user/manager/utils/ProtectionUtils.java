package it.hndigee.zoon.user.manager.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import it.hndigee.zoon.user.manager.model.dto.TokenContentDTO;
import it.hndigee.zoon.user.manager.model.dto.TokenContentResetPasswordDTO;
import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import it.hndigee.zoon.zoon_utils.exceptions.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;
import java.security.Key;
import java.util.Date;

/**
 * {@value ConstantsDoc#DOC_CLASS_PROTECTION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
public class ProtectionUtils {

    private static final String SECRET_KEY = "OASDJH1234HGJHGHJFHJHGj123GJHGJHG213o2i13uoi12u3oi12yasd365dasHJ";

    /**
     * {@value ConstantsDoc#DOC_GET_TOKEN}
     *
     * @param tokenContent {@value ConstantsDoc#DOC_CLASS_DTO_TOKEN}
     * @return String
     */
    public static String getToken(String tokenContent) {
        SignatureAlgorithm algoritmSignature = SignatureAlgorithm.HS512;
        byte[] defaultKeyInBytes = DatatypeConverter.parseBase64Binary(SECRET_KEY);
        Key keySignature = new SecretKeySpec(defaultKeyInBytes, algoritmSignature.getJcaName());
        String token = Jwts.builder().setSubject(tokenContent).setIssuedAt(new Date(System.currentTimeMillis()))
                .signWith(keySignature).compact();
        try {
            assert Jwts.parser().setSigningKey(defaultKeyInBytes).parseClaimsJws(token).getBody().getSubject().equals(tokenContent);
        } catch (JwtException e) {
            log.error(e.getMessage());
            return "";
        }
        return token;
    }

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     *
     * @param token {@value ConstantsDoc#DOC_USED_HTTP_HEADERS}
     * @return TokenContentDTO
     */
    public static TokenContentDTO decodeToken(String token) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(Jwts.parser().setSigningKey(DatatypeConverter.parseBase64Binary(SECRET_KEY))
                    .parseClaimsJws(token).getBody().getSubject(), TokenContentDTO.class);
        } catch (Exception ex) {
            throw new UnauthorizedException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_GET_USER_INFO}
     *
     * @param token {@value ConstantsDoc#DOC_USED_HTTP_HEADERS}
     * @return TokenContentDTO
     */
    public static TokenContentResetPasswordDTO decodeTokenPasswordRecovery(String token) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(Jwts.parser().setSigningKey(DatatypeConverter.parseBase64Binary(SECRET_KEY))
                    .parseClaimsJws(token).getBody().getSubject(), TokenContentResetPasswordDTO.class);
        } catch (Exception ex) {
            throw new TechnicalException("Token not valid");
        }
    }
}
