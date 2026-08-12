package it.hndigee.zoon.entity.repository;

import it.hndigee.zoon.entity.model.EntityFieldset;
import it.hndigee.zoon.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ENTITY_FIELDSET_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetRepository extends BaseAbstractRepository<EntityFieldset, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return List
     */
    List<EntityFieldset> getAllByIdEntityEquals(Long idEntity);

}
