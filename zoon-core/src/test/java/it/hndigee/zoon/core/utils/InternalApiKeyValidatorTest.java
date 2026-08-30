package it.hndigee.zoon.core.utils;

import it.hndigee.zoon.zoon_utils.exceptions.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Copre la protezione degli endpoint interni di zoon-core.
 */
class InternalApiKeyValidatorTest {

    private static final String ENDPOINT = "POST /core/notifications/";

    private InternalApiKeyValidator validator;

    @BeforeEach
    void setUp() {
        validator = new InternalApiKeyValidator();
    }

    @Test
    @DisplayName("Senza chiave configurata la chiamata resta accettata (installazioni esistenti)")
    void chiaveNonConfigurataAccettaLaChiamata() {
        ReflectionTestUtils.setField(validator, "internalApiKey", "");

        assertThatCode(() -> validator.validate(null, ENDPOINT)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Con chiave configurata la chiamata con chiave corretta passa")
    void chiaveCorrettaAccettata() {
        ReflectionTestUtils.setField(validator, "internalApiKey", "chiave-interna");

        assertThatCode(() -> validator.validate("chiave-interna", ENDPOINT)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Con chiave configurata la chiamata senza header o con chiave errata viene rifiutata")
    void chiaveMancanteOErrataRifiutata() {
        ReflectionTestUtils.setField(validator, "internalApiKey", "chiave-interna");

        assertThatThrownBy(() -> validator.validate(null, ENDPOINT)).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> validator.validate("", ENDPOINT)).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> validator.validate("chiave-sbagliata", ENDPOINT)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("La chiave viene letta dalla richiesta in corso, senza passare dai parametri del controller")
    void leggeLaChiaveDallaRichiestaInCorso() {
        ReflectionTestUtils.setField(validator, "internalApiKey", "chiave-interna");
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThatThrownBy(() -> validator.validateCurrentRequest(ENDPOINT)).isInstanceOf(UnauthorizedException.class);

        request.addHeader(InternalApiKeyValidator.INTERNAL_API_KEY_HEADER, "chiave-interna");
        assertThatCode(() -> validator.validateCurrentRequest(ENDPOINT)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("L'endpoint delle notifiche non riceve la chiave come argomento: LogAspect logga tutti gli argomenti dei controller")
    void endpointNotificheNonEsponeLaChiaveComeArgomento() throws Exception {
        Method endpointNotifiche = Arrays.stream(Class.forName("it.hndigee.zoon.core.controllers.CoreController").getMethods())
                .filter(metodo -> "createUserProfileNotification".equals(metodo.getName()))
                .findFirst()
                .orElseThrow();

        assertThat(endpointNotifiche.getParameterTypes()).hasSize(1);
        assertThat(endpointNotifiche.getParameterTypes()[0].getSimpleName()).isEqualTo("UserProfileNotificationDTO");
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

}
