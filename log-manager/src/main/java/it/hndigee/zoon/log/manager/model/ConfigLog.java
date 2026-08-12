package it.hndigee.zoon.log.manager.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_CONF_LOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
@Entity
@Table(name = "cfz_log_tab")
public class ConfigLog {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_log", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ORGANIZATION_ID)
    @Column(name = "ide_ppo")
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_SYSTEM)
    @Column(name = "sis", nullable = false, length = 100)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_TYPE)
    @Column(name = "tpl", nullable = false, length = 10)
    @Pattern(regexp = "user|system", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelInfo {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_INFO)
    @Column(name = "flg_att_ifm", nullable = false, length = 1)
    private String flagActiveLevelInfo;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelWarning {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_WARNING)
    @Column(name = "flg_att_war", nullable = false, length = 1)
    private String flagActiveLevelWarning;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelError {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_ERROR)
    @Column(name = "flg_att_ero", nullable = false, length = 1)
    private String flagActiveLevelError;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagActiveLevelCritical {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_CRITICAL)
    @Column(name = "flg_att_cri", nullable = false, length = 1)
    private String flagActiveLevelCritical;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} quantityLogAvailability {@value ConstantsDoc#DOC_FIELD_DOC_CONFIG_LOG}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_QUANTITY_LOG_AVAILABILITY)
    @Column(name = "stc_qta", nullable = false)
    private Long quantityLogAvailability;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public ConfigLog() {
        super();
    }

}
