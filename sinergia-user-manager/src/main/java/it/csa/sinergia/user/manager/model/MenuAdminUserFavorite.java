package it.csa.sinergia.user.manager.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_MENU_ADMIN_FAVORITE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "mnu_adm_usr_fav")
public class MenuAdminUserFavorite {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_mnu_adm_usr_fav", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} user {@value ConstantsDoc#DOC_FIELD_MENU_ADMIN_USER_FAVORITE}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.PROVIDER_DEFAULT, name = "app_pfl_tab_ide_pfl_fkey"), name = "ide_usr")
    private User user;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} configMenuAdmin {@value ConstantsDoc#DOC_FIELD_MENU_ADMIN_USER_FAVORITE}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.PROVIDER_DEFAULT, name = "app_pfl_tab_ide_app_default_fkey"), name = "ide_cfz_mnu_adm")
    private ConfigMenuAdmin configMenuAdmin;

}
