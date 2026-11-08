package it.csa.sinergia.entity.model;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import java.io.Serializable;

/**
 * {@value ConstantsDoc#DOC_CLASS_ID_ENTITY_FIELDSET_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class IdEntityFieldsetComponent implements Serializable {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @Column(name = "ide_rag_cpt_ent", unique = true, nullable = false)
    private Long idEntityFieldset;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @Column(name = "ide_cpt_ent", unique = true, nullable = false)
    private Long idEntityComponent;

}
