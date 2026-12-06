package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.ItemHierarchyRepairResult;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTAINER_NOT_EMPTY_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_ADDABLE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_REMOVABLE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_TYPE_NOT_ADMITTED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_CYCLE_DETECTED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_MAX_DEPTH_EXCEEDED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_SOURCE_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ITEM_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_ALREADY_PRIMARY_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_ITEM_IS_FOLDER_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_LIMIT_EXCEEDED_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_TARGET_NOT_FOLDER_ERROR_CODE;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_ANCESTORS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.FIELD_ZOON_LINKED_FOLDER_IDS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;

/**
 * Spostamento di un item nella gerarchia a cartelle (Fase 5) e riparazione delle catene
 * {@code sinergiaAncestors}.
 *
 * <p>Riusa gli stessi criteri di risoluzione fail-closed della Fase 4
 * ({@link ItemSaveService}): fan-out sulle collection delle entità applicative non di sistema
 * per risolvere un item per {@code _id} senza conoscerne a priori l'entità, e ammissibilità del
 * tipo tramite i {@code contents} con {@code byReference = true} dell'entità del nuovo padre.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ItemHierarchyMoveService implements ItemHierarchyMoveUseCase {

    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper itemDocumentMapper;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    /** Permessi effettivi (addable/removable) sui contenitori coinvolti nello spostamento. */
    private final ItemUseCase itemUseCase;

    /** Stessa property configurabile della Fase 4: {@code sinergia.engine.config.hierarchy.max-depth}. */
    @Value("${sinergia.engine.config.hierarchy.max-depth}")
    private int hierarchyMaxDepth;

    /** Numero massimo di cartelle collegate (oltre al padre principale) per item. */
    @Value("${sinergia.engine.config.hierarchy.max-linked-folders:20}")
    private int maxLinkedFolders;

    /** Un solo record trovato per volta durante il fan-out: documento più collection di provenienza. */
    private record ResolvedItem(ItemDocument document, String collectionName) {
    }

    @Override
    public Item linkItemToFolder(String itemId, String folderId, String tenantId, Map<String, Object> currentUserInfo) {
        List<String> candidates = resolveCandidateCollections(tenantId);
        ResolvedItem source = resolveLinkSource(itemId, tenantId, candidates);
        String sourceEntityName = resolveEntityName(source.document());
        if (isFolderEntity(sourceEntityName, tenantId)) {
            throw new BusinessRuleViolationException("A folder cannot be linked to additional folders: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_ITEM_IS_FOLDER_ERROR_CODE);
        }
        ObjectId folderObjectId = parseFolderId(folderId);
        ResolvedItem folder = findAcrossCollections(folderObjectId, tenantId, candidates);
        String folderEntityName = folder != null ? resolveEntityName(folder.document()) : null;
        SinergiaEntity folderEntity = folderEntityName != null
                ? sinergiaEntityUseCase.findByNameLastVersion(folderEntityName, tenantId) : null;
        if (folderEntity == null || !folderEntity.isSinergiaFolder()) {
            throw new BusinessRuleViolationException("Link target is not a folder: " + folderId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_TARGET_NOT_FOLDER_ERROR_CODE);
        }
        if (folderObjectId.equals(source.document().getSinergiaParentId())) {
            throw new BusinessRuleViolationException("Folder is already the primary parent of item: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_ALREADY_PRIMARY_ERROR_CODE);
        }
        boolean admitted = folderEntity.getContents() != null && folderEntity.getContents().stream()
                .filter(content -> Boolean.TRUE.equals(content.getByReference()))
                .map(SinergiaContent::getContent)
                .filter(Objects::nonNull)
                .anyMatch(content -> Objects.equals(
                        HierarchyContentResolver.name(content, tenantId, sinergiaEntityUseCase), sourceEntityName));
        if (!admitted) {
            throw new BusinessRuleViolationException("Entity '" + sourceEntityName
                    + "' is not an admitted byReference content of folder entity '" + folderEntityName + "'",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_TYPE_NOT_ADMITTED_ERROR_CODE);
        }
        List<ObjectId> current = source.document().getSinergiaLinkedFolderIds() != null
                ? source.document().getSinergiaLinkedFolderIds() : new ArrayList<>();
        if (current.contains(folderObjectId)) {
            return itemDocumentMapper.outputObj2DomainObj(source.document());
        }
        if (current.size() >= maxLinkedFolders) {
            throw new BusinessRuleViolationException("Maximum number of linked folders (" + maxLinkedFolders
                    + ") exceeded for item: " + itemId, BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_LIMIT_EXCEEDED_ERROR_CODE);
        }
        ItemPermissionsDTO folderPermissions = itemUseCase.getEffectiveItemPermissions(
                folderId, tenantId, folderEntityName + INSTANCES, currentUserInfo);
        if (folderPermissions.getAddable() == null || !folderPermissions.getAddable().contains(sourceEntityName)) {
            throw new BusinessRuleViolationException("Content type '" + sourceEntityName
                    + "' is not addable by the current user on folder '" + folderId + "'",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_ADDABLE_ERROR_CODE);
        }
        requireItemAccess(source, sourceEntityName, tenantId, currentUserInfo);

        mongoDbOutputPort.addIdToField(source.document().getId(), folderObjectId, FIELD_ZOON_LINKED_FOLDER_IDS,
                tenantId, source.collectionName(), currentUsername(currentUserInfo));
        List<ObjectId> updated = new ArrayList<>(current);
        updated.add(folderObjectId);
        source.document().setSinergiaLinkedFolderIds(updated);
        return itemDocumentMapper.outputObj2DomainObj(source.document());
    }

    @Override
    public Item unlinkItemFromFolder(String itemId, String folderId, String tenantId, Map<String, Object> currentUserInfo) {
        List<String> candidates = resolveCandidateCollections(tenantId);
        ResolvedItem source = resolveLinkSource(itemId, tenantId, candidates);
        ObjectId folderObjectId = parseFolderId(folderId);
        List<ObjectId> current = source.document().getSinergiaLinkedFolderIds() != null
                ? source.document().getSinergiaLinkedFolderIds() : new ArrayList<>();
        if (!current.contains(folderObjectId)) {
            // Idempotente: già non collegato.
            return itemDocumentMapper.outputObj2DomainObj(source.document());
        }
        String sourceEntityName = resolveEntityName(source.document());
        // Se la cartella non esiste più (o non è risolvibile) il collegamento è un residuo: si
        // può togliere dopo aver verificato l'accesso all'item. Se esiste serve "removable".
        ResolvedItem folder = findAcrossCollections(folderObjectId, tenantId, candidates);
        String folderEntityName = folder != null ? resolveEntityName(folder.document()) : null;
        if (folderEntityName != null) {
            ItemPermissionsDTO folderPermissions = itemUseCase.getEffectiveItemPermissions(
                    folderId, tenantId, folderEntityName + INSTANCES, currentUserInfo);
            if (folderPermissions.getRemovable() == null || !folderPermissions.getRemovable().contains(sourceEntityName)) {
                throw new BusinessRuleViolationException("Content type '" + sourceEntityName
                        + "' is not removable by the current user from folder '" + folderId + "'",
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_REMOVABLE_ERROR_CODE);
            }
        }
        requireItemAccess(source, sourceEntityName, tenantId, currentUserInfo);
        mongoDbOutputPort.removeIdFromField(source.document().getId(), folderObjectId, FIELD_ZOON_LINKED_FOLDER_IDS,
                tenantId, source.collectionName(), currentUsername(currentUserInfo));
        List<ObjectId> updated = new ArrayList<>(current);
        updated.remove(folderObjectId);
        source.document().setSinergiaLinkedFolderIds(updated);
        return itemDocumentMapper.outputObj2DomainObj(source.document());
    }

    private ResolvedItem resolveLinkSource(String itemId, String tenantId, List<String> candidates) {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        ResolvedItem source = findAcrossCollections(new ObjectId(itemId), tenantId, candidates);
        if (source == null) {
            throw new BusinessRuleViolationException("Hierarchy link source not found: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_SOURCE_NOT_FOUND_ERROR_CODE);
        }
        return source;
    }

    private ObjectId parseFolderId(String folderId) {
        if (folderId == null || !ObjectId.isValid(folderId)) {
            throw new BusinessRuleViolationException("Link target is not a folder: " + folderId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_LINK_TARGET_NOT_FOLDER_ERROR_CODE);
        }
        return new ObjectId(folderId);
    }

    private boolean isFolderEntity(String entityName, String tenantId) {
        SinergiaEntity entity = entityName != null ? sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId) : null;
        return entity != null && entity.isSinergiaFolder();
    }

    /** Il profilo deve poter vedere l'item (ricerca con ACE, fail-closed). */
    private void requireItemAccess(ResolvedItem source, String entityName, String tenantId, Map<String, Object> currentUserInfo) {
        if (!itemUseCase.isItemAccessible(source.document().getId().toHexString(), entityName, tenantId, currentUserInfo)) {
            throw new BusinessRuleViolationException("Item not accessible by the current user: " + source.document().getId(),
                    BUSINESS_RULE_VIOLATION_HIERARCHY_SOURCE_NOT_FOUND_ERROR_CODE);
        }
    }

    private String currentUsername(Map<String, Object> currentUserInfo) {
        Object user = currentUserInfo != null ? currentUserInfo.get(CURRENT_USER) : null;
        return user != null ? String.valueOf(user) : null;
    }

    @Override
    public Item moveItem(String itemId, String newParentId, String tenantId, Map<String, Object> currentUserInfo) {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        List<String> candidateCollections = resolveCandidateCollections(tenantId);

        ObjectId sourceId = new ObjectId(itemId);
        ResolvedItem source = findAcrossCollections(sourceId, tenantId, candidateCollections);
        if (source == null) {
            throw new BusinessRuleViolationException(
                    "Hierarchy move source not found: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_SOURCE_NOT_FOUND_ERROR_CODE);
        }

        ObjectId newParentObjectId = null;
        List<ObjectId> newAncestors = new ArrayList<>();
        if (newParentId != null && !newParentId.isBlank()) {
            if (!ObjectId.isValid(newParentId)) {
                throw new BusinessRuleViolationException(
                        "Hierarchy move target not found: " + newParentId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE);
            }
            newParentObjectId = new ObjectId(newParentId);
            if (newParentObjectId.equals(sourceId)) {
                throw new BusinessRuleViolationException(
                        "Cannot move item under itself: " + itemId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CYCLE_DETECTED_ERROR_CODE);
            }

            ResolvedItem target = findAcrossCollections(newParentObjectId, tenantId, candidateCollections);
            if (target == null) {
                throw new BusinessRuleViolationException(
                        "Hierarchy move target not found: " + newParentId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE);
            }
            List<ObjectId> targetAncestors = target.document().getSinergiaAncestors() != null
                    ? target.document().getSinergiaAncestors() : new ArrayList<>();
            // Ciclo: spostare un nodo dentro un proprio discendente. Una singola verifica di
            // appartenenza sulla catena antenati del target, senza risalita applicativa.
            if (targetAncestors.contains(sourceId)) {
                throw new BusinessRuleViolationException(
                        "Cannot move item " + itemId + " under its own descendant " + newParentId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CYCLE_DETECTED_ERROR_CODE);
            }

            String targetEntityName = resolveEntityName(target.document());
            SinergiaEntity targetEntity = targetEntityName != null
                    ? sinergiaEntityUseCase.findByNameLastVersion(targetEntityName, tenantId) : null;
            if (targetEntity == null) {
                throw new BusinessRuleViolationException(
                        "Hierarchy move target entity not resolvable for item: " + newParentId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_PARENT_NOT_FOUND_ERROR_CODE);
            }
            String sourceEntityName = resolveEntityName(source.document());
            boolean admitted = targetEntity.getContents() != null && targetEntity.getContents().stream()
                    .filter(content -> Boolean.TRUE.equals(content.getByReference()))
                    .map(SinergiaContent::getContent)
                    .filter(Objects::nonNull)
                    .anyMatch(content -> Objects.equals(
                            HierarchyContentResolver.name(content, tenantId, sinergiaEntityUseCase), sourceEntityName));
            if (!admitted) {
                throw new BusinessRuleViolationException(
                        "Entity '" + sourceEntityName + "' is not an admitted byReference content of parent entity '"
                                + targetEntityName + "'",
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_TYPE_NOT_ADMITTED_ERROR_CODE);
            }

            // Ammissibilità strutturale verificata: resta da verificare se QUESTO utente può
            // aggiungere QUESTO tipo sul contenitore destinazione. Fail-closed, stessa logica di
            // ItemSaveService#applyHierarchyOnCreate.
            ItemPermissionsDTO targetPermissions = itemUseCase.getEffectiveItemPermissions(
                    newParentId, tenantId, targetEntityName + INSTANCES, currentUserInfo);
            if (targetPermissions.getAddable() == null || !targetPermissions.getAddable().contains(sourceEntityName)) {
                throw new BusinessRuleViolationException(
                        "Content type '" + sourceEntityName + "' is not addable by the current user on target parent '"
                                + newParentId + "'",
                        BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_ADDABLE_ERROR_CODE);
            }

            newAncestors = new ArrayList<>(targetAncestors);
            newAncestors.add(newParentObjectId);
        }

        // Se il nodo aveva già un padre, spostarlo via richiede il permesso "removable" su quel
        // padre per il tipo del nodo: altrimenti chi non può rimuovere un contenuto potrebbe
        // comunque farlo sparire dalla cartella spostandolo altrove.
        ObjectId existingParentId = source.document().getSinergiaParentId();
        if (existingParentId != null) {
            ResolvedItem existingParent = findAcrossCollections(existingParentId, tenantId, candidateCollections);
            if (existingParent != null) {
                String existingParentEntityName = resolveEntityName(existingParent.document());
                if (existingParentEntityName != null) {
                    String movedEntityName = resolveEntityName(source.document());
                    ItemPermissionsDTO oldParentPermissions = itemUseCase.getEffectiveItemPermissions(
                            existingParentId.toHexString(), tenantId, existingParentEntityName + INSTANCES, currentUserInfo);
                    if (oldParentPermissions.getRemovable() == null || !oldParentPermissions.getRemovable().contains(movedEntityName)) {
                        throw new BusinessRuleViolationException(
                                "Content type '" + movedEntityName + "' is not removable by the current user from its current parent '"
                                        + existingParentId + "'",
                                BUSINESS_RULE_VIOLATION_HIERARCHY_CONTENT_NOT_REMOVABLE_ERROR_CODE);
                    }
                }
            }
        }

        List<ObjectId> oldAncestors = source.document().getSinergiaAncestors() != null
                ? source.document().getSinergiaAncestors() : new ArrayList<>();
        ObjectId oldParentId = source.document().getSinergiaParentId();
        if (newAncestors.equals(oldAncestors) && Objects.equals(newParentObjectId, oldParentId)) {
            // No-op: già nella posizione richiesta. Idempotente, nessuna scrittura necessaria.
            return itemDocumentMapper.outputObj2DomainObj(source.document());
        }

        if (newAncestors.size() > hierarchyMaxDepth) {
            throw new BusinessRuleViolationException(
                    "Hierarchy max depth (" + hierarchyMaxDepth + ") exceeded for moved item: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_MAX_DEPTH_EXCEEDED_ERROR_CODE);
        }

        // Prefisso sostituito in ogni discendente: oldAncestors + [sourceId] diventa
        // newAncestors + [sourceId]; il resto della catena di ciascun discendente resta invariato.
        List<ObjectId> newPrefix = new ArrayList<>(newAncestors);
        newPrefix.add(sourceId);
        int oldPrefixSize = oldAncestors.size() + 1;

        List<ResolvedItem> descendants = findDescendantsAcrossCollections(sourceId, tenantId, candidateCollections);

        // Validazione di tutti i discendenti PRIMA di scrivere qualunque documento: un solo
        // discendente troppo profondo dopo lo spostamento blocca l'intera operazione.
        List<List<ObjectId>> recomputedAncestors = new ArrayList<>(descendants.size());
        for (ResolvedItem descendant : descendants) {
            List<ObjectId> currentChain = descendant.document().getSinergiaAncestors() != null
                    ? descendant.document().getSinergiaAncestors() : new ArrayList<>();
            List<ObjectId> suffix = currentChain.size() > oldPrefixSize
                    ? new ArrayList<>(currentChain.subList(oldPrefixSize, currentChain.size()))
                    : new ArrayList<>();
            List<ObjectId> recomputed = new ArrayList<>(newPrefix);
            recomputed.addAll(suffix);
            if (recomputed.size() > hierarchyMaxDepth) {
                throw new BusinessRuleViolationException(
                        "Hierarchy max depth (" + hierarchyMaxDepth + ") exceeded for descendant "
                                + descendant.document().getId() + " after moving " + itemId,
                        BUSINESS_RULE_VIOLATION_HIERARCHY_MAX_DEPTH_EXCEEDED_ERROR_CODE);
            }
            recomputedAncestors.add(recomputed);
        }

        // sinergiaParentId è la fonte di verità: si scrive per primo. Se il processo si interrompe
        // dopo questo punto, il sottoalbero resta con sinergiaAncestors non allineato ma il job di
        // riparazione lo ricostruisce da sinergiaParentId senza perdere la posizione del nodo spostato.
        String currentUser = currentUserInfo != null ? (String) currentUserInfo.get(CURRENT_USER) : null;
        source.document().setSinergiaParentId(newParentObjectId);
        source.document().setSinergiaAncestors(newAncestors);
        // Spostare un item in una cartella già collegata la rende padre principale: il
        // collegamento sparisce dall'elenco (un item non ha la stessa cartella nei due ruoli).
        if (newParentObjectId != null && source.document().getSinergiaLinkedFolderIds() != null
                && source.document().getSinergiaLinkedFolderIds().contains(newParentObjectId)) {
            List<ObjectId> remaining = new ArrayList<>(source.document().getSinergiaLinkedFolderIds());
            remaining.removeIf(newParentObjectId::equals);
            source.document().setSinergiaLinkedFolderIds(remaining);
        }
        if (currentUser != null) {
            source.document().setModificationUser(currentUser);
        }
        source.document().setModificationDate(Date.from(Instant.now()));
        mongoDbOutputPort.update(source.document(), tenantId, source.collectionName());

        for (int i = 0; i < descendants.size(); i++) {
            ResolvedItem descendant = descendants.get(i);
            List<ObjectId> recomputed = recomputedAncestors.get(i);
            if (recomputed.equals(descendant.document().getSinergiaAncestors())) {
                continue;
            }
            descendant.document().setSinergiaAncestors(recomputed);
            mongoDbOutputPort.update(descendant.document(), tenantId, descendant.collectionName());
        }

        log.info("ItemHierarchyMoveService: item {} spostato sotto {} (discendenti riallineati: {}).",
                itemId, newParentId, descendants.size());
        return itemDocumentMapper.outputObj2DomainObj(source.document());
    }

    @Override
    public ItemHierarchyRepairResult repairHierarchyChains(String tenantId) {
        ItemHierarchyRepairResult result = new ItemHierarchyRepairResult();
        List<String> candidateCollections = resolveCandidateCollections(tenantId);

        // Indice id -> (documento, collection) su tutte le collection candidate, per risolvere i
        // padri senza rifare un fan-out per ogni singolo item.
        Map<String, ResolvedItem> byId = new java.util.HashMap<>();
        for (String collectionName : candidateCollections) {
            SearchCriteria all = new SearchCriteria();
            all.setPageNumber(0);
            all.setPageSize(Integer.MAX_VALUE);
            all.setFilters(new ArrayList<>());
            List<ItemDocument> documents = mongoDbOutputPort
                    .search(all, tenantId, collectionName, ItemDocument.class).getItems();
            if (documents == null) {
                continue;
            }
            for (ItemDocument document : documents) {
                if (document.getId() != null) {
                    byId.put(document.getId().toHexString(), new ResolvedItem(document, collectionName));
                }
            }
        }

        for (ResolvedItem resolved : byId.values()) {
            result.incrementInspected();
            List<ObjectId> recomputed = recomputeAncestorsFromParentChain(resolved.document(), byId, result);
            if (recomputed == null) {
                // Padre non risolvibile: segnalato come orfano, sinergiaAncestors non toccato.
                continue;
            }
            List<ObjectId> current = resolved.document().getSinergiaAncestors() != null
                    ? resolved.document().getSinergiaAncestors() : new ArrayList<>();
            if (!recomputed.equals(current)) {
                resolved.document().setSinergiaAncestors(recomputed);
                mongoDbOutputPort.update(resolved.document(), tenantId, resolved.collectionName());
                result.incrementRepaired();
            }
        }
        for (ResolvedItem resolved : byId.values()) {
            List<ObjectId> links = resolved.document().getSinergiaLinkedFolderIds();
            if (links == null || links.isEmpty()) {
                continue;
            }
            List<ObjectId> cleaned = new ArrayList<>();
            for (ObjectId link : links) {
                boolean folderExists = link != null && byId.containsKey(link.toHexString());
                if (folderExists && !link.equals(resolved.document().getSinergiaParentId()) && !cleaned.contains(link)) {
                    cleaned.add(link);
                }
            }
            if (cleaned.size() != links.size()) {
                resolved.document().setSinergiaLinkedFolderIds(cleaned);
                mongoDbOutputPort.update(resolved.document(), tenantId, resolved.collectionName());
                result.addLinkRepair(links.size() - cleaned.size());
            }
        }
        log.info("ItemHierarchyMoveService: riparazione catene completata (tenant={}, ispezionati={}, riparati={}, orfani={}, collegamenti rimossi={}).",
                tenantId, result.getInspected(), result.getRepaired(), result.getOrphanedItemIds().size(),
                result.getLinksRemoved());
        return result;
    }

    @Override
    public int deleteItemHierarchy(String itemId, boolean cascade, String tenantId, Map<String, Object> currentUserInfo) {
        if (itemId == null || !ObjectId.isValid(itemId)) {
            throw new ResourceNotFoundBusinessException("ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        List<String> candidateCollections = resolveCandidateCollections(tenantId);
        ObjectId sourceId = new ObjectId(itemId);
        ResolvedItem source = findAcrossCollections(sourceId, tenantId, candidateCollections);
        if (source == null) {
            throw new BusinessRuleViolationException(
                    "Hierarchy delete source not found: " + itemId,
                    BUSINESS_RULE_VIOLATION_HIERARCHY_SOURCE_NOT_FOUND_ERROR_CODE);
        }

        // Discendenti selezionati in un colpo solo via sinergiaAncestors, senza filtro ACE: chi non
        // vede un figlio per ACE non deve comunque riuscire a cancellare il padre nascondendolo.
        List<ResolvedItem> descendants = findDescendantsAcrossCollections(sourceId, tenantId, candidateCollections);
        if (!descendants.isEmpty() && !cascade) {
            throw new BusinessRuleViolationException(
                    "Cannot delete item " + itemId + ": it still has " + descendants.size()
                            + " descendant(s); pass cascade=true to delete the whole subtree",
                    BUSINESS_RULE_VIOLATION_HIERARCHY_CONTAINER_NOT_EMPTY_ERROR_CODE);
        }

        String currentUser = currentUserInfo != null ? (String) currentUserInfo.get(CURRENT_USER) : null;
        int deletedCount = 0;
        // Discendenti prima del nodo radice: irrilevante per la cancellazione logica (nessun
        // vincolo referenziale fra loro), ma tiene l'ordine coerente con una futura cascata fisica.
        for (ResolvedItem descendant : descendants) {
            mongoDbOutputPort.logicalDelete(descendant.document().getId(), tenantId, descendant.collectionName(), currentUser);
            deletedCount++;
        }
        mongoDbOutputPort.logicalDelete(sourceId, tenantId, source.collectionName(), currentUser);
        deletedCount++;

        // Prima le cancellazioni, poi la pulizia: i discendenti cancellati sono solo quelli
        // principali (catena antenati); gli item soltanto collegati alle cartelle rimosse
        // restano dove sono e perdono il collegamento.
        List<ObjectId> deletedIds = new ArrayList<>();
        deletedIds.add(sourceId);
        descendants.forEach(descendant -> deletedIds.add(descendant.document().getId()));
        HierarchyLinkCleanup.removeLinksTo(deletedIds, tenantId, sinergiaEntityUseCase, mongoDbOutputPort);

        log.info("ItemHierarchyMoveService: item {} cancellato (cascade={}, discendenti cancellati: {}).",
                itemId, cascade, descendants.size());
        return deletedCount;
    }

    /**
     * Ricalcola la catena antenati di {@code document} risalendo {@code sinergiaParentId} finché non
     * raggiunge la radice, usando l'indice {@code byId} già caricato in memoria. Restituisce
     * {@code null} — e registra l'orfano nel risultato — se un padre della catena non risolve.
     */
    private List<ObjectId> recomputeAncestorsFromParentChain(ItemDocument document, Map<String, ResolvedItem> byId,
            ItemHierarchyRepairResult result) {
        List<ObjectId> chain = new ArrayList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();
        ObjectId parentId = document.getSinergiaParentId();
        while (parentId != null) {
            String parentHex = parentId.toHexString();
            if (!visited.add(parentHex)) {
                // Ciclo pre-esistente nei dati: non risalire all'infinito, segnala come orfano.
                result.addOrphan(document.getId() != null ? document.getId().toHexString() : "unknown");
                return null;
            }
            ResolvedItem parent = byId.get(parentHex);
            if (parent == null) {
                result.addOrphan(document.getId() != null ? document.getId().toHexString() : "unknown");
                return null;
            }
            chain.add(0, parentId);
            parentId = parent.document().getSinergiaParentId();
        }
        return chain;
    }

    private String resolveEntityName(ItemDocument document) {
        Object entityNameObj = document.getData() != null ? document.getData().get(PROPERTY_ENTITY_NAME) : null;
        return entityNameObj != null ? String.valueOf(entityNameObj) : null;
    }

    @Override
    public long removeLinksToDeletedFolders(java.util.Collection<ObjectId> folderIds, String tenantId) {
        return HierarchyLinkCleanup.removeLinksTo(folderIds, tenantId, sinergiaEntityUseCase, mongoDbOutputPort);
    }

    @Override
    public List<DescendantRef> findDescendants(ObjectId itemId, String tenantId) {
        return findDescendantsAcrossCollections(itemId, tenantId, resolveCandidateCollections(tenantId)).stream()
                .map(r -> new DescendantRef(r.document().getId(), r.collectionName(),
                        r.document().getSinergiaAncestors() != null ? r.document().getSinergiaAncestors().size() : 0))
                .toList();
    }

    private List<String> resolveCandidateCollections(String tenantId) {
        List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        if (entities == null) {
            return List.of();
        }
        return entities.stream()
                .filter(e -> !e.isSystemEntity())
                .map(e -> e.getEntityName() + INSTANCES)
                .distinct()
                .toList();
    }

    private ResolvedItem findAcrossCollections(ObjectId id, String tenantId, List<String> candidateCollections) {
        for (String collectionName : candidateCollections) {
            ItemDocument found = mongoDbOutputPort
                    .findByIdNotDeleted(id, tenantId, collectionName, ItemDocument.class)
                    .orElse(null);
            if (found != null) {
                return new ResolvedItem(found, collectionName);
            }
        }
        return null;
    }

    private List<ResolvedItem> findDescendantsAcrossCollections(ObjectId nodeId, String tenantId,
            List<String> candidateCollections) {
        List<ResolvedItem> descendants = new ArrayList<>();
        for (String collectionName : candidateCollections) {
            SearchCriteria criteria = new SearchCriteria();
            criteria.setPageNumber(0);
            criteria.setPageSize(Integer.MAX_VALUE);
            SearchFilter filter = new SearchFilter();
            filter.setFieldName(FIELD_ZOON_ANCESTORS);
            filter.setOperationType(EQ);
            filter.setLogicalCondition(AND);
            filter.setValue(nodeId);
            criteria.setFilters(new ArrayList<>(List.of(filter)));
            List<ItemDocument> found = mongoDbOutputPort
                    .search(criteria, tenantId, collectionName, ItemDocument.class).getItems();
            if (found == null) {
                continue;
            }
            for (ItemDocument document : found) {
                descendants.add(new ResolvedItem(document, collectionName));
            }
        }
        return descendants;
    }
}
