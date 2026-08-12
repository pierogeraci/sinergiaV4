package it.hndigee.zoon.user.manager.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "app_tab")
public class App {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_app", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} nameMultilingual {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "nom_app_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String nameMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} descMultilingual {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "des_app_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String descriptionMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} image {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "img")
    private String image;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} code {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "cod", nullable = false, length = 50)
    private String code;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} color {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "cle", length = 10)
    private String color;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creationDate {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "tms_cre", nullable = false, length = 29)
    private LocalDateTime creationDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} lastModifiedDate {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "tms_ult_mod_app", nullable = false, length = 29)
    private LocalDateTime lastModifiedDate;


    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserCreator {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "ide_utn_cre_app", nullable = false)
    private Long idUserCreator;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserLastUpdate {@value ConstantsDoc#DOC_FIELD_ADMIN_TYPE}
     */
    @Column(name = "ide_utn_ult_mod_app", nullable = false)
    private Long idUserLastUpdate;

}
