package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponentWidget;
import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_COMPONENT_WIDGET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityComponentWidgetService {

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return EntityPropertyWidget
     */
    EntityComponentWidget getByPK(Long id);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return EntityPropertyWidget
     */
    EntityComponentWidget saveEntityComponentWidget(EntityComponentWidget objectBean);

}
