package it.csa.sinergia.user.manager.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_APP_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "app_pfl_tab")
public class AppProfile {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_app_pfl", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} profile {@value ConstantsDoc#DOC_FIELD_APP_PROFILE}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.PROVIDER_DEFAULT, name = "app_pfl_tab_ide_pfl_fkey"), name = "ide_pfl")
    private UserProfile profile;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} profile {@value ConstantsDoc#DOC_FIELD_APP_DEFAULT}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.PROVIDER_DEFAULT, name = "app_pfl_tab_ide_app_default_fkey"), name = "ide_app_default")
    private App appDefault;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} profile {@value ConstantsDoc#DOC_FIELD_APP_OPEN}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.PROVIDER_DEFAULT, name = "app_pfl_tab_ide_app_last_open_fkey"), name = "ide_app_last_open")
    private App lastAppOpen;

}
