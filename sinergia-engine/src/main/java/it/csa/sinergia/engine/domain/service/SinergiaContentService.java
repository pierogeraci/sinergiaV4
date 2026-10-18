package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaContentEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class SinergiaContentService implements SinergiaContentUseCase {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final SinergiaPermissionUseCase zoonPermissionUseCase;
    private final Content2EntityUseCase content2EntityUseCase;
    private final Component2PermissionUseCase component2PermissionUseCase;
    private final Component2LayoutUseCase component2LayoutUseCase;
    private final Permission2EntityUseCase permission2entityUseCase;
    private final Layout2EntityUseCase layout2EntityUseCase;
    private final EventHandler eventOutputPort;

    public SinergiaContentService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, Content2EntityUseCase content2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Layout2EntityUseCase layout2EntityUseCase, EventHandler eventOutputPort) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.zoonPermissionUseCase = zoonPermissionUseCase;
        this.content2EntityUseCase = content2EntityUseCase;
        this.component2PermissionUseCase = component2PermissionUseCase;
        this.component2LayoutUseCase = component2LayoutUseCase;
        this.permission2entityUseCase = permission2entityUseCase;
        this.layout2EntityUseCase = layout2EntityUseCase;
        this.eventOutputPort = eventOutputPort;
    }

    @Override
    public SinergiaContent create(SinergiaContent zoonContent, ObjectId entityId, String tenantId, String currentUser) {

        validateZoonContentForCreation(zoonContent, entityId);

        // Validate existence of target entity and content reference before creating relations
        SinergiaEntity targetEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        SinergiaEntity contentReference = sinergiaEntityUseCase.findById(zoonContent.getContent().getId(), tenantId);

        if (zoonContent.getId() == null) {
            zoonContent.setId(new ObjectId());
        }

        // Create Content->Entity relation with the target entity as initial child
        Content2Entity relation = new Content2Entity(new ObjectId(), zoonContent.getId(), zoonContent.getContent().getId(), new ArrayList<>(List.of(entityId)));
        relation = content2EntityUseCase.create(relation, tenantId, currentUser);

        // FIX: resolve the content reference's name/labels BEFORE the SinergiaContent is added to the
        // entity and persisted. Previously this enrichment happened only on the object returned to
        // the caller, after sinergiaEntityUseCase.update() had already persisted the entity with the raw
        // request's Reference (id only, name null) — leaving contentName permanently missing in Mongo
        // and breaking any consumer (e.g. hierarchy creation options) that matches by content name
        // instead of re-resolving it from contentId.
        ObjectId contentReferenceId = contentReference.getId();
        String contentReferenceName = contentReference.getEntityName();
        String contentReferenceLabelIT = contentReference.getLabelSingle().getIt();
        String contentReferenceLabelEN = contentReference.getLabelSingle().getEn();
        zoonContent.setContent(new Reference(contentReferenceId, contentReferenceName, contentReferenceLabelIT, contentReferenceLabelEN,
                zoonContent.getContent().getIncludeDescendants()));

        validateLayoutName(zoonContent, tenantId);

        // Operate only on the target entity for creation (no propagation to children)
        SinergiaEntity affectedEntity = targetEntity;
        if (affectedEntity.getContents().stream().anyMatch(content -> content.getContent().getName().equals(zoonContent.getContent().getName()))) {
            throw new BusinessRuleViolationException("SinergiaEntity with id " + entityId.toHexString() + " already has a content with name " + zoonContent.getContent().getName(), BUSINESS_RULE_VIOLATION_CONTENT_ALREADY_EXSISTS_ERROR_CODE);
        }

        affectedEntity.getContents().add(zoonContent);
        SinergiaEntity newEntity = sinergiaEntityUseCase.update(affectedEntity, tenantId, currentUser);
        if (newEntity == null) {
            throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + entityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
        }

        // Create component relations for permissions and layouts
        createNewComponent2PermissionRelation(zoonContent, tenantId, currentUser);
        createNewComponent2LayoutRelation(zoonContent, tenantId, currentUser);

        // Build reference details
        ObjectId newEntityId = newEntity.getId();
        String newEntityName = newEntity.getEntityName();
        String newEntityLabelIT = newEntity.getLabelSingle().getIt();
        String newEntityLabelEN = newEntity.getLabelSingle().getEn();

        SinergiaContent createdContent = findByIdAndEntityId(zoonContent.getId(), newEntityId, tenantId);
        createdContent.setEntity(new Reference(newEntityId, newEntityName, newEntityLabelIT, newEntityLabelEN, null));

        publishCreateEvent(createdContent, tenantId, currentUser);

        return createdContent;
    }

    @Override
    public SinergiaContent update(SinergiaContent zoonContent, ObjectId entityId, String tenantId, String currentUser) {
        validateZoonContentForUpdate(zoonContent, entityId, tenantId);

        Content2Entity existingRelation = content2EntityUseCase.findByContentId(zoonContent.getId(), tenantId);
        if (!existingRelation.getChildrenIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("Content2Entity relation not found for content ID " + zoonContent.getId() + " and entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        ObjectId oldContentId = zoonContent.getId();
        zoonContent.setId(new ObjectId());
        ObjectId newContentId = zoonContent.getId();

        // FIX: resolve the content reference's name/labels BEFORE the SinergiaContent is persisted into
        // the entity's contents (see the matching fix in create()). Without this, the entity was
        // persisted with the raw request's Reference (id only, name null), leaving contentName
        // permanently missing in Mongo for updated contents too.
        SinergiaEntity contentReferenceForEnrichment = sinergiaEntityUseCase.findById(zoonContent.getContent().getId(), tenantId);
        zoonContent.setContent(new Reference(contentReferenceForEnrichment.getId(), contentReferenceForEnrichment.getEntityName(),
                contentReferenceForEnrichment.getLabelSingle().getIt(), contentReferenceForEnrichment.getLabelSingle().getEn(),
                zoonContent.getContent().getIncludeDescendants()));
        validateLayoutName(zoonContent, tenantId);

        // FIX: i permessi coinvolti si risolvono prima di scrivere le nuove relazioni del content,
        // così un permesso non risolvibile non lascia l'aggiornamento a metà.
        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(oldContentId, tenantId);
        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>(updateContentInChildren(oldComponent2Permission.getChildrenIds(), oldContentId, newContentId, tenantId, currentUser));

        createNewContent2EntityRelation(zoonContent, tenantId, currentUser);

        Component2Permission newComponent2Permission = new Component2Permission(new ObjectId(), newContentId, new ArrayList<>());
        component2PermissionUseCase.save(newComponent2Permission, tenantId, currentUser);

        // Control propagation to descendants based on includeDescendants flag in the request (defaults to false if null)
        Boolean includeDescendants = Optional.ofNullable(zoonContent.getContent() != null ? zoonContent.getContent().getIncludeDescendants() : null).orElse(false);
        List<ObjectId> affectedSinergiaEntityIds = new ArrayList<>();
        if (includeDescendants) {
            affectedSinergiaEntityIds.addAll(findAllChildSinergiaEntityIds(entityId, tenantId));
        }
        // Always include the current entity
        affectedSinergiaEntityIds.add(entityId);

        SinergiaEntity newEntity = null;

        for (ObjectId affectedSinergiaEntityId : affectedSinergiaEntityIds) {
            SinergiaEntity affectedEntity = sinergiaEntityUseCase.findById(affectedSinergiaEntityId, tenantId);

            updateEntityContents(affectedEntity, oldContentId, zoonContent);
            updateEntityPermissions(affectedEntity, permissionMap, newComponent2Permission, oldComponent2Permission, tenantId, currentUser);
            removePermissionLinks(affectedEntity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(affectedEntity, oldContentId, newContentId, tenantId, currentUser);

            SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(affectedEntity, tenantId, currentUser);
            if (updatedSinergiaEntity == null) {
                throw new BusinessRuleViolationException("Failed to update SinergiaEntity with ID " + affectedSinergiaEntityId, BUSINESS_RULE_VIOLATION_FAILED_UPDATE_ZOON_ENTITY_ERROR_CODE);
            }
            if (affectedSinergiaEntityId.equals(entityId)) {
                newEntity = updatedSinergiaEntity;
            }
        }

        // FIX (task #100): l'aggiornamento di un content crea un nuovo id di content con una nuova
        // relazione Content2Entity; senza questa bonifica la relazione precedente resta a DB con le
        // vecchie versioni dell'entità contenitore, e la cascata content→entity finiva per seguirle
        // provando a riversionare entità non più correnti.
        cleanupObsoleteContentRelation(existingRelation, affectedSinergiaEntityIds, tenantId, currentUser);

        ObjectId newEntityId = newEntity.getId();
        String newEntityName = newEntity.getEntityName();
        String newEntityLabelIT = newEntity.getLabelSingle().getIt();
        String newEntityLabelEN = newEntity.getLabelSingle().getEn();

        SinergiaEntity contentReference = sinergiaEntityUseCase.findById(zoonContent.getContent().getId(), tenantId);
        ObjectId contentReferenceId = contentReference.getId();
        String contentReferenceName = contentReference.getEntityName();
        String contentReferenceLabelIT = contentReference.getLabelSingle().getIt();
        String contentReferenceLabelEN = contentReference.getLabelSingle().getIt();

        SinergiaContent createdContent = findByIdAndEntityId(zoonContent.getId(), newEntityId, tenantId);
        createdContent.setEntity(new Reference(newEntityId, newEntityName, newEntityLabelIT, newEntityLabelEN, null));
        createdContent.setContent(new Reference(contentReferenceId, contentReferenceName, contentReferenceLabelIT, contentReferenceLabelEN, null));

        publishUpdateEvent(createdContent, tenantId, currentUser);

        return createdContent;
    }

    @Override
    public SinergiaContent findByIdAndEntityId(ObjectId contentId, ObjectId entityId, String tenantId) {
        if (contentId == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Content2Entity content2Entity = content2EntityUseCase.findByContentId(contentId, tenantId);
        if (content2Entity == null || !content2Entity.getChildrenIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("Content with ID " + contentId + " not found for entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        return sinergiaEntityUseCase.findById(entityId, tenantId).getContents().stream()
                .filter(content -> content.getId().equals(contentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Content with ID " + contentId + " not found", RESOURCE_NOT_FOUND_ERROR_CODE));
    }

    @Override
    public List<SinergiaContent> findAllByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        if (entity == null) {
            throw new ResourceNotFoundBusinessException("Entity with ID " + entityId + " not found", RESOURCE_NOT_FOUND_ERROR_CODE);
        }
        return entity.getContents();
    }


    @Override
    public SinergiaEntity deleteById(ObjectId contentId, ObjectId entityId, String tenantId, String currentUser) {
        validateZoonContentForDeletion(contentId, entityId);

        SinergiaContent existingContent = findByIdAndEntityId(contentId, entityId, tenantId);

        Content2Entity existingRelation = content2EntityUseCase.findByContentId(contentId, tenantId);
        if (existingRelation == null || !existingRelation.getChildrenIds().contains(entityId)) {
            throw new ResourceNotFoundBusinessException("Content2Entity relation not found for content ID " + contentId + " and entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        Component2Permission oldComponent2Permission = component2PermissionUseCase.findByComponentId(contentId, tenantId);

        HashMap<ObjectId, SinergiaPermission> permissionMap = removeComponentFromPermissions(
                oldComponent2Permission.getChildrenIds(), contentId, tenantId, currentUser
        );

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(entityId, tenantId);
        affectedSinergiaEntityIds.add(entityId);

        SinergiaEntity newEntity = null;

        for (ObjectId affectedSinergiaEntityId : affectedSinergiaEntityIds) {
            SinergiaEntity affectedEntity = sinergiaEntityUseCase.findById(affectedSinergiaEntityId, tenantId);

            boolean removed = affectedEntity.getContents().removeIf(content -> content.getId().equals(contentId));
            if (removed) {
                SinergiaEntity updatedSinergiaEntity = sinergiaEntityUseCase.update(affectedEntity, tenantId, currentUser);
                if (affectedSinergiaEntityId.equals(entityId)) {
                    newEntity = updatedSinergiaEntity;
                }
            }
            updatePermissionsInEntity(affectedEntity, oldComponent2Permission, permissionMap, tenantId, currentUser);
            removeEntityLinksFromPermissions(affectedEntity.getPermissions(), permissionMap, tenantId, currentUser);
            updateEntityLayout(affectedEntity, contentId, tenantId, currentUser);
        }

        if (content2EntityUseCase.findByContentId(contentId, tenantId).getChildrenIds().isEmpty()) {
            content2EntityUseCase.deleteById(existingRelation.getId(), tenantId, currentUser);
        }

        publishDeletionEvent(existingContent, tenantId, currentUser);
        return newEntity;
    }

    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId sinergiaEntityId, String tenantId) {
        return sinergiaEntityHierarchyListUseCase.findByEntityId(sinergiaEntityId, tenantId).getChildrenIds();
    }

    private Content2Entity createNewContent2EntityRelation(SinergiaContent zoonContent, String tenantId, String currentUser) {
        Content2Entity newRelation = new Content2Entity(new ObjectId(), zoonContent.getId(), zoonContent.getContent().getId(), new ArrayList<>());
        return content2EntityUseCase.create(newRelation, tenantId, currentUser);
    }

    /**
     * FIX (task #100): stacca dalla relazione Content2Entity superata le entità appena riversionate
     * e la elimina se non resta più alcun legame vivo. Evita l'accumulo di relazioni
     * contenuto→entità obsolete che puntano a versioni non più correnti del contenitore.
     */
    private void cleanupObsoleteContentRelation(Content2Entity obsoleteRelation, List<ObjectId> affectedSinergiaEntityIds, String tenantId, String currentUser) {
        if (obsoleteRelation == null) {
            return;
        }
        for (ObjectId affectedSinergiaEntityId : affectedSinergiaEntityIds) {
            Content2Entity current = content2EntityUseCase.findById(obsoleteRelation.getId(), tenantId);
            if (current.getChildrenIds() != null && current.getChildrenIds().contains(affectedSinergiaEntityId)) {
                content2EntityUseCase.removeChildFromContent(obsoleteRelation.getId(), affectedSinergiaEntityId, tenantId, currentUser);
            }
        }
        Content2Entity current = content2EntityUseCase.findById(obsoleteRelation.getId(), tenantId);
        if (current.getChildrenIds() == null || current.getChildrenIds().isEmpty()) {
            content2EntityUseCase.deleteById(obsoleteRelation.getId(), tenantId, currentUser);
        }
    }

    private void validateZoonContentForCreation(SinergiaContent zoonContent, ObjectId sinergiaEntityId) {
        if (zoonContent == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonContent.getId() == null || zoonContent.getId().toHexString().isEmpty()) {
            zoonContent.setId(new ObjectId());
        }
        if (sinergiaEntityId == null || sinergiaEntityId.toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonContent.getContent() == null || zoonContent.getContent().getId() == null || zoonContent.getContent().getId().toHexString().isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (zoonContent.getEntity() == null || zoonContent.getEntity().getId() == null || zoonContent.getEntity().getId().toHexString().isEmpty()) {
            zoonContent.setEntity(new Reference(sinergiaEntityId, null, null, null, null));
        }
    }

    private void validateZoonContentForUpdate(SinergiaContent zoonContent, ObjectId entityId, String tenantId) {
        if (zoonContent == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
        if (zoonContent.getId() == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaContent existingContent = findByIdAndEntityId(zoonContent.getId(), entityId, tenantId);
        if (!existingContent.getContent().getId().equals(zoonContent.getContent().getId())) {
            throw new BusinessRuleViolationException("Cannot change the content reference of an existing ZoonContent", BUSINESS_RULE_VIOLATION_CANNOT_CHANGE_CONTENT_REFERENCE_ERROR_CODE);
        }
        if (!existingContent.getEntity().getId().equals(zoonContent.getEntity().getId())) {
            throw new BusinessRuleViolationException("Cannot change the entity reference of an existing ZoonContent", BUSINESS_RULE_VIOLATION_CANNOT_CHANGE_ENTITY_REFERENCE_ERROR_CODE);
        }
    }

    /**
     * Il layout scelto per un contenuto deve esistere nell'ultima versione dell'entità contenuta
     * e ha senso solo per i contenuti incorporati: quelli per riferimento non entrano nella form.
     */
    private void validateLayoutName(SinergiaContent zoonContent, String tenantId) {
        String layoutName = zoonContent.getLayoutName();
        if (layoutName == null) {
            return;
        }
        if (Boolean.TRUE.equals(zoonContent.getByReference())) {
            throw new BusinessRuleViolationException("A layout can be chosen only for embedded contents",
                    BUSINESS_RULE_VIOLATION_CONTENT_LAYOUT_NOT_ADMITTED_ERROR_CODE);
        }
        SinergiaEntity contained = sinergiaEntityUseCase.findByNameLastVersionAnyStatus(zoonContent.getContent().getName(), tenantId);
        boolean exists = contained.getLayouts() != null && contained.getLayouts().stream()
                .anyMatch(layout -> layout != null && layoutName.equals(layout.getName()));
        if (!exists) {
            throw new BusinessRuleViolationException("Layout " + layoutName + " not found in entity " + contained.getEntityName(),
                    BUSINESS_RULE_VIOLATION_CONTENT_LAYOUT_NOT_FOUND_ERROR_CODE);
        }
    }

    private void validateZoonContentForDeletion(ObjectId zoonContentId, ObjectId entityId) {
        if (zoonContentId == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

    }


    private void publishCreateEvent(SinergiaContent createdZoonContent, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaContentEvent(this, createdZoonContent, "/createContent", "ContentCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaContent updatedZoonContent, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaContentEvent(this, updatedZoonContent, "/updateContent", "ContentUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaContent content, String tenantId, String currentUser) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaContentEvent(this, content, "/deleteContent", "ContentDeleted", tenantId, currentUser));
    }


    private void createNewComponent2PermissionRelation(SinergiaContent zoonContent, String tenantId, String currentUser) {
        Component2Permission newRelation = new Component2Permission(new ObjectId(), zoonContent.getId(), new ArrayList<>());
        component2PermissionUseCase.save(newRelation, tenantId, currentUser);
    }

    private void createNewComponent2LayoutRelation(SinergiaContent zoonContent, String tenantId, String currentUser) {
        Component2Layout newRelation = new Component2Layout(new ObjectId(), zoonContent.getId(), new ArrayList<>());
        component2LayoutUseCase.save(newRelation, tenantId, currentUser);
    }

    private HashMap<ObjectId, SinergiaPermission> removeComponentFromPermissions(
            List<ObjectId> permissionIds, ObjectId componentIdToRemove,
            String tenantId, String currentUser
    ) {
        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>();

        for (ObjectId permissionId : permissionIds) {
            // FIX: permesso letto dalla versione corrente dell'entità, anche se la relazione
            // Permission2Entity è rimasta ferma a una versione chiusa.
            Optional<SinergiaPermission> current = zoonPermissionUseCase.findInCurrentEntityVersion(permissionId, tenantId);

            if (current.isPresent()) {
                SinergiaPermission permission = current.get();
                SinergiaPermission updatedPermission = removeComponentIdInPermission(permission, componentIdToRemove);
                updatedPermission.setId(new ObjectId());

                permissionMap.put(permissionId, updatedPermission);

                Permission2Entity newP2E = new Permission2Entity(new ObjectId(), updatedPermission.getId(), new ArrayList<>());
                permission2entityUseCase.save(newP2E, tenantId, currentUser);
            }
        }

        return permissionMap;
    }

    private SinergiaPermission removeComponentIdInPermission(SinergiaPermission permission, ObjectId componentId) {
        // FIX: le liste vanno passate intere. Il valore riscritto sul permesso è quello che
        // resta dopo la rimozione: filtrando qui i soli componenti di tipo content si
        // cancellerebbero dal permesso le proprietà, che non c'entrano con il content eliminato.
        removeComponentList(permission.getReadableComponent(), componentId, permission::setReadableComponent);
        removeComponentList(permission.getWritableComponent(), componentId, permission::setWritableComponent);
        removeComponentList(permission.getAddableComponent(), componentId, permission::setAddableComponent);
        removeComponentList(permission.getRemovableComponent(), componentId, permission::setRemovableComponent);
        return permission;
    }

    /**
     * FIX: un permesso persistito può non avere affatto una delle quattro liste di componenti
     * (tipicamente aggiungibili e rimovibili, mai valorizzate nel form dei permessi). Le liste
     * assenti vanno attraversate come tali: restituisce null quando la lista manca, così i
     * chiamanti la saltano invece di dereferenziarla o di sostituirla con una lista vuota.
     */
    private List<Component> contentComponentsOrNull(List<Component> components) {
        if (components == null) return null;

        return components.stream()
                .filter(Objects::nonNull)
                .filter(Component::isContent)
                .toList();
    }

    private void removeComponentList(List<Component> components, ObjectId componentId, Consumer<List<Component>> setter) {
        if (components == null) return;

        List<Component> modifiableList = new ArrayList<>(components);
        modifiableList.removeIf(component -> component != null && component.isContent() && componentId.equals(component.getId()));
        setter.accept(modifiableList);
    }

    private void updateEntityContents(SinergiaEntity entity, ObjectId oldContentId, SinergiaContent newContent) {
        entity.getContents().removeIf(cont -> cont.getId().equals(oldContentId));
        entity.getContents().add(newContent);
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


    private HashMap<ObjectId, SinergiaPermission> updateContentInChildren(List<ObjectId> childrenIds, ObjectId oldContentId, ObjectId newContentId, String tenantId, String currentUser) {
        // Prima si leggono e si preparano tutti i permessi, poi si scrive: un errore di lettura
        // non deve lasciare relazioni Permission2Entity già salvate.
        LinkedHashMap<ObjectId, SinergiaPermission> updatedPermissions = new LinkedHashMap<>();
        for (ObjectId permissionId : childrenIds) {
            createUpdatedPermission(permissionId, oldContentId, newContentId, tenantId)
                    .ifPresent(permission -> updatedPermissions.put(permissionId, permission));
        }

        HashMap<ObjectId, SinergiaPermission> permissionMap = new HashMap<>();
        updatedPermissions.forEach((permissionId, permission) -> {
            ObjectId newId = new ObjectId();
            permission.setId(newId);
            permissionMap.put(permissionId, permission);

            Permission2Entity newP2E = new Permission2Entity(new ObjectId(), newId, new ArrayList<>());
            permission2entityUseCase.save(newP2E, tenantId, currentUser);
        });

        return permissionMap;
    }

    private Optional<SinergiaPermission> createUpdatedPermission(ObjectId permissionId, ObjectId oldContentId, ObjectId newContentId, String tenantId) {
        // FIX: la relazione Permission2Entity può essere ferma a una versione chiusa dell'entità;
        // il permesso va letto dalla versione corrente (vuoto se il permesso è superato).
        return zoonPermissionUseCase.findInCurrentEntityVersion(permissionId, tenantId)
                .map(originalPermission -> updateContentIdInPermission(originalPermission, oldContentId, newContentId));
    }

    private SinergiaPermission updateContentIdInPermission(SinergiaPermission permission, ObjectId oldContentId, ObjectId newContentId) {
        updateContentList(contentComponentsOrNull(permission.getReadableComponent()), oldContentId, newContentId);
        updateContentList(contentComponentsOrNull(permission.getWritableComponent()), oldContentId, newContentId);
        updateContentList(contentComponentsOrNull(permission.getAddableComponent()), oldContentId, newContentId);
        updateContentList(contentComponentsOrNull(permission.getRemovableComponent()), oldContentId, newContentId);

        return permission;
    }

    private void updateContentList(List<Component> contents, ObjectId oldContentId, ObjectId newContentId) {
        if (contents == null) return;

        for (Component content : contents) {
            if (content != null && oldContentId.equals(content.getId())) {
                content.setId(newContentId);
            }
        }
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
