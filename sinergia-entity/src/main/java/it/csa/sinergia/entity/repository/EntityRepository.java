package it.csa.sinergia.entity.repository;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityRepository extends BaseAbstractRepository<Entity, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param name    {@value ConstantsDoc#DOC_USED_SEARCH_NAME}
     * @param idOwner {@value ConstantsDoc#DOC_FIELD_ID_OWNER}
     * @return Entity
     */
    Entity getByNameEqualsAndIdOwnerEquals(String name, Long idOwner);
    Entity getByItemIdEqualsAndIdOwnerEquals(String itemId, Long idOwner);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOwner  {@value ConstantsDoc#DOC_FIELD_ID_OWNER}
     * @param sinergiaType {@value ConstantsDoc#DOC_USED_ENTITY_ZOON_TYPE}
     * @return List
     */
    List<Entity> getAllByIdOwnerEqualsAndSinergiaTypeEquals(Long idOwner, String sinergiaType);

}
