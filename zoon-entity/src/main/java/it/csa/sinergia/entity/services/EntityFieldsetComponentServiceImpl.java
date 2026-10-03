package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponent;
import it.csa.sinergia.entity.model.EntityFieldset;
import it.csa.sinergia.entity.model.EntityFieldsetComponent;
import it.csa.sinergia.entity.repository.EntityComponentRepository;
import it.csa.sinergia.entity.repository.EntityFieldsetComponentRepository;
import it.csa.sinergia.entity.repository.EntityFieldsetRepository;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.utils.exceptions.PreconditionFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_FIELDSET_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityFieldsetComponentServiceImpl implements EntityFieldsetComponentService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository               {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityComponentRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityFieldsetRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityFieldsetComponentServiceImpl(EntityFieldsetComponentRepository repository, EntityComponentRepository entityComponentRepository, EntityFieldsetRepository entityFieldsetRepository) {
        this.repository = repository;
        this.entityComponentRepository = entityComponentRepository;
        this.entityFieldsetRepository = entityFieldsetRepository;
    }

    private final EntityFieldsetComponentRepository repository;

    private final EntityComponentRepository entityComponentRepository;

    private final EntityFieldsetRepository entityFieldsetRepository;

    @Override
    public void deleteByEntityComponentId(Long idEntityComponent) {
        repository.deleteAll(repository.findAllByIdEntityComponent(idEntityComponent));
    }

    @Override
    public EntityFieldsetComponent saveEntityFieldsetComponent(EntityFieldsetComponent objectBean) {
        // Controllo se l'Entità e la Proprietà sono già registrate
        EntityFieldset entityFieldset = entityFieldsetRepository.findById(objectBean.getIdEntityFieldset()).orElse(null);
        EntityComponent entityComponent = entityComponentRepository.findById(objectBean.getIdEntityComponent()).orElse(null);
        if (entityFieldset == null || entityComponent == null) {
            throw new PreconditionFailedException();
        }
        return repository.save(objectBean);
    }

}
