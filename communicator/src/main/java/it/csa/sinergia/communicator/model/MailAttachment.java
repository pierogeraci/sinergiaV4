package it.csa.sinergia.communicator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Positive;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@Entity
@Table(name = "all_eml_tab")
public class MailAttachment {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_all_eml", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEmail {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_EMAIL)
    @Positive()
    @Column(name = "ide_eml", nullable = false)
    private Long idMail;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} name {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_NAME)
    @Column(name = "nom_all", nullable = false, length = 250)
    private String name;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} file {@value ConstantsDoc#DOC_FIELD_ATTACHMENT}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_FILE)
    @Column(name = "fil_all", nullable = false)
    private byte[] file;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MailAttachment() {
        super();
    }

}
