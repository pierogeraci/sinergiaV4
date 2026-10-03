package it.csa.sinergia.entity.repository;

import it.csa.sinergia.entity.model.EntityFieldsetComponent;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetComponentRepository extends BaseAbstractRepository<EntityFieldsetComponent, Long> {

    List<EntityFieldsetComponent> findAllByIdEntityComponent(Long idEntityComponent);
}
