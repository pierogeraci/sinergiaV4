package it.hndigee.zoon.user.manager.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_APP_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "app_ent_tab")
public class AppEntity {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_app_ent", unique = true, nullable = false)
    private Long id;


    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "ord", nullable = false)
    private Long order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityName {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "jcr_nom_ent", nullable = false, length = 1000)
    private String entityName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idApp {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "ide_app", nullable = false)
    @JsonIgnore
    private Long idApp;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "ide_pfl_utn")
    private Long idUserProfile;

}
