package it.hndigee.zoon.user.manager.model;

import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_APP_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "app_rol_tab")
public class AppRole {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_app_rol", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idApp {@value ConstantsDoc#DOC_FIELD_APP_ROLE}
     */
    @Column(name = "ide_app", nullable = false)
    private Long idApp;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idRole {@value ConstantsDoc#DOC_FIELD_APP_ROLE}
     */
    @Column(name = "ide_rol", nullable = false)
    private Long idRole;

}
