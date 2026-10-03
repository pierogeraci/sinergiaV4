package it.csa.sinergia.communicator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_EMAIL}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
public class MailCatalogDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} recipientMailAddress {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RECIPIENT)
    @NotNull()
    @NotBlank()
    @Size(max = 2000)
    @Email()
    private String recipientMailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} subject {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SUBJECT)
    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String subject;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} body {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_BODY)
    @NotNull()
    @NotBlank()
    private String body;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TYPE)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "email|pec", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sendingDate {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDING_DATE)
    private LocalDateTime sendingDate;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailCatalogDTO() {
        super();
    }

}
