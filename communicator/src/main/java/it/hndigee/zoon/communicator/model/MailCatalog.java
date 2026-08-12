package it.hndigee.zoon.communicator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_EMAIL}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@Entity
@Table(name = "ana_eml_tab")
public class MailCatalog {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_eml", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} recipientMailAddress {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RECIPIENT)
    @Column(name = "dsi_eml", nullable = false, length = 2000)
    private String recipientMailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} subject {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SUBJECT)
    @Column(name = "ogg_eml", nullable = false, length = 1000)
    private String subject;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} body {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_BODY)
    @Column(name = "crp_eml", nullable = false)
    private String body;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TYPE)
    @Column(name = "tpl_inv", nullable = false, length = 10)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sendingDate {@value ConstantsDoc#DOC_FIELD_EMAIL}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDING_DATE)
    @Column(name = "tms_inv", length = 29)
    private LocalDateTime sendingDate;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailCatalog() {
        super();
    }

}
