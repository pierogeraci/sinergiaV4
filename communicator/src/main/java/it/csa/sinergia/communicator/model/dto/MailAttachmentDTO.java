package it.csa.sinergia.communicator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
public class MailAttachmentDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEmail {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_EMAIL)
    private Long idMail;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} name {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String name;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} file {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_FILE)
    @NotNull()
    private byte[] file;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailAttachmentDTO() {
        super();
    }

}
