package it.csa.sinergia.clientapi;

import it.csa.sinergia.clientapi.config.ClientApiProperties;
import it.csa.sinergia.clientapi.security.EngineIdentityService;
import it.csa.sinergia.clientapi.security.IntegrationCredentials;
import it.csa.sinergia.clientapi.security.IntegrationKeyFilter;
import it.csa.sinergia.clientapi.security.InternalTokenIssuer;
import it.csa.sinergia.clientapi.security.RequestLimitsFilter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * Confine verso i sistemi esterni: autentica le chiavi di integrazione, risolve l'identità del
 * profilo di servizio sull'engine e inoltra creazioni e file al canale interno di acquisizione.
 */
@SpringBootApplication
@EnableConfigurationProperties(ClientApiProperties.class)
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    FilterRegistrationBean<RequestLimitsFilter> requestLimitsFilter(ClientApiProperties properties) {
        FilterRegistrationBean<RequestLimitsFilter> registration =
                new FilterRegistrationBean<>(new RequestLimitsFilter(properties.getLimits()));
        registration.setOrder(1);
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    FilterRegistrationBean<IntegrationKeyFilter> integrationKeyFilter(IntegrationCredentials credentials,
                                                                      InternalTokenIssuer issuer,
                                                                      EngineIdentityService identities) {
        FilterRegistrationBean<IntegrationKeyFilter> registration =
                new FilterRegistrationBean<>(new IntegrationKeyFilter(credentials, issuer, identities));
        registration.setOrder(2);
        registration.addUrlPatterns("/*");
        return registration;
    }
}
