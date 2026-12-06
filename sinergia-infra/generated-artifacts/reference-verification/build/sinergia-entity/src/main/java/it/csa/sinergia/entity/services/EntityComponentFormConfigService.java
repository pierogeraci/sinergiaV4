package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponentFormConfig;
import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_COMPONENT_FORM_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityComponentFormConfigService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return EntityPropertyFormConfig
     */
    EntityComponentFormConfig saveEntityComponentFormConfig(EntityComponentFormConfig objectBean);

}
