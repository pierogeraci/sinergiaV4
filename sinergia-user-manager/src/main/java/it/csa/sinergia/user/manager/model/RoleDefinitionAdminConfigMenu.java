package it.csa.sinergia.user.manager.model;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ADMIN_TYPE_CONFIG_MENU}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "rol_def_adm_mnu_tab")
public class RoleDefinitionAdminConfigMenu {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_rol_def_adm_mnu", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idConfigMenuAdmin {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "ide_mnu_adm", nullable = false)
    private Long idConfigMenuAdmin;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idRoleDefinitionAdmin {@value ConstantsDoc#DOC_FIELD_APP_ENTITY}
     */
    @Column(name = "ide_rol_def_adm", nullable = false)
    private Long idRoleDefinitionAdmin;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public RoleDefinitionAdminConfigMenu() {
        super();
    }
}
