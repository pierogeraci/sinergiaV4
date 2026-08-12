package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.EntityComponentTableConfig;
import it.hndigee.zoon.entity.repository.EntityComponentTableConfigRepository;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_COMPONENT_TABLE_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityComponentTableConfigServiceImpl implements EntityComponentTableConfigService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityComponentTableConfigServiceImpl(EntityComponentTableConfigRepository repository) {
        this.repository = repository;
    }

    private final EntityComponentTableConfigRepository repository;

    @Override
    public EntityComponentTableConfig getByPK(Long id) {
        return repository.getOne(id);
    }

    @Override
    public EntityComponentTableConfig saveEntityComponentTableConfig(EntityComponentTableConfig objectBean) {
        EntityComponentTableConfig objectBeanClone = new EntityComponentTableConfig(objectBean);
        return repository.save(objectBeanClone);
    }

}
