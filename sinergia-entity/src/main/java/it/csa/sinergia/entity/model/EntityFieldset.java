package it.csa.sinergia.entity.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonRawValue;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "rag_cpt_ent_tab")
public class EntityFieldset {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_rag_cpt_ent", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idEntity {@value ConstantsDoc#DOC_FIELD_ENTITY_FIELDSET}
     */
    @Column(name = "ide_ent", nullable = false)
    private Long idEntity;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} order {@value ConstantsDoc#DOC_FIELD_ENTITY_FIELDSET}
     */
    @Column(name = "ord_vsb", nullable = false)
    private int order;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} name {@value ConstantsDoc#DOC_FIELD_ENTITY_FIELDSET}
     */
    @Column(name = "jcr_nom_rag_ent", nullable = false, length = 500)
    private String name;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} labelMultilingual {@value ConstantsDoc#DOC_FIELD_ENTITY_FIELDSET}
     */
    @Column(name = "lbl_rag_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} entityFieldsetComponentList {@value ConstantsDoc#DOC_FIELD_ENTITY_FIELDSET}
     */
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToMany(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_rag_cpt_ent", insertable = false, updatable = false)
    private List<EntityFieldsetComponent> entityFieldsetComponentList = new ArrayList<>(0);

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityFieldset() {
        super();
    }

}
