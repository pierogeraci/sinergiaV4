package it.hndigee.zoon.entity.model;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_COMPONENT_WIDGET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@javax.persistence.Entity
@Table(name = "wid_cpt_ent_tab")
public class EntityComponentWidget {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_wid_cpt_ent", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "tpl", length = 100)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} availableValuesType {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "dis_val_tpl", length = 100)
    private String availableValuesType;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} availableValuesString {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "dis_val_tso")
    private String availableValuesString;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} maxLength {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "max_lun")
    private Long maxLength;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} decimalDigits {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "dcm_num")
    private Long decimalDigits;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} minValue {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "min_val")
    private Long minValue;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} maxValue {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "max_val")
    private Long maxValue;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} rows {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "rig")
    private Long rows;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} cols {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "col")
    private Long cols;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} richtextControls {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "htm_tso_ctl")
    private String richtextControls;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} minQueryLengthForAutocomplete {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "min_que_lun_atm")
    private Long minQueryLengthForAutocomplete;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} datePattern {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "dat_ptn", length = 10)
    private String datePattern;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} mapHeight {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "map_alt")
    private Long mapHeight;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} customMarkerIconUrl {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Column(name = "cst_mar_ico_url", length = 10)
    private String customMarkerIconUrl;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} enablePathToMarker {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_WIDGET}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_att_pth_mar", length = 1)
    private String enablePathToMarker;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityComponentWidget() {
        super();
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     *
     * @param entityComponentWidget {@value ConstantsDoc#DOC_USED_COMPONENT_WIDGET}
     */
    public EntityComponentWidget(EntityComponentWidget entityComponentWidget) {
        super();
        this.type = entityComponentWidget.getType();
        this.availableValuesType = entityComponentWidget.getAvailableValuesType();
        this.availableValuesString = entityComponentWidget.getAvailableValuesString();
        this.maxLength = entityComponentWidget.getMaxLength();
        this.decimalDigits = entityComponentWidget.getDecimalDigits();
        this.minValue = entityComponentWidget.getMinValue();
        this.maxValue = entityComponentWidget.getMaxValue();
        this.rows = entityComponentWidget.getRows();
        this.cols = entityComponentWidget.getCols();
        this.richtextControls = entityComponentWidget.getRichtextControls();
        this.minQueryLengthForAutocomplete = entityComponentWidget.getMinQueryLengthForAutocomplete();
        this.datePattern = entityComponentWidget.getDatePattern();
        this.mapHeight = entityComponentWidget.getMapHeight();
        this.customMarkerIconUrl = entityComponentWidget.getCustomMarkerIconUrl();
        this.enablePathToMarker = entityComponentWidget.getEnablePathToMarker();
    }

}
