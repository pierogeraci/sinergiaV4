package it.csa.sinergia.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.api.utils.ConstantsParameters;
import it.csa.sinergia.api.utils.ConstantsSwagger;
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
                )
                .addSecurityItem(new SecurityRequirement().addList("IntegrationKey"))
                .components(
                        new Components()
                                .addSecuritySchemes("IntegrationKey", new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER)
                                        .name("X-API-Key")
                                        .description("Credenziale per integrazione: tenant/profilo fissi e permessi esatti. Alternativa al JWT, mai insieme."))
                                .addSecuritySchemes(ConstantsParameters.HEADER_TOKEN,
                                        new SecurityScheme()
                                                .name(ConstantsParameters.HEADER_TOKEN)
                                                .description("JWT locale firmato. Identità e tenant verificati; keyApi e KeySession non autenticano.")
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                )
                )
                .info(new Info()
                        .title("Sinergia — API REST per sistemi esterni")
                        .version(buildProperties.getVersion())
                        .description("Autenticazione JWT locale oppure X-API-Key per integrazioni provisionate. "
                                + "Le API key sono ammesse solo sulle operazioni item/HL7 esplicitamente concesse. "
                                + "Login pubblico con username/password e header x-tenant-id; "
                                + "usare poi Authorize con il JWT, senza scrivere il prefisso Bearer. "
                                + "Il profilo facoltativo x-profile-id viene verificato sull'Engine. "
                                + "keyApi e KeySession non autenticano. Il listener TCP MLLP non autenticato è disabilitato. "
                                + "I payload item/regole dipendono dalla configurazione dell'entità. "
                                + "Try it out esegue richieste reali: le operazioni di scrittura modificano dati. "
                                + "Logging invariato: evitare dati sensibili nei collaudi.")
                        .license(new License()
                                .name(ConstantsDoc.OTHER_AUTHOR)
                                .url("https://www.csadocuments.com/")
                        )
                )
                .servers(java.util.List.of(new io.swagger.v3.oas.models.servers.Server()
                        .url("/sinergia-api").description("Stessa origine del servizio API")));
    }

    @Bean
    public org.springdoc.core.customizers.OpenApiCustomiser externalContract() {
        return api -> api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, op) -> {
            boolean login = path.equals("/v1/api/authenticate/login/") && method.name().equals("POST");
            if (login) op.setSecurity(java.util.List.of());
            if (op.getSummary() == null && op.getDescription() != null)
                op.setSummary(op.getDescription().replaceAll("<[^>]*>", "").split("[\\r\\n]")[0]);
            if (!login) {
                boolean present = op.getParameters() != null && op.getParameters().stream()
                        .anyMatch(p -> "x-profile-id".equals(p.getName()));
                if (!present) op.addParametersItem(new io.swagger.v3.oas.models.parameters.HeaderParameter()
                        .name("x-profile-id").required(false)
                        .description("Profilo attivo appartenente all'utente autenticato. Se omesso, risoluzione del profilo predefinito sull'Engine.")
                        .schema(new io.swagger.v3.oas.models.media.StringSchema()));
            }
            java.util.Map<String, String> errors = java.util.Map.of(
                    "400", "Richiesta non valida: header obbligatori mancanti o JSON non leggibile.",
                    "401", "Credenziali assenti, token non valido/scaduto o autenticazione rifiutata.",
                    "403", "Tenant/identità discordante, utente disabilitato o profilo non ammesso.",
                    "413", "REQUEST_TOO_LARGE / UPLOAD_TOO_LARGE: corpo o file oltre il limite configurato.",
                    "429", "RATE_LIMIT_EXCEEDED: limite per IP e istanza; Retry-After in secondi.",
                    "502", "DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect.",
                    "503", "DOWNSTREAM_UNAVAILABLE / IDENTITY_SERVICE_UNAVAILABLE / REQUEST_CAPACITY_EXCEEDED.",
                    "504", "DOWNSTREAM_TIMEOUT: timeout di connessione o lettura; nessun retry applicativo.");
            errors.forEach((status, description) -> op.getResponses().addApiResponse(status,
                    new io.swagger.v3.oas.models.responses.ApiResponse().description(description)
                            .content(new io.swagger.v3.oas.models.media.Content().addMediaType("application/json",
                                    new io.swagger.v3.oas.models.media.MediaType()
                                            .schema(new io.swagger.v3.oas.models.media.ObjectSchema()
                                                    .addProperties("message", new io.swagger.v3.oas.models.media.StringSchema())
                                                    .addProperties("data", new io.swagger.v3.oas.models.media.Schema<>().nullable(true)))
                                            .example(java.util.Collections.singletonMap("message", description.split(":")[0]))))));
            op.getResponses().addApiResponse("default", new io.swagger.v3.oas.models.responses.ApiResponse()
                    .description("Gli errori HTTP downstream mantengono lo status 4xx/5xx con message=DOWNSTREAM_HTTP_<status> e data=null; corpo e header interni non sono esposti."));
            for (String status : java.util.List.of("429", "503")) {
                op.getResponses().get(status).addHeaderObject("Retry-After",
                        new io.swagger.v3.oas.models.headers.Header().description("Secondi prima di riprovare; presente per limiti locali.")
                                .schema(new io.swagger.v3.oas.models.media.StringSchema()));
            }
        }));
    }
}
