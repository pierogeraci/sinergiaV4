package it.hndigee.zoon.communicator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_QUEUE}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@Entity
@Table(name = "cda_inv_eml_tab")
public class MailSendingQueue {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cda_inv_eml", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEmail {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_EMAIL)
    @Positive()
    @Column(name = "ide_eml", nullable = false)
    private Long idMail;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SYSTEM)
    @Column(name = "sis", nullable = false, length = 100)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} nameTemplate {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE_NAME)
    @Column(name = "nom_tmt", nullable = false, length = 100)
    private String nameTemplate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creationDate {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_CREATION_DATE)
    @Column(name = "tms_cre", nullable = false, length = 29)
    private LocalDateTime creationDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sendingDate {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDING_DATE)
    @Column(name = "tms_inv", nullable = false, length = 29)
    private LocalDateTime sendingDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activeTls {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_QUEUE_ACTIVE_TLS)
    @Column(name = "flg_tls", nullable = false, length = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String activeTls;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} senderMailAddress {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MAIL_ADDRESS_SENDER)
    @Column(name = "idz_eml_mit", nullable = false, length = 250)
    private String senderMailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} senderServer {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_SERVER_PROTOCOL)
    @Column(name = "tpl_srv_usc", nullable = false, length = 10)
    private String serverProtocol;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} serverOutputAddressName {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME)
    @Column(name = "idz_nom_srv_usc", nullable = false, length = 100)
    private String serverOutputAddressName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} serverOutputPort {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_PORT)
    @Column(name = "prt_srv_usc", length = 10)
    private String serverOutputPort;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} username {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME)
    @Column(name = "usd_utn", length = 250)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activeTls {@value ConstantsDoc#DOC_FIELD_QUEUE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD)
    @Column(name = "pwd_utn", length = 250)
    private String password;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailSendingQueue() {
        super();
    }

}
