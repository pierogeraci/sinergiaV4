package it.hndigee.zoon.user.manager.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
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
                .addSecurityItem(new SecurityRequirement()
                        .addList(AuthInfoDTO.class.getSimpleName())
                        .addList(FrameworkServerConfigDTO.class.getSimpleName())
                )
                .components(
                        new Components()
                                .addSecuritySchemes(AuthInfoDTO.class.getSimpleName(),
                                        new SecurityScheme()
                                                .name(AuthInfoDTO.class.getSimpleName())
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                                .addSecuritySchemes(FrameworkServerConfigDTO.class.getSimpleName(),
                                        new SecurityScheme()
                                                .name(FrameworkServerConfigDTO.class.getSimpleName())
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                )
                )
                .info(new Info()
                        .title(ConstantsSwagger.SWAGGER_TITLE)
                        .version(appVersion)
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
