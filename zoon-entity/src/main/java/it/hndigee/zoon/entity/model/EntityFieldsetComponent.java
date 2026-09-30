package it.hndigee.zoon.entity.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cpt_ent_rag_tab")
@IdClass(IdEntityFieldsetComponent.class)
public class EntityFieldsetComponent {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @Column(name = "ide_rag_cpt_ent", unique = true, nullable = false)
    @JsonIgnore
    private Long idEntityFieldset;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @Column(name = "ide_cpt_ent", unique = true, nullable = false)
    private Long idEntityComponent;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public EntityFieldsetComponent() {
        super();
    }

}
