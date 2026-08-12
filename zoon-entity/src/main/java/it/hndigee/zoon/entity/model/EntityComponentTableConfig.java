package it.hndigee.zoon.entity.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_COMPONENT_TABLE_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@javax.persistence.Entity
@Table(name = "cfz_lis_dto_tab")
public class EntityComponentTableConfig {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_lis_dto", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Column(name = "ord_vsb", nullable = false)
    private Long order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Column(name = "tpl", nullable = false, length = 100)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} sortable {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_ord", nullable = false, length = 1)
    private String sortable;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} visible {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_vsb", nullable = false, length = 1)
    private String visible;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} hidden {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_nst", nullable = false, length = 1)
    private String hidden;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityTableColumn {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_ent_tab", nullable = false, length = 1)
    private String entityTableColumn;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} lookupTableColumn {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_ref_tab", nullable = false, length = 1)
    private String lookupTableColumn;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Column(name = "lbl_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} style {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Column(name = "stl", nullable = false, length = 1000)
    private String style;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} fixedPosition {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Column(name = "pos_fss", length = 50)
    private String fixedPosition;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityComponentTableConfig() {
        super();
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     *
     * @param entityComponentTableConfig {@value ConstantsDoc#DOC_USED_COMPONENT_TABLE_CONFIG}
     */
    public EntityComponentTableConfig(EntityComponentTableConfig entityComponentTableConfig) {
        super();
        this.order = entityComponentTableConfig.getOrder();
        this.type = entityComponentTableConfig.getType();
        this.sortable = entityComponentTableConfig.getSortable();
        this.visible = entityComponentTableConfig.getVisible();
        this.hidden = entityComponentTableConfig.getHidden();
        this.entityTableColumn = entityComponentTableConfig.getEntityTableColumn();
        this.lookupTableColumn = entityComponentTableConfig.getLookupTableColumn();
        this.labelMultilingual = entityComponentTableConfig.getLabelMultilingual();
        this.style = entityComponentTableConfig.getStyle();
        this.fixedPosition = entityComponentTableConfig.getFixedPosition();
    }

}
