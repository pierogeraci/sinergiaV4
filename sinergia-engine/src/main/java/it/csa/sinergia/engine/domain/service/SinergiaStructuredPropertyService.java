package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaStructuredPropertyEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@Slf4j
public class SinergiaStructuredPropertyService implements SinergiaStructuredPropertyUseCase {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final Property2EntityUseCase property2EntityUseCase;
    private final Component2PermissionUseCase component2PermissionUseCase;
    private final Component2LayoutUseCase component2LayoutUseCase;
    private final Permission2EntityUseCase permission2entityUseCase;
    private final Property2StructuredUseCase property2StructuredUseCase;
    private final Layout2EntityUseCase layout2EntityUseCase;
    private final SinergiaPermissionUseCase zoonPermissionUseCase;
    private final EventHandler eventOutputPort;

    public SinergiaStructuredPropertyService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Layout2EntityUseCase layout2EntityUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, EventHandler eventOutputPort) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.property2EntityUseCase = property2EntityUseCase;
        this.component2PermissionUseCase = component2PermissionUseCase;
        this.component2LayoutUseCase = component2LayoutUseCase;
        this.permission2entityUseCase = permission2entityUseCase;
        this.property2StructuredUseCase = property2StructuredUseCase;
        this.layout2EntityUseCase = layout2EntityUseCase;
        this.zoonPermissionUseCase = zoonPermissionUseCase;
        this.eventOutputPort = eventOutputPort;
    }


    @Override
    public SinergiaStructuredProperty create(SinergiaStructuredProperty zoonStructuredProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        validateZoonPropertyForCreation(zoonStructuredProperty, sinergiaEntityId);

        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedEntityIds.add(sinergiaEntityId);

        createNewProperty2EntityRelation(zoonStructuredProperty, tenantId, currentUser);

        ObjectId newSinergiaEntityId = null;

        for (ObjectId oldEntityId : affectedEntityIds) {
            SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(oldEntityId, tenantId);

            if (oldSinergiaEntity.getStructuredProperties() != null) {
                if (oldSinergiaEntity.getStructuredProperties().stream().anyMatch(prop -> prop.getName().equals(zoonStructuredProperty.getName()))) {
                    throw new BusinessRuleViolationException("SinergiaEntity already has a structured property with name " + zoonStructuredProperty.getName(), BUSINESS_RULE_VIOLATION_PROPERTY_ALREADY_EXSISTS_ERROR_CODE);
                }

                oldSinergiaEntity.getStructuredProperties().add(zoonStructuredProperty);
            } else {
                oldSinergiaEntity.setStructuredProperties(new ArrayList<>(List.of(zoonStructuredProperty)));
            }
            SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
            updateEntityIdInProperties(zoonStructuredProperty, oldEntityId, updatedSinergiaEntity.getId());
            if (oldEntityId.equals(sinergiaEntityId)) {
                newSinergiaEntityId = updatedSinergiaEntity.getId();
            }
        }

        Component2Permission component2Permission = new Component2Permission();
        component2Permission.setComponentId(zoonStructuredProperty.getId());
        component2Permission.setChildrenIds(new ArrayList<>());
        component2PermissionUseCase.save(component2Permission, tenantId, currentUser);

        Component2Layout component2Layout = new Component2Layout();
        component2Layout.setComponentId(zoonStructuredProperty.getId());
        component2Layout.setChildrenIds(new ArrayList<>());
        component2LayoutUseCase.save(component2Layout, tenantId, currentUser);

        updateProperty2StructuredRelation(zoonStructuredProperty, tenantId, currentUser);

        SinergiaStructuredProperty createdZoonProperty = findById(zoonStructuredProperty.getId(), newSinergiaEntityId, tenantId);
        createdZoonProperty.setEntityId(newSinergiaEntityId);
        publishEvent(createdZoonProperty, "/sinergia-structured-property", "CREATE", tenantId, currentUser);

        return createdZoonProperty;
    }

    @Override
    public SinergiaStructuredProperty update(SinergiaStructuredProperty zoonStructuredProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        validateZoonPropertyForUpdate(zoonStructuredProperty, sinergiaEntityId, tenantId);

        Property2Entity existingRelation = property2EntityUseCase.findByPropertyId(zoonStructuredProperty.getId(), tenantId);
        checkExistingRelationValidity(existingRelation, sinergiaEntityId, zoonStructuredProperty.getId());

        ObjectId oldPropertyId = zoonStructuredProperty.getId();
        zoonStructuredProperty.setId(new ObjectId());
        ObjectId newPropertyId = zoonStructuredProperty.getId();

        if (zoonStructuredProperty.getProperties() != null) {
            zoonStructuredProperty.getProperties().forEach(p  -> p.setStructuredId(newPropertyId) );
        }

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedSinergiaEntityIds.add(sinergiaEntityId);

        ObjectId newEntityId = null;

        createNewProperty2EntityRelation(zoonStructuredProperty, tenantId, currentUser);

        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(oldPropertyId, tenantId);
        Component2Permission newComponent2Permission = new Component2Permission(new ObjectId(), newPropertyId, new ArrayList<>());
        component2PermissionUseCase.save(newComponent2Permission, tenantId, currentUser);

        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>(updatePropertyInChildren(oldComponent2Permission.getChildrenIds(), oldPropertyId, newPropertyId, tenantId, currentUser));

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(childId, tenantId);

            updateEntityProperties(entity, oldPropertyId, zoonStructuredProperty);
            updateEntityPermissions(entity, permissionMap, newComponent2Permission, oldComponent2Permission, tenantId, currentUser);
            removePermissionLinks(entity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(entity, oldPropertyId, zoonStructuredProperty.getId(), tenantId, currentUser);


            newEntityId = sinergiaEntityUseCase.update(entity, tenantId, currentUser).getId();

            if (existingRelation.getEntityIds().contains(childId)) {
                property2EntityUseCase.removeEntityFromProperty(existingRelation.getId(), childId, tenantId, currentUser);
            }
        }

        for (SinergiaProperty property : zoonStructuredProperty.getProperties()) {
            Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(property.getId(), tenantId);
            if (property2Structured.getChildrenIds().stream().anyMatch(oldPropertyId::equals)) {
                property2StructuredUseCase.removeStructuredPropertyFromId(property2Structured.getId(), oldPropertyId, tenantId, currentUser);
            }
            if (property2Structured.getChildrenIds().stream().noneMatch(newPropertyId::equals)) {
                property2StructuredUseCase.addStructuredPropertyToId(property2Structured.getId(), newPropertyId, tenantId, currentUser);
            }
        }

        SinergiaStructuredProperty updatedZoonProperty = retrieveUpdatedZoonProperty(zoonStructuredProperty.getId(), newEntityId, tenantId);
        updatedZoonProperty.setEntityId(newEntityId);
        publishEvent(updatedZoonProperty, "/sinergia-structured-property", "UPDATE", tenantId, currentUser);

        return updatedZoonProperty;
    }

    @Override
    public SinergiaStructuredProperty findById(ObjectId zoonStructuredPropertyId, ObjectId sinergiaEntityId, String tenantId) {
        if (zoonStructuredPropertyId == null || zoonStructuredPropertyId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_ID_NULL_ERROR_CODE);
        }

        Property2Entity relation = property2EntityUseCase.findByPropertyId(zoonStructuredPropertyId, tenantId);
        // Check if the entity exists
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = relation.getEntityIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("zoonStructuredProperty with ID " + zoonStructuredPropertyId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }

        SinergiaStructuredProperty zoonStructuredProperty = sinergiaEntity.getStructuredProperties().stream().filter(prop -> prop.getId().equals(zoonStructuredPropertyId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonStructuredProperty with ID " + zoonStructuredPropertyId + " not found in SinergiaEntity", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));
        zoonStructuredProperty.setEntityId(sinergiaEntityId);

        return zoonStructuredProperty;
    }

    @Override
    public void deleteById(ObjectId zoonStructuredPropertyId, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        validateIds(zoonStructuredPropertyId, sinergiaEntityId);

        Property2Entity existingRelation = property2EntityUseCase.findByPropertyId(zoonStructuredPropertyId, tenantId);
        checkExistingRelationValidity(existingRelation, sinergiaEntityId, zoonStructuredPropertyId);

        SinergiaStructuredProperty zoonProperty = findById(zoonStructuredPropertyId, sinergiaEntityId, tenantId);
        Component2Permission oldComponent2Permission =null;
        try{
            oldComponent2Permission = component2PermissionUseCase.findByComponentId(zoonStructuredPropertyId, tenantId);
        }catch(Exception e){
            log.error("Error while retrieving component2Permission for propertyId: " + zoonStructuredPropertyId, e);
        }


        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedEntityIds.add(sinergiaEntityId);


        zoonProperty.getProperties().forEach(property -> {
            Component2Permission c2p = component2PermissionUseCase.findByComponentId(property.getId(), tenantId);
            component2PermissionUseCase.deleteById(c2p.getId(), tenantId, currentUser);
        });
        if (oldComponent2Permission!=null) {

            HashMap<ObjectId, SinergiaPermission> permissionMap = removePropertyFromPermissions(
                    oldComponent2Permission.getChildrenIds(), zoonStructuredPropertyId, tenantId, currentUser
            );

            updateEntitiesAfterPropertyDeletion(
                    affectedEntityIds, zoonStructuredPropertyId, oldComponent2Permission,
                    permissionMap, tenantId, currentUser
            );
        }
        else{
            updateEntitiesAfterPropertyEmptyDeletion(
                    affectedEntityIds, zoonStructuredPropertyId, null, null, tenantId, currentUser
            );
        }

        if (property2EntityUseCase.findByPropertyId(zoonStructuredPropertyId, tenantId).getEntityIds().isEmpty()) {
            property2EntityUseCase.deleteById(zoonStructuredPropertyId, tenantId, currentUser);
        }

        property2StructuredUseCase.findByChildId(zoonStructuredPropertyId, tenantId)
                .forEach(property2Structured -> property2StructuredUseCase.removeStructuredPropertyFromId(property2Structured.getId(), zoonStructuredPropertyId, tenantId, currentUser));


        publishEvent(zoonProperty, "/sinergia-structured-property", "DELETE", tenantId, currentUser);
    }

    @Override
    public Optional<SinergiaStructuredProperty> findByName(String name, ObjectId sinergiaEntityId, String tenantId) {
        if (isNullOrEmpty(name)) {
            throw new IllegalArgumentException(ZOON_PROPERTY_NAME_NULL_ERROR_CODE);
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntity.getStructuredProperties().stream().filter(prop -> prop.getName().equals(name)).findFirst();
    }


    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId sinergiaEntityId, String tenantId) {
        return sinergiaEntityHierarchyListUseCase.findByEntityId(sinergiaEntityId, tenantId).getChildrenIds();
    }

    private void createNewProperty2EntityRelation(SinergiaStructuredProperty zoonProperty, String tenantId, String currentUser) {
        Property2Entity newRelation = new Property2Entity(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
        property2EntityUseCase.save(newRelation, tenantId, currentUser);
    }

    private void validateZoonPropertyForCreation(SinergiaStructuredProperty zoonProperty, ObjectId sinergiaEntityId) {
        if (zoonProperty == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonProperty.getId() == null || zoonProperty.getId().toHexString().isEmpty()) {
            zoonProperty.setId(new ObjectId());
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonProperty.getName() == null || zoonProperty.getName().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_NAME_NULL_ERROR_CODE);
        }
    }

    private void validateZoonPropertyForUpdate(SinergiaStructuredProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId) {
        if (zoonProperty == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonProperty.getId() == null || zoonProperty.getId().toHexString().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_ID_NULL_ERROR_CODE);
        }
        if (zoonProperty.getName() == null || zoonProperty.getName().isEmpty() || !zoonProperty.getName().equals(findById(zoonProperty.getId(), sinergiaEntityId, tenantId).getName())) {
            throw new BusinessRuleViolationException("Cannot update ZoonStructuredProperty name", BUSINESS_RULE_VIOLATION_UPDATE_NAME_ERROR_CODE);
        }


        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        boolean propertyExists = sinergiaEntity.getStructuredProperties().stream().anyMatch(prop -> prop.getId().equals(zoonProperty.getId()));
        if (!propertyExists) {
            throw new ResourceNotFoundBusinessException("ZoonStructuredProperty with ID " + zoonProperty.getId() + " not found in SinergiaEntity", RESOURCE_PROPERTY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
    }

    private void validateIds(ObjectId zoonPropertyId, ObjectId sinergiaEntityId) {
        if (zoonPropertyId == null || zoonPropertyId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_ID_NULL_ERROR_CODE);
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private void checkExistingRelationValidity(Property2Entity existingRelation, ObjectId sinergiaEntityId, ObjectId zoonPropertyId) {
        if (!existingRelation.getEntityIds().contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonStructuredProperty with ID " + zoonPropertyId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }
    }

    private HashMap<ObjectId, SinergiaPermission> updatePropertyInChildren(List<ObjectId> childrenIds, ObjectId oldPropertyId, ObjectId newPropertyId, String tenantId, String currentUser) {
        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>();

        for (ObjectId permissionId : childrenIds) {
            Optional<SinergiaPermission> updatedPermission = createUpdatedPermission(permissionId, oldPropertyId, newPropertyId, tenantId);

            updatedPermission.ifPresent(permission -> {
                ObjectId newId = new ObjectId();
                permission.setId(newId);
                permissionMap.put(permissionId, permission);

                Permission2Entity newP2E = new Permission2Entity(new ObjectId(), newId, new ArrayList<>());
                permission2entityUseCase.save(newP2E, tenantId, currentUser);
            });
        }

        return permissionMap;
    }

    private void updateEntityProperties(SinergiaEntity entity, ObjectId oldPropertyId, SinergiaStructuredProperty newProperty) {
        entity.getStructuredProperties().removeIf(prop -> prop.getId().equals(oldPropertyId));
        entity.getStructuredProperties().add(newProperty);
    }

    private void updateEntityPermissions(SinergiaEntity entity, HashMap<ObjectId, SinergiaPermission> permissionMap, Component2Permission newP2P, Component2Permission oldP2P, String tenantId, String currentUser) {
        ArrayList<SinergiaPermission> updatedPermissions = entity.getPermissions().stream().map(permission -> {
            ObjectId permId = permission.getId();

            if (permissionMap.containsKey(permId)) {
                SinergiaPermission mappedPermission = permissionMap.get(permId);

                if (!component2PermissionUseCase.findById(newP2P.getId(), tenantId).getChildrenIds().contains(mappedPermission.getId())) {
                    component2PermissionUseCase.addPermissionToComponent(newP2P.getId(), mappedPermission.getId(), tenantId, currentUser);
                }

                if (component2PermissionUseCase.findById(oldP2P.getId(), tenantId).getChildrenIds().contains(permId)) {
                    component2PermissionUseCase.removePermissionFromComponent(oldP2P.getId(), permId, tenantId, currentUser);
                }

                return mappedPermission;
            }

            return permission;
        }).collect(Collectors.toCollection(ArrayList::new));

        entity.setPermissions(updatedPermissions);
    }

    private void updateEntitiesAfterPropertyDeletion(
            List<ObjectId> entityIds, ObjectId deletedPropertyId,
            Component2Permission oldP2P, Map<ObjectId, SinergiaPermission> permissionMap,
            String tenantId, String currentUser
    ) {
        for (ObjectId entityId : entityIds) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

            removePropertyFromEntity(entity, deletedPropertyId);
            updatePermissionsInEntity(entity, oldP2P, permissionMap, tenantId, currentUser);
            removeEntityLinksFromPermissions(entity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(entity, deletedPropertyId, tenantId, currentUser);

            sinergiaEntityUseCase.update(entity, tenantId, currentUser);
        }
    }

    private void updateEntitiesAfterPropertyEmptyDeletion(
            List<ObjectId> entityIds, ObjectId deletedPropertyId,
            Component2Permission oldP2P, Map<ObjectId, SinergiaPermission> permissionMap,
            String tenantId, String currentUser
    ) {
        for (ObjectId entityId : entityIds) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

            removePropertyFromEntity(entity, deletedPropertyId);
            if (oldP2P!=null)
                updatePermissionsInEntity(entity, oldP2P, permissionMap, tenantId, currentUser);
            if (permissionMap!=null)
                removeEntityLinksFromPermissions(entity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(entity, deletedPropertyId, tenantId, currentUser);

            sinergiaEntityUseCase.update(entity, tenantId, currentUser);
        }
    }

    private void removePropertyFromEntity(SinergiaEntity entity, ObjectId propertyId) {
        entity.getStructuredProperties().removeIf(prop -> prop.getId().equals(propertyId));
    }

    private void updatePermissionsInEntity(
            SinergiaEntity entity, Component2Permission oldP2P,
            Map<ObjectId, SinergiaPermission> permissionMap,
            String tenantId, String currentUser
    ) {
        List<ObjectId> oldChildrenIds = component2PermissionUseCase
                .findById(oldP2P.getId(), tenantId)
                .getChildrenIds();

        ArrayList<SinergiaPermission> updatedPermissions = entity.getPermissions().stream()
                .map(permission -> {
                    ObjectId id = permission.getId();
                    if (permissionMap.containsKey(id)) {
                        if (oldChildrenIds.contains(id)) {
                            component2PermissionUseCase.removePermissionFromComponent(oldP2P.getId(), id, tenantId, currentUser);
                        }
                        return permissionMap.get(id);
                    }
                    return permission;
                })
                .collect(Collectors.toCollection(ArrayList::new));

        entity.setPermissions(updatedPermissions);
    }

    private void removeEntityLinksFromPermissions(
            List<SinergiaPermission> permissions,
            Map<ObjectId, SinergiaPermission> permissionMap,
            String tenantId, String currentUser
    ) {
        for (SinergiaPermission permission : permissions) {
            ObjectId permId = permission.getId();
            if (!permissionMap.containsKey(permId)) continue;

            Permission2Entity p2e = permission2entityUseCase.findByPermissionId(permId, tenantId);
            if (p2e.getChildrenIds().contains(permId)) {
                permission2entityUseCase.removeEntityFromPermission(p2e.getId(), permId, tenantId, currentUser);
            }
        }
    }

    private void removePermissionLinks(List<SinergiaPermission> permissions, HashMap<ObjectId, SinergiaPermission> permissionMap, String tenantId, String currentUser) {
        for (SinergiaPermission perm : permissions) {
            if (permissionMap.containsKey(perm.getId())) {
                Permission2Entity p2e = permission2entityUseCase.findByPermissionId(perm.getId(), tenantId);
                if (p2e.getChildrenIds().contains(perm.getId())) {
                    permission2entityUseCase.removeEntityFromPermission(p2e.getId(), perm.getId(), tenantId, currentUser);
                }
            }
        }
    }

    private void updateEntityLayout(SinergiaEntity entity, ObjectId oldId, ObjectId newId, String tenantId, String currentUser) {

        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        if (entity.getLayouts() != null) {
            entity.getLayouts().forEach(layout -> {
                if (layout.getAccordions() != null) {
                    layout.getAccordions().forEach(accordion -> {
                        if (accordion.getMobile() != null && accordion.getMobile().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, newId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getMobile());
                        }
                        if (accordion.getDesktop() != null && accordion.getDesktop().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, newId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getDesktop());
                        }
                        if (accordion.getTablet() != null && accordion.getTablet().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, newId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getTablet());
                        }
                        if (accordion.getLaptop() != null && accordion.getLaptop().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, newId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getLaptop());
                        }
                    });
                }
            });
        }
    }

    private void updateAccordionComponentIds(SinergiaEntity entity, ObjectId oldId, ObjectId newId, String tenantId, String currentUser, SinergiaLayout layout, SinergiaAccordion accordion, HashMap<ObjectId, ObjectId> updatedIds, ArrayList<SinergiaAccordionComponent> components) {
        Component2Layout component2Layout = component2LayoutUseCase.findByComponentId(oldId, tenantId);
        SinergiaAccordionComponent zoonAccordionComponent = components.stream().filter(component -> component.getComponentId().equals(oldId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonAccordionComponent with ID " + oldId + " not found in mobile layout", RESOURCE_NOT_FOUND_ERROR_CODE));
        components.removeIf(component -> component.getComponentId().equals(oldId));
        zoonAccordionComponent.setId(newId);
        components.add(zoonAccordionComponent);
        ObjectId oldLayoutId = layout.getId();
        ObjectId oldAccordionId = accordion.getId();
        if (!updatedIds.containsKey(oldAccordionId)) {
            accordion.setId(new ObjectId());
            updatedIds.put(oldAccordionId, accordion.getId());
        }
        if (!updatedIds.containsKey(oldLayoutId)) {
            layout.setId(new ObjectId());
            updatedIds.put(oldLayoutId, layout.getId());
            ObjectId oldLayout2EntityId = layout2EntityUseCase.findByLayoutId(oldLayoutId, tenantId).getId();
            Layout2Entity layout2Entity = new Layout2Entity(new ObjectId(), layout.getId(), new ArrayList<>());
            ObjectId newLayout2EntityId = layout2EntityUseCase.create(layout2Entity, tenantId, currentUser).getId();
            if (layout2EntityUseCase.findById(oldLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.removeChildFromLayout(oldLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
            if (!layout2EntityUseCase.findById(newLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.addChildToLayout(newLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
        } else {
            layout.setId(updatedIds.get(layout.getId()));
            ObjectId oldLayout2EntityId = layout2EntityUseCase.findByLayoutId(oldLayoutId, tenantId).getId();
            ObjectId newLayout2EntityId = layout2EntityUseCase.findByLayoutId(layout.getId(), tenantId).getId();
            if (layout2EntityUseCase.findById(oldLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.removeChildFromLayout(oldLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
            if (!layout2EntityUseCase.findById(newLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.addChildToLayout(newLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
        }
        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
        }
        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
        }
    }

    private void updateEntityLayout(SinergiaEntity entity, ObjectId oldId, String tenantId, String currentUser) {

        HashMap<ObjectId, ObjectId> updatedIds = new HashMap<>();

        if (entity.getLayouts() != null) {
            entity.getLayouts().forEach(layout -> {
                if (layout.getAccordions() != null) {
                    layout.getAccordions().forEach(accordion -> {
                        if (accordion.getMobile() != null && accordion.getMobile().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getMobile());
                        }
                        if (accordion.getDesktop() != null && accordion.getDesktop().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getDesktop());
                        }
                        if (accordion.getTablet() != null && accordion.getTablet().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getTablet());
                        }
                        if (accordion.getLaptop() != null && accordion.getLaptop().stream().anyMatch(component -> component.getComponentId().equals(oldId))) {
                            updateAccordionComponentIds(entity, oldId, tenantId, currentUser, layout, accordion, updatedIds, accordion.getLaptop());
                        }
                    });
                }
            });
        }
    }

    private void updateAccordionComponentIds(SinergiaEntity entity, ObjectId oldId, String tenantId, String currentUser, SinergiaLayout layout, SinergiaAccordion accordion, HashMap<ObjectId, ObjectId> updatedIds, ArrayList<SinergiaAccordionComponent> components) {
        Component2Layout component2Layout = component2LayoutUseCase.findByComponentId(oldId, tenantId);
        components.removeIf(component -> component.getComponentId().equals(oldId));
        ObjectId oldLayoutId = layout.getId();
        ObjectId oldAccordionId = accordion.getId();
        if (!updatedIds.containsKey(oldAccordionId)) {
            accordion.setId(new ObjectId());
            updatedIds.put(oldAccordionId, accordion.getId());
        }
        if (!updatedIds.containsKey(oldLayoutId)) {
            layout.setId(new ObjectId());
            updatedIds.put(oldLayoutId, layout.getId());
            ObjectId oldLayout2EntityId = layout2EntityUseCase.findByLayoutId(oldLayoutId, tenantId).getId();
            Layout2Entity layout2Entity = new Layout2Entity(new ObjectId(), layout.getId(), new ArrayList<>());
            ObjectId newLayout2EntityId = layout2EntityUseCase.create(layout2Entity, tenantId, currentUser).getId();
            if (layout2EntityUseCase.findById(oldLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.removeChildFromLayout(oldLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
            if (!layout2EntityUseCase.findById(newLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.addChildToLayout(newLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
        } else {
            layout.setId(updatedIds.get(layout.getId()));
            ObjectId oldLayout2EntityId = layout2EntityUseCase.findByLayoutId(oldLayoutId, tenantId).getId();
            ObjectId newLayout2EntityId = layout2EntityUseCase.findByLayoutId(layout.getId(), tenantId).getId();
            if (layout2EntityUseCase.findById(oldLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.removeChildFromLayout(oldLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
            if (!layout2EntityUseCase.findById(newLayout2EntityId, tenantId).getChildrenIds().contains(entity.getId())) {
                layout2EntityUseCase.addChildToLayout(newLayout2EntityId, entity.getId(), tenantId, currentUser);
            }
        }
        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
        }
        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
        }
    }

    private Optional<SinergiaPermission> createUpdatedPermission(ObjectId permissionId, ObjectId oldPropertyId, ObjectId newPropertyId, String tenantId) {
        Permission2Entity p2e = permission2entityUseCase.findByPermissionId(permissionId, tenantId);
        if (p2e.getChildrenIds().isEmpty()) {
            return Optional.empty();
        }

        ObjectId childEntityId = p2e.getChildrenIds().get(0);
        SinergiaPermission originalPermission = zoonPermissionUseCase.findById(permissionId, childEntityId, tenantId);
        SinergiaPermission updatedPermission = updatePropertyIdInPermission(originalPermission, oldPropertyId, newPropertyId);
        return Optional.of(updatedPermission);
    }

    private HashMap<ObjectId, SinergiaPermission> removePropertyFromPermissions(
            List<ObjectId> permissionIds, ObjectId propertyIdToRemove,
            String tenantId, String currentUser
    ) {
        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>();

        for (ObjectId permissionId : permissionIds) {
            Permission2Entity p2e = permission2entityUseCase.findByPermissionId(permissionId, tenantId);

            if (!p2e.getChildrenIds().isEmpty()) {
                ObjectId entityId = p2e.getChildrenIds().get(0);
                SinergiaPermission permission = zoonPermissionUseCase.findById(permissionId, entityId, tenantId);
                SinergiaPermission updatedPermission = removePropertyIdInPermission(permission, propertyIdToRemove);
                updatedPermission.setId(new ObjectId());

                permissionMap.put(permissionId, updatedPermission);

                Permission2Entity newP2E = new Permission2Entity(new ObjectId(), updatedPermission.getId(), new ArrayList<>());
                permission2entityUseCase.save(newP2E, tenantId, currentUser);
            }
        }

        return permissionMap;
    }

    private SinergiaPermission removePropertyIdInPermission(SinergiaPermission permission, ObjectId propertyId) {
        removePropertyList(permission.getReadableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setReadableComponent);
        removePropertyList(permission.getWritableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setWritableComponent);
        removePropertyList(permission.getAddableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setAddableComponent);
        removePropertyList(permission.getRemovableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setRemovableComponent);
        return permission;
    }

    private void removePropertyList(List<Component> properties, ObjectId propertyId, Consumer<List<Component>> setter) {
        if (properties == null) return;

        List<Component> modifiableList = new ArrayList<>(properties);
        modifiableList.removeIf(property -> property != null && propertyId.equals(property.getId()));
        setter.accept(modifiableList);
    }

    private SinergiaPermission updatePropertyIdInPermission(SinergiaPermission permission, ObjectId oldPropertyId, ObjectId newPropertyId) {
        updatePropertyList(permission.getReadableComponent().stream().filter(Component::isStructuredProperties).toList(), oldPropertyId, newPropertyId);
        updatePropertyList(permission.getWritableComponent().stream().filter(Component::isStructuredProperties).toList(), oldPropertyId, newPropertyId);
        updatePropertyList(permission.getAddableComponent().stream().filter(Component::isStructuredProperties).toList(), oldPropertyId, newPropertyId);
        updatePropertyList(permission.getRemovableComponent().stream().filter(Component::isStructuredProperties).toList(), oldPropertyId, newPropertyId);

        return permission;
    }

    private void updateProperty2StructuredRelation(SinergiaStructuredProperty zoonStructuredProperty, String tenantId, String currentUser) {
        for (SinergiaProperty property : zoonStructuredProperty.getProperties()) {
            boolean exists = property2StructuredUseCase.checkPropertyIdExists(property.getId(), tenantId);
            if (exists) {
                Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(property.getId(), tenantId);
                property2StructuredUseCase.addStructuredPropertyToId(property2Structured.getId(), zoonStructuredProperty.getId(), tenantId, currentUser);
            }
            else {
                Property2Structured property2Structured = new Property2Structured();
                property2Structured.setPropertyId(property.getId());
                property2Structured.setChildrenIds(List.of(zoonStructuredProperty.getId()));
                property2StructuredUseCase.save(property2Structured, tenantId, currentUser);
            }
        }
    }

    private void updateEntityIdInProperties(SinergiaStructuredProperty zoonStructuredProperty, ObjectId oldEntityId, ObjectId updatedSinergiaEntityId) {
        zoonStructuredProperty.getProperties().forEach(p -> {
                    if (p.getEntityId().equals(oldEntityId)) {
                        p.setEntityId(updatedSinergiaEntityId);
                    }
                }
        );
    }

    private void updatePropertyList(List<Component> properties, ObjectId oldPropertyId, ObjectId newPropertyId) {
        if (properties == null) return;

        for (Component property : properties) {
            if (property != null && oldPropertyId.equals(property.getId())) {
                property.setId(newPropertyId);
            }
        }
    }

    private SinergiaStructuredProperty retrieveUpdatedZoonProperty(ObjectId newPropertyId, ObjectId sinergiaEntityId, String tenantId) {
        SinergiaEntity entity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        return entity.getStructuredProperties().stream().filter(prop -> prop.getId().equals(newPropertyId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonStructuredProperty with ID " + newPropertyId + " not found in SinergiaEntity", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));
    }

    private void publishEvent(SinergiaStructuredProperty zoonProperty, String sourceUri, String type, String tenantId, String currentUser) {
        eventOutputPort.publishEvent(new RegisterSinergiaStructuredPropertyEvent(this, zoonProperty, sourceUri, type, tenantId, currentUser));
    }
}
