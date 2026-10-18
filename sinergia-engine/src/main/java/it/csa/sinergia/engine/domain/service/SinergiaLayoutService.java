package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaLayoutEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Component2Layout;
import it.csa.sinergia.engine.domain.model.Layout2Entity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class SinergiaLayoutService implements SinergiaLayoutUseCase {

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final Layout2EntityUseCase layout2EntityUseCase;
    private final Component2LayoutUseCase component2LayoutUseCase;
    private final EventHandler eventHandler;

    public SinergiaLayoutService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Layout2EntityUseCase layout2EntityUseCase, Component2LayoutUseCase component2LayoutUseCase, EventHandler eventHandler) {
        this.sinergiaEntityUseCase = sinergiaEntityUseCase;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.layout2EntityUseCase = layout2EntityUseCase;
        this.component2LayoutUseCase = component2LayoutUseCase;
        this.eventHandler = eventHandler;
    }

    @Override
    public List<SinergiaLayout> getAllLayoutsByEntityId(ObjectId entityId, String tenantId) {
        if (entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        entityId = resolveCurrentEntityId(entityId, tenantId);
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);

        return entity.getLayouts();
    }

    @Override
    public SinergiaLayout create(SinergiaLayout layout, ObjectId entityId, String tenantId, String currentUser) {
        entityId = resolveCurrentEntityId(entityId, tenantId);
        validateLayoutForCreation(layout, entityId, tenantId,currentUser); // verifica e inizializza

        createNewLayout2EntityRelation(layout, tenantId, currentUser);

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(entityId, tenantId);
        affectedSinergiaEntityIds.add(entityId);

        ObjectId newEntityId = null;

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(childId, tenantId);

            if (oldEntity.getLayouts().stream().anyMatch(zoonLayout -> zoonLayout.getName().equals(layout.getName()))) {
                throw new BusinessRuleViolationException("SinergiaEntity already has a layout with name " + layout.getName(), RESOURCE_ZOON_JOB_NOT_FOUND_ERROR_CODE);
            }

            oldEntity.getLayouts().add(layout);
            if (childId.equals(oldEntity.getId())) {
                newEntityId = sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser).getId();
            } else {
                sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser);
            }
        }

        if (layout.getAccordions() != null) {
            layout.getAccordions().forEach(zoonAccordion -> {
                if (zoonAccordion.getMobile() != null) {
                    zoonAccordion.getMobile().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getDesktop() != null) {
                    zoonAccordion.getDesktop().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getTablet() != null) {
                    zoonAccordion.getTablet().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getLaptop() != null) {
                    zoonAccordion.getLaptop().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
            });
        }

        SinergiaLayout createdZoonLayout = findByIdAndEntityId(layout.getId(), newEntityId, tenantId);
        createdZoonLayout.setEntityId(newEntityId);
        publishCreateEvent(createdZoonLayout, tenantId, currentUser);

        return createdZoonLayout;

    }

    @Override
    public SinergiaLayout findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaEntity requestedEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        SinergiaLayout requestedLayout = findLayoutById(requestedEntity, id).orElse(null);

        entityId = resolveCurrentEntityId(entityId, tenantId);
        // Ensure the SinergiaEntity exists and actually references this layout
        SinergiaEntity entity = sinergiaEntityUseCase.findById(entityId, tenantId);
        SinergiaLayout currentLayout = findLayoutById(entity, id).orElse(null);
        if (currentLayout == null && requestedLayout != null && requestedLayout.getName() != null) {
            currentLayout = findLayoutByName(entity, requestedLayout.getName()).orElse(null);
        }
        if (currentLayout == null) {
            throw new ResourceNotFoundBusinessException("Layout with ID " + id + " not found for entity ID " + entityId, RESOURCE_NOT_FOUND_ERROR_CODE);
        }

        // Ensure the Layout2Entity relation exists and contains the entityId
        ensureLayout2EntityRelation(currentLayout.getId(), entityId, tenantId, null);

        return currentLayout;
    }

    @Override
    public Optional<SinergiaLayout> findByName(String name, String tenantId) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException(BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        List<SinergiaLayout> all = findAll(tenantId);
        return all.stream()
                .filter(layout -> layout.getName() != null && layout.getName().equals(name))
                .findFirst();
    }

    @Override
    public List<SinergiaLayout> findAll(String tenantId) {
        List<Layout2Entity> allRelations = layout2EntityUseCase.findAll(tenantId);
        return allRelations.stream().map(layout2Entity ->
                findByIdAndEntityId(layout2Entity.getLayoutId(), layout2Entity.getChildrenIds().get(0), tenantId)
        ).toList();
    }



    @Override
    public SinergiaLayout update(SinergiaLayout layout, ObjectId entityId, String tenantId, String currentUser, boolean versioning) {
        entityId = resolveCurrentEntityId(entityId, tenantId);
        layout.setId(resolveCurrentLayoutId(layout, entityId, tenantId));
        validateLayoutForUpdate(layout, entityId, tenantId,currentUser);

        ObjectId oldLayoutId = layout.getId();
        if (versioning) {
            layout.setId(new ObjectId());
        }

        SinergiaEntity currentEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        if (currentEntity.getStatus().equals(SinergiaEntity.SinergiaEntityStatus.DRAFT)) {
            Layout2Entity layout2Entity = layout2EntityUseCase.findByLayoutId(oldLayoutId, tenantId);
            List<ObjectId> childrenIds = layout2Entity.getChildrenIds();
            Layout2Entity l2e = new Layout2Entity(new ObjectId(), layout.getId(), childrenIds);
            layout2EntityUseCase.create(l2e, tenantId, currentUser);
            layout2EntityUseCase.deleteById(layout2Entity.getId(), tenantId, currentUser);
        }
        else {
            Layout2Entity layout2Entity = new Layout2Entity(new ObjectId(), layout.getId(), new ArrayList<>());
            layout2EntityUseCase.create(layout2Entity, tenantId, currentUser);
        }

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(entityId, tenantId);
        affectedSinergiaEntityIds.add(entityId);

        ObjectId newEntityId = null;

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(childId, tenantId);

            // Sostituzione nella stessa posizione: con «usa il primo disponibile» l'ordine
            // della lista decide il layout effettivo e una modifica non deve cambiarlo.
            replaceLayoutInPlace(oldEntity.getLayouts(), oldLayoutId, layout);
            // Il versionamento assegna un nuovo ID al layout: l'associazione lo segue.
            if (oldLayoutId.equals(oldEntity.getDefaultLayoutId())) {
                oldEntity.setDefaultLayoutId(layout.getId());
            }

            if (childId.equals(oldEntity.getId())) {
                newEntityId = sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser).getId();
            } else {
                sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser);
            }
        }

        if (layout.getAccordions() != null) {
            layout.getAccordions().forEach(zoonAccordion -> {
                if (zoonAccordion.getMobile() != null) {
                    zoonAccordion.getMobile().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
                            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
                        }
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getDesktop() != null) {
                    zoonAccordion.getDesktop().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
                            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
                        }
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getTablet() != null) {
                    zoonAccordion.getTablet().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
                            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
                        }
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
                if (zoonAccordion.getLaptop() != null) {
                    zoonAccordion.getLaptop().forEach(zoonAccordionComponent -> {
                        Component2Layout component2Layout = getOrCreateComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId, currentUser);
                        if (component2Layout.getChildrenIds().contains(oldLayoutId)) {
                            component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), oldLayoutId, tenantId, currentUser);
                        }
                        if (!component2Layout.getChildrenIds().contains(layout.getId())) {
                            component2LayoutUseCase.addLayoutToComponent(component2Layout.getId(), layout.getId(), tenantId, currentUser);
                        }
                    });
                }
            });
        }

        publishUpdateEvent(layout, tenantId, currentUser);
        layout.setEntityId(newEntityId);

        return layout;
    }

    @Override
    public ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser) {
        entityId = resolveCurrentEntityId(entityId, tenantId);
        validateLayoutForDeletion(id, entityId, tenantId);

        SinergiaLayout zoonLayoutToDelete = findByIdAndEntityId(id, entityId, tenantId);

        List<ObjectId> affectedSinergiaEntityIds = findAllChildSinergiaEntityIds(entityId, tenantId);
        affectedSinergiaEntityIds.add(entityId);

        ObjectId newEntityId = null;

        for (ObjectId childId : affectedSinergiaEntityIds) {
            SinergiaEntity oldEntity = sinergiaEntityUseCase.findById(childId, tenantId);

            oldEntity.getLayouts().removeIf(layout -> layout.getId().equals(id));
            // Un layout eliminato non resta associato: il Client ricade sul primo disponibile.
            if (id.equals(oldEntity.getDefaultLayoutId())) {
                oldEntity.setDefaultLayoutId(null);
            }
            if (childId.equals(oldEntity.getId())) {
                newEntityId = sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser).getId();
            } else {
                sinergiaEntityUseCase.update(oldEntity, tenantId, currentUser);
            }
        }

        if (zoonLayoutToDelete.getAccordions() != null) {
            zoonLayoutToDelete.getAccordions().forEach(zoonAccordion -> {
                if (zoonAccordion.getMobile() != null) {
                    zoonAccordion.getMobile().forEach(zoonAccordionComponent -> {
                        findComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId)
                                .filter(component2Layout -> component2Layout.getChildrenIds().contains(zoonLayoutToDelete.getId()))
                                .ifPresent(component2Layout -> component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), zoonLayoutToDelete.getId(), tenantId, currentUser));
                    });
                }
                if (zoonAccordion.getDesktop() != null) {
                    zoonAccordion.getDesktop().forEach(zoonAccordionComponent -> {
                        findComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId)
                                .filter(component2Layout -> component2Layout.getChildrenIds().contains(zoonLayoutToDelete.getId()))
                                .ifPresent(component2Layout -> component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), zoonLayoutToDelete.getId(), tenantId, currentUser));
                    });
                }
                if (zoonAccordion.getTablet() != null) {
                    zoonAccordion.getTablet().forEach(zoonAccordionComponent -> {
                        findComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId)
                                .filter(component2Layout -> component2Layout.getChildrenIds().contains(zoonLayoutToDelete.getId()))
                                .ifPresent(component2Layout -> component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), zoonLayoutToDelete.getId(), tenantId, currentUser));
                    });
                }
                if (zoonAccordion.getLaptop() != null) {
                    zoonAccordion.getLaptop().forEach(zoonAccordionComponent -> {
                        findComponent2Layout(zoonAccordionComponent.getComponentId(), tenantId)
                                .filter(component2Layout -> component2Layout.getChildrenIds().contains(zoonLayoutToDelete.getId()))
                                .ifPresent(component2Layout -> component2LayoutUseCase.removeLayoutFromComponent(component2Layout.getId(), zoonLayoutToDelete.getId(), tenantId, currentUser));
                    });
                }
            });
        }

        publishDeletionEvent(zoonLayoutToDelete, tenantId, currentUser);

        return newEntityId;
    }

    private void validateLayoutForCreation(SinergiaLayout layout, ObjectId entityId, String tenantId,String currentUser) {
        if (layout == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        if (layout.getName() == null || layout.getName().isEmpty()) {
            throw new BusinessRuleViolationException("Layout name cannot be null or empty.", BUSINESS_RULE_VIOLATION_NAME_NULL_ERROR_CODE);
        }

        if (layout2EntityUseCase.findAll(tenantId).stream().anyMatch(layout2Entity -> layout2Entity.getLayoutId().equals(layout.getId()))) {
            throw new BusinessRuleViolationException("Layout with ID " + layout.getId() + " already exists.", BUSINESS_RULE_VIOLATION_ID_ALREADY_EXISTS_ERROR_CODE);
        }

        if (sinergiaEntityUseCase.findByLayoutName(layout.getName(), tenantId)!=null){
            throw new BusinessRuleViolationException("Layout with name " + layout.getName() + " already exists.", BUSINESS_RULE_VIOLATION_NAME_ALREADY_EXISTS_ERROR_CODE);
        }

        if (layout.getId() == null) {
            layout.setId(new ObjectId());
        }

        layout.setCreationDate(layout.getCreationDate() != null ? layout.getCreationDate() : Date.from(Instant.now()));
        layout.setCreationUser(layout.getCreationUser() != null ? layout.getCreationUser() : currentUser);
        layout.setModificationDate(layout.getModificationDate() != null ? layout.getModificationDate() : Date.from(Instant.now()));
        layout.setModificationUser(currentUser);

        layout.getAccordions().forEach(zoonAccordion -> {
            if (zoonAccordion.getId() == null) {
                zoonAccordion.setId(new ObjectId());
            }
            zoonAccordion.getMobile().forEach(zoonMobile -> {
                if (zoonMobile.getId() == null) {
                    zoonMobile.setId(new ObjectId());
                }
            });
            zoonAccordion.getDesktop().forEach(zoonDesktop -> {
                if (zoonDesktop.getId() == null) {
                    zoonDesktop.setId(new ObjectId());
                }
            });
            zoonAccordion.getTablet().forEach(zoonTablet -> {
                if (zoonTablet.getId() == null) {
                    zoonTablet.setId(new ObjectId());
                }
            });
            zoonAccordion.getLaptop().forEach(zoonLaptop -> {
                if (zoonLaptop.getId() == null) {
                    zoonLaptop.setId(new ObjectId());
                }
            });
        });
    }

    private void validateLayoutForUpdate(SinergiaLayout layout, ObjectId entityId, String tenantId,String currentUser) {
        if (layout == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        SinergiaLayout existingLayout = findByIdAndEntityId(layout.getId(), entityId, tenantId);
        if (!existingLayout.getName().equals(layout.getName())) {
            throw new BusinessRuleViolationException("Layout name cannot be changed.", BUSINESS_RULE_VIOLATION_NAME_IMMUTABILITY_ERROR_CODE);
        }

        if (layout.getId() == null) {
            layout.setId(new ObjectId());
        }

        layout.setCreationDate(existingLayout.getCreationDate() != null ? existingLayout.getCreationDate() : Date.from(Instant.now()));
        layout.setCreationUser(existingLayout.getCreationUser() != null ? existingLayout.getCreationUser() : currentUser);
        layout.setModificationDate(layout.getModificationDate() != null ? layout.getModificationDate() : Date.from(Instant.now()));
        layout.setModificationUser(layout.getModificationUser() != null ? layout.getModificationUser() : currentUser);


        layout.getAccordions().forEach(zoonAccordion -> {
            if (zoonAccordion.getId() == null) {
                zoonAccordion.setId(new ObjectId());
            }
            zoonAccordion.getMobile().forEach(zoonMobile -> {
                if (zoonMobile.getId() == null) {
                    zoonMobile.setId(new ObjectId());
                }
            });
            zoonAccordion.getDesktop().forEach(zoonDesktop -> {
                if (zoonDesktop.getId() == null) {
                    zoonDesktop.setId(new ObjectId());
                }
            });
            zoonAccordion.getTablet().forEach(zoonTablet -> {
                if (zoonTablet.getId() == null) {
                    zoonTablet.setId(new ObjectId());
                }
            });
            zoonAccordion.getLaptop().forEach(zoonLaptop -> {
                if (zoonLaptop.getId() == null) {
                    zoonLaptop.setId(new ObjectId());
                }
            });
        });
    }

    private void validateLayoutForDeletion(ObjectId id, ObjectId entityId, String tenantId) {
        if (id == null || entityId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findByIdAndEntityId(id, entityId, tenantId);
    }

    private void createNewLayout2EntityRelation(SinergiaLayout zoonLayout, String tenantId, String currentUser) {
        Layout2Entity newRelation = new Layout2Entity(new ObjectId(), zoonLayout.getId(), new ArrayList<>());
        layout2EntityUseCase.create(newRelation, tenantId, currentUser);
    }

    private List<ObjectId> findAllChildSinergiaEntityIds(ObjectId id, String tenantId) {
        return sinergiaEntityHierarchyListUseCase.findByEntityId(id, tenantId).getChildrenIds();
    }

    /**
     * The Admin UI can keep an entity route open while another configuration
     * form versions that same entity. Entity hierarchies intentionally move to
     * the latest version, therefore an operation sent with the old route ID
     * must target the latest version rather than fail with a hierarchy 404.
     */
    private ObjectId resolveCurrentEntityId(ObjectId entityId, String tenantId) {
        SinergiaEntity requestedEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        try {
            sinergiaEntityHierarchyListUseCase.findByEntityId(entityId, tenantId);
            return entityId;
        } catch (ResourceNotFoundBusinessException missingHierarchy) {
            SinergiaEntity currentEntity = sinergiaEntityUseCase.findByNameLastVersion(
                    requestedEntity.getEntityName(),
                    tenantId
            );
            if (!currentEntity.getId().equals(entityId)) {
                return currentEntity.getId();
            }
            throw missingHierarchy;
        }
    }

    /**
     * Layouts are versioned with their entity. If a still-open Admin UI route
     * submits an older layout ID, use the layout with the same unique name on
     * the current entity version.
     */
    private ObjectId resolveCurrentLayoutId(SinergiaLayout requestedLayout, ObjectId entityId, String tenantId) {
        if (requestedLayout.getId() == null) {
            return null;
        }

        SinergiaEntity currentEntity = sinergiaEntityUseCase.findById(entityId, tenantId);
        if (currentEntity.getLayouts() == null
                || currentEntity.getLayouts().stream().anyMatch(layout -> requestedLayout.getId().equals(layout.getId()))
                || requestedLayout.getName() == null) {
            return requestedLayout.getId();
        }

        return currentEntity.getLayouts().stream()
                .filter(layout -> requestedLayout.getName().equals(layout.getName()))
                .map(SinergiaLayout::getId)
                .findFirst()
                .orElse(requestedLayout.getId());
    }

    private Optional<SinergiaLayout> findLayoutById(SinergiaEntity entity, ObjectId layoutId) {
        if (entity.getLayouts() == null) {
            return Optional.empty();
        }
        return entity.getLayouts().stream()
                .filter(layout -> layoutId.equals(layout.getId()))
                .findFirst();
    }

    private Optional<SinergiaLayout> findLayoutByName(SinergiaEntity entity, String layoutName) {
        if (entity.getLayouts() == null) {
            return Optional.empty();
        }
        return entity.getLayouts().stream()
                .filter(layout -> layoutName.equals(layout.getName()))
                .findFirst();
    }

    private void publishCreateEvent(SinergiaLayout createdZoonLayout, String tenantId, String currentUser) {
        eventHandler.publishAndPersist(new RegisterSinergiaLayoutEvent(this, createdZoonLayout, "/createZoonLayout", "SinergiaLayoutCreated", tenantId, currentUser));
    }

    private void publishUpdateEvent(SinergiaLayout updatedZoonLayout, String tenantId, String currentUser) {
        eventHandler.publishAndPersist(new RegisterSinergiaLayoutEvent(this, updatedZoonLayout, "/updateZoonLayout", "SinergiaLayoutUpdated", tenantId, currentUser));
    }

    private void publishDeletionEvent(SinergiaLayout deletedZoonLayout, String tenantId, String currentUser) {
        eventHandler.publishAndPersist(new RegisterSinergiaLayoutEvent(this, deletedZoonLayout, "/deleteZoonLayout", "SinergiaLayoutDeleted", tenantId, currentUser));
    }

    /**
     * Relazione componente→layout, se esiste. I contenuti collocati nelle sezioni possono non
     * averla (nascono senza e non la ereditano al versionamento): in cancellazione non c'è nulla
     * da scollegare, e fallire dopo aver già versionato l'entità lascerebbe l'Admin su un id ritirato.
     */
    private Optional<Component2Layout> findComponent2Layout(ObjectId componentId, String tenantId) {
        try {
            return Optional.of(component2LayoutUseCase.findByComponentId(componentId, tenantId));
        } catch (ResourceNotFoundBusinessException ex) {
            return Optional.empty();
        }
    }

    /**
     * Relazione componente→layout, creata se manca. Vale per ogni dispositivo: un contenuto
     * collocato nella sezione non ha la relazione finché non viene salvato il primo layout.
     */
    private Component2Layout getOrCreateComponent2Layout(ObjectId componentId, String tenantId, String currentUser) {
        try {
            return component2LayoutUseCase.findByComponentId(componentId, tenantId);
        } catch (ResourceNotFoundBusinessException ex) {
            Component2Layout newRelation = new Component2Layout(new ObjectId(), componentId, new ArrayList<>());
            return component2LayoutUseCase.save(newRelation, tenantId, currentUser);
        }
    }

    private void ensureLayout2EntityRelation(ObjectId layoutId, ObjectId entityId, String tenantId, String currentUser) {
        String user = (currentUser == null || currentUser.isBlank()) ? "system" : currentUser;
        try {
            Layout2Entity relation = layout2EntityUseCase.findByLayoutId(layoutId, tenantId);
            if (relation.getChildrenIds() == null) {
                relation.setChildrenIds(new ArrayList<>());
            }
            if (!relation.getChildrenIds().contains(entityId)) {
                layout2EntityUseCase.addChildToLayout(relation.getId(), entityId, tenantId, user);
            }
        } catch (ResourceNotFoundBusinessException ex) {
            Layout2Entity newRelation = new Layout2Entity(new ObjectId(), layoutId, new ArrayList<>());
            newRelation.getChildrenIds().add(entityId);
            layout2EntityUseCase.create(newRelation, tenantId, user);
        }
    }

    /** Sostituisce il layout versionato mantenendone la posizione nella lista dell'entità. */
    static void replaceLayoutInPlace(List<SinergiaLayout> layouts, ObjectId oldLayoutId, SinergiaLayout replacement) {
        if (layouts == null) return;
        for (int i = 0; i < layouts.size(); i++) {
            SinergiaLayout current = layouts.get(i);
            if (current != null && oldLayoutId.equals(current.getId())) {
                layouts.set(i, replacement);
                return;
            }
        }
    }
}
