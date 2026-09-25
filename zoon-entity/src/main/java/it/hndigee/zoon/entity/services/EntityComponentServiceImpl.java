package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.Entity;
import it.hndigee.zoon.entity.model.EntityComponent;
import it.hndigee.zoon.entity.repository.EntityComponentRepository;
import it.hndigee.zoon.entity.repository.EntityRepository;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_COMPONENT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityComponentServiceImpl implements EntityComponentService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository                           {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityRepository                     {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityComponentRepository            {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityComponentServiceImpl(EntityComponentRepository repository, EntityRepository entityRepository, EntityComponentRepository entityComponentRepository) {
        this.repository = repository;
        this.entityRepository = entityRepository;
        this.entityComponentRepository = entityComponentRepository;
    }

    private final EntityComponentRepository repository;

    private final EntityRepository entityRepository;

    private final EntityComponentRepository entityComponentRepository;

    @Override
    public List<EntityComponent> getComponentsByIdEntity(Long idEntity) {
        return repository.getAllByIdEntityEqualsOrderByOrder(idEntity);
    }

    @Override
    public List<EntityComponent> getAllByIdEntityAndComponentTypeAndType(Long idEntity, String componentType, String type) {
        return repository.getAllByIdEntityEqualsAndComponentTypeEqualsAndTypeEquals(idEntity, componentType, type);
    }

    @Override
    public EntityComponent saveEntityComponent(EntityComponent objectBean) {
        EntityComponent objectBeanClone = new EntityComponent(objectBean);
        // Controllo se l'Entità è già registrata
        Entity entity = entityRepository.findById(objectBeanClone.getIdEntity()).orElse(null);
        if (entity == null) {
            throw new PreconditionFailedException();
        }
        EntityComponent entityComponentRelated = null;
        if (objectBeanClone.getIdComponentRelated() != null && objectBeanClone.getIdComponentRelated() != 0) {
            // Controllo se la Proprietà associata (Padre) è già registrata
            entityComponentRelated = entityComponentRepository.findById(objectBeanClone.getIdComponentRelated()).orElse(null);
            if (entityComponentRelated == null) {
                throw new PreconditionFailedException();
            }
        }
        objectBeanClone = repository.save(objectBeanClone);
        return objectBeanClone;
    }

    private Boolean deleteEntityComponent(EntityComponent objectBean) {
        // Eliminazione in CASCATE dell'Associativa EntityFieldsetProperty, EntityPropertyTableConfig, EntityPropertyWidget e EntityPropertyFormConfig
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityComponentById(Long id) {
        return repository.findById(id).map(this::deleteEntityComponent).orElse(Boolean.FALSE);
    }

    private Boolean deleteEntityComponentByIdEntity(Long idEntity) {
        List<EntityComponent> entityComponentList = repository.getAllByIdEntityEquals(idEntity);
        for (EntityComponent entityComponent : entityComponentList) {
            this.deleteEntityComponent(entityComponent);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityRelatedComponentByIdEntity(Long idEntity) {
        // Eliminazione della gerarchia delle Proprietà
        List<EntityComponent> entityComponentList = repository.getAllByIdEntityEquals(idEntity);
        for (EntityComponent entityComponent : entityComponentList) {
            entityComponent.setIdComponentRelated(null);
            repository.save(entityComponent);
        }
        this.deleteEntityComponentByIdEntity(idEntity);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityRelatedComponentByIdEntityAndComponentType(Long idEntity, String componentType) {
        // FIX (Piero Geraci): elimina solo i componenti di un certo componentType (es. "property"),
        // così la ricostruzione della sync engine-native non cancella i componenti Asset embedded
        // (componentType="containedEntity") gestiti separatamente in modo idempotente.
        List<EntityComponent> entityComponentList = repository.getAllByIdEntityEqualsAndComponentTypeEquals(idEntity, componentType);
        for (EntityComponent entityComponent : entityComponentList) {
            entityComponent.setIdComponentRelated(null);
            repository.save(entityComponent);
        }
        for (EntityComponent entityComponent : entityComponentList) {
            this.deleteEntityComponent(entityComponent);
        }
        return Boolean.TRUE;
    }

}
