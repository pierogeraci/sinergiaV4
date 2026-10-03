package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.jcr.ContainedEntityTypeDTO;
import it.csa.sinergia.entity.model.jcr.framework.*;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_JCR_GET_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class JcrGetConfigurationServiceImpl implements JcrGetConfigurationService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public JcrGetConfigurationServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public JcrEntityDTO getEntity(String entityType) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITY.replace("{entityType}", entityType), new HttpHeaders(), JcrEntityDTO.class);
    }

    @Override
    public String getcontainerId(String entityType) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_CONTAINER_JCRUUID.replace("{entityType}", entityType), new HttpHeaders(), String.class);
    }

    @Override
    public PropertiesDTO[] getProperties(String entityType) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITY_PROPERTIES.replace("{entityType}", entityType), new HttpHeaders(), PropertiesDTO[].class);
    }

    @Override
    public PropertyDTO getProperty(String entityType, String propertyName) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITY_PROPERTY.replace("{entityType}", entityType).replace("{propertyName}", propertyName), new HttpHeaders(), PropertyDTO.class);
    }

    @Override
    public PropertyDTO getStructuredProperty(String entityType, String propertyName, String propertyRelatedName) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITY_STRUCTURED_PROPERTY_SUB_PROPERTY.replace("{entityType}", entityType).replace("{structuredPropertyName}", propertyRelatedName).replace("{propertyName}", propertyName), new HttpHeaders(), PropertyDTO.class);
    }

    @Override
    public PropertiesDTO[] getSubPropertyStructuredProperties(String entityType, String propertyRelatedName) {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITY_STRUCTURED_PROPERTY_SUB_PROPERTIES.replace("{entityType}", entityType).replace("{structuredPropertyName}", propertyRelatedName), new HttpHeaders(), PropertiesDTO[].class);
    }

    @Override
    public LayoutDTO getLayout(Entity entity, String layoutName) {
        if (layoutName == null) {
            return null;
        }
        LayoutConfig layoutConfig = restTemplate.getForObject(ConstantsUrl.Framework.GET_LAYOUT.replace("{entityType}", entity.getName()).replace("{layoutName}", layoutName), new HttpHeaders(), LayoutConfig.class);
        return layoutConfig.getLayout();
    }

    @Override
    public ContainedEntityTypeDTO[] getContainedEntityType(String entityType, String type) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("type", type);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_CONTAINED_ENTITIES.replace("{entityType}", entityType), new HttpHeaders(), null, queryParams, ContainedEntityTypeDTO[].class);
    }

    @Override
    public Boolean isEntityVersionable(String entityType) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("entityType", entityType);
        return restTemplate.getForObject(ConstantsUrl.Framework.IS_ENTITY_VERSIONABLE, new HttpHeaders(), null, queryParams, Boolean.class);
    }
}
