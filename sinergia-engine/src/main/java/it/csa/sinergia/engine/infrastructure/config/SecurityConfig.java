package it.csa.sinergia.engine.infrastructure.config;

import it.csa.sinergia.engine.infrastructure.security.JwtAuthConverter;
import it.csa.sinergia.engine.infrastructure.security.LocalJwtDecoder;
import it.csa.sinergia.engine.infrastructure.security.MultiTenantJwtDecoder;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import it.csa.sinergia.engine.infrastructure.security.TenantConcurrentUsersFilter;
import it.csa.sinergia.engine.infrastructure.security.TenantSessionsRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${cors.url}")
    private String corsUrl;

    /**
     * JwtDecoder per auth.mode=keycloak (default).
     * Valida i JWT interrogando il JWKS endpoint di Keycloak.
     */
    @Bean
    @ConditionalOnProperty(name = "auth.mode", havingValue = "keycloak", matchIfMissing = true)
    public JwtDecoder keycloakJwtDecoder() {
        return new MultiTenantJwtDecoder();
    }

    /**
     * JwtDecoder per auth.mode=local.
     * Valida i JWT usando la chiave pubblica RSA locale (nessuna connessione a Keycloak).
     */
    @Bean
    @ConditionalOnProperty(name = "auth.mode", havingValue = "local")
    public JwtDecoder localJwtDecoder(
            @Value("${local.jwt.public-key-path}") String publicKeyPath) throws Exception {
        return new LocalJwtDecoder(publicKeyPath);
    }

    /**
     * Filter chain ad alta priorità per gli endpoint pubblici (/public/**).
     * NON include oauth2ResourceServer, quindi il BearerTokenAuthenticationFilter
     * non viene aggiunto: qualsiasi Authorization header presente nella richiesta
     * (es. token stale inviato dall'Angular interceptor) viene ignorato.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain publicFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/public/**")
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authz -> authz.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   TenantSessionsRegistry registry,
                                                   ConcurrentUsersProperties props,
                                                   SecurityUtils securityUtils) throws Exception {
        http.cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers("/public/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/ws-impl/**", "/internal/notification-identity", "/internal/workflow/callback", "/internal/workflow/rule-task").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(new JwtAuthConverter())
                        )
                );

        // Add concurrent users filter after JWT authentication
        http.addFilterAfter(new TenantConcurrentUsersFilter(registry, props, securityUtils),
                BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Split della property per supportare multiple pattern
        List<String> allowedOriginPatterns = Arrays.stream(corsUrl.split(","))
                .map(String::trim)
                .map(origin -> origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin)
                .collect(Collectors.toList());

        // In ambiente Replit, REPLIT_DEV_DOMAIN cambia ad ogni sessione.
        // Aggiunge automaticamente l'origin corrente e i pattern wildcard Replit
        // così il CORS non deve essere riconfigurato manualmente ad ogni reset.
        String replitDevDomain = System.getenv("REPLIT_DEV_DOMAIN");
        if (replitDevDomain != null && !replitDevDomain.isEmpty()) {
            allowedOriginPatterns.add("https://" + replitDevDomain);
            allowedOriginPatterns.add("https://*.picard.replit.dev");
            allowedOriginPatterns.add("https://*.replit.dev");
        }

        config.setAllowedOriginPatterns(allowedOriginPatterns);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
