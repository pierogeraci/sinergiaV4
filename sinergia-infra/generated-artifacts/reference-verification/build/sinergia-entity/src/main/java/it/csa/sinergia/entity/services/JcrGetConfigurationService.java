package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.jcr.ContainedEntityTypeDTO;
import it.csa.sinergia.entity.model.jcr.framework.JcrEntityDTO;
import it.csa.sinergia.entity.model.jcr.framework.LayoutDTO;
import it.csa.sinergia.entity.model.jcr.framework.PropertiesDTO;
import it.csa.sinergia.entity.model.jcr.framework.PropertyDTO;
import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_JCR_GET_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface JcrGetConfigurationService {

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_ENTITY}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return EntityFramework
     */
    JcrEntityDTO getEntity(String entityType);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return String
     */
    String getcontainerId(String entityType);

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_PROPERTIES}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return PropertiesFramework[]
     */
    PropertiesDTO[] getProperties(String entityType);

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_PROPERTY}
     *
     * @param entityType   {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyName {@value ConstantsDoc#DOC_USED_PROPERTY_NAME}
     * @return PropertyFramework
     */
    PropertyDTO getProperty(String entityType, String propertyName);

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_STRUCTURED_PROPERTY}
     *
     * @param entityType          {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyName        {@value ConstantsDoc#DOC_USED_PROPERTY_NAME}
     * @param propertyRelatedName {@value ConstantsDoc#DOC_USED_PROPERTY_RELATED_NAME}
     * @return PropertyFramework
     */
    PropertyDTO getStructuredProperty(String entityType, String propertyName, String propertyRelatedName);

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_SUB_PROPERTY_STRUCTURED_PROPERTY}
     *
     * @param entityType          {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param propertyRelatedName {@value ConstantsDoc#DOC_USED_PROPERTY_RELATED_NAME}
     * @return PropertiesFramework[]
     */
    PropertiesDTO[] getSubPropertyStructuredProperties(String entityType, String propertyRelatedName);

    /**
     * {@value ConstantsDoc#DOC_SYNC_GET_LAYOUT}
     *
     * @param entity     {@value ConstantsDoc#DOC_USED_ENTITY}
     * @param layoutName {@value ConstantsDoc#DOC_USED_LAYOUT_NAME}
     * @return Layout
     */
    LayoutDTO getLayout(Entity entity, String layoutName);

    /**
     * {@value ConstantsDoc#DOC_GET_CONTAINED_ENTITIES_TYPE}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param type       {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ContainedEntityTypeDTO[]
     */
    ContainedEntityTypeDTO[] getContainedEntityType(String entityType, String type);

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @return Boolean
     */
    Boolean isEntityVersionable(String entityType);
}
