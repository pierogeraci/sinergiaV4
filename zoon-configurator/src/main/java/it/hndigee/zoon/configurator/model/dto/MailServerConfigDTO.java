package it.hndigee.zoon.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class MailServerConfigDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TYPE_CONFIG)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String typeConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_TYPE_CONFIG)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "EMAIL|PEC|ALL", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String senderTypeConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_TLS)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String activeTls;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MAIL_ADDRESS_SENDER)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String mailAddressSender;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_SERVER)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "SMTP|SMTPS", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String senderServer;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String serverOutputAddressName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_PORT)
    @Size(max = 10)
    private String serverOutputPort;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME)
    @Size(max = 250)
    private String username;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD)
    @Size(max = 250)
    private String password;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_MAIL)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String active;

}
