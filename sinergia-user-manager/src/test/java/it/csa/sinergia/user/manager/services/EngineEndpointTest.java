package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.utils.utils.EngineEndpoint;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class EngineEndpointTest {
    @Test void acceptsHttpsAndNormalizesSlash() {
        assertThat(EngineEndpoint.resolve("https://engine.example:9443/ws-impl/"))
                .isEqualTo("https://engine.example:9443/ws-impl");
    }
    @Test void rejectsMissingOrLegacyOrAmbiguousAddress() {
        for (String value : new String[]{null, "", "http://localhost:8081/ZoonServices/services/rest",
                "http://user:password@host/ws-impl", "http://host/ws-impl?tenant=a", "host/ws-impl", "ftp://host/ws-impl"})
            assertThatThrownBy(() -> EngineEndpoint.resolve(value)).isInstanceOf(IllegalStateException.class);
    }
}