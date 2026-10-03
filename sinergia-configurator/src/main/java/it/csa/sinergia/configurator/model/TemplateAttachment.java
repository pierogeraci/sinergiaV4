package it.csa.sinergia.configurator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Positive;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_TEMPLATE_ATTACHMENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "all_tmt_tab")
public class TemplateAttachment {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_all_tmt", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_NAME)
    @Column(name = "nom_all", nullable = false, length = 250)
    private String name;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_TEMPLATE)
    @Positive()
    @Column(name = "ide_tmt", nullable = false)
    private Long idTemplate;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ATTACHMENT_FILE)
    @Column(name = "fil_all")
    private byte[] file;

}
