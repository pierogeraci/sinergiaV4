package it.csa.sinergia.engine.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Application properties to configure max concurrent users per tenant.
 */
@Component
@ConfigurationProperties(prefix = "sinergia.engine.security.concurrent")
public class ConcurrentUsersProperties {

    /** Default max concurrent users if not specified per-tenant. */
    private int defaultMax = 50;

    /** Per-tenant overrides: key = tenantId/realm, value = max users. */
    private Map<String, Integer> perTenantMax;

    /** Default inactivity timeout in seconds before an idle user is evicted. */
    private int defaultInactivitySeconds = 600; // 10 minutes default

    /** Per-tenant overrides for inactivity timeout (seconds). */
    private Map<String, Integer> perTenantInactivitySeconds;

    public int getMaxForTenant(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) return defaultMax;
        if (perTenantMax != null && perTenantMax.containsKey(tenantId)) {
            return perTenantMax.get(tenantId);
        }
        return defaultMax;
    }

    public int getInactivitySecondsForTenant(String tenantId) {
        if (tenantId != null && perTenantInactivitySeconds != null && perTenantInactivitySeconds.containsKey(tenantId)) {
            return perTenantInactivitySeconds.get(tenantId);
        }
        return defaultInactivitySeconds;
    }

    public int getDefaultMax() {
        return defaultMax;
    }

    public void setDefaultMax(int defaultMax) {
        this.defaultMax = defaultMax;
    }

    public Map<String, Integer> getPerTenantMax() {
        return perTenantMax;
    }

    public void setPerTenantMax(Map<String, Integer> perTenantMax) {
        this.perTenantMax = perTenantMax;
    }

    public int getDefaultInactivitySeconds() {
        return defaultInactivitySeconds;
    }

    public void setDefaultInactivitySeconds(int defaultInactivitySeconds) {
        this.defaultInactivitySeconds = defaultInactivitySeconds;
    }

    public Map<String, Integer> getPerTenantInactivitySeconds() {
        return perTenantInactivitySeconds;
    }

    public void setPerTenantInactivitySeconds(Map<String, Integer> perTenantInactivitySeconds) {
        this.perTenantInactivitySeconds = perTenantInactivitySeconds;
    }
}
