package it.hndigee.zoon.user.manager.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_utn_onl_tab")
public class UserOnline {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_utn_onl", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idRole {@value ConstantsDoc#DOC_FIELD_USER_PROFILE}
     */
    @Column(name = "ide_utn", nullable = false)
    @JsonIgnore
    private Long idUser;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} keySession {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Column(name = "unc_key", nullable = false, length = 15)
    private String keySession;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} zoonClient {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Column(name = "sis", nullable = false, length = 40)
    private String zoonClient;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} accessTime {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Column(name = "tms_ace", nullable = false, length = 29)
    private LocalDateTime accessTime;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Column(name = "jcr_tkn")
    private String jcrToken;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} appToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Column(name = "tkn")
    private String appToken;


    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} user {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_utn", insertable = false, updatable = false)
    private User user;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserOnline() {
        super();
    }

}
