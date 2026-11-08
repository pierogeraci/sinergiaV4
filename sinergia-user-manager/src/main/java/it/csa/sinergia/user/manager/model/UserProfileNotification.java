package it.csa.sinergia.user.manager.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonRawValue;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE_NOTIFICATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_ntf_tab")
public class UserProfileNotification {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_ntf", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserNotificationSender {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "ide_utn_cre_ntf")
    @JsonIgnore
    private Long idUserNotificationSender;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUserProfile {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(name = "recipient_profile_id", nullable = false, length = 24)
    private String recipientProfileId;

    @Column(name = "sender_engine_user_id", nullable = false, length = 100)
    private String senderEngineUserId;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} message {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "msg_ntf", nullable = false, length = 1000)
    private String message;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creationDate {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "tms_cre", nullable = false, length = 29)
    private LocalDateTime creationDate;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} read {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "flg_ltt", nullable = false, length = 1)
    private String read;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} itemJcrUUID {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "jcr_uuid_ite", length = 50)
    private String itemJcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} itemTitle {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "tit_ite", length = 1000)
    private String itemTitle;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityJcrName {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "jcr_nom_ent", length = 1000)
    private String entityJcrName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityLabelMultilingual {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "jcr_nom_ent_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String entityLabelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityColor {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @Column(name = "ent_cle", length = 10)
    private String entityColor;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} userNotificationSender {@value ConstantsDoc#DOC_FIELD_USER_PROFILE_NOTIFICATION}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_utn_cre_ntf", insertable = false, updatable = false)
    private User userNotificationSender;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserProfileNotification() {
        super();
    }

}
