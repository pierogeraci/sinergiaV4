package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityFieldsetComponent;
import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_FIELDSET_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetComponentService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return EntityFieldsetProperty
     */
    EntityFieldsetComponent saveEntityFieldsetComponent(EntityFieldsetComponent objectBean);

    void deleteByEntityComponentId(Long idEntityComponent);

}
