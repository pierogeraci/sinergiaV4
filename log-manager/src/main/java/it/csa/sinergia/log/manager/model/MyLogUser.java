package it.csa.sinergia.log.manager.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_LOG_USER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
@Entity
@Table(name = "ana_log_utn_tab")
public class MyLogUser {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_log_utn", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} system {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_SYSTEM)
    @Column(name = "sis", nullable = false, length = 100)
    private String system;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ORGANIZATION_ID)
    @Column(name = "ide_ppo")
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_PROFILE)
    @Column(name = "ide_pfl_utn")
    private Long idUserProfile;

    @Column(name = "tenant_id", length = 100)
    private String tenantId;

    @Column(name = "engine_profile_id", length = 24)
    private String engineProfileId;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userName {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USERNAME)
    @Column(name = "usd", nullable = false, length = 500)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creationDate {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_CREATION_DATE)
    @Column(name = "tms_cre", nullable = false, length = 29)
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime creationDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} level {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_LEVEL)
    @Column(name = "liv", nullable = false, length = 10)
    @Pattern(regexp = "info|warning|error|critical", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String level;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} flagDelete {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DELETED)
    @Column(name = "flg_eli", nullable = false, length = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String flagDelete;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} activity {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL)
    @Column(name = "ati_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String activityMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} description {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL)
    @Column(name = "des_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String descriptionMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idDataAssociated {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID)
    @Column(name = "ide_app_col", length = 500)
    private String idDataAssociated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalData {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ADDITIONAL_DATA)
    @Column(name = "dto_agi")
    @JsonRawValue
    private String additionalData;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalDataMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_ADDITIONAL_MULTILINGUAL_DATA)
    @Column(name = "dto_agi_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String additionalDataMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalUserData {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_ADDITIONAL_DATA)
    @Column(name = "utn_dto_agi")
    @JsonRawValue
    private String additionalUserData;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalUserDataMultilingual {@value ConstantsDoc#DOC_FIELD_DOC_LOG_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LOG_USER_ADDITIONAL_MULTILINGUAL_DATA)
    @Column(name = "utn_dto_agi_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String additionalUserDataMultilingual;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public MyLogUser() {
        super();
    }

}
