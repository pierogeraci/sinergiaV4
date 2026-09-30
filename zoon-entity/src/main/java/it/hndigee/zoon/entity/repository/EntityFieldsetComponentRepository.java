package it.hndigee.zoon.entity.repository;

import it.hndigee.zoon.entity.model.EntityFieldsetComponent;
import it.hndigee.zoon.entity.utils.ConstantsDoc;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ENTITY_FIELDSET}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityFieldsetComponentRepository extends BaseAbstractRepository<EntityFieldsetComponent, Long> {

    List<EntityFieldsetComponent> findAllByIdEntityComponent(Long idEntityComponent);
}
