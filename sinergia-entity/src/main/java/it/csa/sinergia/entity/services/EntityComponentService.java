package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponent;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityComponentService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return List
     */
    List<EntityComponent> getComponentsByIdEntity(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param componentType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param type          {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return List
     */
    List<EntityComponent> getAllByIdEntityAndComponentTypeAndType(Long idEntity, String componentType, String type);
    Boolean deleteEntityComponentById(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return EntityProperty
     */
    EntityComponent saveEntityComponent(EntityComponent objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return Boolean
     */
    Boolean deleteEntityRelatedComponentByIdEntity(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_DELETE}
     *
     * @param idEntity      {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @param componentType {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean deleteEntityRelatedComponentByIdEntityAndComponentType(Long idEntity, String componentType);

}
