package it.csa.sinergia.communicator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_REGISTRATION}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
public class MailRegistrationDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} recipientMailAddress {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RECIPIENT)
    @NotNull()
    @NotBlank()
    @Size(max = 2000)
    @Email()
    private String recipientMailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} subject {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SUBJECT)
    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String subject;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} body {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_BODY)
    @NotNull()
    @NotBlank()
    private String body;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TYPE)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "email|pec", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SYSTEM)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} nameTemplate {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE_NAME)
    @Size(max = 100)
    private String nameTemplate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creationDate {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_CREATION_DATE)
    @NotNull()
    private LocalDateTime creationDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sendingDate {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDING_DATE)
    @NotNull()
    private LocalDateTime sendingDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activeTls {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_QUEUE_ACTIVE_TLS)
    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String activeTls;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} senderMailAddress {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MAIL_ADDRESS_SENDER)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    @Email()
    private String senderMailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} senderServer {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_SERVER_PROTOCOL)
    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "smtp|smtps")
    private String senderServer;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} serverOutputAddressName {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME)
    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String serverOutputAddressName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} serverOutputPort {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_PORT)
    @Size(max = 10)
    private String serverOutputPort;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} username {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME)
    @Size(max = 250)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} password {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD)
    @Size(max = 250)
    private String password;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} attachmentList {@value ConstantsDoc#DOC_FIELD_REGISTRATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENTS)
    private List<MailAttachmentDTO> attachmentList;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailRegistrationDTO() {
        super();
    }

}
