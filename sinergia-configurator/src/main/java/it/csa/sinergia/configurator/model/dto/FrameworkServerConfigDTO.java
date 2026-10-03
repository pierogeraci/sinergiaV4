package it.csa.sinergia.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class FrameworkServerConfigDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_NAME_ADDRESS)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String serverNameAddress;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_PORT)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    private String serverPort;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_WEB_URL)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String webUrl;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FRAMEWORK_URL)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String frameworkUrl;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME_ADMIN)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String usernameAdmin;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD_ADMIN)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String passwordAdmin;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME_SYSTEM_ADMINISTRATOR)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String usernameSystemAdministrator;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD_SYSTEM_ADMINISTRATOR)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String passwordSystemAdministrator;

}
