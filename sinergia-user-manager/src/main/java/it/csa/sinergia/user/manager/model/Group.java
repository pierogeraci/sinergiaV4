package it.csa.sinergia.user.manager.model;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_grp_tab")
public class Group {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_grp", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_GROUP}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_GROUP}
     */
    @Column(name = "jcr_uuid", nullable = false, length = 50)
    private String jcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} syncSession {@value ConstantsDoc#DOC_FIELD_GROUP}
     */
    @Column(name = "ses_crm", length = 50)
    private String syncSession;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public Group() {
        super();
    }

}
