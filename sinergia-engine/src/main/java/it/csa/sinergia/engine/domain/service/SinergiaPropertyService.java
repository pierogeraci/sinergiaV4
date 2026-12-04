package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaPropertyEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityOpenProperty;
import it.csa.sinergia.engine.domain.utils.EntityTableColumnOrder;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@Slf4j
public class SinergiaPropertyService implements SinergiaPropertyUseCase {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final Property2EntityUseCase property2EntityUseCase;
    private final Component2PermissionUseCase component2PermissionUseCase;
    private final Component2LayoutUseCase component2LayoutUseCase;
    private final Permission2EntityUseCase permission2entityUseCase;
    private final Property2StructuredUseCase property2StructuredUseCase;
    private final Permission2JobUseCase permission2JobUseCase;
    private final Layout2EntityUseCase layout2EntityUseCase;
    private final SinergiaPermissionUseCase zoonPermissionUseCase;
    private final SinergiaStructuredPropertyUseCase zoonStructuredPropertyUseCase;
    private final EventHandler eventOutputPort;

    public SinergiaPropertyService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Permission2JobUseCase permission2JobUseCase, Layout2EntityUseCase layout2EntityUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, SinergiaStructuredPropertyUseCase zoonStructuredPropertyUseCase, EventHandler eventOutputPort) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.property2EntityUseCase = property2EntityUseCase;
        this.component2PermissionUseCase = component2PermissionUseCase;
        this.component2LayoutUseCase = component2LayoutUseCase;
        this.permission2entityUseCase = permission2entityUseCase;
        this.property2StructuredUseCase = property2StructuredUseCase;
        this.permission2JobUseCase = permission2JobUseCase;
        this.layout2EntityUseCase = layout2EntityUseCase;
        this.zoonPermissionUseCase = zoonPermissionUseCase;
        this.zoonStructuredPropertyUseCase = zoonStructuredPropertyUseCase;
        this.eventOutputPort = eventOutputPort;
    }

    @Override
    public SinergiaProperty create(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        validateZoonPropertyForCreation(zoonProperty, sinergiaEntityId,currentUser);
        if (it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemName(zoonProperty.getPropertyName())) {
            throw new BusinessRuleViolationException("Property name " + zoonProperty.getPropertyName() + " is reserved for system audit fields", BUSINESS_RULE_VIOLATION_PROPERTY_ALREADY_EXSISTS_ERROR_CODE);
        }
        zoonProperty.setEntityId(sinergiaEntityId);

        // Get all affected entity IDs, including the parent and all child entities
        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);

        createNewProperty2EntityRelation(zoonProperty, tenantId, currentUser);
        createNewProperty2StructuredRelation(zoonProperty, tenantId, currentUser);

        for (ObjectId oldEntityId : affectedEntityIds) {
            SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(oldEntityId, tenantId);

            if (oldSinergiaEntity.getProperties() != null) {
                if (oldSinergiaEntity.getProperties().stream().anyMatch(prop -> prop.getPropertyName().equals(zoonProperty.getPropertyName()))) {
                    throw new BusinessRuleViolationException("SinergiaEntity already has a property with name " + zoonProperty.getPropertyName(), BUSINESS_RULE_VIOLATION_PROPERTY_ALREADY_EXSISTS_ERROR_CODE);
                }

                oldSinergiaEntity.getProperties().add(zoonProperty);
            } else {
                oldSinergiaEntity.setProperties(new ArrayList<>(List.of(zoonProperty)));
            }
            SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
            if (updatedSinergiaEntity == null) {
                throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + oldEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
            Property2Structured newRelation = new Property2Structured(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
            property2StructuredUseCase.save(newRelation, tenantId, currentUser);
        }

        SinergiaEntity oldSinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);

        if (oldSinergiaEntity.getProperties() != null) {
            if (oldSinergiaEntity.getProperties().stream().anyMatch(prop -> prop.getPropertyName().equals(zoonProperty.getPropertyName()))) {
                throw new BusinessRuleViolationException("SinergiaEntity already has a property with name " + zoonProperty.getPropertyName(), BUSINESS_RULE_VIOLATION_PROPERTY_ALREADY_EXSISTS_ERROR_CODE);
            }
            oldSinergiaEntity.getProperties().add(zoonProperty);
        } else {
            oldSinergiaEntity.setProperties(new ArrayList<>(List.of(zoonProperty)));
        }

        createNewComponent2PermissionRelation(zoonProperty, tenantId, currentUser);
        createNewComponent2LayoutRelation(zoonProperty, tenantId, currentUser);

        SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(oldSinergiaEntity, tenantId, currentUser);
        if (updatedSinergiaEntity == null) {
            throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + sinergiaEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        ObjectId newSinergiaEntityId = updatedSinergiaEntity.getId();
        SinergiaProperty createdZoonProperty = findById(zoonProperty.getId(), newSinergiaEntityId, tenantId);

        publishCreateEvent(createdZoonProperty, tenantId, currentUser);

        return createdZoonProperty;
    }

    @Override
    public SinergiaProperty update(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        rejectSystemProperty(zoonProperty.getId());
        validateZoonPropertyForUpdate(zoonProperty, sinergiaEntityId, tenantId,currentUser);

        Property2Entity existingRelation = property2EntityUseCase.findByPropertyId(zoonProperty.getId(), tenantId);
        SinergiaProperty oldZoonProperty = findById(zoonProperty.getId(), sinergiaEntityId, tenantId);

        checkExistingRelationValidity(existingRelation, sinergiaEntityId, zoonProperty.getId());
        // Prima di ogni scrittura: la modifica non deve invalidare il campo Apri di nessuna entità coinvolta.
        Set<ObjectId> openChoiceOwners = entitiesUsingForOpen(zoonProperty.getId(), sinergiaEntityId, tenantId);
        String ineligibility = EntityOpenProperty.ineligibilityReason(zoonProperty);
        if (!openChoiceOwners.isEmpty() && ineligibility != null) {
            SinergiaEntity owner = sinergiaEntityUseCase.findById(openChoiceOwners.iterator().next(), tenantId);
            throw EntityOpenProperty.inUse(oldZoonProperty.getPropertyName(), owner.getEntityName(),
                    "modificarlo (" + ineligibility + ")");
        }

        ObjectId oldPropertyId = zoonProperty.getId();
        zoonProperty.setId(new ObjectId());
        zoonProperty.setCreationUser(oldZoonProperty.getCreationUser());
        zoonProperty.setCreationDate(oldZoonProperty.getCreationDate());
        zoonProperty.setModificationDate(new Date(System.currentTimeMillis()));
        zoonProperty.setModificationUser(currentUser);

        ObjectId newPropertyId = zoonProperty.getId();

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedSinergiaEntityIds.add(sinergiaEntityId);

        ObjectId newEntityId = null;

        createNewProperty2EntityRelation(zoonProperty, tenantId, currentUser);

        Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId);
        property2Structured.setId(new ObjectId());
        property2Structured.setPropertyId(newPropertyId);
        property2StructuredUseCase.save(property2Structured, tenantId, currentUser);

        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(oldPropertyId, tenantId);
        Component2Permission newComponent2Permission = new Component2Permission(new ObjectId(), newPropertyId, new ArrayList<>());
        component2PermissionUseCase.save(newComponent2Permission, tenantId, currentUser);

        Component2Layout oldComponent2Layout = component2LayoutUseCase.findByComponentId(oldPropertyId, tenantId);
        Component2Layout newComponent2Layout = new Component2Layout(new ObjectId(), newPropertyId, new ArrayList<>());
        component2LayoutUseCase.save(newComponent2Layout, tenantId, currentUser);

        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>(updatePropertyInChildren(oldComponent2Permission.getChildrenIds(), oldPropertyId, newPropertyId, tenantId, currentUser));

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(childId, tenantId);

            updateEntityProperties(entity, oldPropertyId, zoonProperty);
            if (openChoiceOwners.contains(childId)) {
                // Una rinomina porta con sé la scelta, nella stessa nuova versione dell'entità.
                entity.setOpenPropertyName(zoonProperty.getPropertyName());
            }
            if (oldZoonProperty.getStructuredId() == null) {
                // Anche la posizione scelta nell'ordine delle colonne segue la rinomina.
                entity.setTableColumnOrder(EntityTableColumnOrder.rename(entity.getTableColumnOrder(),
                        oldZoonProperty.getPropertyName(), zoonProperty.getPropertyName()));
            }
            updateEntityPermissions(entity, permissionMap, newComponent2Permission, oldComponent2Permission, tenantId, currentUser);
            removePermissionLinks(entity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(entity, oldPropertyId, zoonProperty.getId(), tenantId, currentUser);

            if (entity.getStructuredProperties() != null) {
                entity.getStructuredProperties().forEach(sp -> {
                    if (sp.getProperties() != null && sp.getProperties().stream().anyMatch(p -> p.getId().equals(oldPropertyId))) {
                        ObjectId oldStructuredPropertyId = sp.getId();
                        ObjectId newStructuredPropertyId = new ObjectId();
                        sp.setId(newStructuredPropertyId);

                        ArrayList<SinergiaProperty> properties = new ArrayList<>(sp.getProperties());
                        properties.removeIf(p -> p.getId().equals(oldPropertyId));
                        properties.add(zoonProperty);
                        properties.forEach(p -> p.setStructuredId(newStructuredPropertyId));
                        sp.setProperties(properties);

                        List<Property2Structured> property2StructuredList = property2StructuredUseCase.findByChildId(oldStructuredPropertyId, tenantId);
                        property2StructuredList.forEach(p2s -> {
                            ArrayList<ObjectId> childrenIds = new ArrayList<>(p2s.getChildrenIds());
                            childrenIds.remove(oldStructuredPropertyId);
                            childrenIds.add(newStructuredPropertyId);
                            p2s.setChildrenIds(childrenIds);
                            property2StructuredUseCase.update(p2s, tenantId, currentUser);
                        });

                        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(oldStructuredPropertyId, tenantId);
                        property2Entity.setId(new ObjectId());
                        property2Entity.setPropertyId(newStructuredPropertyId);
                        property2EntityUseCase.save(property2Entity, tenantId, currentUser);

                        Component2Permission component2Permission = component2PermissionUseCase.findByComponentId(oldStructuredPropertyId, tenantId);
                        component2Permission.setId(new ObjectId());
                        component2Permission.setComponentId(newStructuredPropertyId);
                        component2PermissionUseCase.save(component2Permission, tenantId, currentUser);
                    }
                });
            }

            SinergiaEntity updatedEntity = sinergiaEntityUseCase.update(entity, tenantId, currentUser);
            if (childId.equals(sinergiaEntityId)) {
                newEntityId = updatedEntity.getId();
            }

            ObjectId finalNewEntityId = newEntityId;
            updatedEntity.getProperties().forEach(p -> p.setEntityId(finalNewEntityId));
            sinergiaEntityUseCase.simpleUpdate(updatedEntity, tenantId, currentUser);

            if (existingRelation.getEntityIds().contains(childId)) {
                property2EntityUseCase.removeEntityFromProperty(existingRelation.getId(), childId, tenantId, currentUser);
            }

        }

        if (property2StructuredUseCase.checkPropertyIdExists(oldPropertyId, tenantId) && property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId).getChildrenIds().contains(sinergiaEntityId)) {
            updateStructuredProperties(oldPropertyId, newPropertyId, zoonProperty, tenantId, currentUser);
        }

        SinergiaProperty updatedZoonProperty = retrieveUpdatedZoonProperty(zoonProperty.getId(), newEntityId, tenantId);
        updatedZoonProperty.setEntityId(newEntityId);
        publishUpdateEvent(updatedZoonProperty, tenantId, currentUser);

        return updatedZoonProperty;
    }

    private void rejectSystemProperty(ObjectId propertyId) {
        if (it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(propertyId)) {
            throw new BusinessRuleViolationException("System audit properties are read-only", BUSINESS_RULE_VIOLATION_PROPERTY_ALREADY_EXSISTS_ERROR_CODE);
        }
    }

    @Override
    public SinergiaProperty findById(ObjectId zoonPropertyId, ObjectId sinergiaEntityId, String tenantId) {

        if (zoonPropertyId == null || zoonPropertyId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_ID_NULL_ERROR_CODE);
        }

        if (it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(zoonPropertyId)) {
            return it.csa.sinergia.engine.domain.utils.SystemProperties.findById(zoonPropertyId, sinergiaEntityId).orElseThrow();
        }

        Property2Entity relation = property2EntityUseCase.findByPropertyId(zoonPropertyId, tenantId);
        // Check if the entity exists
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<ObjectId> entityIds = relation.getEntityIds();
        if (entityIds == null || entityIds.isEmpty() || !entityIds.contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonProperty with ID " + zoonPropertyId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }

        SinergiaProperty zoonProperty = sinergiaEntity.getProperties().stream().filter(prop -> prop.getId().equals(zoonPropertyId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonProperty with ID " + zoonPropertyId + " not found in SinergiaEntity", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));
        zoonProperty.setEntityId(sinergiaEntityId);

        return zoonProperty;
    }

    @Override
    public void deleteById(ObjectId deletedZoonPropertyId, ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        rejectSystemProperty(deletedZoonPropertyId);
        validateIds(deletedZoonPropertyId, sinergiaEntityId);

        Property2Entity existingRelation = property2EntityUseCase.findByPropertyId(deletedZoonPropertyId, tenantId);

        checkExistingRelationValidity(existingRelation, sinergiaEntityId, deletedZoonPropertyId);

        SinergiaProperty zoonProperty = findById(deletedZoonPropertyId, sinergiaEntityId, tenantId);
        Set<ObjectId> openChoiceOwners = entitiesUsingForOpen(deletedZoonPropertyId, sinergiaEntityId, tenantId);
        if (!openChoiceOwners.isEmpty()) {
            SinergiaEntity owner = sinergiaEntityUseCase.findById(openChoiceOwners.iterator().next(), tenantId);
            throw EntityOpenProperty.inUse(zoonProperty.getPropertyName(), owner.getEntityName(), "eliminarlo");
        }

        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(deletedZoonPropertyId, tenantId);

        List<ObjectId> affectedEntityIds = findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId);
        affectedEntityIds.add(sinergiaEntityId);

        HashMap<ObjectId, SinergiaPermission> permissionMap = removePropertyFromPermissions(
                oldComponent2Permission.getChildrenIds(), deletedZoonPropertyId, tenantId, currentUser
        );

        updateRelationsAfterPropertyDeletion(
                affectedEntityIds, deletedZoonPropertyId, oldComponent2Permission,
                permissionMap, tenantId, currentUser
        );

        if (property2EntityUseCase.findByPropertyId(deletedZoonPropertyId, tenantId).getEntityIds().isEmpty()) {
            property2EntityUseCase.deleteById(deletedZoonPropertyId, tenantId, currentUser);
        }

        publishDeletionEvent(zoonProperty, tenantId, currentUser);
    }

    @Override
    public SinergiaProperty findByName(String name, ObjectId sinergiaEntityId, String tenantId) {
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

        return sinergiaEntity.getProperties().stream().filter(prop -> prop.getPropertyName().equals(name)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonProperty with name " + name + " not found for SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PERMISSION_NOT_FOUND_ERROR_CODE));
    }

    @Override
    public List<SinergiaProperty> findAll(ObjectId sinergiaEntityId, String tenantId) {
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity.getProperties() == null || sinergiaEntity.getProperties().isEmpty()) {
            return new ArrayList<>();
        }

        return sinergiaEntity.getProperties().stream().filter(p -> p.getStructuredId() == null).toList();
    }

    @Override
    public List<SinergiaProperty> findByEntityId(ObjectId sinergiaEntityId, String tenantId, String currentUser) {
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        List<SinergiaProperty> properties = sinergiaEntity.getProperties();
        if (properties == null || properties.isEmpty()) {
            return new ArrayList<>();
        }

        List<SinergiaProperty> zoonProperties = properties.stream().toList();

        for (SinergiaProperty dto : zoonProperties) {
            dto.setEntityId(sinergiaEntityId);
        }

        return zoonProperties;
    }

    @Override
    public SinergiaProperty addSubProperty(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser) {
        if (zoonProperty == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty() || structuredId == null || structuredId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonProperty.getPropertyName() == null || zoonProperty.getPropertyName().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_NAME_NULL_ERROR_CODE);
        }

        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, sinergiaEntityId, tenantId);
        if (structuredProperty.getProperties() != null && structuredProperty.getProperties().stream().anyMatch(p -> p.getPropertyName().equals(zoonProperty.getPropertyName()))) {
            throw new BusinessRuleViolationException("Property name " + zoonProperty.getPropertyName() + " already exists", BUSINESS_RULE_VIOLATION_NAME_ALREADY_EXISTS_ERROR_CODE);
        }

        zoonProperty.setEntityId(sinergiaEntityId);
        zoonProperty.setStructuredId(structuredId);

        SinergiaProperty createdProperty = create(zoonProperty, sinergiaEntityId, tenantId, currentUser);
        ObjectId newEntityId = createdProperty.getEntityId();

        structuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, newEntityId, tenantId);
        ArrayList<SinergiaProperty> properties = structuredProperty.getProperties() != null ? new ArrayList<>(structuredProperty.getProperties()) : new ArrayList<>();
        properties.add(createdProperty);
        structuredProperty.setProperties(properties);

        SinergiaStructuredProperty updatedStructured = zoonStructuredPropertyUseCase.update(structuredProperty, newEntityId, tenantId, currentUser);
        return updatedStructured.getProperties().stream().filter(p -> p.getPropertyName().equals(zoonProperty.getPropertyName())).findFirst().orElse(null);
    }

    @Override
    public SinergiaStructuredProperty removeSubProperty(ObjectId propertyId, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser) {
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty() || structuredId == null || structuredId.toHexString().isEmpty() || propertyId == null || propertyId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        SinergiaProperty zoonProperty = findById(propertyId, sinergiaEntityId, tenantId);

        SinergiaStructuredProperty zoonStructuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, sinergiaEntityId, tenantId);
        if (!zoonProperty.getStructuredId().equals(structuredId) || zoonStructuredProperty.getProperties() == null || zoonStructuredProperty.getProperties().stream().noneMatch(p -> p.getId().equals(propertyId))) {
            throw new ResourceNotFoundBusinessException("ZoonProperty with ID " + propertyId + " not found in structuredProperty with ID " + structuredId, RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
        }

        deleteById(propertyId, sinergiaEntityId, tenantId, currentUser);

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findByNameLastVersion(sinergiaEntity.getEntityName(), tenantId);
        SinergiaStructuredProperty result = updatedEntity.getStructuredProperties()
                .stream()
                .filter(sp ->
                        sp.getName().equals(zoonStructuredProperty.getName()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonStructuredProperty with name " + zoonStructuredProperty.getName() + " not found in entity with ID " + updatedEntity.getId() + " after subProperty removal", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));

        result.setEntityId(updatedEntity.getId());
        return result;
    }

    @Override
    public SinergiaProperty updateSubProperty(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, ObjectId structuredId, String tenantId, String currentUser) {
        if (zoonProperty == null || zoonProperty.getPropertyName() == null || zoonProperty.getPropertyName().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty() || structuredId == null || structuredId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, sinergiaEntityId, tenantId);
        structuredProperty.getProperties().forEach(p -> {
            if (p.getPropertyName().equals(zoonProperty.getPropertyName()) && !p.getId().equals(zoonProperty.getId())) {
                throw new BusinessRuleViolationException("Property name " + zoonProperty.getPropertyName() + " already exists", BUSINESS_RULE_VIOLATION_NAME_ALREADY_EXISTS_ERROR_CODE);
            }
        });

        zoonProperty.setEntityId(sinergiaEntityId);
        zoonProperty.setStructuredId(structuredId);

        SinergiaProperty updatedProperty = update(zoonProperty, sinergiaEntityId, tenantId, currentUser);
        ObjectId updatedEntityId = updatedProperty.getEntityId();

        SinergiaEntity updatedEntity = sinergiaEntityUseCase.findById(updatedEntityId, tenantId);

        SinergiaStructuredProperty result = updatedEntity.getStructuredProperties()
                .stream()
                .filter(sp ->
                        sp.getName().equals(structuredProperty.getName()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonStructuredProperty with name " + structuredProperty.getName() + " not found in entity with ID " + updatedEntity.getId() + " after subProperty update", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));

        result.setEntityId(updatedEntityId);
        return result.getProperties().stream().filter(p -> p.getPropertyName().equals(zoonProperty.getPropertyName())).findFirst().orElse(null);

    }

    /**
     * Entità (quella indicata e i suoi derivati) che usano questa proprietà come campo per Apri.
     * Sola lettura: serve a decidere prima di qualunque scrittura.
     */
    private Set<ObjectId> entitiesUsingForOpen(ObjectId propertyId, ObjectId sinergiaEntityId, String tenantId) {
        List<ObjectId> entityIds = new ArrayList<>(findAllChildSinergiaEntityIds(sinergiaEntityId, tenantId));
        entityIds.add(sinergiaEntityId);
        Set<ObjectId> owners = new LinkedHashSet<>();
        for (ObjectId entityId : entityIds) {
            SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
            if (entity == null || entity.getOpenPropertyName() == null || entity.getProperties() == null) continue;
            entity.getProperties().stream()
                    .filter(p -> p != null && propertyId.equals(p.getId()))
                    .filter(p -> EntityOpenProperty.isSelected(entity, p))
                    .findFirst()
                    .ifPresent(p -> owners.add(entityId));
        }
        return owners;
    }

    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId sinergiaEntityId, String tenantId) {
        return sinergiaEntityHierarchyListUseCase.findByEntityId(sinergiaEntityId, tenantId).getChildrenIds();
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


    private SinergiaProperty retrieveUpdatedZoonProperty(ObjectId newPropertyId, ObjectId sinergiaEntityId, String tenantId) {
        SinergiaEntity entity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        return entity.getProperties().stream().filter(prop -> prop.getId().equals(newPropertyId)).findFirst().orElseThrow(() -> new ResourceNotFoundBusinessException("ZoonProperty with ID " + newPropertyId + " not found in SinergiaEntity", RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE));
    }


//  --- ZOON_PROPERTY VALIDATION ---

    private void validateZoonPropertyForUpdate(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId, String tenantId,String currentUser) {
        if (zoonProperty == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonProperty.getId() == null || zoonProperty.getId().toHexString().isEmpty()) {
            throw new IllegalArgumentException(ZOON_PROPERTY_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(sinergiaEntityId, tenantId);
        if (sinergiaEntity == null) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with ID " + sinergiaEntityId + " not found", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        boolean propertyExists = sinergiaEntity.getProperties().stream().anyMatch(prop -> prop.getId().equals(zoonProperty.getId()));
        if (!propertyExists) {
            throw new ResourceNotFoundBusinessException("ZoonProperty with ID " + zoonProperty.getId() + " not found in SinergiaEntity", RESOURCE_PROPERTY_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        checkBusinessRules(zoonProperty);
    }

    private void validateZoonPropertyForCreation(SinergiaProperty zoonProperty, ObjectId sinergiaEntityId,String currentUser) {
        if (zoonProperty == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        if (zoonProperty.getId() == null || zoonProperty.getId().toHexString().isEmpty()) {
            zoonProperty.setId(new ObjectId());
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        zoonProperty.setCreationDate( Date.from(Instant.now()));
        zoonProperty.setCreationUser(currentUser);
        zoonProperty.setModificationUser(currentUser);
        zoonProperty.setModificationDate(Date.from(Instant.now()));

        checkBusinessRules(zoonProperty);
    }


//  --- EVENT MANAGEMENT ---

    private void publishCreateEvent(SinergiaProperty createdZoonProperty, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPropertyEvent(this, createdZoonProperty, "/createEntityPropertyRelation", "EntityPropertyRelationCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaProperty updatedZoonProperty, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPropertyEvent(this, updatedZoonProperty, "/updateEntityPropertyRelation", "EntityPropertyRelationUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaProperty property, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaPropertyEvent(this, property, "/deleteEntityPropertyRelation", "EntityPropertyRelationDeleted", tenantId, currentUser));
    }


//  --- BUSINESS RULES VALIDATION ---

    private void checkBusinessRules(SinergiaProperty zoonProperty) {
        switch (zoonProperty.getType()) {
            case BOOLEAN -> validateBooleanProperty(zoonProperty);
            case DATE -> validateDateProperty(zoonProperty);
            case WEAKREFERENCE -> validateWeakReferenceProperty(zoonProperty);
            case STRING -> validateStringProperty(zoonProperty);
            default -> validateDefaultProperty(zoonProperty);
        }
        validateOptionProperty(zoonProperty);
    }

    private void validateBooleanProperty(SinergiaProperty prop) {
        if (prop.getOption() != SinergiaProperty.ZoonPropertyOption.NONE) {
            throw new BusinessRuleViolationException("Boolean properties cannot have options set other than NONE", BUSINESS_RULE_VIOLATION_PROPERTIES_NONE_ERROR_CODE);
        }
        if (prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.CHECKBOX && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.SWITCH) {
            throw new BusinessRuleViolationException("Boolean properties must use CHECKBOX or SWITCH widget", BUSINESS_RULE_VIOLATION_PROPERTIES_CHECKBOX_SWITCH_ERROR_CODE);
        }
    }

    private void validateDateProperty(SinergiaProperty prop) {
        if (isNullOrEmpty(prop.getDatePattern())) {
            throw new BusinessRuleViolationException("Date properties must have a date pattern defined", BUSINESS_RULE_VIOLATION_PROPERTIES_DATE_PATTERN_ERROR_CODE);
        }
        if (prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.DATETIME) {
            throw new BusinessRuleViolationException("Date properties must use DATETIME widget", BUSINESS_RULE_VIOLATION_PROPERTIES_DATETIME_ERROR_CODE);
        }
        if (prop.getOption() != SinergiaProperty.ZoonPropertyOption.NONE && prop.getOption() != SinergiaProperty.ZoonPropertyOption.RULE) {
            throw new BusinessRuleViolationException("Date properties can only have NONE or RULE option", BUSINESS_RULE_VIOLATION_PROPERTIES_DATE_OPTION_ERROR_CODE);
        }
    }

    private void validateWeakReferenceProperty(SinergiaProperty prop) {
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.STRING) {
            throw new BusinessRuleViolationException("WeakReference properties cannot have STRING option", BUSINESS_RULE_VIOLATION_PROPERTIES_STRING_ERROR_CODE);
        }
        if (prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.AUTOCOMPLETE && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.COMBOBOX) {
            throw new BusinessRuleViolationException("WeakReference properties must use AUTOCOMPLETE or COMBOBOX widget", BUSINESS_RULE_VIOLATION_PROPERTIES_COMBOBOX_AUTOCOMPLETE_ERROR_CODE);
        }
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.NONE && prop.getWidget() == SinergiaProperty.ZoonPropertyWidget.COMBOBOX) {
            throw new BusinessRuleViolationException("WeakReference properties with NONE option must use AUTOCOMPLETE widget", BUSINESS_RULE_VIOLATION_PROPERTIES_AUTOCOMPLETE_ERROR_CODE);
        }
        if (prop.getEntityReferenceList().stream().anyMatch(ref -> ref.getId() == null)) {
            throw new BusinessRuleViolationException("WeakReference properties must reference an entity", BUSINESS_RULE_VIOLATION_PROPERTIES_REFERENCE_ERROR_CODE);
        }
        if (prop.getMultipleLookup() == null || prop.getCreateAction() == null || prop.getMultiple() == null) {
            throw new BusinessRuleViolationException("WeakReference properties must define multiple, multiple lookup and create action", BUSINESS_RULE_VIOLATION_PROPERTIES_MULTIPLE_ERROR_CODE);
        }
    }

    private void validateStringProperty(SinergiaProperty prop) {
        if (!EnumSet.of(SinergiaProperty.ZoonPropertyWidget.COMBOBOX, SinergiaProperty.ZoonPropertyWidget.TEXTAREA, SinergiaProperty.ZoonPropertyWidget.TEXTBOX, SinergiaProperty.ZoonPropertyWidget.PASSWORD, SinergiaProperty.ZoonPropertyWidget.AUTOCOMPLETE).contains(prop.getWidget())) {
            throw new BusinessRuleViolationException("String properties must use COMBOBOX, TEXTAREA, TEXTBOX, AUTOCOMPLETE or PASSWORD widget", BUSINESS_RULE_VIOLATION_PROPERTIES_COMBOBOX_TEXTAREA_TEXTBOX_PASSWORD_AUTOCOMPLETE_ERROR_CODE);
        }
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.NONE) {
            if (prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.TEXTBOX && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.TEXTAREA && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.PASSWORD) {
                throw new BusinessRuleViolationException("String properties with NONE option must use TEXTBOX, TEXTAREA or PASSWORD widget", BUSINESS_RULE_VIOLATION_PROPERTIES_TEXTBOX_TEXTAREA_PASSWORD_ERROR_CODE);
            }
        } else {
            if (prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.COMBOBOX && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.AUTOCOMPLETE) {
                throw new BusinessRuleViolationException("String properties with options must use COMBOBOX or AUTOCOMPLETE widget", BUSINESS_RULE_VIOLATION_PROPERTIES_COMBOBOX_AUTOCOMPLETE_ERROR_CODE);
            }
        }
    }

    private void validateDefaultProperty(SinergiaProperty prop) {
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.NONE && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.TEXTBOX) {
            throw new BusinessRuleViolationException("Default properties with NONE option must use TEXTBOX widget", BUSINESS_RULE_VIOLATION_PROPERTIES_TEXTBOX_ERROR_CODE);
        }
        if (prop.getOption() != SinergiaProperty.ZoonPropertyOption.NONE && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.COMBOBOX && prop.getWidget() != SinergiaProperty.ZoonPropertyWidget.AUTOCOMPLETE) {
            throw new BusinessRuleViolationException("Default properties with options must use COMBOBOX or AUTOCOMPLETE widget", BUSINESS_RULE_VIOLATION_PROPERTIES_COMBOBOX_AUTOCOMPLETE_ERROR_CODE);
        }
    }

    private void validateOptionProperty(SinergiaProperty prop) {
        if (!EnumSet.of(SinergiaProperty.ZoonPropertyOption.NONE, SinergiaProperty.ZoonPropertyOption.STRING, SinergiaProperty.ZoonPropertyOption.RULE).contains(prop.getOption())) {
            throw new BusinessRuleViolationException("Properties must have a valid option defined", BUSINESS_RULE_VIOLATION_PROPERTIES_VALID_OPTION_ERROR_CODE);
        }
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.RULE && prop.getRuleValueId() == null) {
            throw new BusinessRuleViolationException("Properties with RULE option must have a rule value ID defined", BUSINESS_RULE_VIOLATION_PROPERTIES_RULE_ERROR_CODE);
        }
        if (prop.getOption() == SinergiaProperty.ZoonPropertyOption.STRING && isNullOrEmpty(prop.getStringValue())) {
            throw new BusinessRuleViolationException("Properties with STRING option must have a string value defined", BUSINESS_RULE_VIOLATION_PROPERTIES_STRING_ERROR_CODE);
        }
    }

    private void createNewProperty2EntityRelation(SinergiaProperty zoonProperty, String tenantId, String currentUser) {
        Property2Entity newRelation = new Property2Entity(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
        property2EntityUseCase.save(newRelation, tenantId, currentUser);
    }

    private void createNewProperty2StructuredRelation(SinergiaProperty zoonProperty, String tenantId, String currentUser) {
        Property2Structured newRelation = new Property2Structured(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
        property2StructuredUseCase.save(newRelation, tenantId, currentUser);
    }

    private void createNewComponent2PermissionRelation(SinergiaProperty zoonProperty, String tenantId, String currentUser) {
        Component2Permission newRelation = new Component2Permission(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
        component2PermissionUseCase.save(newRelation, tenantId, currentUser);
    }

    private void createNewComponent2LayoutRelation(SinergiaProperty zoonProperty, String tenantId, String currentUser) {
        Component2Layout newRelation = new Component2Layout(new ObjectId(), zoonProperty.getId(), new ArrayList<>());
        component2LayoutUseCase.save(newRelation, tenantId, currentUser);
    }

    private SinergiaPermission updatePropertyIdInPermission(SinergiaPermission permission, ObjectId oldPropertyId, ObjectId newPropertyId) {
        if (permission.getReadableComponent() != null) {
            updatePropertyList(permission.getReadableComponent().stream().filter(Component::isProperties).toList(), oldPropertyId, newPropertyId);
        }
        if (permission.getWritableComponent() != null) {
            updatePropertyList(permission.getWritableComponent().stream().filter(Component::isProperties).toList(), oldPropertyId, newPropertyId);
        }
        if (permission.getAddableComponent() != null) {
            updatePropertyList(permission.getAddableComponent().stream().filter(Component::isProperties).toList(), oldPropertyId, newPropertyId);
        }
        if (permission.getRemovableComponent() != null) {
            updatePropertyList(permission.getRemovableComponent().stream().filter(Component::isProperties).toList(), oldPropertyId, newPropertyId);
        }

        return permission;
    }

    private void updatePropertyList(List<Component> properties, ObjectId oldPropertyId, ObjectId newPropertyId) {
        if (properties == null) return;

        for (Component property : properties) {
            if (property != null && oldPropertyId.equals(property.getId())) {
                property.setId(newPropertyId);
            }
        }
    }

    private void updateStructuredProperties(ObjectId oldPropertyId, ObjectId newPropertyId, SinergiaProperty zoonProperty, String tenantId, String currentUser) {
        Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId);
        List<ObjectId> affectedStructuredIds = property2Structured.getChildrenIds();
        for (ObjectId structuredId : affectedStructuredIds) {
            List<ObjectId> entityIds = property2EntityUseCase.findByPropertyId(structuredId, tenantId).getEntityIds();
            if (!entityIds.isEmpty()) {
                SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, entityIds.get(0), tenantId);
                List<SinergiaProperty> properties = new ArrayList<>(structuredProperty.getProperties());
                properties.removeIf(p -> p.getId().equals(oldPropertyId));
                if (properties.stream().noneMatch(p -> p.getId().equals(newPropertyId))) {
                    properties.add(zoonProperty);
                }
                structuredProperty.setProperties(properties);
                structuredProperty.setId(new ObjectId());

                Property2Entity p2e = property2EntityUseCase.findByPropertyId(structuredId, tenantId);
                p2e.setPropertyId(structuredProperty.getId());
                property2EntityUseCase.save(p2e, tenantId, currentUser);

                for (ObjectId entityId : entityIds) {
                    SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
                    ArrayList<SinergiaStructuredProperty> structuredProperties = new ArrayList<>(sinergiaEntity.getStructuredProperties());
                    structuredProperties.removeIf(sp -> sp.getId().equals(structuredId));
                    if (structuredProperties.stream().noneMatch(sp -> sp.getId().equals(structuredProperty.getId()))) {
                        structuredProperties.add(structuredProperty);
                    }
                    sinergiaEntity.setStructuredProperties(structuredProperties);
                    if (checkPropertyExistsInEntity(entityId, newPropertyId, tenantId)) {
                        sinergiaEntityUseCase.simpleUpdate(sinergiaEntity, tenantId, currentUser);
                    } else {
                        sinergiaEntityUseCase.update(sinergiaEntity, tenantId, currentUser).getId();
                    }
                }
                if (property2StructuredUseCase.checkPropertyIdExists(oldPropertyId, tenantId)) {
                    Property2Structured p2s = property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId);
                    p2s.setPropertyId(newPropertyId);
                    property2StructuredUseCase.update(p2s, tenantId, currentUser);
                    property2StructuredUseCase.removeStructuredPropertyFromId(p2s.getId(), structuredId, tenantId, currentUser);
                    property2StructuredUseCase.addStructuredPropertyToId(p2s.getId(), structuredProperty.getId(), tenantId, currentUser);
                }
            }
        }
    }

    private void updateStructuredPropertiesForDeletedProperty(ObjectId oldPropertyId, List<ObjectId> affectedEntities, String tenantId, String currentUser) {
        Property2Structured property2Structured = property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId);
        List<ObjectId> affectedStructuredIds = property2Structured.getChildrenIds();
        for (ObjectId structuredId : affectedStructuredIds) {
            List<ObjectId> entityIds = property2EntityUseCase.findByPropertyId(structuredId, tenantId).getEntityIds();
            if (!entityIds.isEmpty()) {
                SinergiaStructuredProperty structuredProperty = zoonStructuredPropertyUseCase.findById(structuredId, entityIds.get(0), tenantId);
                List<SinergiaProperty> properties = new ArrayList<>(structuredProperty.getProperties());
                properties.removeIf(p -> p.getId().equals(oldPropertyId));
                structuredProperty.setProperties(properties);
                structuredProperty.setId(new ObjectId());

                Property2Entity p2e = property2EntityUseCase.findByPropertyId(structuredId, tenantId);
                p2e.setPropertyId(structuredProperty.getId());
                property2EntityUseCase.save(p2e, tenantId, currentUser);

                for (ObjectId entityId : entityIds) {
                    SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
                    ArrayList<SinergiaStructuredProperty> structuredProperties = new ArrayList<>(sinergiaEntity.getStructuredProperties());
                    structuredProperties.removeIf(sp -> sp.getId().equals(structuredId));
                    if (structuredProperties.stream().noneMatch(sp -> sp.getId().equals(structuredProperty.getId()))) {
                        structuredProperties.add(structuredProperty);
                    }
                    sinergiaEntity.setStructuredProperties(structuredProperties);
                    if (affectedEntities.contains(entityId)) {
                        sinergiaEntityUseCase.simpleUpdate(sinergiaEntity, tenantId, currentUser);
                    } else {
                        sinergiaEntityUseCase.update(sinergiaEntity, tenantId, currentUser).getId();
                    }
                }
                if (property2StructuredUseCase.checkPropertyIdExists(oldPropertyId, tenantId)) {
                    Property2Structured p2s = property2StructuredUseCase.findByPropertyId(oldPropertyId, tenantId);
                    property2StructuredUseCase.deleteById(p2s.getId(), tenantId, currentUser);
                }
            }
        }
    }

    private boolean checkPropertyExistsInEntity(ObjectId entityId, ObjectId propertyId, String tenantId) {
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        return entity.getProperties() != null && entity.getProperties().stream().anyMatch(prop -> prop.getId().equals(propertyId));
    }

    private SinergiaPermission removePropertyIdInPermission(SinergiaPermission permission, ObjectId propertyId) {
        if (permission.getReadableComponent() != null) {
            removePropertyList(permission.getReadableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setReadableComponent);
        }
        if (permission.getWritableComponent() != null) {
            removePropertyList(permission.getWritableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setWritableComponent);
        }
        if (permission.getAddableComponent() != null) {
            removePropertyList(permission.getAddableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setAddableComponent);
        }
        if (permission.getRemovableComponent() != null) {
            removePropertyList(permission.getRemovableComponent().stream().filter(Component::isProperties).toList(), propertyId, permission::setRemovableComponent);
        }
        return permission;
    }

    private void removePropertyList(List<Component> properties, ObjectId propertyId, Consumer<List<Component>> setter) {
        if (properties == null) return;

        List<Component> modifiableList = new ArrayList<>(properties);
        modifiableList.removeIf(property -> property != null && propertyId.equals(property.getId()));
        setter.accept(modifiableList);
    }

    private void checkExistingRelationValidity(Property2Entity existingRelation, ObjectId sinergiaEntityId, ObjectId zoonPropertyId) {
        if (!existingRelation.getEntityIds().contains(sinergiaEntityId)) {
            throw new ResourceNotFoundBusinessException("ZoonProperty with ID " + zoonPropertyId + " not found in SinergiaEntity with ID " + sinergiaEntityId, RESOURCE_ZOON_PROPERTY_NOT_FOUND_ERROR_CODE);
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

    private Optional<SinergiaPermission> createUpdatedPermission(ObjectId permissionId, ObjectId oldPropertyId, ObjectId newPropertyId, String tenantId) {
        // FIX: la relazione Permission2Entity può essere ferma a una versione chiusa dell'entità;
        // il permesso va letto dalla versione corrente (vuoto se il permesso è superato).
        return zoonPermissionUseCase.findInCurrentEntityVersion(permissionId, tenantId)
                .map(originalPermission -> updatePropertyIdInPermission(originalPermission, oldPropertyId, newPropertyId));
    }

    private void updateEntityProperties(SinergiaEntity entity, ObjectId oldPropertyId, SinergiaProperty newProperty) {
        entity.getProperties().removeIf(prop -> prop.getId().equals(oldPropertyId));
        entity.getProperties().add(newProperty);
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

    private HashMap<ObjectId, SinergiaPermission> removePropertyFromPermissions(
            List<ObjectId> permissionIds, ObjectId propertyIdToRemove,
            String tenantId, String currentUser
    ) {
        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>();

        for (ObjectId permissionId : permissionIds) {
            // FIX: permesso letto dalla versione corrente dell'entità, anche se la relazione
            // Permission2Entity è rimasta ferma a una versione chiusa.
            Optional<SinergiaPermission> current = zoonPermissionUseCase.findInCurrentEntityVersion(permissionId, tenantId);

            if (current.isPresent()) {
                SinergiaPermission permission = current.get();
                SinergiaPermission updatedPermission = removePropertyIdInPermission(permission, propertyIdToRemove);
                updatedPermission.setId(new ObjectId());

                permissionMap.put(permissionId, updatedPermission);

                Permission2Entity newP2E = new Permission2Entity(new ObjectId(), updatedPermission.getId(), new ArrayList<>());
                permission2entityUseCase.save(newP2E, tenantId, currentUser);

                component2PermissionUseCase.findByChildId(permissionId, tenantId).forEach(c2p -> {
                    if (c2p.getChildrenIds().contains(permission.getId())) {
                        component2PermissionUseCase.removePermissionFromComponent(c2p.getId(), permission.getId(), tenantId, currentUser);
                    }
                    if (!c2p.getChildrenIds().contains(updatedPermission.getId())
                            && ((updatedPermission.getReadableComponent() != null && updatedPermission.getReadableComponent().stream().anyMatch(component -> component.getId().equals(c2p.getId())))
                            || (updatedPermission.getWritableComponent() != null && updatedPermission.getWritableComponent().stream().anyMatch(component -> component.getId().equals(c2p.getId())))
                            || (updatedPermission.getAddableComponent() != null && updatedPermission.getAddableComponent().stream().anyMatch(component -> component.getId().equals(c2p.getId())))
                            || (updatedPermission.getRemovableComponent() != null && updatedPermission.getRemovableComponent().stream().anyMatch(component -> component.getId().equals(c2p.getId()))))) {
                        component2PermissionUseCase.addPermissionToComponent(c2p.getId(), updatedPermission.getId(), tenantId, currentUser);
                    }
                });
                List<ObjectId> childrenIds = new ArrayList<>();
                try {
                    childrenIds = permission2JobUseCase.findByPermissionId(permissionId, tenantId).getChildrenIds();
                }catch (Exception e){
                    log.error("Error while removing property from permission", e);

                }
                Permission2Job newP2J = new Permission2Job(new ObjectId(), updatedPermission.getId(), new ArrayList<>(childrenIds));
                permission2JobUseCase.create(newP2J, tenantId, currentUser);

            }
        }

        return permissionMap;
    }

    private void updateRelationsAfterPropertyDeletion(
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

            if (entity.getStructuredProperties() != null) {
                entity.getStructuredProperties().forEach(sp -> {
                    if (sp.getProperties() != null && sp.getProperties().stream().anyMatch(p -> p.getId().equals(deletedPropertyId))) {
                        ObjectId oldStructuredPropertyId = sp.getId();
                        ObjectId newStructuredPropertyId = new ObjectId();
                        sp.setId(newStructuredPropertyId);

                        ArrayList<SinergiaProperty> properties = new ArrayList<>(sp.getProperties());
                        properties.removeIf(p -> p.getId().equals(deletedPropertyId));
                        properties.forEach(p -> p.setStructuredId(newStructuredPropertyId));
                        sp.setProperties(properties);

                        List<Property2Structured> property2StructuredList = property2StructuredUseCase.findByChildId(oldStructuredPropertyId, tenantId);
                        property2StructuredList.forEach(p2s -> {
                            ArrayList<ObjectId> childrenIds = new ArrayList<>(p2s.getChildrenIds());
                            childrenIds.remove(oldStructuredPropertyId);
                            childrenIds.add(newStructuredPropertyId);
                            p2s.setChildrenIds(childrenIds);
                            property2StructuredUseCase.update(p2s, tenantId, currentUser);
                        });

                        Property2Entity property2Entity = property2EntityUseCase.findByPropertyId(oldStructuredPropertyId, tenantId);
                        property2Entity.setId(new ObjectId());
                        property2Entity.setPropertyId(newStructuredPropertyId);
                        property2EntityUseCase.save(property2Entity, tenantId, currentUser);
                    }
                });
            }

            sinergiaEntityUseCase.update(entity, tenantId, currentUser);
        }
    }

    private void removePropertyFromEntity(SinergiaEntity entity, ObjectId propertyId) {
        entity.getProperties().removeIf(prop -> prop.getId().equals(propertyId));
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


}
