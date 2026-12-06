package it.csa.sinergia.engine.infrastructure.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Derives a tenant-specific callback credential from the KIE/engine shared secret.
 */
public final class WorkflowCallbackToken {

    private static final String PREFIX = "v1.";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private WorkflowCallbackToken() {
    }

    public static String forTenant(String sharedSecret, String tenantId) {
        if (sharedSecret == null || sharedSecret.isBlank() || tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("Callback secret and tenant are required");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] signature = mac.doFinal(tenantId.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception e) {
            throw new IllegalStateException("Could not derive workflow callback token", e);
        }
    }

    public static boolean matches(String sharedSecret, String tenantId, String token) {
        if (token == null) {
            return false;
        }
        byte[] expected = forTenant(sharedSecret, tenantId).getBytes(StandardCharsets.UTF_8);
        return java.security.MessageDigest.isEqual(expected, token.getBytes(StandardCharsets.UTF_8));
    }
}
