package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;

import java.util.*;

import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.OR;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.CONTAINS;
import static it.csa.sinergia.engine.domain.model.search.SearchSortDirection.DESC;
import static it.csa.sinergia.engine.domain.model.search.SearchType.NORMAL;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;

@RequiredArgsConstructor
public class NoteAndAttachmentService implements NoteAndAttachmentUseCase {

    private final SinergiaSDKUseCase sinergiaSDKUseCase;
    private final AssetUseCase assetUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final ItemUseCase itemUseCase;
    private final ItemDocumentMapper itemDocumentMapper;
    private final MongoDbFileManagementOutputPort fileManagementOutputPort;

    @Value("${sinergia.engine.config.search.page-size}")
    private int pageSize;

    @Value("${sinergia.engine.config.search.page-number}")
    private int pageNumber;

    @Value("${keycloak.username-claim-name}")
    private String usernameClaimName;
    private final String COLLECTION_NAME_NOTE = ZOON_NOTE + INSTANCES;

    @Override
    public Object createNote(String itemId, LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo, String collectionName) {
        Item note = new Item();
        note.setTenantId(tenantId);
        note.setCurrentUserInfo(currentUserInfo);
        ItemDTO itemDTO = new ItemDTO();
        LinkedHashMap<String, Object> noteData = createNoteData((String) currentUserInfo.get(CURRENT_USER), noteMap, itemId, tenantId, collectionName);
        itemDTO.setData(noteData);
        note.setItemDTO(itemDTO);
        Item itemNote = createTechnicalItem(note, COLLECTION_NAME_NOTE);
        appendTechnicalItemToParent(itemId, tenantId, collectionName, itemNote, COLLECTION_NAME_NOTE);
        return Map.of(PROPERTY_ITEM_ID, itemNote.getId().toHexString());
    }

    private LinkedHashMap<String, Object> createNoteData(String creatorUser, LinkedHashMap<String, Object> noteMap, String itemId, String tenantId, String collectionName) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ITEM_ID, null);
        data.put(PROPERTY_FAVORITE, "0");
        data.put(PROPERTY_HAS_COLLABORATOR, "0");
        data.put(PROPERTY_IS_COLLABORATOR, "0");
        data.put(PROPERTY_MATCHING_SEARCH, List.of());
        data.put(PROPERTY_ENTITY_NAME, ZOON_NOTE);
        data.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new Multilingual(ZOON_NOTE_LABEL));
        data.put(PROPERTY_REPR, new Multilingual(ZOON_NOTE_LABEL));
        data.put(PROPERTY_TITLE, noteMap.get(PROPERTY_TITLE));
        data.put(PROPERTY_DESCRIPTION, noteMap.get(PROPERTY_DESCRIPTION));
        data.put(CREATOR_USER, creatorUser);
        data.put(PROPERTY_TEXT, noteMap.get(PROPERTY_TEXT));
        data.put(PROPERTY_PINNED, null);

        data.put(PROPERTY_ITEMS, itemId != null ? List.of(getWeakReferenceMapByItemId(itemId, tenantId, collectionName)) : List.of());
        Map<String, Object> workflowMap = Map.of();
        data.put(PROPERTY_WORKFLOW, List.of(workflowMap));
        return data;
    }

    private LinkedHashMap<String, Object> getWeakReferenceMapByItemId(String itemId, String tenantId, String collectionName) {
        LinkedHashMap<String, Object> weakReferenceMap = new LinkedHashMap();
        weakReferenceMap.put(PROPERTY_ITEM_ID, itemId);
        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        String entityName = (String) itemDocument.getData().get(PROPERTY_ENTITY_NAME);
        SinergiaEntity sinergiaEntity = entityName != null && !entityName.isBlank()
                ? sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId)
                : sinergiaEntityUseCase.findById(itemDocument.getSinergiaEntityModelId(), tenantId);
        weakReferenceMap.put(PROPERTY_ENTITY_NAME, sinergiaEntity.getEntityName());
        weakReferenceMap.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, sinergiaEntity.getLabelSingle());
        weakReferenceMap.put(PROPERTY_REPR, new Multilingual(itemDocument.getTitle()));
        return weakReferenceMap;
    }

    @Override
    public Object createNote(LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo) {
        return createNote(null, noteMap, tenantId, currentUserInfo, ZOON_NOTE + INSTANCES);
    }

    @Override
    public Object getNoteById(String itemId, String tenantId) {
        ItemDocument noteDocument = itemUseCase.getItemDocument(itemId, tenantId, COLLECTION_NAME_NOTE);
        LinkedHashMap<String, Object> note = new LinkedHashMap<>();
        note.put(PROPERTY_ITEM_ID, noteDocument.getId().toHexString());
        LinkedHashMap<String, Object> data = noteDocument.getData();
        note.put(PROPERTY_TITLE, data.get(PROPERTY_TITLE));
        note.put(PROPERTY_DESCRIPTION, data.get(PROPERTY_DESCRIPTION));
        note.put(PROPERTY_LAST_MODIFIED, data.get(PROPERTY_LAST_MODIFIED));
        note.put(PROPERTY_FAVORITE, data.get(PROPERTY_FAVORITE));
        note.put(PROPERTY_PINNED, data.get(PROPERTY_PINNED));
        note.put(PROPERTY_LAST_MODIFIED_BY, data.get(PROPERTY_LAST_MODIFIED_BY));
        note.put(PROPERTY_ITEMS, data.get(PROPERTY_ITEMS));
        return note;
    }

    @Override
    public Object updateNote(String noteId, LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo, String parentItemId, String parentCollectionName) {
        ItemDocument noteDocument = itemUseCase.getItemDocument(noteId, tenantId, COLLECTION_NAME_NOTE);
        LinkedHashMap<String, Object> data = noteDocument.getData();
        data.put(PROPERTY_TITLE, noteMap.get(PROPERTY_TITLE));
        data.put(PROPERTY_DESCRIPTION, noteMap.get(PROPERTY_DESCRIPTION));
        data.put(PROPERTY_TEXT, noteMap.get(PROPERTY_TEXT));
        data.put(PROPERTY_PINNED, noteMap.get(PROPERTY_PINNED));
        // The note edit form never sends "items": it is the note's own back-reference to the
        // parent item(s) it is attached to, set only at creation/attach time. Overwriting it with
        // the client's (absent) value would silently sever the link used by syncTechnicalItemToParents
        // and by any future re-attachment, so it is only replaced when the caller explicitly sends it.
        if (noteMap.containsKey(PROPERTY_ITEMS)) {
            data.put(PROPERTY_ITEMS, noteMap.get(PROPERTY_ITEMS));
        }
        Item note = itemDocumentMapper.outputObj2DomainObj(noteDocument);
        note.setCurrentUserInfo(currentUserInfo);
        Item updatedNote = sinergiaSDKUseCase.updateItem(note);
        syncTechnicalItemToParents(updatedNote, tenantId, parentItemId, parentCollectionName);
        return Map.of(PROPERTY_ITEM_ID, noteId);
    }

    /**
     * The notes/attachments list ({@link #getNotesAndAttachments}) is rendered from a
     * denormalized copy embedded in each parent item's data.sinergiaFileAsset.asset.assetList,
     * not from the technical item's own collection. A field update on the note or attachment
     * must be propagated to every parent that embeds it, or the UI keeps showing the
     * pre-update values even though the underlying document was saved correctly.
     * <p>
     * The note's own {@code items} back-reference is the primary source of parents to sync,
     * but it can be null on notes created/edited before that link was preserved correctly.
     * When the caller (the panel the user is editing from) knows which parent item it is
     * editing the note from, it passes that itemId/collectionName directly so the sync still
     * reaches the parent the user is looking at, even if the note's own backlink is broken.
     */
    private void syncTechnicalItemToParents(Item technicalItem, String tenantId, String parentItemId, String parentCollectionName) {
        Set<String> syncedParentIds = new HashSet<>();
        Object itemsValue = technicalItem.getItemDTO().getData().get(PROPERTY_ITEMS);
        for (Object reference : asList(itemsValue)) {
            if (!(reference instanceof Map<?, ?> referenceMap)) {
                continue;
            }
            Object refParentItemId = referenceMap.get(PROPERTY_ITEM_ID);
            Object parentEntityName = referenceMap.get(PROPERTY_ENTITY_NAME);
            if (!(refParentItemId instanceof String parentId) || !(parentEntityName instanceof String entityName) || entityName.isBlank()) {
                continue;
            }
            replaceTechnicalItemInParent(parentId, tenantId, entityName + INSTANCES, technicalItem);
            syncedParentIds.add(parentId);
        }
        if (parentItemId != null && !parentItemId.isBlank() && parentCollectionName != null && !parentCollectionName.isBlank()
                && !syncedParentIds.contains(parentItemId)) {
            replaceTechnicalItemInParent(parentItemId, tenantId, parentCollectionName, technicalItem);
        }
    }

    @Override
    public Object removeNote(String itemId, String noteId, String tenantId, String collectionName) {
        removeTechnicalItemFromParent(itemId, noteId, tenantId, collectionName);

        ItemDocument noteDocument = itemUseCase.getItemDocument(noteId, tenantId, COLLECTION_NAME_NOTE);
        List<Object> linkedItems = asList(noteDocument.getData().get(PROPERTY_ITEMS));
        List<Object> remainingItems = linkedItems.stream()
                .filter(reference -> !isReferenceToItem(reference, itemId))
                .toList();

        if (remainingItems.isEmpty()) {
            mongoDbOutputPort.deleteById(new ObjectId(noteId), tenantId, COLLECTION_NAME_NOTE);
        } else {
            noteDocument.getData().put(PROPERTY_ITEMS, remainingItems);
            mongoDbOutputPort.upsert(noteDocument, tenantId, COLLECTION_NAME_NOTE);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteNote(String itemId, String tenantId) {
        return mongoDbOutputPort.deleteById(new ObjectId(itemId), tenantId, COLLECTION_NAME_NOTE);
    }

    @Override
    public List<LinkedHashMap<String, Object>> getAllNote(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        List<ItemDTO> searchResults = itemUseCase.search(criteria, tenantId, currentUserInfo);
        List<LinkedHashMap<String, Object>> response = new ArrayList<>();
        for (ItemDTO itemDTO : searchResults) {
            LinkedHashMap<String, Object> note = new LinkedHashMap<>();
            LinkedHashMap<String, Object> data = itemDTO.getData();
            note.put(PROPERTY_ITEM_ID, data.get(PROPERTY_ITEM_ID));
            note.put(PROPERTY_TITLE, itemDTO.getTitle());
            note.put(PROPERTY_DESCRIPTION, data.get(PROPERTY_DESCRIPTION));
            note.put(PROPERTY_LAST_MODIFIED, data.get(PROPERTY_LAST_MODIFIED));
            note.put(PROPERTY_FAVORITE, data.get(PROPERTY_FAVORITE));
            note.put(PROPERTY_PINNED, data.get(PROPERTY_PINNED));
            note.put(PROPERTY_LAST_MODIFIED_BY, data.get(PROPERTY_LAST_MODIFIED_BY));
            note.put(PROPERTY_ITEMS, data.get(PROPERTY_ITEMS));
            response.add(note);
        }
        return response;
    }

    @Override
    public Long countAllNotes(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        List<ItemDTO> searchResults = itemUseCase.search(criteria, tenantId, currentUserInfo);
        return (long) searchResults.size();
    }

    @Override
    public List<LinkedHashMap<String, Object>> searchItems(String search, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        SearchCriteriaDTO searchCriteria = new SearchCriteriaDTO();
        searchCriteria.setPageSize(pageSize);
        searchCriteria.setPageNumber(pageNumber);
        // il titolo è un campo dentro data: ordinare su "title" ordinerebbe su un campo
        // inesistente nei documenti, lasciando i risultati nell'ordine naturale di Mongo
        searchCriteria.setSortOrder(new SearchSortOrder(DATA + PROPERTY_TITLE, DESC));
        searchCriteria.setEntityList(List.of(ZOON_NOTE));
        searchCriteria.setSearchType(NORMAL);
        SearchFilter searchFilter1 = new SearchFilter(DATA + PROPERTY_TITLE, CONTAINS, OR, search);
        SearchFilter searchFilter2 = new SearchFilter(DATA + PROPERTY_DESCRIPTION, CONTAINS, OR, search);
        SearchFilter searchFilter3 = new SearchFilter(DATA + PROPERTY_TEXT, CONTAINS, OR, search);
        searchCriteria.setFilters(List.of(searchFilter1, searchFilter2, searchFilter3));
        List<ItemDTO> searchResults = itemUseCase.search(searchCriteria, tenantId, currentUserInfo);
        List<LinkedHashMap<String, Object>> response = new ArrayList<>();
        for (ItemDTO itemDTO : searchResults) {
            LinkedHashMap<String, Object> note = new LinkedHashMap<>();
            LinkedHashMap<String, Object> data = itemDTO.getData();
            note.put(PROPERTY_ITEM_ID, data.get(PROPERTY_ITEM_ID));
            note.put(PROPERTY_TITLE, itemDTO.getTitle());
            note.put(PROPERTY_DESCRIPTION, data.get(PROPERTY_DESCRIPTION));
            note.put(PROPERTY_LAST_MODIFIED, data.get(PROPERTY_LAST_MODIFIED));
            note.put(PROPERTY_FAVORITE, data.get(PROPERTY_FAVORITE));
            note.put(PROPERTY_PINNED, data.get(PROPERTY_PINNED));
            note.put(PROPERTY_LAST_MODIFIED_BY, data.get(PROPERTY_LAST_MODIFIED_BY));
            note.put(PROPERTY_ITEMS, data.get(PROPERTY_ITEMS));
        }
        return response;
    }

    @Override
    public Boolean addPinned(String itemId, String tenantId, Map<String, Object> currentUserInfo) {
        ItemDocument noteDocument = itemUseCase.getItemDocument(itemId, tenantId, COLLECTION_NAME_NOTE);
        List<LinkedHashMap<String, Object>> profileList = (List<LinkedHashMap<String, Object>>) noteDocument.getData().get(PROPERTY_PINNED);
        profileList.add(getWeakReferenceMapByItemId((String) currentUserInfo.get(CURRENT_PROFILE), tenantId, PROFILE_ENTITY_NAME + INSTANCES));
        mongoDbOutputPort.upsert(noteDocument, tenantId, COLLECTION_NAME_NOTE);
        return Boolean.TRUE;
    }

    @Override
    public Boolean removePinned(String itemId, String tenantId, Map<String, Object> currentUserInfo) {
        ItemDocument noteDocument = itemUseCase.getItemDocument(itemId, tenantId, COLLECTION_NAME_NOTE);
        List<LinkedHashMap<String, Object>> profileList = (List<LinkedHashMap<String, Object>>) noteDocument.getData().get(PROPERTY_PINNED);
        profileList.removeIf(profileWeakRef -> profileWeakRef.get(PROPERTY_ITEM_ID).equals(currentUserInfo.get(CURRENT_PROFILE)));
        mongoDbOutputPort.upsert(noteDocument, tenantId, COLLECTION_NAME_NOTE);
        return Boolean.TRUE;
    }

    @Override
    public Boolean createAttachment(String itemId, FileModel fileModel, String tenantId, Map<String, Object> currentUserInfo, String collectionName) {
        String attachmentCollectionName = ZOON_ATTACHMENT + INSTANCES;
        Item attachment = new Item();
        attachment.setTenantId(tenantId);
        attachment.setCurrentUserInfo(currentUserInfo);
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setData(createAttachmentData((String) currentUserInfo.get(CURRENT_USER)));
        attachment.setItemDTO(itemDTO);
        Item itemAttachment = createTechnicalItem(attachment, attachmentCollectionName);
        appendTechnicalItemToParent(itemId, tenantId, collectionName, itemAttachment, attachmentCollectionName);

        fileModel.setItemId(itemAttachment.getId().toHexString());
        fileModel.setTenantId(tenantId);
        fileModel.setCreationProfile((String) currentUserInfo.get(CURRENT_PROFILE));
        fileModel.setModificationProfile((String) currentUserInfo.get(CURRENT_PROFILE));
        Boolean uploaded = assetUseCase.uploadAssetNewVersion(fileModel, attachmentCollectionName);
        if (Boolean.TRUE.equals(uploaded)) {
            Item refreshedAttachment = itemDocumentMapper.outputObj2DomainObj(
                    itemUseCase.getItemDocument(itemAttachment.getId().toHexString(), tenantId, attachmentCollectionName));
            replaceTechnicalItemInParent(itemId, tenantId, collectionName, refreshedAttachment);
        }
        return uploaded;
    }

    /**
     * Notes and attachments are internal resources. They deliberately do not require a
     * configurable SinergiaEntity or workflow, which may be absent after a local reset.
     */
    @Override
    public Boolean removeAttachment(String itemId, String attachmentId, String tenantId, String collectionName) {
        ItemDocument parent = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        LinkedHashMap<String, Object> assets = asLinkedMap(parent.getData().get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> asset = asLinkedMap(assets.get(ASSET));
        boolean associated = asList(asset.get(PROPERTY_ASSET_LIST)).stream()
                .anyMatch(candidate -> isTechnicalItem(candidate, attachmentId)
                        && candidate instanceof Map<?, ?> reference
                        && ZOON_ATTACHMENT.equals(reference.get(PROPERTY_ENTITY_NAME)));
        if (!associated) {
            throw new IllegalArgumentException("Attachment is not associated with this item");
        }
        String attachmentCollection = ZOON_ATTACHMENT + INSTANCES;
        itemUseCase.getItemDocument(attachmentId, tenantId, attachmentCollection);
        fileManagementOutputPort.deleteAllFilesByItemId(attachmentId, tenantId);
        if (!mongoDbOutputPort.deleteById(new ObjectId(attachmentId), tenantId, attachmentCollection)) {
            throw new IllegalStateException("Attachment deletion did not complete");
        }
        removeTechnicalItemFromParent(itemId, attachmentId, tenantId, collectionName);
        return Boolean.TRUE;
    }

    private Item createTechnicalItem(Item item, String collectionName) {
        ItemDocument document = itemDocumentMapper.domainObj2OutputObject(item);
        String creationProfile = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);
        Date now = new Date();
        document.setCreationUser(creationProfile);
        document.setCreationDate(now);
        document.setModificationUser(creationProfile);
        document.setModificationDate(now);

        ItemDocument saved = mongoDbOutputPort.save(document, item.getTenantId(), collectionName);
        saved.getData().put(PROPERTY_ITEM_ID, saved.getId().toHexString());
        saved = mongoDbOutputPort.save(saved, item.getTenantId(), collectionName);
        return itemDocumentMapper.outputObj2DomainObj(saved);
    }

    private void appendTechnicalItemToParent(String parentItemId, String tenantId, String parentCollectionName,
                                             Item technicalItem, String technicalCollectionName) {
        ItemDocument parent = itemUseCase.getItemDocument(parentItemId, tenantId, parentCollectionName);
        ItemDocument technicalDocument = itemUseCase.getItemDocument(
                technicalItem.getId().toHexString(), tenantId, technicalCollectionName);

        LinkedHashMap<String, Object> sinergiaFileAsset = asLinkedMap(parent.getData().get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> asset = asLinkedMap(sinergiaFileAsset.get(ASSET));
        List<Object> assetList = asList(asset.get(PROPERTY_ASSET_LIST));
        assetList.add(embeddedTechnicalItem(technicalDocument));
        asset.put(PROPERTY_ASSET_LIST, assetList);
        sinergiaFileAsset.put(ASSET, asset);
        parent.getData().put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);
        mongoDbOutputPort.upsert(parent, tenantId, parentCollection(parentCollectionName));
    }

    private void replaceTechnicalItemInParent(String parentItemId, String tenantId, String parentCollectionName,
                                              Item technicalItem) {
        ItemDocument parent = itemUseCase.getItemDocument(parentItemId, tenantId, parentCollectionName);
        LinkedHashMap<String, Object> sinergiaFileAsset = asLinkedMap(parent.getData().get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> asset = asLinkedMap(sinergiaFileAsset.get(ASSET));
        List<Object> assetList = asList(asset.get(PROPERTY_ASSET_LIST));
        assetList.replaceAll(assetItem -> isTechnicalItem(assetItem, technicalItem.getId())
                ? new LinkedHashMap<>(technicalItem.getData())
                : assetItem);
        asset.put(PROPERTY_ASSET_LIST, assetList);
        sinergiaFileAsset.put(ASSET, asset);
        parent.getData().put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);
        mongoDbOutputPort.upsert(parent, tenantId, parentCollection(parentCollectionName));
    }

    private void removeTechnicalItemFromParent(String parentItemId, String technicalItemId, String tenantId,
                                               String parentCollectionName) {
        ItemDocument parent = itemUseCase.getItemDocument(parentItemId, tenantId, parentCollectionName);
        LinkedHashMap<String, Object> sinergiaFileAsset = asLinkedMap(parent.getData().get(PROPERTY_ZOON_FILE_ASSET));
        LinkedHashMap<String, Object> asset = asLinkedMap(sinergiaFileAsset.get(ASSET));
        List<Object> assetList = asList(asset.get(PROPERTY_ASSET_LIST));
        assetList.removeIf(assetItem -> isTechnicalItem(assetItem, technicalItemId));
        asset.put(PROPERTY_ASSET_LIST, assetList);
        sinergiaFileAsset.put(ASSET, asset);
        parent.getData().put(PROPERTY_ZOON_FILE_ASSET, sinergiaFileAsset);
        mongoDbOutputPort.upsert(parent, tenantId, parentCollection(parentCollectionName));
    }

    private LinkedHashMap<String, Object> embeddedTechnicalItem(ItemDocument technicalDocument) {
        LinkedHashMap<String, Object> embedded = new LinkedHashMap<>(technicalDocument.getData());
        embedded.put(PROPERTY_CREATION_DATE, technicalDocument.getCreationDate());
        embedded.put(PROPERTY_MODIFICATION_DATE, technicalDocument.getModificationDate());
        return embedded;
    }

    private String parentCollection(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Parent collection required");
        }
        return name.endsWith(INSTANCES) ? name : name + INSTANCES;
    }

    private LinkedHashMap<String, Object> asLinkedMap(Object value) {
        return value instanceof Map<?, ?> map ? new LinkedHashMap<>((Map<String, Object>) map) : new LinkedHashMap<>();
    }

    private List<Object> asList(Object value) {
        return value instanceof List<?> list ? new ArrayList<>(list) : new ArrayList<>();
    }

    private boolean isTechnicalItem(Object candidate, ObjectId itemId) {
        return isTechnicalItem(candidate, itemId.toHexString());
    }

    private boolean isTechnicalItem(Object candidate, String itemId) {
        return candidate instanceof Map<?, ?> item
                && itemId.equals(item.get(PROPERTY_ITEM_ID));
    }

    private boolean isReferenceToItem(Object candidate, String itemId) {
        return candidate instanceof Map<?, ?> reference
                && itemId.equals(reference.get(PROPERTY_ITEM_ID));
    }

    private LinkedHashMap<String, Object> createAttachmentData(String creatorUser) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ITEM_ID, null);
        data.put(PROPERTY_FAVORITE, "0");
        data.put(PROPERTY_HAS_COLLABORATOR, "0");
        data.put(PROPERTY_IS_COLLABORATOR, "0");
        data.put(PROPERTY_MATCHING_SEARCH, List.of());
        data.put(PROPERTY_ENTITY_NAME, ZOON_ATTACHMENT);
        data.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new Multilingual(ZOON_ATTACHMENT_LABEL));
        data.put(PROPERTY_REPR, new Multilingual(ZOON_ATTACHMENT_LABEL));
        data.put(CREATOR_USER, creatorUser);
        Map<String, Object> workflowMap = Map.of();
        data.put(PROPERTY_WORKFLOW, List.of(workflowMap));
        return data;
    }

    @Override
    public List<LinkedHashMap<String, Object>> getNotesAndAttachments(String itemId, Boolean note, Boolean attachment, String tenantId, String collectionName) {

        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<LinkedHashMap<String, Object>> response = new ArrayList<>();
        if (itemDocument.getData() == null) {
            return response;
        }

        Object sinergiaFileAssetValue = itemDocument.getData().get(PROPERTY_ZOON_FILE_ASSET);
        if (!(sinergiaFileAssetValue instanceof Map<?, ?> sinergiaFileAsset)) {
            return response;
        }

        Object assetPropertyValue = sinergiaFileAsset.get(ASSET);
        if (!(assetPropertyValue instanceof Map<?, ?> assetProperty)) {
            return response;
        }

        Object assetListValue = assetProperty.get(PROPERTY_ASSET_LIST);
        if (!(assetListValue instanceof List<?> assetList)) {
            return response;
        }

        if (note) {
            for (Object assetValue : assetList) {
                if (!(assetValue instanceof Map<?, ?> noteMap)
                        || !ZOON_NOTE.equals(noteMap.get(PROPERTY_ENTITY_NAME))) {
                    continue;
                }
                LinkedHashMap<String, Object> noteItem = new LinkedHashMap<>();
                noteItem.put(PROPERTY_ITEM_ID, noteMap.get(PROPERTY_ITEM_ID));
                noteItem.put(PROPERTY_ENTITY_NAME, ZOON_NOTE);
                noteItem.put(PROPERTY_CREATION_DATE, noteMap.get(PROPERTY_CREATION_DATE));
                noteItem.put(PROPERTY_TITLE, noteMap.get(PROPERTY_TITLE));
                noteItem.put(PROPERTY_DESCRIPTION, noteMap.get(PROPERTY_DESCRIPTION));
                response.add(noteItem);
            }
        }

        if (attachment) {
            for (Object assetValue : assetList) {
                if (!(assetValue instanceof Map<?, ?> attachmentMap)
                        || !ZOON_ATTACHMENT.equals(attachmentMap.get(PROPERTY_ENTITY_NAME))) {
                    continue;
                }
                LinkedHashMap<String, Object> attachmentItem = new LinkedHashMap<>();
                attachmentItem.put(PROPERTY_ITEM_ID, attachmentMap.get(PROPERTY_ITEM_ID));
                attachmentItem.put(PROPERTY_ENTITY_NAME, ZOON_ATTACHMENT);
                attachmentItem.put(PROPERTY_CREATION_DATE, attachmentMap.get(PROPERTY_CREATION_DATE));
                Object resourcesValue = attachmentMap.get(RESOURCES);
                if (resourcesValue instanceof Map<?, ?> resources) {
                    attachmentItem.put(PROPERTY_ORIGINAL_FILE_NAME, resources.get(PROPERTY_ORIGINAL_FILE_NAME));
                    attachmentItem.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, resources.get(PROPERTY_FILE_SIZE_USER_FRIENDLY));
                    attachmentItem.put(PROPERTY_FILE_EXTENSION, resources.get(PROPERTY_FILE_EXTENSION));
                }
                response.add(attachmentItem);
            }
        }

        return response;
    }


}
