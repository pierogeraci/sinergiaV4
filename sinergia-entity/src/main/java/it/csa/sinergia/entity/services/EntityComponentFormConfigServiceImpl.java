package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponentFormConfig;
import it.csa.sinergia.entity.repository.EntityComponentFormConfigRepository;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_COMPONENT_FORM_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityComponentFormConfigServiceImpl implements EntityComponentFormConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityComponentFormConfigServiceImpl(EntityComponentFormConfigRepository repository) {
        this.repository = repository;
    }

    private final EntityComponentFormConfigRepository repository;

    @Override
    public EntityComponentFormConfig saveEntityComponentFormConfig(EntityComponentFormConfig objectBean) {
        return repository.save(objectBean);
    }

}
