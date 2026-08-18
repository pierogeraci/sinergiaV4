package it.hndigee.zoon.user.manager.model;

import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_utn_tab")
public class User {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_utn", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "jcr_uuid", nullable = false, length = 50)
    private String jcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} username {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "usd_utn", nullable = false, length = 250)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} emailAddress {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "idz_eml", nullable = false, length = 250)
    private String emailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} fileAvatar {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "blb_fil_img")
    private String fileAvatar;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} nameFileAvatar {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "nom_fil_img", length = 500)
    private String nameFileAvatar;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} extensionFileAvatar {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "ets_fil_img", length = 10)
    private String extensionFileAvatar;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} syncSession {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Column(name = "ses_crm", length = 50)
    private String syncSession;

    /**
     * Hash BCrypt della password (usato solo in auth.mode=local).
     */
    @Column(name = "pwd_hash", length = 72)
    private String pwdHash;

    /**
     * Nome dell'utente (display name per la tab Storia).
     */
    @Column(name = "first_name", length = 250)
    private String firstName;

    /**
     * Cognome dell'utente (display name per la tab Storia).
     */
    @Column(name = "last_name", length = 250)
    private String lastName;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public User() {
        super();
    }

}
