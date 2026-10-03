package it.csa.sinergia.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Plain MLLP has no authenticated sender/tenant. Never bind the legacy TCP listener.
 * Use authenticated HTTPS HL7 until an authenticated transport is implemented.
 */
@Configuration
public class MllpConfig {
    public MllpConfig(@Value("${mllp.enabled:false}") boolean enabled) {
        if (enabled) throw new IllegalStateException(
                "Unauthenticated MLLP is disabled. Use the authenticated REST HL7 endpoint.");
    }
}