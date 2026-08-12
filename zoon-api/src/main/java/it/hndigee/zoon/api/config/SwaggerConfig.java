package it.hndigee.zoon.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.api.utils.ConstantsParameters;
import it.hndigee.zoon.api.utils.ConstantsSwagger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@value ConstantsDoc#CLASS_CONFIG_SWAGGER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Configuration
public class SwaggerConfig {

    private final BuildProperties buildProperties;

    public SwaggerConfig(BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .addSecurityItem(new SecurityRequirement()
                        .addList(ConstantsParameters.HEADER_TOKEN)
                        .addList(ConstantsParameters.DOMAIN_URL)
                        .addList(ConstantsParameters.KEY_API)
                        .addList(ConstantsParameters.HEADER_KEY_SESSION)
                )
                .components(
                        new Components()
                                .addSecuritySchemes(ConstantsParameters.HEADER_TOKEN,
                                        new SecurityScheme()
                                                .name(ConstantsParameters.HEADER_TOKEN)
                                                .description(ConstantsDoc.TODO_FAB)
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                                .addSecuritySchemes(ConstantsParameters.DOMAIN_URL,
                                        new SecurityScheme()
                                                .name(ConstantsParameters.DOMAIN_URL)
                                                .description(ConstantsDoc.FIELD_DOMAIN_URL)
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                                .addSecuritySchemes(ConstantsParameters.KEY_API,
                                        new SecurityScheme()
                                                .name(ConstantsParameters.KEY_API)
                                                .description(ConstantsDoc.TODO_FAB)
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                                .addSecuritySchemes(ConstantsParameters.HEADER_KEY_SESSION,
                                        new SecurityScheme()
                                                .name(ConstantsParameters.HEADER_KEY_SESSION)
                                                .description(ConstantsDoc.TODO_FAB)
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                )
                .info(new Info()
                        .title(ConstantsSwagger.SWAGGER_TITLE)
                        .version(buildProperties.getVersion())
                        .description(ConstantsSwagger.SWAGGER_DES)
                        .license(new License()
                                .name(ConstantsDoc.OTHER_AUTHOR)
                                .url("https://humanativaspa.it/")
                        )
                )
                .externalDocs(new ExternalDocumentation()
                        .description("Product Zoon")
                        .url("https://zoon.digital/")
                );
    }
}
