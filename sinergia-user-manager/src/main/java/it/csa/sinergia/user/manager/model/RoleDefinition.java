package it.csa.sinergia.user.manager.model;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ROLE_DEFINITION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_rol_def_tab")
public class RoleDefinition {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_rol_def", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_ROLE_DEFINITION}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_ROLE_DEFINITION}
     */
    @Column(name = "jcr_uuid", nullable = false, length = 50)
    private String jcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} syncSession {@value ConstantsDoc#DOC_FIELD_ROLE_DEFINITION}
     */
    @Column(name = "ses_crm", length = 50)
    private String syncSession;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public RoleDefinition() {
        super();
    }

}
