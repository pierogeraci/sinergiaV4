package it.hndigee.zoon.core.utils;

import it.hndigee.zoon.zoon_utils.exceptions.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protezione degli endpoint interni di zoon-core (annotati {@code @NoTokenValidation}),
 * che non richiedono un token utente perché vengono chiamati da altri microservizi.
 *
 * <p>Se la proprietà {@code security.internal.api-key} è valorizzata, il chiamante deve
 * inviare la stessa chiave nell'header {@value #INTERNAL_API_KEY_HEADER}; in caso
 * contrario la richiesta viene rifiutata con 401. Se la proprietà non è valorizzata
 * (installazioni esistenti e ambienti locali) la chiamata viene accettata ma tracciata
 * a log, così l'endpoint non risulta protetto per errore senza che nessuno se ne accorga.</p>
 */
@Slf4j
@Component
public class InternalApiKeyValidator {

    /**
     * Header condiviso con gli altri microservizi per le chiamate B2B interne.
     */
    public static final String INTERNAL_API_KEY_HEADER = "x-internal-api-key";

    @Value("${security.internal.api-key:}")
    private String internalApiKey;

    /**
     * Verifica la chiave interna leggendola direttamente dalla richiesta in corso.
     *
     * <p>La chiave non viene mai passata come parametro dei controller: {@code LogAspect}
     * serializza a log tutti gli argomenti dei metodi dei controller e la esporrebbe in chiaro.</p>
     *
     * @param endpoint endpoint chiamato, usato solo per i log
     * @throws UnauthorizedException se la chiave è configurata e non corrisponde
     */
    public void validateCurrentRequest(String endpoint) {
        validate(readHeaderFromCurrentRequest(), endpoint);
    }

    private String readHeaderFromCurrentRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes) {
            HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
            return request.getHeader(INTERNAL_API_KEY_HEADER);
        }
        return null;
    }

    /**
     * Verifica la chiave interna della richiesta.
     *
     * @param providedKey valore dell'header {@value #INTERNAL_API_KEY_HEADER} (può essere null)
     * @param endpoint    endpoint chiamato, usato solo per i log
     * @throws UnauthorizedException se la chiave è configurata e non corrisponde
     */
    public void validate(String providedKey, String endpoint) {
        if (internalApiKey == null || internalApiKey.trim().isEmpty()) {
            log.warn("[InternalApi] {} accetta chiamate non autenticate: valorizzare INTERNAL_API_KEY su zoon-core e sui chiamanti per proteggerlo.", endpoint);
            return;
        }
        byte[] expected = internalApiKey.getBytes(StandardCharsets.UTF_8);
        byte[] actual = providedKey == null ? new byte[0] : providedKey.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            log.error("[InternalApi] Chiamata rifiutata su {}: header {} assente o non valido.", endpoint, INTERNAL_API_KEY_HEADER);
            throw new UnauthorizedException();
        }
    }

}
