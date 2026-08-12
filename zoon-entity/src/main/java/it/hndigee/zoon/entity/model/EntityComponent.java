package it.hndigee.zoon.entity.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonRawValue;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.*;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import javax.validation.constraints.PositiveOrZero;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cpt_ent_tab")
public class EntityComponent {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cpt_ent", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEntity {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Positive(message = ConstantsDoc.DOC_NUMBER_FORMAT)
    @Column(name = "ide_ent", nullable = false)
    private Long idEntity;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idPropertyRelated {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @PositiveOrZero(message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "ide_cpt_ent_pad")
    private Long idComponentRelated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "ord_vsb", nullable = false)
    private Long order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} name {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "jcr_nom_cpt_ent", nullable = false, length = 100)
    private String name;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "lbl_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} componentType {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "tpl_cpt", nullable = false, length = 100)
    private String componentType;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} filters {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "flt", columnDefinition = "json")
    @JsonRawValue
    private String filters;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Column(name = "tpl", nullable = false, length = 100)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} multeplicity {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Positive(message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "max_mul", nullable = false, length = 1)
    private Long multeplicity;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} searchable {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_rcc", nullable = false, length = 1)
    private String searchable;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEntityComponentTableConfig {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @PositiveOrZero(message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "ide_cfz_lis_dto")
    @JsonIgnore
    private Long idEntityComponentTableConfig;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEntityComponentFormConfig {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @PositiveOrZero(message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "ide_cfz_frm_dto")
    @JsonIgnore
    private Long idEntityComponentFormConfig;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEntityComponentWidget {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @PositiveOrZero(message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "ide_wid_cpt_ent")
    @JsonIgnore
    private Long idEntityComponentWidget;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityComponentRelated {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_cpt_ent_pad", insertable = false, updatable = false)
    private EntityComponent entityComponentRelated;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityComponentTableConfig {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_cfz_lis_dto", insertable = false, updatable = false)
    private EntityComponentTableConfig entityComponentTableConfig;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityComponentFormConfig {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_cfz_frm_dto", insertable = false, updatable = false)
    private EntityComponentFormConfig entityComponentFormConfig;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityComponentWidget {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_wid_cpt_ent", insertable = false, updatable = false)
    private EntityComponentWidget entityComponentWidget;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityComponent() {
        super();
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     *
     * @param entityComponent {@value ConstantsDoc#DOC_USED_PROPERTY}
     */
    public EntityComponent(EntityComponent entityComponent) {
        super();
        this.id = entityComponent.getId();
        this.idEntity = entityComponent.getIdEntity();
        this.idComponentRelated = entityComponent.getIdComponentRelated();
        this.order = entityComponent.getOrder();
        this.name = entityComponent.getName();
        this.labelMultilingual = entityComponent.getLabelMultilingual();
        this.componentType = entityComponent.getComponentType();
        this.filters = entityComponent.getFilters();
        this.type = entityComponent.getType();
        this.multeplicity = entityComponent.getMulteplicity();
        this.searchable = entityComponent.getSearchable();
        this.idEntityComponentTableConfig = entityComponent.getIdEntityComponentTableConfig();
        this.idEntityComponentFormConfig = entityComponent.getIdEntityComponentFormConfig();
        this.idEntityComponentWidget = entityComponent.getIdEntityComponentWidget();
    }

}
