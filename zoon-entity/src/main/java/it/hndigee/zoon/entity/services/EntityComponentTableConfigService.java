package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.EntityComponentTableConfig;
import it.hndigee.zoon.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_COMPONENT_TABLE_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityComponentTableConfigService {

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return EntityPropertyTableConfig
     */
    EntityComponentTableConfig getByPK(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return EntityPropertyTableConfig
     */
    EntityComponentTableConfig saveEntityComponentTableConfig(EntityComponentTableConfig objectBean);

}
