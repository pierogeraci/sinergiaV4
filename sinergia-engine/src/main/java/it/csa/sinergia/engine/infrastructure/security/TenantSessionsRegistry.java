package it.csa.sinergia.engine.infrastructure.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory per-tenant registry of distinct active users.
 * Evicts entries when JWT expires and/or when user has been idle for more than the configured inactivity seconds.
 * Note: node-local; for clustered deployments consider a distributed store.
 */
@Component
public class TenantSessionsRegistry {
    /** Simple holder for session metadata. */
    private static class SessionInfo {
        Long expiryEpochSeconds; // JWT exp
        long lastSeenEpochSeconds; // last request seen
    }

    // tenantId -> (username -> SessionInfo)
    private final Map<String, Map<String, SessionInfo>> active = new ConcurrentHashMap<>();

    public int countDistinctUsers(String tenantId) {
        // Backward compatibility: no idle eviction; only JWT expiration
        evict(tenantId, null);
        return active.getOrDefault(tenantId, Map.of()).size();
    }

    public int countDistinctUsers(String tenantId, Integer inactivitySeconds) {
        evict(tenantId, inactivitySeconds);
        return active.getOrDefault(tenantId, Map.of()).size();
    }

    public boolean register(String tenantId, String username, Long jwtExpEpochSeconds) {
        // Backward compatibility: register and touch without inactivity handling
        return registerOrTouch(tenantId, username, jwtExpEpochSeconds, null);
    }

    public boolean registerOrTouch(String tenantId, String username, Long jwtExpEpochSeconds, Integer inactivitySeconds) {
        if (tenantId == null || username == null) return false;
        evict(tenantId, inactivitySeconds);
        Map<String, SessionInfo> map = active.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
        SessionInfo info = map.computeIfAbsent(username, u -> new SessionInfo());
        info.expiryEpochSeconds = jwtExpEpochSeconds;
        info.lastSeenEpochSeconds = Instant.now().getEpochSecond();
        return true;
    }

    public void unregister(String tenantId, String username) {
        if (tenantId == null || username == null) return;
        Map<String, SessionInfo> map = active.get(tenantId);
        if (map != null) {
            map.remove(username);
            if (map.isEmpty()) active.remove(tenantId);
        }
    }

    public Set<String> users(String tenantId) {
        evict(tenantId, null);
        return active.getOrDefault(tenantId, Map.of()).keySet();
    }

    public Set<String> users(String tenantId, Integer inactivitySeconds) {
        evict(tenantId, inactivitySeconds);
        return active.getOrDefault(tenantId, Map.of()).keySet();
    }

    private void evict(String tenantId, Integer inactivitySeconds) {
        Map<String, SessionInfo> map = active.get(tenantId);
        if (map == null) return;
        long now = Instant.now().getEpochSecond();
        map.entrySet().removeIf(e ->
                (e.getValue().expiryEpochSeconds != null && e.getValue().expiryEpochSeconds < now)
                        || (inactivitySeconds != null && inactivitySeconds > 0 && (now - e.getValue().lastSeenEpochSeconds) > inactivitySeconds)
        );
        if (map.isEmpty()) active.remove(tenantId);
    }
}
