package it.csa.sinergia.engine.infrastructure.config;

import com.mongodb.client.MongoClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In auth.mode=local il chiamante (catena zoon-client → core → entity) non
 * propaga gli header di contesto JCR (x-tenant-id, x-group-id, x-role-id,
 * x-profile-id, x-username) perché il browser non li invia mai.
 * Questo filtro fornisce i valori di default risolvendoli dal seed Mongo
 * (primo documento delle rispettive collection del tenant di default),
 * solo per gli header mancanti.
 */
@Component
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
@Order(5)
public class LocalContextHeadersFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LocalContextHeadersFilter.class);

    private final MongoClient mongoClient;

    @Value("${auth.local.default-tenant:master}")
    private String defaultTenant;

    @Value("${auth.local.default-username:admin}")
    private String defaultUsername;

    /** Cache dei default risolti dal seed (tenant fisso in local). */
    private final AtomicReference<Map<String, String>> cachedDefaults = new AtomicReference<>();

    public LocalContextHeadersFilter(MongoClient mongoClient) {
        this.mongoClient = mongoClient;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Notification ownership must use only the verified JWT and explicit profile selection.
        return "/internal/notification-identity".equals(request.getServletPath())
                || "/internal/workflow/callback".equals(request.getServletPath())
                || "/internal/workflow/rule-task".equals(request.getServletPath())
                || CatalogIdentityFilter.requiresVerifiedIdentity(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        filterChain.doFilter(new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                String value = super.getHeader(name);
                if (value == null) {
                    value = defaultsFor(super.getHeader("x-username")).get(name.toLowerCase(Locale.ROOT));
                }
                return value;
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                Enumeration<String> values = super.getHeaders(name);
                if (values != null && values.hasMoreElements()) {
                    return values;
                }
                String fallback = defaultsFor(super.getHeader("x-username")).get(name.toLowerCase(Locale.ROOT));
                return fallback != null
                        ? Collections.enumeration(Collections.singletonList(fallback))
                        : Collections.emptyEnumeration();
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                Map<String, String> merged = new LinkedHashMap<>(defaultsFor(super.getHeader("x-username")));
                Enumeration<String> original = super.getHeaderNames();
                java.util.List<String> names = new java.util.ArrayList<>();
                while (original != null && original.hasMoreElements()) {
                    String n = original.nextElement();
                    names.add(n);
                    merged.remove(n.toLowerCase(Locale.ROOT));
                }
                names.addAll(merged.keySet());
                return Collections.enumeration(names);
            }
        }, response);
    }

    /**
     * Context defaults for the caller. An authenticated user other than the seeded administrator must
     * never inherit the administrator's group/role/profile: its own profile is resolved from the seed,
     * and when it cannot be resolved the headers stay absent so the request fails instead of widening access.
     */
    private Map<String, String> defaultsFor(String username) {
        if (username == null || username.isBlank() || username.equals(defaultUsername)) {
            return defaults();
        }
        long now = System.currentTimeMillis();
        CachedContext cached = userDefaults.get(username);
        if (cached == null || now - cached.at() > USER_CONTEXT_TTL_MS) {
            cached = new CachedContext(resolveUserDefaults(username), now);
            userDefaults.put(username, cached);
        }
        return cached.values();
    }

    /** Short TTL so a revoked or changed profile is reflected without restarting the engine. */
    private static final long USER_CONTEXT_TTL_MS = 15_000L;

    private record CachedContext(Map<String, String> values, long at) {}

    private final Map<String, CachedContext> userDefaults = new java.util.concurrent.ConcurrentHashMap<>();

    private Map<String, String> resolveUserDefaults(String username) {
        Map<String, String> resolved = new LinkedHashMap<>();
        resolved.put("x-tenant-id", defaultTenant);
        resolved.put("x-username", username);
        try {
            var db = mongoClient.getDatabase(defaultTenant);
            Document user = db.getCollection("UserCollection").find(new Document("username", username)).first();
            if (user != null) {
                Document profile = db.getCollection("ProfileCollection")
                        .find(new Document("userId", user.get("_id")).append("enabled", true).append("endDate", null))
                        .sort(new Document("_id", 1)).first();
                if (profile != null) {
                    resolved.put("x-profile-id", profile.get("_id").toString());
                    Object roleId = profile.get("roleId");
                    if (roleId != null) {
                        resolved.put("x-role-id", roleId.toString());
                        Document role = db.getCollection("RoleCollection").find(new Document("_id", roleId)).first();
                        if (role != null && role.get("associatedGroupId") != null) {
                            resolved.put("x-group-id", role.get("associatedGroupId").toString());
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Impossibile risolvere il contesto locale dell'utente: {}", e.getMessage());
        }
        return Collections.unmodifiableMap(resolved);
    }

    private Map<String, String> defaults() {
        Map<String, String> cached = cachedDefaults.get();
        if (cached != null) {
            return cached;
        }
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("x-tenant-id", defaultTenant);
        defaults.put("x-username", defaultUsername);
        putFirstId(defaults, "x-group-id", "GroupCollection");
        putFirstId(defaults, "x-role-id", "RoleCollection");
        putFirstId(defaults, "x-profile-id", "ProfileCollection");
        Map<String, String> immutable = Collections.unmodifiableMap(defaults);
        cachedDefaults.set(immutable);
        log.info("Default context headers per auth.mode=local: {}", immutable);
        return immutable;
    }

    private void putFirstId(Map<String, String> target, String header, String collection) {
        try {
            Document first = mongoClient.getDatabase(defaultTenant)
                    .getCollection(collection)
                    .find()
                    .sort(new Document("_id", 1))
                    .limit(1)
                    .first();
            if (first != null && first.get("_id") != null) {
                target.put(header, first.get("_id").toString());
            } else {
                log.warn("Nessun documento in {}/{}: header {} non valorizzato", defaultTenant, collection, header);
            }
        } catch (Exception e) {
            log.warn("Impossibile risolvere il default per {} da {}/{}: {}", header, defaultTenant, collection, e.getMessage());
        }
    }
}
