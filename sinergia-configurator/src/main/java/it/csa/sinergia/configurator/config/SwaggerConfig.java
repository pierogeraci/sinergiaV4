package it.csa.sinergia.configurator.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG_SWAGGER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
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
                        .license(new License()
                                .name(ConstantsDoc.OTHER_AUTHOR)
                                .url("https://www.csadocuments.com/")
                        )
                )
                .externalDocs(new ExternalDocumentation()
                        .description("Product Zoon")
                        .url("https://zoon.digital/")
                );
    }

}
