package it.csa.sinergia.entity.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonRawValue;
import it.csa.sinergia.entity.utils.Constants;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;
import java.util.ArrayList;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@javax.persistence.Entity
@Table(name = "ana_ent_tab")
public class Entity {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_ent", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOwner {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "ide_ppo", nullable = false)
    private Long idOwner;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} itemId {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "jcr_uuid_ent", length = 50)
    private String itemId;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} containerId {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "con_jcr_uuid", length = 50)
    private String containerId;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} versionable {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_ver", nullable = false, length = 1)
    private String versionable;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} name {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "jcr_nom_ent", length = 100)
    private String name;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "lbl_ent_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} path {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "pth_ent", nullable = false, length = 100)
    private String path;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} color {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "ent_cle", nullable = false, length = 10)
    private String color;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} icon {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "ent_ico", nullable = false, length = 50)
    private String icon;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} titleMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "tit_ent_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String titleMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} subtitleMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "sti_ent_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String subtitleMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} preLoadingCode {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Column(name = "pma_crm_cod")
    private String preLoadingCode;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sinergiaType {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[0123]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "tpl_ent", nullable = false, length = 1)
    private String sinergiaType;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creatable {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_cre", nullable = false, length = 1)
    private String creatable;

    /**
     * Nome del campo scelto nel motore per il collegamento "Apri" (uno solo per entità).
     * Null = nessuna scelta. Solo sincronizzato: l'apertura nel Client non lo usa ancora.
     */
    @Column(name = "nom_cpt_ape", length = 100)
    private String openPropertyName;

    /**
     * Flag "entità di tipo cartella" (gerarchia a cartelle, Fase 8): propagato dall'engine via
     * sync, indica se l'entità va instradata alla pagina cartelle del Client invece che alla
     * lista standard.
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_folder", nullable = false, length = 1)
    private String folder;

    /**
     * Vista booleana di {@link #folder} esposta come "sinergiaFolder" nel JSON: il Client Angular
     * instrada le entità cartella confrontando questo campo con {@code === true}, coerentemente
     * con il flag booleano già presente su SinergiaEntity (engine).
     */
    public boolean isSinergiaFolder() {
        return Constants.IS_ACTIVE.getValue().equals(this.folder);
    }

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} useFilter {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_flt_utz", nullable = false, length = 1)
    private String useFilter;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} hiddenFilter {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_flt_nst", nullable = false, length = 1)
    private String hiddenFilter;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} openFilter {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_flt_ape", nullable = false, length = 1)
    private String openFilter;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} showColumnFavorite {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_fav", nullable = false, length = 1)
    private String showColumnFavorite;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} showColumnMultipleSelection {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_mul_sel", nullable = false, length = 1)
    private String showColumnMultipleSelection;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} showColumnentityName {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_ent", nullable = false, length = 1)
    private String showColumnentityName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} showColumnAction {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_azn", nullable = false, length = 1)
    private String showColumnAction;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} showColumnMatchingSearch {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_rcc", nullable = false, length = 1)
    private String showColumnMatchingSearch;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityComponentList {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToMany(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @OrderBy(value = "order")
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_ent", insertable = false, updatable = false)
    private List<EntityComponent> entityComponentList = new ArrayList<>(0);

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityFieldsetList {@value ConstantsDoc#DOC_FIELD_ENTITY}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToMany(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @OrderBy(value = "order")
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_ent", insertable = false, updatable = false)
    private List<EntityFieldset> entityFieldsetList = new ArrayList<>(0);

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public Entity() {
        super();
    }

}
