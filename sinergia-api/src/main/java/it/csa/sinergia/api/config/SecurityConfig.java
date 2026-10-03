package it.csa.sinergia.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import it.csa.sinergia.api.security.ApiJwtDecoder;
import it.csa.sinergia.api.security.ApiIdentityFilter;
import it.csa.sinergia.api.security.ExternalIdentityService;
import it.csa.sinergia.api.security.ApiAccessFailure;
import it.csa.sinergia.api.security.IntegrationCredentials;
import it.csa.sinergia.api.security.IntegrationTokenIssuer;
import it.csa.sinergia.api.security.IntegrationKeyFilter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationFilter;
import org.springframework.http.HttpMethod;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * External boundary: local RSA JWT authentication, independent of Keycloak.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${cors.url}")
    private String corsUrl;

    @Bean
    public JwtDecoder apiJwtDecoder(
            @Value("${auth.mode:local}") String mode,
            @Value("${local.jwt.public-key-path}") String keyPath,
            @Value("${local.jwt.allowed-issuers}") String issuers) throws Exception {
        if (!"local".equals(mode)) {
            throw new IllegalStateException("sinergia-api currently requires auth.mode=local");
        }
        return new ApiJwtDecoder(keyPath, issuers);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder decoder,
                                                   ExternalIdentityService identity,
                                                   IntegrationCredentials credentials,
                                                   IntegrationTokenIssuer issuer) throws Exception {
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authz -> authz
                        .antMatchers(HttpMethod.POST, "/v1/api/authenticate/login/").permitAll()
                        .antMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**",
                                "/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                ApiAccessFailure.write(res, 401, "AUTHENTICATION_REQUIRED"))
                        .accessDeniedHandler((req, res, ex) ->
                                ApiAccessFailure.write(res, 403, "ACCESS_DENIED")))
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.decoder(decoder))
                        .authenticationEntryPoint((req, res, ex) ->
                                ApiAccessFailure.write(res, 401, "INVALID_ACCESS_TOKEN")));
        http.addFilterAfter(new IntegrationKeyFilter(credentials, issuer), BearerTokenAuthenticationFilter.class);
        http.addFilterAfter(new ApiIdentityFilter(identity), IntegrationKeyFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(corsUrl.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toList()));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
