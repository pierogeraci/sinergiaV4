package it.hndigee.zoon.configurator.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_TEMPLATE_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_tmt_tab")
public class TemplateCatalog {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_tmt", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    @Column(name = "ide_ppo")
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE_NAME)
    @Column(name = "nom_tmt", nullable = false, length = 100)
    private String templateName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE)
    @Column(name = "flg_att", nullable = false, length = 1)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE)
    @Column(name = "tmt", nullable = false)
    private String template;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @Column(name = "lng_tmt", nullable = false, length = 2)
    private String templateLanguage;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @Column(name = "ogg_tmt", nullable = false, length = 1000)
    private String templateSubject;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TEMPLATE_ATTACHMENT_LIST)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToMany(fetch = FetchType.EAGER, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_tmt", insertable = false, updatable = false)
    private List<TemplateAttachment> templateAttachmentList = new ArrayList<>(0);

}
