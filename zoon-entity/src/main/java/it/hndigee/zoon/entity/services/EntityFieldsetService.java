package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.EntityFieldset;
import it.hndigee.zoon.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetService {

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

}
