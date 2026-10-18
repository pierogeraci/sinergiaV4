package it.csa.sinergia.communicator.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG_SWAGGER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Configuration
@ConditionalOnProperty(name = "swagger_enabled", havingValue = "true")
public class SwaggerConfig {

    private final BuildProperties buildProperties;

    public SwaggerConfig(BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title(ConstantsSwagger.SWAGGER_TITLE)
                        .version(buildProperties.getVersion())
                        .description(ConstantsSwagger.SWAGGER_DES)
                        .license(new License()
                                .name("Author")
                                .url("https://www.csadocuments.com/")
                        )
                )
                .externalDocs(new ExternalDocumentation()
                        .description("Product Zoon")
                        .url("https://zoon.digital/")
                );
    }

}
