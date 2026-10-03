package it.csa.sinergia.user.manager.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "prt_vsb_ent_tab")
public class UserProfileEntityPropertyVisible {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_prt_vsb_ent", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_USER_PROFILE)
    @Column(name = "ide_pfl_utn", nullable = false)
    private Long idUserProfile;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityName {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_NAME_ENTITY)
    @Column(name = "jcr_nom_ent", nullable = false, length = 1000)
    private String entityName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} propertyName {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ENTITY_ACTION_JCR_PROPERTY_NAME)
    @Column(name = "jcr_nom_prt_ent", nullable = false, length = 100)
    private String propertyName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} propertyRelatedName {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ENTITY_ACTION_JCR_PROPERTY_NAME)
    @Column(name = "jcr_nom_prt_ent_pad", length = 100)
    private String propertyRelatedName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} syncSession {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SYNC_SESSION)
    @Column(name = "ses_crm", length = 50)
    private String syncSession;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserProfileEntityPropertyVisible() {
        super();
    }

}
