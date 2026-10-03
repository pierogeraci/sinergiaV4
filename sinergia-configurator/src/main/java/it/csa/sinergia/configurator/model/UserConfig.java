package it.csa.sinergia.configurator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cfz_utn_tab")
public class UserConfig {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_utn", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_ID)
    @Column(name = "ide_utn", nullable = false)
    private Long idUser;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NOTIFICATION_QUANTITY_MAX)
    @Column(name = "ntf_qta_max", nullable = false)
    private Long notificationQuantityMax;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NOTIFICATION_VALIDITY_MAX)
    @Column(name = "ntf_qta_vld", nullable = false)
    private Long notificationQuantityValidity;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APPLICATION_LANGUAGE)
    @Column(name = "lng_app", nullable = false, length = 2)
    private String applicationLanguage;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserConfig() {
        super();
    }

}
