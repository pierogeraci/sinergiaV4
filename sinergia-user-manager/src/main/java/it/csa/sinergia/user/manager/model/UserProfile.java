package it.csa.sinergia.user.manager.model;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_USER_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_pfl_utn_tab")
public class UserProfile {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_pfl_utn", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_USER_PROFILE}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_USER_PROFILE}
     */
    @Column(name = "jcr_uuid", nullable = false, length = 50)
    private String jcrUUID;
//
    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} syncSession {@value ConstantsDoc#DOC_FIELD_USER_PROFILE}
     */
    @Column(name = "ses_crm", length = 50)
    private String syncSession;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserProfile() {
        super();
    }

}
