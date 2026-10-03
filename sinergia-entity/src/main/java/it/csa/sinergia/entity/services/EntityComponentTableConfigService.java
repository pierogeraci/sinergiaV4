package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponentTableConfig;
import it.csa.sinergia.entity.utils.ConstantsDoc;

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
