package it.csa.sinergia.client_doc.config;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * {@value ConstantsDoc#CLASS_CONFIG_CORS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Configuration
public class CorsConfiguration implements WebMvcConfigurer {

    //TODO x PROD Configurare per accettare richieste solo dal nostro FE
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("*")
                .allowedHeaders("*");
    }

}
