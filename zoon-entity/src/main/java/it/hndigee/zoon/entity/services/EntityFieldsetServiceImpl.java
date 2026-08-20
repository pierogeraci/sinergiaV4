package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.model.Entity;
import it.hndigee.zoon.entity.model.EntityFieldset;
import it.hndigee.zoon.entity.repository.EntityFieldsetRepository;
import it.hndigee.zoon.entity.repository.EntityRepository;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityFieldsetServiceImpl implements EntityFieldsetService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository       {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public EntityFieldsetServiceImpl(EntityFieldsetRepository repository, EntityRepository entityRepository) {
        this.repository = repository;
        this.entityRepository = entityRepository;
    }

    private final EntityFieldsetRepository repository;

    private final EntityRepository entityRepository;

    @Override
    public List<EntityFieldset> getAllByIdEntityEquals(Long idEntity) {
        return repository.getAllByIdEntityEquals(idEntity);
    }

    @Override
    public EntityFieldset saveEntityFieldset(EntityFieldset objectBean) {
        // Controllo se l'Entità esiste
        Entity entity = entityRepository.findById(objectBean.getIdEntity()).orElse(null);
        if (entity == null) {
            throw new PreconditionFailedException();
        }
        objectBean = repository.save(objectBean);
        return objectBean;
    }

    private Boolean deleteEntityFieldset(EntityFieldset objectBean) {
        // Eliminazione in CASCATE dell'Associativa EntityFieldsetProperty
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityFieldsetByIdEntity(Long idEntity) {
        List<EntityFieldset> entityFieldsetList = repository.getAllByIdEntityEquals(idEntity);
        for (EntityFieldset entityFieldset : entityFieldsetList) {
            this.deleteEntityFieldset(entityFieldset);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityFieldsetByIdEntityAndName(Long idEntity, String name) {
        // FIX (Piero Geraci): elimina solo il fieldset con questo nome (es. "Dettagli"),
        // preservando il fieldset "Allegato" gestito in modo idempotente dalla sync Asset.
        List<EntityFieldset> entityFieldsetList = repository.getAllByIdEntityEquals(idEntity);
        for (EntityFieldset entityFieldset : entityFieldsetList) {
            if (name.equals(entityFieldset.getName())) {
                this.deleteEntityFieldset(entityFieldset);
            }
        }
        return Boolean.TRUE;
    }

}
