package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityFieldset;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return List
     */
    List<EntityFieldset> getAllByIdEntityEquals(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return EntityFieldset
     */
    EntityFieldset saveEntityFieldset(EntityFieldset objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @return Boolean
     */
    Boolean deleteEntityFieldsetByIdEntity(Long idEntity);

    /**
     * {@value ConstantsDoc#DOC_DELETE}
     *
     * @param idEntity {@value ConstantsDoc#DOC_USED_ID_ENTITY}
     * @param name     {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Boolean
     */
    Boolean deleteEntityFieldsetByIdEntityAndName(Long idEntity, String name);

}
