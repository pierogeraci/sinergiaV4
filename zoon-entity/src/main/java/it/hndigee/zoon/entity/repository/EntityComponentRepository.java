package it.hndigee.zoon.entity.repository;

import it.hndigee.zoon.entity.model.EntityComponent;
import it.hndigee.zoon.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ENTITY_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityComponentRepository extends BaseAbstractRepository<EntityComponent, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return List
     */
    List<EntityComponent> getAllByIdEntityEquals(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return List
     */
    List<EntityComponent> getAllByIdEntityEqualsOrderByOrder(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity      {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @param componentType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param type          {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<EntityComponent> getAllByIdEntityEqualsAndComponentTypeEqualsAndTypeEquals(Long idEntity, String componentType, String type);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity      {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @param componentType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<EntityComponent> getAllByIdEntityEqualsAndComponentTypeEquals(Long idEntity, String componentType);

}
