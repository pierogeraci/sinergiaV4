package it.hndigee.zoon.log.manager.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsSwagger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG_SWAGGER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Configuration
public class SwaggerConfig {

    @Value("${spring.application.version:0.0.1-SNAPSHOT}")
    private String appVersion;

    private final BuildProperties buildProperties;

    public SwaggerConfig(@Autowired(required = false) BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title(ConstantsSwagger.SWAGGER_TITLE)
                        .version(appVersion)
                        .description(ConstantsSwagger.SWAGGER_DES)
                );
    }

}
