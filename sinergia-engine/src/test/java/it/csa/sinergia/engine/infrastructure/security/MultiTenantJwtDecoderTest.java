package it.csa.sinergia.engine.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.oauth2.jwt.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MultiTenantJwtDecoderTest {

    private MultiTenantJwtDecoder decoder;

    @BeforeEach
    void setUp() {
        decoder = new MultiTenantJwtDecoder();
    }

    private String createJwtTokenWithIssuer(String issuer) throws Exception {
        String header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"none\"}".getBytes());
        String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsBytes(Map.of("iss", issuer))
        );
        return header + "." + payload + ".sig";
    }

    @Test
    void testDecode_validToken_usesCorrectDecoderFromIssuer() throws Exception {
        String issuer = "http:// localhost:8080/realms/test";
        String token = createJwtTokenWithIssuer(issuer);

        JwtDecoder mockJwtDecoder = mock(JwtDecoder.class);
        Jwt mockJwt = mock(Jwt.class);
        when(mockJwtDecoder.decode(token)).thenReturn(mockJwt);

        try (MockedStatic<JwtDecoders> utilities = mockStatic(JwtDecoders.class)) {
            utilities.when(() -> JwtDecoders.fromIssuerLocation(issuer)).thenReturn(mockJwtDecoder);

            Jwt result = decoder.decode(token);

            assertNotNull(result);
            assertEquals(mockJwt, result);
            utilities.verify(() -> JwtDecoders.fromIssuerLocation(issuer), times(1));
            verify(mockJwtDecoder, times(1)).decode(token);
        }
    }


    @Test
    void testDecode_invalidTokenFormat_throwsException() {
        String invalidToken = "invalid-token";
        JwtException ex = assertThrows(JwtException.class, () -> decoder.decode(invalidToken));
        assertTrue(ex.getMessage().contains("Invalid JWT token"));
    }

    @Test
    void testDecode_missingIssuer_throwsException() throws Exception {
        String header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(new ObjectMapper().writeValueAsBytes(Map.of("sub", "no-issuer")));
        String token = header + "." + payload + ".sig";

        JwtException ex = assertThrows(JwtException.class, () -> decoder.decode(token));
        assertTrue(ex.getMessage().contains("Issuer not found"));
    }

    @Test
    void testExtractIssuer_invalidJson_throwsException() {
        String header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String invalidJson = "not-json";
        String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(invalidJson.getBytes(StandardCharsets.UTF_8));
        String token = header + "." + payload + ".sig";

        JwtException ex = assertThrows(JwtException.class, () -> decoder.decode(token));
        assertTrue(ex.getMessage().contains("Unable to extract issuer"));
    }
}

