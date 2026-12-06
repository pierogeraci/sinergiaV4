package it.csa.sinergia.client_doc.security;

import it.csa.sinergia.client_doc.config.KeycloakProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableConfigurationProperties(KeycloakProperties.class)
public class KeycloakAuthConfig {

    @Bean("keycloakRestTemplate")
    public RestTemplate keycloakRestTemplate(KeycloakProperties props) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(props.getConnectTimeoutMs());
        f.setReadTimeout(props.getReadTimeoutMs());
        return new RestTemplate(f);
    }
}
