package it.hndigee.zoon.user.manager.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security permissiva SOLO per auth.mode=local (sviluppo senza Keycloak).
 * In modalità keycloak questa config non viene caricata e resta la security di default.
 * Il servizio è interno e si fida degli header
 * inoltrati dal gateway (x-username, x-tenant-id, ...).
 * Senza questa config, spring-boot-starter-security (transitivo da zoon-utils)
 * attiva la basic auth di default bloccando tutte le richieste con 401.
 */
@Configuration
@ConditionalOnProperty(name = "auth.mode", havingValue = "local")
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authz -> authz
                        .anyRequest().permitAll()
                );
        return http.build();
    }
}
