package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.EntityComponent;
import it.csa.sinergia.entity.model.dto.ColumnActiveDTO;
import it.csa.sinergia.entity.repository.EntityRepository;
import it.csa.sinergia.entity.utils.*;
import it.csa.sinergia.utils.exceptions.NotFoundException;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EntityServiceImpl implements EntityService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository             {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityComponentService {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityFieldsetService  {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param restTemplate           {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public EntityServiceImpl(EntityRepository repository, EntityComponentService entityComponentService, EntityFieldsetService entityFieldsetService, RestTemplateB2B restTemplate) {
        this.repository = repository;
        this.entityComponentService = entityComponentService;
        this.entityFieldsetService = entityFieldsetService;
        this.restTemplate = restTemplate;
    }

    private final EntityRepository repository;

    private final EntityComponentService entityComponentService;

    private final EntityFieldsetService entityFieldsetService;

    private final RestTemplateB2B restTemplate;

    @Override
    public Entity getEntityByNameAndIdOwner(String entityType, Long idOwner) {
        return repository.getByNameEqualsAndIdOwnerEquals(entityType, idOwner);
    }

    @Override
    public Entity getEntityByItemIdAndIdOwner(String itemId, Long idOwner) {
        return repository.getByItemIdEqualsAndIdOwnerEquals(itemId, idOwner);
    }

    @Override
    public List<String> getAssetAssociatedEntity(String entityType, Long idOwner) {
        Entity entity = repository.getByNameEqualsAndIdOwnerEquals(entityType, idOwner);
        List<EntityComponent> entityComponentList = entityComponentService.getAllByIdEntityAndComponentTypeAndType(entity.getId(), ConstantsParameters.COMPONENT_TYPE_CONTAINED_ENTITY, ConstantsParameters.COMPONENT_TYPE_ASSET);
        return entityComponentList.stream().map(EntityComponent::getName).collect(Collectors.toList());
    }

    @Override
    public Entity getEntityByNameAndIdOwnerForUserProfile(String entityType, List<ColumnActiveDTO> columnActiveDTOList) {
        Long idOwner = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        Entity entity = repository.getByNameEqualsAndIdOwnerEquals(entityType, idOwner);
        if (entity == null) {
            throw new NotFoundException();
        }
        // The persisted capability is necessary but not sufficient: check this user's
        // start-policy Save action even for native entities without a container.
        if (Constants.IS_ACTIVE.getValue().equals(entity.getCreatable())) {
            entity.setCreatable(isCreatable(entityType, entity.getContainerId()) ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        }
        // Personalizzazione visibilità colonne solo se il profilo ha una personalizzazione salvata, altrimenti restituite le colonne visibili di default per l'Entità in questione
        if (columnActiveDTOList != null && columnActiveDTOList.size() != 0) {
            for (EntityComponent entityComponent : entity.getEntityComponentList()) {
                if (entityComponent.getEntityComponentTableConfig() != null) {
                    String propertyRelatedName = entityComponent.getEntityComponentRelated() != null ? entityComponent.getEntityComponentRelated().getName() : null;
                    entityComponent.getEntityComponentTableConfig().setVisible(Constants.NOT_ACTIVE.getValue());
                    if (columnActiveDTOList.stream().anyMatch(element -> element.getPropertyName().equals(entityComponent.getName()) && Objects.equals(element.getPropertyRelatedName(), propertyRelatedName))) {
                        entityComponent.getEntityComponentTableConfig().setVisible(Constants.IS_ACTIVE.getValue());
                    }
                }
            }
        }
        return entity;
    }

    @Override
    public Entity saveEntity(Entity objectBean) {
        return repository.save(objectBean);
    }


    @Override
    public Boolean deleteEntity(Entity objectBean) {
        // Elimino l'associativa delle Proprietà con i Raggruppamenti
        entityFieldsetService.deleteEntityFieldsetByIdEntity(objectBean.getId());
        // Elimino l'associativa delle Proprietà con altre Proprietà (Struttura Gerarchica) e poi le Proprietà
        entityComponentService.deleteEntityRelatedComponentByIdEntity(objectBean.getId());
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteEntityByOwnerAndSinergiaType(Long idOwner, String sinergiaType) {
        List<Entity> entityList = repository.getAllByIdOwnerEqualsAndSinergiaTypeEquals(idOwner, sinergiaType);
        for (Entity entity : entityList) {
            this.deleteEntity(entity);
        }
        return Boolean.TRUE;
    }

    @Override
    public Object getEntitiesCustomList() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITIES_CUSTOM_LIST, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getEntitiesCustomListForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_ENTITIES_CUSTOM_LIST_FOR_PROFILE, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getSearchableEntitiesForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_SEARCHABLE_ENTITIES_FOR_PROFILE, new HttpHeaders(), Object.class);
    }

    @Override
    public Object getReferenceSearchEntitiesForProfile() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_REFERENCE_SEARCH_ENTITIES_FOR_PROFILE, new HttpHeaders(), Object.class);
    }

    private Boolean isCreatable(String entityType, String containerId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        if (containerId != null) queryParams.put("containerId", containerId);
        return restTemplate.getForObject(ConstantsUrl.Framework.IS_ENTITY_CREATABLE.replace("{entityType}", entityType), new HttpHeaders(), null, queryParams, Boolean.class);
    }

}
