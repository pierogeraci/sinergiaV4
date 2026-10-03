package it.csa.sinergia.entity.repository;

import it.csa.sinergia.entity.model.EntityFieldset;
import it.csa.sinergia.entity.utils.ConstantsDoc;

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
