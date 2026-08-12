package it.hndigee.zoon.user.manager.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cfz_mnu_adm_tab")
public class ConfigMenuAdmin {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_mnu_adm", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idMenuRelated {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "ide_mnu_adm_pad")
    private Long idMenuRelated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} icon {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "ico", length = 50)
    private String icon;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} externalPath {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE)
    @Column(name = "flg_esr_pth", nullable = false, length = 1)
    private String externalPath;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} persistent {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE)
    @Column(name = "flg_fss", nullable = false, length = 1)
    private String persistent;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} path {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "pth", length = 1000)
    private String path;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "ord_vsb", nullable = false)
    private Long order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} key {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "key", nullable = false, length = 50)
    private String key;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} style {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "cls", length = 100)
    private String style;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_CONFIG_MENU_ADMIN}
     */
    @Column(name = "lbl_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public ConfigMenuAdmin() {
        super();
    }

}
