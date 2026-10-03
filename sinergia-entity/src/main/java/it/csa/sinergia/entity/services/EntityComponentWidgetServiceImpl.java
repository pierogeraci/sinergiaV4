package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponentWidget;
import it.csa.sinergia.entity.repository.EntityComponentWidgetRepository;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_COMPONENT_WIDGET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityComponentWidgetServiceImpl implements EntityComponentWidgetService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityComponentWidgetServiceImpl(EntityComponentWidgetRepository repository) {
        this.repository = repository;
    }

    private final EntityComponentWidgetRepository repository;

    @Override
    public EntityComponentWidget getByPK(Long id) {
        return repository.getOne(id);
    }

    @Override
    public EntityComponentWidget saveEntityComponentWidget(EntityComponentWidget objectBean) {
        EntityComponentWidget objectBeanClone = new EntityComponentWidget(objectBean);
        objectBeanClone = repository.save(objectBeanClone);
        return objectBeanClone;
    }

}
