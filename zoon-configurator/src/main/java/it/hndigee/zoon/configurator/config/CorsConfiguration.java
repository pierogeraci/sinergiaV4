package it.hndigee.zoon.configurator.config;

import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG_CORS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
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
