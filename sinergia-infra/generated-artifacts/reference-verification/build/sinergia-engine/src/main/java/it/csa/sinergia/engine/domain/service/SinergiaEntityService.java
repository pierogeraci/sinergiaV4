package it.csa.sinergia.engine.domain.service;

import io.micrometer.common.util.StringUtils;
import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.mapper.SinergiaEntityToResponseMapper;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.domain.utils.EntityOpenProperty;
import it.csa.sinergia.engine.domain.utils.EntityTableColumnOrder;
import it.csa.sinergia.engine.domain.utils.IncrementalEntityInheritance;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaPageableMapper;
import it.csa.sinergia.engine.infrastructure.mapper.SinergiaEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import it.csa.sinergia.engine.domain.model.PolicyIdentity;
import it.csa.sinergia.engine.domain.utils.PolicyReferences;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.model.SinergiaEntity.SinergiaEntityStatus.areNotValidStatusValues;

@Slf4j
public class SinergiaEntityService implements SinergiaEntityUseCase{

    /** Formato ammesso per il nome tecnico dell'entità (vedi {@link #validateEntityName}). */
    static final java.util.regex.Pattern ENTITY_NAME_PATTERN = java.util.regex.Pattern.compile("^[A-Za-z][A-Za-z0-9_]*$");

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort;
    private final SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase;
    private final SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    private final Property2EntityUseCase property2EntityUseCase;
    private final Job2EntityUseCase job2EntityUseCase;
    private final Action2EntityUseCase action2EntityUseCase;
    private final Permission2EntityUseCase permission2EntityUseCase;
    private final Content2EntityUseCase content2EntityUseCase;
    private final Job2ApplicationRoleUseCase job2ApplicationRoleUseCase;
    private final Workflow2EntityUseCase workflow2EntityUseCase;
    private final Policy2EntityUseCase policy2EntityUseCase;
    private final Layout2EntityUseCase layout2EntityUseCase;
    //    TODO: Considerare di spostare la costante in una classe di configurazione o a db
    private static final String COLLECTION_NAME = "SinergiaEntityModel";

    @Autowired
    private SearchCriteriaMapper searchCriteria2QueryMapper;
    @Autowired
    private SearchCriteriaPageableMapper searchCriteriaPageableMapper;
    @Autowired
    private SinergiaEntityDocumentMapper sinergiaEntityDocumentMapper;
    @Autowired
    private SinergiaEntityToResponseMapper sinergiaEntityToResponseMapper;
    /** Assente nei test unitari: senza tracker la cache delle info di gerarchia è disattivata. */
    @Autowired(required = false)
    private it.csa.sinergia.engine.infrastructure.config.mongodb.CollectionWriteTracker collectionWriteTracker;

    /**
     * Scadenza di sicurezza della cache delle info di gerarchia: copre le scritture che non passano
     * dal MongoTemplate di questo processo (script di import, altre istanze).
     */
    static final long HIERARCHY_INFO_TTL_NANOS = java.util.concurrent.TimeUnit.SECONDS.toNanos(10);

    private record HierarchyInfoSnapshot(long generation, long loadedAtNanos, List<EntityHierarchyInfo> entities) {
    }

    private final Map<String, HierarchyInfoSnapshot> hierarchyInfoCache = new java.util.concurrent.ConcurrentHashMap<>();

    public SinergiaEntityService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, Property2EntityUseCase property2EntityUseCase, Job2EntityUseCase job2EntityUseCase, Action2EntityUseCase action2EntityUseCase, Permission2EntityUseCase permission2EntityUseCase, Content2EntityUseCase content2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Policy2EntityUseCase policy2EntityUseCase, Layout2EntityUseCase layout2EntityUseCase) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.sinergiaEntityHierarchyListUseCase = sinergiaEntityHierarchyListUseCase;
        this.zoonApplicationRoleUseCase = zoonApplicationRoleUseCase;
        this.property2EntityUseCase = property2EntityUseCase;
        this.job2EntityUseCase = job2EntityUseCase;
        this.action2EntityUseCase = action2EntityUseCase;
        this.permission2EntityUseCase = permission2EntityUseCase;
        this.content2EntityUseCase = content2EntityUseCase;
        this.job2ApplicationRoleUseCase = job2ApplicationRoleUseCase;
        this.workflow2EntityUseCase = workflow2EntityUseCase;
        this.policy2EntityUseCase = policy2EntityUseCase;
        this.layout2EntityUseCase = layout2EntityUseCase;
    }

    /**
     * Crea una nuova SinergiaEntity applicando le validazioni e i vincoli del dominio.
     *
     * Flusso principale:
     * - valida input e unicità del nome all'interno del tenant;
     * - imposta id e template ereditando dal parent se presente;
     * - inizializza gerarchie e relazioni (properties, jobs, actions, ecc.);
     * - persiste il documento Mongo e pubblica l'evento di creazione.
     *
     * @param sinergiaEntity    entità di dominio da creare
     * @param tenantId      identificativo del tenant
     * @param currentUser   utente che effettua l'operazione
     * @return              entità creata (ultima versione)
     * @throws BusinessRuleViolationException se violazioni di regole di business (es. workflow non valido)
     * @throws TechnicalException             se il salvataggio fallisce
     */
    @Override
    public SinergiaEntity create(SinergiaEntity sinergiaEntity, String tenantId, String currentUser) {
        validateSinergiaEntityForCreation(sinergiaEntity);
        sinergiaEntity.setFoldersColumnConfig(
                FoldersColumnConfig.resolve(sinergiaEntity.getFoldersColumnConfig(), null));
        validateEntityName(sinergiaEntity.getEntityName(), null);
        // null = non indicato (si eredita dal tipo base), "" = nessun campo per Apri.
        boolean openPropertyRequested = sinergiaEntity.getOpenPropertyName() != null;
        boolean columnOrderRequested = sinergiaEntity.getTableColumnOrder() != null;
        normalizeOpenPropertyName(sinergiaEntity);

        checkEntityNameUniqueness(sinergiaEntity.getEntityName(), tenantId);
        // Prima di ogni scrittura: con un tipo base le proprietà saranno quelle ereditate.
        if (sinergiaEntity.getParentId() != null) {
            SinergiaEntity base = findById(sinergiaEntity.getParentId(), tenantId);
            if (!openPropertyRequested) {
                inheritOpenProperty(sinergiaEntity, base);
            }
            if (!columnOrderRequested && base.getTableColumnOrder() != null) {
                // Copiato alla creazione, poi ordine locale del derivato (non segue la base).
                sinergiaEntity.setTableColumnOrder(new ArrayList<>(base.getTableColumnOrder()));
            }
            EntityOpenProperty.validate(sinergiaEntity.getOpenPropertyName(), base.getProperties(),
                    sinergiaEntity.getEntityName());
        } else {
            EntityOpenProperty.validate(sinergiaEntity.getOpenPropertyName(), sinergiaEntity.getProperties(),
                    sinergiaEntity.getEntityName());
        }

        sinergiaEntity.setId(Optional.ofNullable(sinergiaEntity.getId()).orElse(new ObjectId()));
        PolicyReferences.normalize(sinergiaEntity);

        if (sinergiaEntity.getStatus().equals(SinergiaEntity.SinergiaEntityStatus.PUBLISHED)) {
            checkWorkflowValidity(sinergiaEntity);
        }

        if (sinergiaEntity.getParentId() != null) {
            inheritParentAttributes(sinergiaEntity, tenantId, currentUser);
        } else if (sinergiaEntity.getTemplateHtml() == null) {
            sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        }
        // Dopo l'eventuale eredità dei layout: nessun riferimento persistito da conservare.
        validateDefaultLayout(sinergiaEntity, null);
        normalizeTableColumnOrder(sinergiaEntity);

        // FIX (Piero Geraci): bindEntityRelations può fallire (es. riferimenti a workflow/property
        // inesistenti); eseguirlo PRIMA di initializeHierarchy evita di lasciare in Mongo un
        // record SinergiaEntityHierarchy orfano che poi rompe getContents con RESOURCE_ZOON_ENTITY_NOT_FOUND.
        bindEntityRelations(sinergiaEntity, tenantId, currentUser);
        initializeHierarchy(sinergiaEntity.getId(), tenantId, currentUser);

        SinergiaEntityDocument document = buildSinergiaEntityDocument(sinergiaEntity, currentUser);
        SinergiaEntityDocument result = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);

        if (result == null || result.getId() == null) {
            throw new TechnicalException("Failed to create SinergiaEntity", FAILED_CREATE_ZOON_ENTITY_ERROR_CODE, new Exception("InsertOneResult is null"));
        }

        SinergiaEntity createdSinergiaEntity = findById(result.getId(), tenantId);
        publishEvent(createdSinergiaEntity, "/createSinergiaEntity", "SinergiaEntityCreated", tenantId, currentUser);

        return createdSinergiaEntity;
    }

    /**
     * Aggiorna una SinergiaEntity. Se lo stato è DRAFT esegue un semplice aggiornamento in-place;
     * altrimenti crea una nuova versione e aggiorna gerarchie e associazioni correlate.
     *
     * @param sinergiaEntity  entità da aggiornare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che effettua l'operazione
     * @return            entità aggiornata (ultima versione)
     * @throws ResourceNotFoundBusinessException se l'entità non esiste
     * @throws BusinessRuleViolationException    se la transizione di stato non è valida
     */
    @Override
    public SinergiaEntity update(SinergiaEntity sinergiaEntity, String tenantId, String currentUser) {
        preservePersistedClientCatalogFlag(sinergiaEntity, tenantId);
        sinergiaEntity.setFoldersColumnConfig(
                FoldersColumnConfig.resolve(sinergiaEntity.getFoldersColumnConfig(), null));
        if (sinergiaEntity.getStatus() == SinergiaEntity.SinergiaEntityStatus.DRAFT) {
            return simpleUpdate(sinergiaEntity, tenantId, currentUser);
        }

        normalizeOpenPropertyName(sinergiaEntity);
        validateEntityForUpdate(sinergiaEntity, tenantId);
        SinergiaEntity persistedEntity = findById(sinergiaEntity.getId(), tenantId);
        validateEntityName(sinergiaEntity.getEntityName(), persistedEntity.getEntityName());
        PolicyReferences.preserveKeys(sinergiaEntity.getPolicies(), persistedEntity.getPolicies());
        PolicyReferences.normalize(sinergiaEntity);
        List<SinergiaEntity> newAncestors = alignChangedBase(sinergiaEntity, persistedEntity, tenantId);
        validateDefaultLayout(sinergiaEntity, persistedEntity.getDefaultLayoutId());
        EntityOpenProperty.validate(sinergiaEntity.getOpenPropertyName(), sinergiaEntity.getProperties(),
                sinergiaEntity.getEntityName());
        normalizeTableColumnOrder(sinergiaEntity);

        SinergiaEntityDocument newDocument = prepareNewVersionDocument(sinergiaEntity, tenantId, currentUser);
        SinergiaEntityDocument oldDocument = mongoDbOutputPort.findById(sinergiaEntity.getId(), tenantId,
                COLLECTION_NAME, SinergiaEntityDocument.class).orElseThrow(() ->
                new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + sinergiaEntity.getId(),
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
        oldDocument.setLatestVersion(false);
        oldDocument.setEndDate(Date.from(Instant.now()));
        oldDocument.setModificationUser(currentUser);
        oldDocument.setModificationDate(Date.from(Instant.now()));

        updateEntityHierarchy(sinergiaEntity, newDocument.getId(), tenantId, currentUser);
        updateAssociations(sinergiaEntity, newDocument.getId(), tenantId, currentUser);
        updateSubAssociations(newDocument, sinergiaEntity.getId(), newDocument.getId());

        mongoDbOutputPort.update(oldDocument, tenantId, COLLECTION_NAME);
        SinergiaEntityDocument saved = mongoDbOutputPort.save(newDocument, tenantId, COLLECTION_NAME);

        SinergiaEntity updatedSinergiaEntity = findById(saved.getId(), tenantId);
        reconcileBaseHierarchy(updatedSinergiaEntity, newAncestors, tenantId, currentUser);
        publishEvent(updatedSinergiaEntity, "/updatedSinergiaEntity", "SinergiaEntityUpdated", tenantId, currentUser);

        return updatedSinergiaEntity;
    }

    /**
     * Aggiornamento semplice in-place della SinergiaEntity per lo stato DRAFT.
     * Non crea una nuova versione; conserva dati di creazione, aggiorna metadata di modifica
     * e riallinea le associazioni col nuovo contenuto.
     *
     * @param sinergiaEntity  entità da aggiornare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che effettua l'operazione
     * @return            entità aggiornata
     * @throws ResourceNotFoundBusinessException se l'entità non esiste
     * @throws IllegalArgumentException          se l'id è nullo
     */
    @Override
    public SinergiaEntity simpleUpdate(SinergiaEntity sinergiaEntity, String tenantId, String currentUser) {
        if (sinergiaEntity == null || sinergiaEntity.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<SinergiaEntityDocument> existingDocument = mongoDbOutputPort.findById(sinergiaEntity.getId(), tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (existingDocument.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + sinergiaEntity.getId(), RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        validateEntityName(sinergiaEntity.getEntityName(), existingDocument.get().getEntityName());
        PolicyReferences.preserveKeys(sinergiaEntity.getPolicies(),
                sinergiaEntityDocumentMapper.outputObj2DomainObj(existingDocument.get()).getPolicies());
        PolicyReferences.normalize(sinergiaEntity);
        if (sinergiaEntity.getShowInClientCatalog() == null) {
            sinergiaEntity.setShowInClientCatalog(existingDocument.get().getShowInClientCatalog());
        }
        if (sinergiaEntity.getShowAuditColumns() == null) {
            sinergiaEntity.setShowAuditColumns(existingDocument.get().getShowAuditColumns());
        }
        sinergiaEntity.setFoldersColumnConfig(FoldersColumnConfig.resolve(
                sinergiaEntity.getFoldersColumnConfig(), existingDocument.get().getFoldersColumnConfig()));
        if (sinergiaEntity.getOpenPropertyName() == null) {
            sinergiaEntity.setOpenPropertyName(existingDocument.get().getOpenPropertyName());
        }
        if (sinergiaEntity.getTableColumnOrder() == null) {
            sinergiaEntity.setTableColumnOrder(existingDocument.get().getTableColumnOrder());
        }
        normalizeOpenPropertyName(sinergiaEntity);
        List<SinergiaEntity> newAncestors = alignChangedBase(sinergiaEntity,
                sinergiaEntityDocumentMapper.outputObj2DomainObj(existingDocument.get()), tenantId);
        validateDefaultLayout(sinergiaEntity, existingDocument.get().getDefaultLayoutId());
        EntityOpenProperty.validate(sinergiaEntity.getOpenPropertyName(), sinergiaEntity.getProperties(),
                sinergiaEntity.getEntityName());
        normalizeTableColumnOrder(sinergiaEntity);

        SinergiaEntityDocument document = sinergiaEntityDocumentMapper.domainObj2OutputObject(sinergiaEntity);

        if (sinergiaEntity.getParentId() != null && sinergiaEntity.getTemplateHtml() == null) {
            SinergiaEntity sinergiaEntityParent = findById(sinergiaEntity.getParentId(), tenantId);
            sinergiaEntity.setTemplateHtml(sinergiaEntityParent.getTemplateHtml());
        } else if (sinergiaEntity.getTemplateHtml() == null) {
            sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        }
        document.setTemplateHtml(sinergiaEntity.getTemplateHtml().name());
        document.setCreationDate(existingDocument.get().getCreationDate());
        document.setCreationUser(existingDocument.get().getCreationUser());
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));
        document.setLatestVersion(true);

        updateAssociations(sinergiaEntity, document.getId(), tenantId, currentUser);

        SinergiaEntityDocument saved = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);
        SinergiaEntity updatedSinergiaEntity = findById(saved.getId(), tenantId);
        reconcileBaseHierarchy(updatedSinergiaEntity, newAncestors, tenantId, currentUser);

//            TODO: Controllare type e sourceUri se passarli come parametri
        eventOutputPort.publishAndPersist(new RegisterSinergiaEntityEvent(this, updatedSinergiaEntity, "/updatedSinergiaEntity", "SinergiaEntityUpdated", tenantId, currentUser));

        return updatedSinergiaEntity;
    }

    /**
     * Il layout associato deve essere uno dei layout dell'entità salvata. Un ID nuovo
     * estraneo viene rifiutato; un riferimento già persistito e ormai pendente (dato
     * storico, layout rimosso) viene svuotato: il Client usa allora il primo layout.
     */
    static void validateDefaultLayout(SinergiaEntity entity, ObjectId persistedDefaultLayoutId) {
        ObjectId defaultLayoutId = entity.getDefaultLayoutId();
        if (defaultLayoutId == null) return;
        boolean owned = entity.getLayouts() != null && entity.getLayouts().stream()
                .anyMatch(layout -> layout != null && defaultLayoutId.equals(layout.getId()));
        if (owned) return;
        if (defaultLayoutId.equals(persistedDefaultLayoutId)) {
            log.warn("Layout associato {} non più presente nell'entità {}: riferimento svuotato.",
                    defaultLayoutId, entity.getEntityName());
            entity.setDefaultLayoutId(null);
            return;
        }
        throw new BusinessRuleViolationException("Il layout " + defaultLayoutId
                + " non appartiene all'entità " + entity.getEntityName(),
                BUSINESS_RULE_VIOLATION_INVALID_DEFAULT_LAYOUT_ERROR_CODE);
    }

    /** Validate and build the whole plan before any relationship/document is written. */
    private List<SinergiaEntity> alignChangedBase(SinergiaEntity incoming, SinergiaEntity persisted, String tenantId) {
        if (Objects.equals(incoming.getParentId(), persisted.getParentId())) return null;
        List<SinergiaEntity> ancestors = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        visited.add(persisted.getEntityName());
        ObjectId parentId = incoming.getParentId();
        while (parentId != null) {
            SinergiaEntity referenced = findById(parentId, tenantId);
            SinergiaEntity current = findByNameLastVersionAnyStatus(referenced.getEntityName(), tenantId);
            if (!visited.add(current.getEntityName())) {
                throw new BusinessRuleViolationException("Il tipo base crea un ciclo di eredità: "
                        + current.getEntityName(), ENTITY_INHERITANCE_CONFLICT_ERROR_CODE);
            }
            ancestors.add(current);
            parentId = current.getParentId();
        }
        SinergiaEntity base = ancestors.isEmpty() ? null : ancestors.get(0);
        IncrementalEntityInheritance.align(incoming, persisted, base);
        // Omitted configuration is not permission/layout inheritance from the new base.
        incoming.setPermissions(retainConfiguration(incoming.getPermissions(), persisted.getPermissions(), SinergiaPermission::getId));
        incoming.setLayouts(retainConfiguration(incoming.getLayouts(), persisted.getLayouts(), SinergiaLayout::getId));
        incoming.setPolicies(retainConfiguration(incoming.getPolicies(), persisted.getPolicies(), SinergiaPolicy::getId));
        if (incoming.getTemplateHtml() == null) incoming.setTemplateHtml(persisted.getTemplateHtml());
        // defaultLayoutId non viene ripristinato: null è la scelta esplicita «Nessuno»,
        // come nell'aggiornamento senza cambio di base.
        incoming.setParentId(base == null ? null : base.getId());
        return ancestors;
    }

    private <T> ArrayList<T> retainConfiguration(List<T> incoming, List<T> persisted,
                                                java.util.function.Function<T, ObjectId> id) {
        if (incoming == null && persisted == null) return null;
        Map<ObjectId, T> result = new LinkedHashMap<>();
        if (incoming != null) incoming.forEach(value -> result.put(id.apply(value), value));
        if (persisted != null) persisted.forEach(value -> result.putIfAbsent(id.apply(value), value));
        return new ArrayList<>(result.values());
    }

    /** Transfer the entire descendant subtree, including inherited ancestor memberships. */
    private void reconcileBaseHierarchy(SinergiaEntity entity, List<SinergiaEntity> ancestors,
                                        String tenantId, String user) {
        if (ancestors == null) return;
        Set<ObjectId> subtree = new LinkedHashSet<>();
        subtree.add(entity.getId());
        List<ObjectId> children = resolveHierarchy(entity, tenantId, user).getChildrenIds();
        if (children != null) subtree.addAll(children);
        Set<ObjectId> desired = new HashSet<>();
        for (SinergiaEntity ancestor : ancestors) {
            desired.add(resolveHierarchy(ancestor, tenantId, user).getId());
        }
        for (SinergiaEntityHierarchyList relation : sinergiaEntityHierarchyListUseCase.findByChildId(entity.getId(), tenantId)) {
            if (!desired.contains(relation.getId())) {
                for (ObjectId descendant : subtree) {
                    if (relation.getChildrenIds().contains(descendant)) {
                        sinergiaEntityHierarchyListUseCase.removeChild(relation.getId(), descendant, tenantId, user);
                    }
                }
            }
        }
        for (SinergiaEntity ancestor : ancestors) {
            SinergiaEntityHierarchyList relation = resolveHierarchy(ancestor, tenantId, user);
            for (ObjectId descendant : subtree) {
                if (!relation.getChildrenIds().contains(descendant)) {
                    sinergiaEntityHierarchyListUseCase.addChild(relation.getId(), descendant, tenantId, user);
                }
            }
        }
    }

    /**
     * Conserva il flag di catalogo già salvato quando la richiesta di aggiornamento non lo invia.
     * Un chiamante che non conosce il campo (script di seed, client non aggiornato) non deve
     * riportare l'entità nel catalogo: "non specificato" significa "lascia com'era".
     * @param sinergiaEntity entità in aggiornamento
     * @param tenantId   tenant di riferimento
     */
    private void preservePersistedClientCatalogFlag(SinergiaEntity sinergiaEntity, String tenantId) {
        if (sinergiaEntity == null || sinergiaEntity.getId() == null
                || (sinergiaEntity.getShowInClientCatalog() != null
                && sinergiaEntity.getShowAuditColumns() != null
                && sinergiaEntity.getFoldersColumnConfig() != null
                && sinergiaEntity.getFoldersColumnConfig().visible() != null
                && sinergiaEntity.getFoldersColumnConfig().hidden() != null
                && sinergiaEntity.getOpenPropertyName() != null
                && sinergiaEntity.getTableColumnOrder() != null)) {
            return;
        }
        mongoDbOutputPort.findById(sinergiaEntity.getId(), tenantId, COLLECTION_NAME, SinergiaEntityDocument.class)
                .ifPresent(existing -> {
                    sinergiaEntity.setFoldersColumnConfig(FoldersColumnConfig.resolve(
                            sinergiaEntity.getFoldersColumnConfig(), existing.getFoldersColumnConfig()));
                    if (sinergiaEntity.getShowInClientCatalog() == null) {
                        sinergiaEntity.setShowInClientCatalog(existing.getShowInClientCatalog());
                    }
                    if (sinergiaEntity.getShowAuditColumns() == null) {
                        sinergiaEntity.setShowAuditColumns(existing.getShowAuditColumns());
                    }
                    if (sinergiaEntity.getOpenPropertyName() == null) {
                        sinergiaEntity.setOpenPropertyName(existing.getOpenPropertyName());
                    }
                    if (sinergiaEntity.getTableColumnOrder() == null) {
                        sinergiaEntity.setTableColumnOrder(existing.getTableColumnOrder());
                    }
                });
    }

    /**
     * Alla creazione con tipo base la scelta viene copiata, come layout e permessi: da quel momento
     * è configurazione locale del derivato e non segue le modifiche successive della base. Una
     * scelta della base non più valida non viene copiata, così da non bloccare la creazione.
     */
    private void inheritOpenProperty(SinergiaEntity entity, SinergiaEntity base) {
        String inherited = base.getOpenPropertyName();
        if (inherited == null || inherited.isBlank()) return;
        boolean valid = EntityOpenProperty.findTopLevel(base.getProperties(), inherited)
                .map(EntityOpenProperty::isEligible).orElse(false);
        if (valid) {
            entity.setOpenPropertyName(inherited);
        } else {
            log.warn("Campo per Apri '{}' del tipo base {} non valido: l'entità {} viene creata senza scelta.",
                    inherited, base.getEntityName(), entity.getEntityName());
        }
    }

    /**
     * Normalizza l'ordine delle colonne sulle proprietà che saranno persistite e sul campo per
     * Apri definitivo. Va chiamato dopo l'eventuale eredità o allineamento del tipo base.
     */
    private void normalizeTableColumnOrder(SinergiaEntity entity) {
        entity.setTableColumnOrder(EntityTableColumnOrder.normalize(entity.getTableColumnOrder(),
                entity.getProperties(), entity.getOpenPropertyName()));
    }

    private void normalizeOpenPropertyName(SinergiaEntity entity) {
        // Una stringa vuota è una rimozione esplicita; i nomi non vuoti sono validati
        // da EntityOpenProperty sulle proprietà che saranno persistite.
        if (entity.getOpenPropertyName() != null && entity.getOpenPropertyName().isBlank()) {
            entity.setOpenPropertyName(null);
        }
    }

    /**
     * Recupera una SinergiaEntity per id nel contesto del tenant.
     * @param id       identificativo dell'entità
     * @param tenantId tenant di riferimento
     * @return entità di dominio trovata
     * @throws ResourceNotFoundBusinessException se non esiste un'entità con l'id indicato
     * @throws IllegalArgumentException          se l'id è nullo
     */
    @Override
    public SinergiaEntity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null");
        }
        Optional<SinergiaEntityDocument> document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + id, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return sinergiaEntityDocumentMapper.outputObj2DomainObj(document.get());
    }

    /**
     * Trova l'entità associata a un layout dal suo nome nel contesto del tenant.
     * Considera solo le versioni correnti (latestVersion=true).
     * @param layoutName nome del layout
     * @param tenantId   tenant di riferimento
     * @return entità associata al layout indicato
     * @throws ResourceNotFoundBusinessException se nessuna entità è associata a quel layout
     * @throws IllegalArgumentException          se layoutName è nullo
     */
    public SinergiaEntity findByLayoutName(String layoutName, String tenantId) {
        if (layoutName == null) {
            throw new IllegalArgumentException("layoutName cannot be null");
        }
        List<SinergiaEntityDocument> documents = mongoDbOutputPort.findByChild("layouts.name",layoutName,tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        // Solo le versioni correnti: le versioni storiche conservano layout eliminati, il cui nome è riutilizzabile.
        return documents.stream()
                .filter(SinergiaEntityDocument::isLatestVersion)
                .findFirst()
                .map(sinergiaEntityDocumentMapper::outputObj2DomainObj)
                .orElse(null);
    }

    /**
     * Trova l'entità per id e nome policy associata all'entità stessa.
     * @param entityId   id dell'entità
     * @param policyName nome della policy
     * @param tenantId   tenant di riferimento
     * @return entità se trovata, altrimenti null
     * @throws IllegalArgumentException se policyName è nullo
     */
    public SinergiaEntity findByPolicyNameAndEntity(String entityId,String policyName, String tenantId) {
        if (policyName == null) {
            throw new IllegalArgumentException("policyName cannot be null");
        }


        Optional<SinergiaEntityDocument> documents = mongoDbOutputPort.findDocumentByMultiFieldEqualsTo("policies.name",policyName,"_id",entityId,tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (documents.isEmpty()) {
            return null;
        }
        return sinergiaEntityDocumentMapper.outputObj2DomainObj(documents.get());
    }


    /**
     * Recupera una SinergiaEntity non cancellata logicamente per id.
     * @param id       identificativo dell'entità
     * @param tenantId tenant di riferimento
     * @return entità trovata
     * @throws ResourceNotFoundBusinessException se non trovata
     * @throws IllegalArgumentException          se id è nullo
     */
    public SinergiaEntity findByIdNotDeleted(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null");
        }
        Optional<SinergiaEntityDocument> document = mongoDbOutputPort.findByIdNotDeleted(id, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + id, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return sinergiaEntityDocumentMapper.outputObj2DomainObj(document.get());
    }

    /**
     * Esegue la cancellazione logica di una SinergiaEntity e la rimozione di tutte le sue relazioni.
     * Esegue anche la cancellazione ricorsiva dei figli nella gerarchia.
     *
     * @param id          id dell'entità da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che effettua l'operazione
     * @throws ResourceNotFoundBusinessException se l'entità non esiste
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        validateSinergiaEntityExists(id, tenantId);

        deleteAllChildrenRecursively(id, tenantId, currentUser);
        removeEntityFromHierarchy(id, tenantId, currentUser);

        SinergiaEntity entity = findById(id, tenantId);

        removeEntityFromProperties(entity, tenantId, currentUser);
        removeEntityFromJobs(entity, tenantId, currentUser);
        removeEntityFromActions(entity, tenantId, currentUser);
        removeEntityFromPermissions(entity, tenantId, currentUser);
        removeEntityFromContents(entity, tenantId, currentUser);
        removeEntityFromWorkflows(entity, tenantId, currentUser);
        removeEntityFromPolicies(entity, tenantId, currentUser);

        mongoDbOutputPort.logicalDelete(id, tenantId, COLLECTION_NAME, currentUser);
        publishEvent(entity, "/deletedSinergiaEntity", "SinergiaEntityDeleted", tenantId, currentUser);
    }


    /**
     * Restituisce una SinergiaEntity per nome e versione specifica.
     * @param name      nome logico dell'entità
     * @param version   versione richiesta
     * @param tenantId  tenant di riferimento
     * @return entità corrispondente
     * @throws ResourceNotFoundBusinessException se il nome non esiste nel tenant
     */
    @Override
    public SinergiaEntity findByNameAndVersion(String name, int version, String tenantId) {
        List<SinergiaEntityDocument> sinergiaEntityDocumentList = getSinergiaEntityDocumentList(name, tenantId);
        SinergiaEntityDocument sinergiaEntityDocument = sinergiaEntityDocumentList.stream().filter(Objects::nonNull).filter(doc -> doc.getVersion() == version).findFirst().orElseThrow();
        return sinergiaEntityDocumentMapper.outputObj2DomainObj(sinergiaEntityDocument);
    }

    /**
     * Restituisce l'elenco dei documenti Mongo per un nome di entità nel tenant.
     * Utilizzato come base per le ricerche per versione/ultima versione.
     * @param name     nome logico dell'entità
     * @param tenantId tenant di riferimento
     * @return lista dei documenti corrispondenti
     * @throws ResourceNotFoundBusinessException se nessun documento è presente per il nome indicato
     */
    private List<SinergiaEntityDocument> getSinergiaEntityDocumentList(String name, String tenantId) {
        List<SinergiaEntityDocument> entityName = mongoDbOutputPort.findDocumentListByFieldEqualsTo("entityName", name, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (entityName.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with name: " + name, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return entityName;
    }

    /**
     * Restituisce l'ultima versione PUBLISHED di una SinergiaEntity dato il suo nome.
     * @param name     nome logico dell'entità
     * @param tenantId tenant di riferimento
     * @return ultima versione pubblicata dell'entità
     * @throws ResourceNotFoundBusinessException se l'entità non esiste o l'ultima versione è in DRAFT
     */
    /** Esiti positivi dello storico: immutabili, quindi conservati (con un tetto di dimensione). */
    private final Map<String, PolicyIdentity> historicalPolicyIdentities = new java.util.concurrent.ConcurrentHashMap<>();
    /** Esiti negativi: conservati per poco, per non ripetere la query a ogni item della stessa lista. */
    private final Map<String, Long> historicalPolicyMisses = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int HISTORICAL_POLICY_CACHE_MAX = 10_000;
    private static final long HISTORICAL_POLICY_MISS_TTL_MS = 60_000L;

    /**
     * Cerca l'id di policy nelle versioni, anche chiuse, dell'entità: l'id cambia a ogni modifica
     * della policy e gli item conclusi in passato conservano solo quello. Restituisce l'identità
     * (nome e chiave persistita), mai i permessi storici.
     */
    @Override
    public Optional<PolicyIdentity> findHistoricalPolicyIdentity(String entityName, ObjectId policyId, String tenantId) {
        if (entityName == null || entityName.isBlank() || policyId == null || tenantId == null || tenantId.isBlank()) {
            return Optional.empty();
        }
        String cacheKey = tenantId + '|' + entityName + '|' + policyId.toHexString();
        PolicyIdentity cached = historicalPolicyIdentities.get(cacheKey);
        if (cached != null) {
            return Optional.of(cached);
        }
        Long missAt = historicalPolicyMisses.get(cacheKey);
        long now = System.currentTimeMillis();
        if (missAt != null && now - missAt < HISTORICAL_POLICY_MISS_TTL_MS) {
            return Optional.empty();
        }
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("entityName", entityName);
        filter.put("policies._id", policyId);
        List<PolicyIdentity> copies = new ArrayList<>();
        for (SinergiaEntityDocument version : mongoDbOutputPort.findAllVersionsByFieldsEqualTo(
                filter, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class, "entityName", "policies")) {
            if (version == null || !entityName.equals(version.getEntityName()) || version.getPolicies() == null) {
                continue;
            }
            version.getPolicies().stream()
                    .filter(Objects::nonNull)
                    .filter(policy -> policyId.equals(policy.getId()))
                    .filter(policy -> policy.getName() != null && !policy.getName().isBlank())
                    .forEach(policy -> copies.add(new PolicyIdentity(policy.getName(),
                            policy.getKey() == null || policy.getKey().isBlank() ? null : policy.getKey())));
        }
        Optional<PolicyIdentity> consolidated = PolicyReferences.consolidateHistorical(copies);
        if (consolidated.isEmpty()) {
            if (!copies.isEmpty()) {
                log.warn("Policy {} dell'entità '{}' (tenant {}): identità storiche in conflitto {}, nessuna risoluzione",
                        policyId, entityName, tenantId, new LinkedHashSet<>(copies));
            }
            if (historicalPolicyMisses.size() >= HISTORICAL_POLICY_CACHE_MAX) {
                historicalPolicyMisses.clear();
            }
            historicalPolicyMisses.put(cacheKey, now);
            return Optional.empty();
        }
        PolicyIdentity identity = consolidated.get();
        if (historicalPolicyIdentities.size() >= HISTORICAL_POLICY_CACHE_MAX) {
            historicalPolicyIdentities.clear();
        }
        historicalPolicyIdentities.put(cacheKey, identity);
        historicalPolicyMisses.remove(cacheKey);
        return Optional.of(identity);
    }

    @Override
    public SinergiaEntity findByNameLastVersion(String name, String tenantId) {
        SinergiaEntity sinergiaEntity = findByNameLastVersionAnyStatus(name, tenantId);
        if (!SinergiaEntity.SinergiaEntityStatus.PUBLISHED.equals(sinergiaEntity.getStatus())) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity with name: " + name + " not in state PUBLISHED", RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return sinergiaEntity;
    }

    /**
     * Restituisce l'ultima versione di una SinergiaEntity dato il nome, qualunque sia il suo stato.
     * Serve quando conta la classificazione dell'entità (per esempio se è un documento/asset) e
     * non la sua disponibilità operativa: una definizione ancora in Bozza descrive comunque
     * il tipo dei contenuti già presenti negli item.
     * @param name     nome logico dell'entità
     * @param tenantId tenant di riferimento
     * @return ultima versione dell'entità, anche in stato DRAFT
     * @throws ResourceNotFoundBusinessException se l'entità non esiste
     */
    @Override
    public SinergiaEntity findByNameLastVersionAnyStatus(String name, String tenantId) {
        List<SinergiaEntityDocument> sinergiaEntityDocumentList = getSinergiaEntityDocumentList(name, tenantId);
        List<SinergiaEntityDocument> validDocuments = sinergiaEntityDocumentList.stream()
                .filter(Objects::nonNull)
                .toList();
        OptionalInt highestVersion = validDocuments.stream()
                .mapToInt(SinergiaEntityDocument::getVersion)
                .max();
        if (highestVersion.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with name: " + name, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        List<SinergiaEntityDocument> highestVersionDocuments = validDocuments.stream()
                .filter(document -> document.getVersion() == highestVersion.getAsInt())
                .toList();
        Comparator<SinergiaEntityDocument> deterministicDocumentComparator =
                Comparator.comparing(
                                SinergiaEntityDocument::getModificationDate,
                                Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(
                                SinergiaEntityDocument::getId,
                                Comparator.nullsFirst(Comparator.naturalOrder()));

        Optional<SinergiaEntityDocument> sinergiaEntityDocumentOptional = highestVersionDocuments.stream()
                .filter(SinergiaEntityDocument::isLatestVersion)
                .max(deterministicDocumentComparator)
                .or(() -> highestVersionDocuments.stream().max(deterministicDocumentComparator));
        if (sinergiaEntityDocumentOptional.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with name: " + name, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return sinergiaEntityDocumentMapper.outputObj2DomainObj(sinergiaEntityDocumentOptional.get());
    }

    /**
     * Restituisce tutte le entità presenti nel tenant in formato di risposta per l'admin.
     * Usa la gerarchia per determinare gli id delle entità radice e caricare i documenti.
     * @param tenantId tenant di riferimento
     * @return elenco di DTO di risposta
     */
    @Override
    public List<SinergiaEntityResponseDTO> findAll(String tenantId) {

        List<SinergiaEntityHierarchyList> entityHierarchyLists = sinergiaEntityHierarchyListUseCase.findAll(tenantId);

        List<ObjectId> entityIds = entityHierarchyLists.stream().map(SinergiaEntityHierarchyList::getEntityId).distinct().toList();

        List<SinergiaEntityDocument> entityDocuments = mongoDbOutputPort.findByIds(entityIds, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);

        if (entityDocuments.isEmpty()) {
            return Collections.emptyList();
        }

        return entityDocuments.stream().map(sinergiaEntityDocumentMapper::outputObj2DomainObj).map(sinergiaEntityToResponseMapper::domainObj2InputRequestObj).toList();
    }

    /**
     * Restituisce tutte le entità filtrate per stato.
     * Se il filtro è vuoto o nullo restituisce tutte le entità.
     * @param status   array di valori di stato ammessi
     * @param tenantId tenant di riferimento
     * @return elenco DTO filtrato per stato
     * @throws IllegalArgumentException se uno degli stati non è valido
     */
    @Override
    public List<SinergiaEntityResponseDTO> findAllByStatus(int[] status, String tenantId) {
        if (status == null || status.length == 0) {
            return findAll(tenantId);
        }
        if (Arrays.stream(status).anyMatch(Objects::isNull) || areNotValidStatusValues(status)) {
            throw new IllegalArgumentException("SinergiaEntity status " + status + " is not valid");
        }

        List<Integer> statusList = Arrays.stream(status).boxed().toList();

        List<SinergiaEntityHierarchyList> entityHierarchyLists = sinergiaEntityHierarchyListUseCase.findAll(tenantId);

        List<ObjectId> entityIds = entityHierarchyLists.stream().map(SinergiaEntityHierarchyList::getEntityId).distinct().toList();

        List<SinergiaEntityDocument> entityDocuments = mongoDbOutputPort.findByIds(entityIds, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);

        if (entityDocuments.isEmpty()) {
            return Collections.emptyList();
        }

        return entityDocuments.stream().filter(e -> statusList.contains(e.getStatus().getValue())).map(sinergiaEntityDocumentMapper::outputObj2DomainObj).map(entity -> {
            SinergiaEntityResponseDTO dto = new SinergiaEntityResponseDTO();
            dto.setId(entity.getId().toHexString());
            dto.setEntityName(entity.getEntityName());
            dto.setLabelSingleIT(entity.getLabelSingle().getIt());
            dto.setLabelSingleEN(entity.getLabelSingle().getEn());
            dto.setDeliveryStatus(entity.getStatus().getValue());
            dto.setSinergiaEntity(entity.isSinergiaEntity());
            dto.setSinergiaDoc(entity.isSinergiaDoc());
            dto.setSinergiaNote(entity.isSinergiaNote());
            dto.setSinergiaAttachment(entity.isSinergiaAttachment());
            dto.setSinergiaTag(entity.isSinergiaTag());
            dto.setShowInClientCatalog(entity.isShownInClientCatalog());
            dto.setSystemEntity(entity.isSystemEntity());
            return dto;
        }).toList();
    }

    /**
     * Restituisce tutte le entità di dominio (model) del tenant, senza mapping a DTO.
     * @param tenantId tenant di riferimento
     * @return elenco di SinergiaEntity
     */
    @Override
    public List<SinergiaEntity> findAllSinergiaEntityModel(String tenantId) {

        SearchCriteria searchCriteria = new SearchCriteria();
        // Filtra solo le versioni più recenti (latestVersion=true) per evitare duplicati
        // quando la stessa entità ha più versioni salvate in MongoDB.
        SearchFilter versionFilter = new SearchFilter("latestVersion", SearchOperationType.EQ, SearchLogicalCondition.AND, true);
        searchCriteria.setFilters(new ArrayList<>(List.of(versionFilter)));
        String fieldName = "creationDate";
        SearchSortDirection sortDirection = SearchSortDirection.DESC;
        searchCriteria.setSortOrder(new SearchSortOrder(fieldName, sortDirection));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);
        SearchResults<SinergiaEntityDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (searchResults == null || searchResults.getItems().isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return searchResults.getItems().stream()
                .filter(document -> document.getCancellationDate() == null)
                .map(sinergiaEntityDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public List<EntityHierarchyInfo> findHierarchyEntityInfo(String tenantId) {
        // Ogni apertura della pagina Cartelle chiama questo metodo decine di volte in pochi
        // secondi. Il valore vale finché la collection delle definizioni non riceve scritture
        // (qualunque salvataggio, sincronizzazione, cambio stato o cancellazione di entità lo
        // rende superato all'istante) e comunque per al massimo HIERARCHY_INFO_TTL_NANOS.
        if (collectionWriteTracker == null || tenantId == null) {
            return loadHierarchyEntityInfo(tenantId);
        }
        long generation = collectionWriteTracker.generation(COLLECTION_NAME);
        HierarchyInfoSnapshot cached = hierarchyInfoCache.get(tenantId);
        long now = System.nanoTime();
        if (cached != null && cached.generation() == generation
                && now - cached.loadedAtNanos() < HIERARCHY_INFO_TTL_NANOS) {
            return cached.entities();
        }
        List<EntityHierarchyInfo> entities = List.copyOf(loadHierarchyEntityInfo(tenantId));
        hierarchyInfoCache.put(tenantId, new HierarchyInfoSnapshot(generation, now, entities));
        return entities;
    }

    private List<EntityHierarchyInfo> loadHierarchyEntityInfo(String tenantId) {
        // Stessa selezione di findAllSinergiaEntityModel (ultima versione, non cancellata, ordine
        // per creazione decrescente), ma con proiezione: ogni chiamata di navigazione la esegue.
        List<org.bson.Document> documents = mongoDbOutputPort.findProjected(
                Map.of("latestVersion", true),
                List.of("entityName", "sinergiaFolder", "systemEntity", "cancellationDate"),
                "creationDate", tenantId, COLLECTION_NAME);
        if (documents == null) {
            return Collections.emptyList();
        }
        return documents.stream()
                .filter(document -> document.get("cancellationDate") == null)
                .map(document -> new EntityHierarchyInfo(document.getString("entityName"),
                        Boolean.TRUE.equals(document.getBoolean("sinergiaFolder")),
                        Boolean.TRUE.equals(document.getBoolean("systemEntity"))))
                .toList();
    }

    /**
     * Esegue una ricerca paginata/filtrata delle SinergiaEntity secondo i criteri forniti.
     * @param criteria criteri di filtro e paginazione
     * @param tenantId tenant di riferimento
     * @return risultati di ricerca con totale e pagina corrente
     */
    @Override
    public SearchResults<SinergiaEntity> search(SearchCriteria criteria, String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        // FIX (Piero Geraci): null-safety sui filtri di ricerca.
        // Se il client invia un body senza campo "filters" la chiamata falliva con
        // NullPointerException (500). Ora un valore null viene trattato come lista vuota.
        ArrayList<SearchFilter> filters = criteria.getFilters() == null
                ? new ArrayList<>()
                : new ArrayList<>(criteria.getFilters());
        SearchFilter versionFilter = new SearchFilter("latestVersion", SearchOperationType.EQ, SearchLogicalCondition.AND, true);
        filters.add(versionFilter);
        criteria.setFilters(filters);

        SearchResults<SinergiaEntityDocument> searchResults = mongoDbOutputPort.search(criteria, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);

        SearchResults<SinergiaEntity> results = new SearchResults<>();
        results.setPageNumber(searchResults.getPageNumber());
        results.setPageSize(searchResults.getPageSize());
        results.setTotalElements(searchResults.getTotalElements());
        results.setTotalPages(searchResults.getTotalPages());
        results.setItems(searchResults.getItems().stream().map(sinergiaEntityDocumentMapper::outputObj2DomainObj).toList());

        return results;
    }

    /**
     * Restituisce il nome logico dell'entità a partire dal suo id.
     * @param id       identificativo dell'entità
     * @param tenantId tenant di riferimento
     * @return nome dell'entità
     * @throws ResourceNotFoundBusinessException se l'entità non esiste
     */
    @Override
    public String getEntityNameById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity sinergiaEntity = findById(id, tenantId);
        return sinergiaEntity.getEntityName();
    }

    /**
     * Risolve un'entità già caricata alla sua versione pubblicata più recente per nome,
     * usata dalle letture di configurazione (elenco componenti) che non devono restituire
     * dati di una versione superata. Se la risoluzione fallisce (es. ultima versione in
     * DRAFT, o entità non trovata per nome) si ritorna l'entità originale, senza bloccare
     * la lettura.
     * @param sinergiaEntity entità già caricata (es. dalla route dell'Admin UI)
     * @param tenantId   tenant di riferimento
     * @return la versione pubblicata più recente, o l'entità originale come fallback
     */
    private SinergiaEntity resolveLatestVersionForRead(SinergiaEntity sinergiaEntity, String tenantId) {
        if (sinergiaEntity == null || sinergiaEntity.getEntityName() == null) {
            return sinergiaEntity;
        }
        try {
            return findByNameLastVersion(sinergiaEntity.getEntityName(), tenantId);
        } catch (Exception e) {
            return sinergiaEntity;
        }
    }

    /**
     * Elenca i componenti (proprietà semplici, proprietà strutturate e contenuti) associati a un'entità.
     * Restituisce un elenco unificato ordinato per nome e sotto-nome.
     * @param id       id dell'entità
     * @param tenantId tenant di riferimento
     * @return lista di componenti associati all'entità
     */
    @Override
    public List<ComponentDTO> getComponentsByEntityId(ObjectId id, String tenantId) {
        List<ComponentDTO> components = new ArrayList<>();

        // FIX (Piero Geraci): il chiamante (es. form permessi Admin UI rimasto aperto)
        // può inviare l'id di una versione dell'entità superata da un aggiornamento
        // successivo (es. aggiunta di un contenuto embedded, che crea una nuova
        // versione con id diverso). Si risolve sempre la versione pubblicata più
        // recente per nome, cosi' i componenti restituiti (incluse le nuove entita'
        // di tipo contenuto/asset) sono sempre aggiornati.
        SinergiaEntity sinergiaEntity = resolveLatestVersionForRead(findById(id, tenantId), tenantId);
        final ObjectId resolvedId = sinergiaEntity.getId();

        if (sinergiaEntity.getProperties() != null) {
            sinergiaEntity.getProperties().stream().filter(p -> p.getStructuredId() == null).forEach(property -> {
                ComponentDTO componentDTO = new ComponentDTO();
                componentDTO.setId(property.getId().toHexString());
                componentDTO.setName(property.getPropertyName());
                componentDTO.setEntityId(resolvedId.toHexString());
                componentDTO.setContent(false);
                componentDTO.setProperties(true);
                componentDTO.setStructuredProperties(false);
                components.add(componentDTO);
            });
        }

        if (sinergiaEntity.getStructuredProperties() != null) {
            sinergiaEntity.getStructuredProperties().forEach(structuredProperty -> {
                ComponentDTO componentStructuredDTO = new ComponentDTO();
                componentStructuredDTO.setId(structuredProperty.getId().toHexString());
                componentStructuredDTO.setName(structuredProperty.getName());
                componentStructuredDTO.setEntityId(resolvedId.toHexString());
                componentStructuredDTO.setContent(false);
                componentStructuredDTO.setProperties(false);
                componentStructuredDTO.setStructuredProperties(true);
                components.add(componentStructuredDTO);
                structuredProperty.getProperties().forEach(property -> {
                    ComponentDTO componentDTO = new ComponentDTO();
                    componentDTO.setId(property.getId().toHexString());
                    componentDTO.setName(property.getPropertyName());
                    componentDTO.setEntityId(resolvedId.toHexString());
                    componentDTO.setSubName(structuredProperty.getName());
                    componentDTO.setStructuredPropertyParentId(structuredProperty.getId().toHexString());
                    componentDTO.setContent(false);
                    componentDTO.setProperties(false);
                    componentDTO.setStructuredProperties(true);
                    components.add(componentDTO);
                });
            });
        }

        if (sinergiaEntity.getContents() != null) {
            sinergiaEntity.getContents().forEach(content -> {
                ComponentDTO componentDTO = new ComponentDTO();
                componentDTO.setId(content.getId().toHexString());
                componentDTO.setName(contentComponentName(content, tenantId));
                componentDTO.setEntityId(resolvedId.toHexString());
                componentDTO.setContent(true);
                componentDTO.setByReference(Boolean.TRUE.equals(content.getByReference()));
                componentDTO.setProperties(false);
                componentDTO.setStructuredProperties(false);
                components.add(componentDTO);
            });
        }

        components.sort(Comparator.comparing(ComponentDTO::getName, Comparator.nullsLast(String::compareTo)).thenComparing(ComponentDTO::getSubName, Comparator.nullsLast(String::compareTo)));

        return components;
    }

    /**
     * Elenca i componenti marcati come multipli (proprietà multiple e contenuti multipli) per una data entità.
     * @param id       id dell'entità
     * @param tenantId tenant di riferimento
     * @return lista di componenti multipli
     */
    @Override
    public List<ComponentDTO> getComponentsMultipleByEntityId(ObjectId id, String tenantId) {
        List<ComponentDTO> components = new ArrayList<>();

        // FIX (Piero Geraci): stessa risoluzione alla versione pubblicata corrente
        // usata in getComponentsByEntityId, per evitare che un id di versione
        // superata nasconda contenuti/proprietà aggiunti di recente.
        SinergiaEntity sinergiaEntity = resolveLatestVersionForRead(findById(id, tenantId), tenantId);
        final ObjectId resolvedId = sinergiaEntity.getId();

        if (sinergiaEntity.getProperties() != null) {
            sinergiaEntity.getProperties().stream().filter(p -> Boolean.TRUE.equals(p.getMultiple()) /* FIX (Piero Geraci): NPE se multiple null */).filter(p -> p.getStructuredId() == null).forEach(property -> {
                ComponentDTO componentDTO = new ComponentDTO();
                componentDTO.setId(property.getId().toHexString());
                componentDTO.setName(property.getPropertyName());
                componentDTO.setEntityId(resolvedId.toHexString());
                componentDTO.setContent(false);
                componentDTO.setProperties(true);
                componentDTO.setStructuredProperties(false);
                components.add(componentDTO);
            });
        }

        if (sinergiaEntity.getStructuredProperties() != null) {
            sinergiaEntity.getStructuredProperties().forEach(structuredProperty -> {
                ComponentDTO componentStructuredDTO = new ComponentDTO();
                componentStructuredDTO.setId(structuredProperty.getId().toHexString());
                componentStructuredDTO.setName(structuredProperty.getName());
                componentStructuredDTO.setEntityId(resolvedId.toHexString());
                componentStructuredDTO.setContent(false);
                componentStructuredDTO.setProperties(false);
                componentStructuredDTO.setStructuredProperties(true);
                components.add(componentStructuredDTO);
                        structuredProperty.getProperties().stream().filter(p -> Boolean.TRUE.equals(p.getMultiple()) /* FIX (Piero Geraci): NPE se multiple null */).forEach(property -> {
                            ComponentDTO componentDTO = new ComponentDTO();
                            componentDTO.setId(property.getId().toHexString());
                            componentDTO.setName(property.getPropertyName());
                            componentDTO.setEntityId(resolvedId.toHexString());
                            componentDTO.setSubName(structuredProperty.getName());
                            componentDTO.setStructuredPropertyParentId(structuredProperty.getId().toHexString());
                            componentDTO.setContent(false);
                            componentDTO.setProperties(true);
                            componentDTO.setStructuredProperties(false);
                            components.add(componentDTO);
                        });
                    }
            );
        }

        if (sinergiaEntity.getContents() != null) {
            sinergiaEntity.getContents().stream().filter(c -> Boolean.TRUE.equals(c.getMultiple()) /* FIX (Piero Geraci): NPE se multiple null */).forEach(content -> {
                ComponentDTO componentDTO = new ComponentDTO();
                componentDTO.setId(content.getId().toHexString());
                componentDTO.setName(contentComponentName(content, tenantId));
                componentDTO.setEntityId(resolvedId.toHexString());
                componentDTO.setContent(true);
                componentDTO.setByReference(Boolean.TRUE.equals(content.getByReference()));
                componentDTO.setProperties(false);
                componentDTO.setStructuredProperties(false);
                components.add(componentDTO);
            });
        }

        components.sort(Comparator.comparing(ComponentDTO::getName, Comparator.nullsLast(String::compareTo)).thenComparing(ComponentDTO::getSubName, Comparator.nullsLast(String::compareTo)));

        return components;
    }

    /**
     * I riferimenti a contenuti storici possono avere name nullo: in tal caso
     * recupera il nome dell'entità referenziata senza modificare il contenuto.
     */
    private String contentComponentName(SinergiaContent content, String tenantId) {
        Reference reference = content.getContent();
        if (reference != null && reference.getName() != null && !reference.getName().isBlank()) {
            return reference.getName();
        }
        if (reference != null && reference.getId() != null) {
            try {
                String entityName = findById(reference.getId(), tenantId).getEntityName();
                if (entityName != null && !entityName.isBlank()) {
                    return entityName;
                }
            } catch (ResourceNotFoundBusinessException e) {
                // La versione referenziata può essere stata ritirata: usa l'etichetta salvata.
            }
        }
        if (content.getLabel() != null && content.getLabel().getIt() != null
                && !content.getLabel().getIt().isBlank()) {
            return content.getLabel().getIt();
        }
        if (reference != null && reference.getLabelIT() != null && !reference.getLabelIT().isBlank()) {
            return reference.getLabelIT();
        }
        return content.getId().toHexString();
    }

    /**
     * Restituisce l'elenco dei contenuti (Content) referenziati da tutte le entità nel tenant.
     * Il risultato è in formato DTO per uso amministrativo.
     * @param tenantId tenant di riferimento
     * @return elenco dei contenuti presenti
     */
    @Override
    public List<SinergiaEntityResponseDTO> getContents(String tenantId) {
        List<SinergiaEntityHierarchyList> entityHierarchyLists = sinergiaEntityHierarchyListUseCase.findAll(tenantId);

        List<ObjectId> entityIds = entityHierarchyLists.stream().map(SinergiaEntityHierarchyList::getEntityId).distinct().toList();

        List<SinergiaEntityResponseDTO> entities = new ArrayList<>();
        for (ObjectId entityId : entityIds) {
            SinergiaEntity sinergiaEntity = findById(entityId, tenantId);
            // La tendina "Tipo di contenuto" deve proporre qualunque entità applicativa, non solo
            // quelle marcate sinergiaDoc/sinergiaFolder: sinergiaDoc non è un requisito affidabile (entità come
            // Documento non lo hanno impostato pur essendo candidati validi, sia come asset embedded
            // sia, soprattutto, come content "per riferimento" verso una sotto-cartella o un item
            // navigabile). Restano escluse solo le entità di sistema (risorse tecniche non pensate
            // per essere referenziate come content, es. Tag/User/Role).
            if (!sinergiaEntity.isSystemEntity()) {
                SinergiaEntityResponseDTO dto = new SinergiaEntityResponseDTO();
                dto.setId(sinergiaEntity.getId().toHexString());
                dto.setEntityName(sinergiaEntity.getEntityName());
                dto.setLabelSingleIT(sinergiaEntity.getLabelSingle().getIt());
                dto.setLabelSingleEN(sinergiaEntity.getLabelSingle().getEn());
                dto.setDeliveryStatus(sinergiaEntity.getStatus().getValue());
                dto.setSinergiaEntity(sinergiaEntity.isSinergiaEntity());
                dto.setSinergiaDoc(sinergiaEntity.isSinergiaDoc());
                dto.setSinergiaNote(sinergiaEntity.isSinergiaNote());
                dto.setSinergiaAttachment(sinergiaEntity.isSinergiaAttachment());
                dto.setSinergiaTag(sinergiaEntity.isSinergiaTag());
                dto.setSystemEntity(sinergiaEntity.isSystemEntity());
                entities.add(dto);
            }
        }

        return entities;
    }

    /**
     * Aggiorna lo stato di una SinergiaEntity eseguendo le verifiche di transizione e validità del workflow.
     * @param id          id dell'entità
     * @param status      nuovo stato (valore intero dell'enum)
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che effettua l'operazione
     * @return entità aggiornata con il nuovo stato
     * @throws IllegalArgumentException        se id è nullo o lo stato non cambia
     * @throws BusinessRuleViolationException  se la transizione non è ammessa o mancano i workflow
     */
    @Override
    public SinergiaEntity updateStatus(ObjectId id, Integer status, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        SinergiaEntity sinergiaEntity = findById(id, tenantId);
        SinergiaEntity.SinergiaEntityStatus currentStatus = sinergiaEntity.getStatus();
        SinergiaEntity.SinergiaEntityStatus newStatus = SinergiaEntity.SinergiaEntityStatus.fromValue(status);

        checkStatusTransition(currentStatus, newStatus);
        checkWorkflowValidity(sinergiaEntity);

        sinergiaEntity.setStatus(newStatus);

        SinergiaEntityDocument sinergiaEntityDocument = sinergiaEntityDocumentMapper.domainObj2OutputObject(sinergiaEntity);
        sinergiaEntityDocument.setModificationUser(currentUser);
        sinergiaEntityDocument.setModificationDate(Date.from(Instant.now()));
        sinergiaEntityDocument.setLatestVersion(true);

        SinergiaEntityDocument saved = mongoDbOutputPort.save(sinergiaEntityDocument, tenantId, COLLECTION_NAME);
        SinergiaEntity updatedSinergiaEntity = findById(saved.getId(), tenantId);

        eventOutputPort.publishAndPersist(new RegisterSinergiaEntityEvent(this, updatedSinergiaEntity, "/updatedSinergiaEntityStatus", "SinergiaEntityStatusUpdated", tenantId, currentUser));

        return updatedSinergiaEntity;
    }

    /**
     * Verifica che la transizione di stato richiesta sia consentita secondo le regole di dominio.
     * Consente solo DRAFT -> PUBLISHED e impedisce regressioni o set inutile allo stesso stato.
     * @param currentStatus stato corrente
     * @param newStatus     nuovo stato richiesto
     * @throws IllegalArgumentException       se il nuovo stato è uguale al corrente
     * @throws BusinessRuleViolationException se la transizione non è permessa
     */
    private void checkStatusTransition(SinergiaEntity.SinergiaEntityStatus currentStatus, SinergiaEntity.SinergiaEntityStatus newStatus) {
        if (currentStatus == newStatus) {
            throw new IllegalArgumentException("Zoon Entity Status already set to: " + newStatus); // No change needed
        }

        if (currentStatus == SinergiaEntity.SinergiaEntityStatus.DRAFT && newStatus == SinergiaEntity.SinergiaEntityStatus.PUBLISHED) {
            return; // Valid transition from DRAFT to PUBLISHED
        }

        if (currentStatus == SinergiaEntity.SinergiaEntityStatus.PUBLISHED && newStatus == SinergiaEntity.SinergiaEntityStatus.DRAFT) {
            throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + newStatus, INVALID_STATUS_TRANSITION_ERROR_CODE);
        }
    }

    private void checkWorkflowValidity(SinergiaEntity sinergiaEntity) {
        if (sinergiaEntity.getWorkflows() == null || sinergiaEntity.getWorkflows().isEmpty()) {
            throw new BusinessRuleViolationException("SinergiaEntity must have at least one workflow", BUSINESS_RULE_VIOLATION_MISSING_WORKFLOW_ERROR_CODE);
        }
        if (sinergiaEntity.getDefaultWorkflowId() == null || sinergiaEntity.getWorkflows().stream().noneMatch(w -> w.getId().equals(sinergiaEntity.getDefaultWorkflowId()))) {
            throw new BusinessRuleViolationException("SinergiaEntity must have a valid default workflow", BUSINESS_RULE_VIOLATION_MISSING_DEFAULT_WORKFLOW_ERROR_CODE);
        }
    }

    /**
     * Il nome dell'entità diventa il nome della collection MongoDB ({@code <nome>Instances}), dei file
     * di backup e il riferimento usato dalle regole: solo lettere ASCII, cifre e underscore, iniziando
     * con una lettera. Nessuna normalizzazione silenziosa (trim): un nome non valido viene rifiutato.
     * Un'entità già esistente con un nome legacy non conforme resta salvabile finché il nome non cambia.
     *
     * @param newName       nome richiesto
     * @param persistedName nome attualmente salvato, {@code null} in creazione
     */
    static void validateEntityName(String newName, String persistedName) {
        if (persistedName != null && persistedName.equals(newName)) {
            return;
        }
        if (newName == null || !ENTITY_NAME_PATTERN.matcher(newName).matches()) {
            throw new BusinessRuleViolationException("Invalid entity name", INVALID_ENTITY_NAME_ERROR_CODE);
        }
    }

    private void validateSinergiaEntityForCreation(SinergiaEntity entity) {
        if (entity == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }
    }

    private void validateEntityForUpdate(SinergiaEntity sinergiaEntity, String tenantId) {
        if (sinergiaEntity == null || sinergiaEntity.getId() == null) {
            throw new IllegalArgumentException("SinergiaEntity and its ID cannot be null");
        }

        if (mongoDbOutputPort.findById(sinergiaEntity.getId(), tenantId, COLLECTION_NAME, SinergiaEntityDocument.class).isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + sinergiaEntity.getId(), RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
    }

    private void validateSinergiaEntityExists(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException("SinergiaEntity ID cannot be null");
        }
        if (mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class).isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + id, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
    }

    private void checkEntityNameUniqueness(String name, String tenantId) {
        mongoDbOutputPort.findDocumentByFieldEqualsTo("entityName", name, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class).ifPresent(e -> {
            throw new BusinessRuleViolationException("SinergiaEntity with name " + name + " already exists", ZOON_ENTITY_ALREADY_EXISTS_ERROR_CODE);
        });
    }


    private void inheritParentAttributes(SinergiaEntity entity, String tenantId, String currentUser) {
        SinergiaEntity parent = findById(entity.getParentId(), tenantId);
        SinergiaEntityHierarchyList parentHierarchy = sinergiaEntityHierarchyListUseCase.findByEntityId(parent.getId(), tenantId);

        sinergiaEntityHierarchyListUseCase.addChild(parentHierarchy.getId(), entity.getId(), tenantId, currentUser);
        sinergiaEntityHierarchyListUseCase.findByChildId(parent.getId(), tenantId).forEach(hierarchy -> sinergiaEntityHierarchyListUseCase.addChild(hierarchy.getId(), entity.getId(), tenantId, currentUser));

        ArrayList<SinergiaProperty> properties = new ArrayList<>(parent.getProperties());
        properties.forEach(p -> p.setEntityId(entity.getId()));
        entity.setProperties(properties);

        // Inherit structured properties as well
        if (parent.getStructuredProperties() != null) {
            ArrayList<SinergiaStructuredProperty> structured = new ArrayList<>(parent.getStructuredProperties());
            structured.forEach(sp -> {
                sp.setEntityId(entity.getId());
                if (sp.getProperties() != null) {
                    sp.getProperties().forEach(p -> p.setEntityId(entity.getId()));
                }
            });
            entity.setStructuredProperties(structured);
        } else {
            entity.setStructuredProperties(null);
        }

        entity.setJobs(parent.getJobs());
        entity.setActions(parent.getActions());
        entity.setContents(parent.getContents());
        entity.setLayouts(parent.getLayouts());
        entity.setPermissions(parent.getPermissions());
        entity.setPolicies(parent.getPolicies());
        entity.setTasks(parent.getTasks());
        entity.setTemplateHtml(parent.getTemplateHtml());
    }

    private void initializeHierarchy(ObjectId entityId, String tenantId, String currentUser) {
        SinergiaEntityHierarchyList hierarchy = new SinergiaEntityHierarchyList();
        hierarchy.setId(new ObjectId());
        hierarchy.setEntityId(entityId);
        hierarchy.setChildrenIds(new ArrayList<>());
        sinergiaEntityHierarchyListUseCase.save(hierarchy, tenantId, currentUser);
    }

    private void bindEntityRelations(SinergiaEntity entity, String tenantId, String currentUser) {
        Optional.ofNullable(entity.getProperties()).ifPresent(properties -> properties.forEach(property -> {
            ObjectId relationId = property2EntityUseCase.findByPropertyId(property.getId(), tenantId).getId();
            property2EntityUseCase.addEntityToProperty(relationId, entity.getId(), tenantId, currentUser);
        }));

        Optional.ofNullable(entity.getJobs()).ifPresent(jobs -> jobs.forEach(job -> {
            ObjectId relationId = job2EntityUseCase.findByJobId(job.getId(), tenantId).getId();
            job2EntityUseCase.addEntityToJob(relationId, entity.getId(), tenantId, currentUser);
        }));
        Optional.ofNullable(entity.getActions()).ifPresent(actions -> actions.forEach(action -> {
            ObjectId relationId = action2EntityUseCase.findByActionId(action.getId(), tenantId).getId();
            action2EntityUseCase.addEntityToAction(relationId, entity.getId(), tenantId, currentUser);
        }));
        Optional.ofNullable(entity.getWorkflows()).ifPresent(workflows -> workflows.forEach(workflow -> {
            ObjectId relationId = workflow2EntityUseCase.findByWorkflowId(workflow.getId(), tenantId).getId();
            workflow2EntityUseCase.addChildToWorkflow(relationId, entity.getId(), tenantId, currentUser);
        }));
        Optional.ofNullable(entity.getPermissions()).ifPresent(permissions -> permissions.forEach(permission -> {
            ObjectId relationId = permission2EntityUseCase.findByPermissionId(permission.getId(), tenantId).getId();
            permission2EntityUseCase.addEntityToPermission(relationId, entity.getId(), tenantId, currentUser);
        }));
        Optional.ofNullable(entity.getContents()).ifPresent(contents -> contents.forEach(content -> {
            ObjectId relationId = content2EntityUseCase.findByContentId(content.getId(), tenantId).getId();
            content2EntityUseCase.addChildToContent(relationId, entity.getId(), tenantId, currentUser);
        }));
    }

    private SinergiaEntityDocument buildSinergiaEntityDocument(SinergiaEntity entity, String user) {
        SinergiaEntityDocument document = sinergiaEntityDocumentMapper.domainObj2OutputObject(entity);
        document.setVersion(0);
        document.setCreationUser(user);

        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(user);
        document.setModificationDate(Date.from(Instant.now()));
        document.setLatestVersion(true);
        return document;
    }

    private SinergiaEntityDocument prepareNewVersionDocument(SinergiaEntity sinergiaEntity, String tenantId, String currentUser) {
        if (sinergiaEntity.getParentId() != null && sinergiaEntity.getTemplateHtml() == null) {
            SinergiaEntity parent = findById(sinergiaEntity.getParentId(), tenantId);
            sinergiaEntity.setTemplateHtml(parent.getTemplateHtml());
        } else if (sinergiaEntity.getTemplateHtml() == null) {
            sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        }

        // Version metadata is not exposed by the domain mapper; read the persisted
        // document or every successive update starts again at version 1.
        SinergiaEntityDocument previous = mongoDbOutputPort.findById(sinergiaEntity.getId(), tenantId,
                COLLECTION_NAME, SinergiaEntityDocument.class).orElseThrow(() ->
                new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + sinergiaEntity.getId(),
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));

        SinergiaEntityDocument document = sinergiaEntityDocumentMapper.domainObj2OutputObject(sinergiaEntity);
        document.setId(new ObjectId());
        document.setVersion(previous.getVersion() + 1);
        document.setCreationUser(currentUser);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));
        document.setLatestVersion(true);

        if (document.getProperties() != null) {
            document.getProperties().forEach(property -> {
                if (property.getEntityId() != null && property.getEntityId().equals(sinergiaEntity.getId())) {
                    property.setEntityId(document.getId());
                }
            });
        }
        if (document.getStructuredProperties() != null) {
            document.getStructuredProperties().forEach(property -> {
                if (property.getEntityId() != null && property.getEntityId().equals(sinergiaEntity.getId())) {
                    property.setEntityId(document.getId());
                }
                if (property.getProperties() != null) {
                    property.getProperties().forEach(property2 -> {
                        if (property2.getEntityId() != null && property2.getEntityId().equals(document.getId())) {
                            property2.setEntityId(document.getId());
                        }
                    });
                }
            });
        }

        return document;
    }


    private void updateEntityHierarchy(SinergiaEntity oldEntity, ObjectId newEntityId, String tenantId, String currentUser) {
        List<ObjectId> children = resolveHierarchy(oldEntity, tenantId, currentUser).getChildrenIds();
        for (ObjectId childId : children) {
            SinergiaEntity child = findById(childId, tenantId);
            if (child.getParentId() != null && child.getParentId().equals(oldEntity.getId())) {
                updateParentId(childId, newEntityId, tenantId, currentUser);
            }
        }

        for (SinergiaEntityHierarchyList list : sinergiaEntityHierarchyListUseCase.findByChildId(oldEntity.getId(), tenantId)) {
            sinergiaEntityHierarchyListUseCase.removeChild(list.getId(), oldEntity.getId(), tenantId, currentUser);
            sinergiaEntityHierarchyListUseCase.addChild(list.getId(), newEntityId, tenantId, currentUser);
        }

        SinergiaEntityHierarchyList current = resolveHierarchy(oldEntity, tenantId, currentUser);
        sinergiaEntityHierarchyListUseCase.updateEntityId(current.getId(), newEntityId, tenantId, currentUser);
    }

    /**
     * FIX (task #100): risoluzione robusta del record di gerarchia.
     * Il record SinergiaEntityHierarchy viene spostato sulla versione corrente a ogni riversionamento:
     * per una versione storica non esiste più e la ricerca falliva con un 404 opaco
     * (RESOURCE_ZOON_ENTITY_HIERARCHY_LIST_NOT_FOUND) sull'operazione richiesta dall'utente.
     * Se l'entità da aggiornare è la versione corrente il record viene ricreato (residuo lecito);
     * altrimenti si solleva un errore esplicito che indica entità e relazione mancante.
     */
    private SinergiaEntityHierarchyList resolveHierarchy(SinergiaEntity entity, String tenantId, String currentUser) {
        try {
            return sinergiaEntityHierarchyListUseCase.findByEntityId(entity.getId(), tenantId);
        } catch (ResourceNotFoundBusinessException ex) {
            if (isCurrentVersion(entity.getId(), tenantId)) {
                log.warn("SinergiaEntityHierarchy mancante per l'entità corrente '{}' (id {}): record ricreato",
                        entity.getEntityName(), entity.getId());
                initializeHierarchy(entity.getId(), tenantId, currentUser);
                return sinergiaEntityHierarchyListUseCase.findByEntityId(entity.getId(), tenantId);
            }
            throw new BusinessRuleViolationException(
                    "Cannot update SinergiaEntity '" + entity.getEntityName() + "' (id " + entity.getId()
                            + "): it is not the current version and its SinergiaEntityHierarchy record no longer exists",
                    BUSINESS_RULE_VIOLATION_STALE_ENTITY_VERSION_ERROR_CODE);
        }
    }

    /**
     * FIX (task #100): true solo se l'id indicato corrisponde alla versione attualmente in vigore
     * dell'entità (latestVersion=true). Il modello di dominio non espone il flag, quindi va letto
     * dal documento Mongo.
     */
    private boolean isCurrentVersion(ObjectId entityId, String tenantId) {
        if (entityId == null) return false;
        return mongoDbOutputPort.findById(entityId, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class)
                .map(SinergiaEntityDocument::isLatestVersion)
                .orElse(false);
    }

    private void updateAssociations(SinergiaEntity oldEntity, ObjectId newEntityId, String tenantId, String currentUser) {
        updateProperties(oldEntity, newEntityId, tenantId, currentUser);
        updateStructuredProperties(oldEntity, newEntityId, tenantId, currentUser);
        updateJobs(oldEntity, newEntityId, tenantId, currentUser);
        updateActions(oldEntity, newEntityId, tenantId, currentUser);
        updatePermissions(oldEntity, newEntityId, tenantId, currentUser);
        updateWorkflows(oldEntity, newEntityId, tenantId, currentUser);
        updateContents(oldEntity, newEntityId, tenantId, currentUser);
        updatePolicies(oldEntity, newEntityId, tenantId, currentUser);
        updateLayouts(oldEntity, newEntityId, tenantId, currentUser);
    }

    private void updateSubAssociations(SinergiaEntityDocument oldEntity, ObjectId oldId ,ObjectId newId) {
        if (oldEntity.getProperties() != null) {
            oldEntity.getProperties().forEach(p -> {
                if (p.getEntityId() != null) {
                    p.setEntityId(newId);
                }
                    }
            );
        }
        if (oldEntity.getStructuredProperties() != null) {
            oldEntity.getStructuredProperties().forEach(p -> {
                if (p.getEntityId() != null) {
                    p.setEntityId(newId);
                }
                if (p.getProperties() != null) {
                    p.getProperties().forEach(p2 -> {
                        if (p2.getEntityId() != null) {
                            p2.setEntityId(newId);
                        }
                    });
                }
            });
        }
        if (oldEntity.getWorkflows() != null) {
            oldEntity.getWorkflows().forEach(p -> {
                if (p.getEntityId() != null) {
                    p.setEntityId(newId);
                }
            });
        }
        if (oldEntity.getContents() != null) {
            oldEntity.getContents().forEach(p -> {
                if (p.getEntityId() != null && p.getEntityId().equals(oldId)) {
                    p.setEntityId(newId);
                }
            });
        }
        if (oldEntity.getJobs() != null) {
            oldEntity.getJobs().forEach(p -> {
                if (p.getEntityId() != null && p.getEntityId().equals(oldId)) {
                    p.setEntityId(newId);
                }
            });
        }
        if (oldEntity.getPolicies() != null) {
            oldEntity.getPolicies().forEach(p -> {
                if (p.getEntityId() != null && p.getEntityId().equals(oldId)) {
                    p.setEntityId(newId);
                }
            });
        }
        if (oldEntity.getPermissions() != null) {
            oldEntity.getPermissions().forEach(p -> {
                if (p.getEntityId() != null && p.getEntityId().equals(oldId)) {
                    p.setEntityId(newId);
                }
            });
        }
        if (oldEntity.getLayouts() != null) {
            oldEntity.getLayouts().forEach(p -> {
                if (p.getEntityId() != null && p.getEntityId().equals(oldId)) {
                    p.setEntityId(newId);
                }
            });
        }
    }

    private void updateProperties(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        Map<ObjectId, SinergiaProperty> properties = new LinkedHashMap<>();
        if (oldEntity.getProperties() != null) {
            oldEntity.getProperties().forEach(p -> properties.put(p.getId(), p));
        }
        if (oldEntity.getStructuredProperties() != null) {
            oldEntity.getStructuredProperties().forEach(group -> {
                if (group.getProperties() != null) {
                    group.getProperties().forEach(p -> properties.put(p.getId(), p));
                }
            });
        }
        for (SinergiaProperty property : properties.values()) {
            Property2Entity relation = property2EntityUseCase.findByPropertyId(property.getId(), tenantId);
            if (relation.getEntityIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                property2EntityUseCase.removeEntityFromProperty(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getEntityIds().contains(newId)) {
                property2EntityUseCase.addEntityToProperty(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    private void updateStructuredProperties(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getStructuredProperties() == null) return;

        for (SinergiaStructuredProperty structuredProperty : oldEntity.getStructuredProperties()) {
            Property2Entity relation = property2EntityUseCase.findByPropertyId(structuredProperty.getId(), tenantId);
            if (relation.getEntityIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                property2EntityUseCase.removeEntityFromProperty(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getEntityIds().contains(newId)) {
                property2EntityUseCase.addEntityToProperty(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    private void updateJobs(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getJobs() == null) return;

        for (SinergiaJob job : oldEntity.getJobs()) {
            Job2Entity relation = job2EntityUseCase.findByJobId(job.getId(), tenantId);

            if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                job2EntityUseCase.removeEntityFromJob(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getChildrenIds().contains(newId)) {
                job2EntityUseCase.addEntityToJob(relation.getId(), newId, tenantId, currentUser);
            }

            Job2ApplicationRole j2a = job2ApplicationRoleUseCase.findByJobIdAndEntityId(job.getId(), oldEntity.getId(), tenantId);

            if (j2a != null) {
                j2a.setJobId(job.getId());
                j2a.setEntityId(newId);
                job2ApplicationRoleUseCase.update(j2a, tenantId, currentUser);
            } else {
                Job2ApplicationRole newRole = new Job2ApplicationRole(new ObjectId(), job.getId(), newId, new ArrayList<>());
                job2ApplicationRoleUseCase.save(newRole, tenantId, currentUser);
            }
        }
    }

    private void updateActions(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getActions() == null) return;

        for (SinergiaAction action : oldEntity.getActions()) {
            Action2Entity relation = action2EntityUseCase.findByActionId(action.getId(), tenantId);

            if (relation.getEntityIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                action2EntityUseCase.removeEntityFromAction(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getEntityIds().contains(newId)) {
                action2EntityUseCase.addEntityToAction(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    private void updatePermissions(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getPermissions() == null) return;

        for (SinergiaPermission permission : oldEntity.getPermissions()) {
            Permission2Entity relation = permission2EntityUseCase.findByPermissionId(permission.getId(), tenantId);

            if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                permission2EntityUseCase.removeEntityFromPermission(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getChildrenIds().contains(newId)) {
                permission2EntityUseCase.addEntityToPermission(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    private void updateWorkflows(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getWorkflows() == null) return;

        for (SinergiaWorkflow workflow : oldEntity.getWorkflows()) {
            Workflow2Entity relation = workflow2EntityUseCase.findByWorkflowId(workflow.getId(), tenantId);

            if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                workflow2EntityUseCase.removeChildFromWorkflow(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getChildrenIds().contains(newId)) {
                workflow2EntityUseCase.addChildToWorkflow(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    // FIX (Piero Geraci): guardia anti-ricorsione per updateContents. Se un content referenzia
    // la stessa entità (o esiste un ciclo tra entità), la cascata di update genera ad ogni giro
    // un nuovo id (versionamento) e ricorre all'infinito (StackOverflow -> 500 su DELETE/PUT).
    // Tracciamo per thread i nomi entità (stabili tra versioni) già in aggiornamento.
    private static final ThreadLocal<Set<String>> CONTENTS_UPDATE_IN_PROGRESS = ThreadLocal.withInitial(HashSet::new);

    private void updateContents(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getContents() != null) {
            for (SinergiaContent content : oldEntity.getContents()) {
                Content2Entity relation = content2EntityUseCase.findByContentId(content.getId(), tenantId);

                if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                    content2EntityUseCase.removeChildFromContent(relation.getId(), oldEntity.getId(), tenantId, currentUser);
                }
                if (!relation.getChildrenIds().contains(newId)) {
                    content2EntityUseCase.addChildToContent(relation.getId(), newId, tenantId, currentUser);
                }
            }
        }

        // FIX (task #100): con l'aggiornamento in place (entità DRAFT) l'id non cambia, quindi non
        // c'è nulla da ri-propagare alle entità contenitore: la cascata inversa va saltata del tutto.
        // Prima veniva eseguita comunque e, seguendo relazioni contenuto→entità residue, provava a
        // riversionare vecchie versioni del contenitore facendo fallire il salvataggio con un 404.
        if (oldEntity.getId() == null || oldEntity.getId().equals(newId)) {
            return;
        }

        // The new version is saved only after updateAssociations returns. Pass the entity
        // being versioned rather than looking up newId before it exists in Mongo.
        propagateNewIdToContainerEntities(oldEntity, newId, tenantId, currentUser);
    }

    /**
     * FIX (task #100): ri-propaga il nuovo id di un'entità contenuta verso le entità che la
     * contengono come content/asset embedded.
     * <p>
     * Vincoli applicati:
     * <ul>
     *   <li>si parte dalle relazioni che puntano davvero al vecchio id (prima la ricerca usava il
     *       nuovo id, che nessuna relazione poteva ancora avere);</li>
     *   <li>vengono aggiornate solo le entità contenitore attualmente in vigore: una relazione che
     *       punta a una versione superata non deve mai innescare un nuovo versionamento;</li>
     *   <li>la relazione viene ri-puntata al nuovo id, così non restano riferimenti obsoleti.</li>
     * </ul>
     */
    private void propagateNewIdToContainerEntities(SinergiaEntity referencedEntity, ObjectId newId, String tenantId, String currentUser) {
        ObjectId oldId = referencedEntity.getId();
        for (Content2Entity relation : content2EntityUseCase.findByReferenceId(oldId, tenantId)) {
            boolean currentContainerUpdated = false;
            for (ObjectId containerId : new ArrayList<>(relation.getChildrenIds())) {
                if (!isCurrentVersion(containerId, tenantId)) {
                    log.debug("Cascata content→entity ignorata: l'entità contenitore {} non è la versione corrente", containerId);
                    continue;
                }
                updateContainerContentReference(containerId, referencedEntity, newId, tenantId, currentUser);
                currentContainerUpdated = true;
            }

            // Relazione storica (nessun contenitore in vigore): resta com'è, la bonifica dei
            // residui è demandata allo script una tantum e non deve avvenire in linea.
            if (!currentContainerUpdated) {
                continue;
            }

            // La relazione va riletta: l'aggiornamento del contenitore ha appena riallineato
            // childrenIds alla nuova versione e la copia in memoria è ormai obsoleta.
            Content2Entity refreshedRelation;
            try {
                refreshedRelation = content2EntityUseCase.findById(relation.getId(), tenantId);
            } catch (ResourceNotFoundBusinessException ex) {
                log.warn("Relazione content→entity {} non più presente durante la cascata: aggiornamento del riferimento saltato", relation.getId());
                continue;
            }

            if (oldId.equals(refreshedRelation.getReferenceId())) {
                refreshedRelation.setReferenceId(newId);
                content2EntityUseCase.update(refreshedRelation, tenantId, currentUser);
            }
        }
    }

    private void updateContainerContentReference(ObjectId containerId, SinergiaEntity referencedEntity, ObjectId newId, String tenantId, String currentUser) {
        ObjectId oldId = referencedEntity.getId();
        SinergiaEntity container;
        try {
            container = findById(containerId, tenantId);
        } catch (ResourceNotFoundBusinessException ex) {
            log.warn("Entità contenitore {} non trovata durante la cascata content→entity: relazione ignorata", containerId);
            return;
        }
        if (container == null || container.getContents() == null) {
            return;
        }
        // FIX (Piero Geraci): salta le entità già in aggiornamento in questa catena
        // (auto-referenza o ciclo) per evitare la ricorsione infinita.
        if (!CONTENTS_UPDATE_IN_PROGRESS.get().add(container.getEntityName())) {
            return;
        }
        try {
            container.getContents()
                    .stream()
                    .filter(content -> content.getContent() != null && oldId.equals(content.getContent().getId()))
                    .findFirst()
                    .ifPresent(zoonContent -> {
                        // A content reference is also used by hierarchy creation and permissions:
                        // replacing it with an id-only reference loses the content name on every
                        // version of the contained entity.
                        Reference previous = zoonContent.getContent();
                        Multilingual label = referencedEntity.getLabelSingle();
                        zoonContent.setContent(new Reference(
                                newId, referencedEntity.getEntityName(),
                                label != null ? label.getIt() : previous.getLabelIT(),
                                label != null ? label.getEn() : previous.getLabelEN(),
                                previous.getIncludeDescendants()));
                        update(container, tenantId, currentUser);
                    });
        } finally {
            Set<String> inProgress = CONTENTS_UPDATE_IN_PROGRESS.get();
            inProgress.remove(container.getEntityName());
            // FIX (Piero Geraci): pulizia del ThreadLocal a fine catena per non lasciare
            // stato residuo sui thread riusati dal pool.
            if (inProgress.isEmpty()) {
                CONTENTS_UPDATE_IN_PROGRESS.remove();
            }
        }
    }

    private void updatePolicies(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getPolicies() == null) return;

        for (SinergiaPolicy policy : oldEntity.getPolicies()) {
            Policy2Entity relation = policy2EntityUseCase.findByPolicyId(policy.getId(), tenantId);

            if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                policy2EntityUseCase.removeChildFromPolicy(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getChildrenIds().contains(newId)) {
                policy2EntityUseCase.addChildToPolicy(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    private void updateLayouts(SinergiaEntity oldEntity, ObjectId newId, String tenantId, String currentUser) {
        if (oldEntity.getLayouts() == null) return;

        for (SinergiaLayout layout : oldEntity.getLayouts()) {
            Layout2Entity relation;
            try {
                relation = layout2EntityUseCase.findByLayoutId(layout.getId(), tenantId);
            } catch (ResourceNotFoundBusinessException ex) {
                // If the relation does not exist yet, create it with no children and proceed
                relation = layout2EntityUseCase.create(new Layout2Entity(new ObjectId(), layout.getId(), new ArrayList<>(0)), tenantId, currentUser);
            }

            if (relation.getChildrenIds().contains(oldEntity.getId()) && !oldEntity.getId().equals(newId)) {
                layout2EntityUseCase.removeChildFromLayout(relation.getId(), oldEntity.getId(), tenantId, currentUser);
            }
            if (!relation.getChildrenIds().contains(newId)) {
                layout2EntityUseCase.addChildToLayout(relation.getId(), newId, tenantId, currentUser);
            }
        }
    }

    public void updateParentId(ObjectId sinergiaEntityId, ObjectId newParentId, String tenantId, String currentUser) {

        Optional<SinergiaEntityDocument> existingDocument = mongoDbOutputPort.findById(sinergiaEntityId, tenantId, COLLECTION_NAME, SinergiaEntityDocument.class);
        if (existingDocument.isEmpty()) {
            throw new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + sinergiaEntityId, RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        SinergiaEntityDocument document = existingDocument.get();

        document.setParentId(newParentId);
        document.setCreationDate(Date.from(Instant.now()));
        document.setCreationUser(currentUser);
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));

        mongoDbOutputPort.update(document, tenantId, COLLECTION_NAME);
        SinergiaEntityDocument saved = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);
        SinergiaEntity updatedSinergiaEntity = findById(saved.getId(), tenantId);

//            TODO: Controllare type e sourceUri se passarli come parametri
        eventOutputPort.publishAndPersist(new RegisterSinergiaEntityEvent(this, updatedSinergiaEntity, "/updatedSinergiaEntity", "SinergiaEntityUpdated", tenantId, currentUser));
    }


    private void deleteAllChildrenRecursively(ObjectId id, String tenantId, String currentUser) {

        List<ObjectId> children = sinergiaEntityHierarchyListUseCase.findByEntityId(id, tenantId).getChildrenIds();

        if (children!=null) {
            while (!children.isEmpty()) {
                for (ObjectId childId : children) {
                    if (sinergiaEntityHierarchyListUseCase.findByEntityId(childId, tenantId).getChildrenIds().isEmpty()) {
                        deleteById(childId, tenantId, currentUser);
                        break;
                    }
                }
                children = sinergiaEntityHierarchyListUseCase.findByEntityId(id, tenantId).getChildrenIds();
            }
        }


    }

    private void removeEntityFromHierarchy(ObjectId id, String tenantId, String currentUser) {
        ObjectId hierarchyId = sinergiaEntityHierarchyListUseCase.findByEntityId(id, tenantId).getId();
        sinergiaEntityHierarchyListUseCase.deleteById(hierarchyId, tenantId, currentUser);

        sinergiaEntityHierarchyListUseCase.findByChildId(id, tenantId).forEach(list -> sinergiaEntityHierarchyListUseCase.removeChild(list.getId(), id, tenantId, currentUser));
    }

    private void removeEntityFromProperties(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getProperties() == null) return;

        for (SinergiaProperty property : entity.getProperties()) {
            Property2Entity relation = property2EntityUseCase.findByPropertyId(property.getId(), tenantId);
            if (relation.getEntityIds().contains(entity.getId())) {
                property2EntityUseCase.removeEntityFromProperty(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }
    }

    private void removeEntityFromJobs(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getJobs() == null) return;

        for (SinergiaJob job : entity.getJobs()) {
            Job2Entity relation = job2EntityUseCase.findByJobId(job.getId(), tenantId);
            if (relation.getChildrenIds().contains(entity.getId())) {
                job2EntityUseCase.removeEntityFromJob(relation.getId(), entity.getId(), tenantId, currentUser);
            }

            Job2ApplicationRole role = job2ApplicationRoleUseCase.findByJobIdAndEntityId(job.getId(), entity.getId(), tenantId);
            if (role != null && role.getChildrenIds() !=null) {
                for (ObjectId roleId : role.getChildrenIds()) {
                    SinergiaApplicationRole appRole = zoonApplicationRoleUseCase.findById(roleId, tenantId);
                    appRole.getSinergiaJobs().removeIf(zj -> zj.getId().equals(job.getId()));
                    appRole.setId(new ObjectId()); // Trigger versioning or cascade
                    zoonApplicationRoleUseCase.update(appRole, tenantId, currentUser);
                }
                job2ApplicationRoleUseCase.deleteById(role.getId(), tenantId, currentUser);
            }
        }
    }

    private void removeEntityFromActions(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getActions() == null) return;

        for (SinergiaAction action : entity.getActions()) {
            Action2Entity relation = action2EntityUseCase.findByActionId(action.getId(), tenantId);
            if (relation.getEntityIds().contains(entity.getId())) {
                action2EntityUseCase.removeEntityFromAction(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }
    }

    private void removeEntityFromPermissions(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getPermissions() == null) return;

        for (SinergiaPermission permission : entity.getPermissions()) {
            Permission2Entity relation = permission2EntityUseCase.findByPermissionId(permission.getId(), tenantId);
            if (relation.getChildrenIds().contains(entity.getId())) {
                permission2EntityUseCase.removeEntityFromPermission(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }
    }

    private void removeEntityFromWorkflows(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getWorkflows() == null) return;

        for (SinergiaWorkflow workflow : entity.getWorkflows()) {
            Workflow2Entity relation = workflow2EntityUseCase.findByWorkflowId(workflow.getId(), tenantId);
            if (relation.getChildrenIds().contains(entity.getId())) {
                workflow2EntityUseCase.removeChildFromWorkflow(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }
    }

    /**
     * Stacca l'entità cancellata dalle relazioni Policy2Entity: altrimenti la relazione continua a
     * puntare a una versione chiusa e chi la percorre (aggiornamento dei job nelle policy) trova un
     * riferimento non risolvibile.
     */
    private void removeEntityFromPolicies(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getPolicies() == null) return;

        for (SinergiaPolicy policy : entity.getPolicies()) {
            if (policy == null || policy.getId() == null) continue;
            Policy2Entity relation;
            try {
                relation = policy2EntityUseCase.findByPolicyId(policy.getId(), tenantId);
            } catch (ResourceNotFoundBusinessException e) {
                log.warn("Cancellazione entità {}: relazione della policy {} assente, nulla da staccare",
                        entity.getId(), policy.getId());
                continue;
            }
            if (relation.getChildrenIds() != null && relation.getChildrenIds().contains(entity.getId())) {
                policy2EntityUseCase.removeChildFromPolicy(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }
    }

    private void removeEntityFromContents(SinergiaEntity entity, String tenantId, String currentUser) {
        if (entity.getContents() == null) return;

        for (SinergiaContent content : entity.getContents()) {
            Content2Entity relation = content2EntityUseCase.findByContentId(content.getId(), tenantId);
            if (relation.getChildrenIds().contains(entity.getId())) {
                content2EntityUseCase.removeChildFromContent(relation.getId(), entity.getId(), tenantId, currentUser);
            }
        }

        List<Content2Entity> byReferenceId = content2EntityUseCase.findByReferenceId(entity.getId(), tenantId);
        for (Content2Entity relation : byReferenceId) {
            relation.getChildrenIds().forEach(relationId -> {
                SinergiaEntity sinergiaEntity = findById(relationId, tenantId);
                boolean removed = sinergiaEntity.getContents().removeIf(content -> content.getId().equals(relation.getId()));
                if (removed) {
                    update(sinergiaEntity, tenantId, currentUser);
                }
            });
        }
    }


    private void publishEvent(SinergiaEntity entity, String path, String eventName, String tenantId, String user) {
        eventOutputPort.publishAndPersist(new RegisterSinergiaEntityEvent(this, entity, path, eventName, tenantId, user));
    }

}
