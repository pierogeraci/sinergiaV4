package it.csa.sinergia.entity.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_COMPONENT_FORM_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@javax.persistence.Entity
@Table(name = "cfz_frm_dto_tab")
public class EntityComponentFormConfig {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_frm_dto", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "ord_vsb", nullable = false)
    private Long order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} type {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "tpl", nullable = false, length = 100)
    private String type;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} style {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "cls", length = 1000)
    private String style;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "lbl_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} placeholderMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "plh_mul_lng", columnDefinition = "json")
    @JsonRawValue
    private String placeholderMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} changeEventListenerCode {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "cab_eve_cod")
    private String changeEventListenerCode;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} validator {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "vdz", length = 1000)
    private String validator;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} validator {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_val_lis", nullable = false, length = 1)
    private String valuesFromList;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} creatableAction {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_TABLE_CONFIG}
     */
    @Pattern(regexp = "[01]", flags = Pattern.Flag.CASE_INSENSITIVE, message = ConstantsDoc.DOC_DATA_FORMAT)
    @Column(name = "flg_agi_azn", nullable = false, length = 1)
    private String creatableAction;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} additionalData {@value ConstantsDoc#DOC_FIELD_ENTITY_COMPONENT_FORM_CONFIG}
     */
    @Column(name = "dto_agi", nullable = false, length = 1000)
    private String additionalData;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityComponentFormConfig() {
        super();
    }

}
