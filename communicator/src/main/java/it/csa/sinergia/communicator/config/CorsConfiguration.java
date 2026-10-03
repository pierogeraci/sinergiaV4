package it.csa.sinergia.communicator.config;

import it.csa.sinergia.communicator.utils.ConstantsDoc;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG_CORS}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Configuration
public class CorsConfiguration implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("*")
                .allowedHeaders("*");
    }

}
