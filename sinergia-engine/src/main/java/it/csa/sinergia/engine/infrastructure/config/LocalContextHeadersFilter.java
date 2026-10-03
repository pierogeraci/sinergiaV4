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
                || CatalogIdentityFilter.isCatalog(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        filterChain.doFilter(new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                String value = super.getHeader(name);
                if (value == null) {
                    value = defaults().get(name.toLowerCase(Locale.ROOT));
                }
                return value;
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                Enumeration<String> values = super.getHeaders(name);
                if (values != null && values.hasMoreElements()) {
                    return values;
                }
                String fallback = defaults().get(name.toLowerCase(Locale.ROOT));
                return fallback != null
                        ? Collections.enumeration(Collections.singletonList(fallback))
                        : Collections.emptyEnumeration();
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                Map<String, String> merged = new LinkedHashMap<>(defaults());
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
