package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.*;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.exception.AccessDeniedBusinessException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ItemPermissionsDTO;
import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.domain.model.search.SearchFilter;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.*;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.FORBIDDEN_ERROR_CODE;
import static it.hndigee.zoonengine.domain.model.search.SearchLogicalCondition.AND;
import static it.hndigee.zoonengine.domain.model.search.SearchOperationType.EQ;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;
import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;

@RequiredArgsConstructor
public class TagAndFavoriteService implements TagAndFavoriteUseCase {

    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ZoonEntityUseCase zoonEntityUseCase;
    private final ItemUseCase itemUseCase;
    private final ProfileManagementInterface profileManagementInterface;
    private final ItemValidationUseCase itemValidationUseCase;
    private final ItemDocumentMapper itemDocumentMapper;
    private final String COLLECTION_NAME_TAG = TAG + INSTANCES;

    /**
     * Autorizza una scrittura sui tag di un item. Il permesso virtuale "tag" viene risolto dai
     * permessi effettivi dell'item (definizione corrente dell'entità dopo Policy, ACE e Job): il
     * client non è una fonte attendibile, disabilitare il pulsante non è un controllo di accesso.
     * Fail-closed: se i permessi non sono risolvibili, l'operazione viene negata.
     */
    private void checkTagPermission(String itemId, String tenantId, String collectionName,
            Map<String, Object> currentUserInfo, boolean removal) {
        ItemPermissionsDTO permissions =
                itemUseCase.getEffectiveItemPermissions(itemId, tenantId, collectionName, currentUserInfo);
        List<String> granted = removal ? permissions.getRemovable() : permissions.getAddable();
        if (granted == null || !granted.contains(TAG)) {
            throw new AccessDeniedBusinessException(
                    "Permesso tag " + (removal ? "removable" : "addable") + " non concesso sull'item " + itemId,
                    FORBIDDEN_ERROR_CODE);
        }
    }

    /**
     * Il nome della collection non arriva su tutti gli hop della rimozione, ma l'associazione da
     * cancellare conserva un riferimento debole all'item taggato con il nome della sua entità:
     * è da lì che si risale alla collection su cui verificare i permessi.
     */
    private String resolveTaggedItemCollectionName(ItemDocument tagDocument, String itemId) {
        List<LinkedHashMap<String, Object>> entries =
                (List<LinkedHashMap<String, Object>>) tagDocument.getData().get(PROPERTY_ENTRIES);
        if (entries == null) {
            return null;
        }
        return entries.stream()
                .map(entry -> (Map<String, Object>) entry.get(TAGGED_ENTITY))
                .filter(Objects::nonNull)
                .filter(taggedEntity -> itemId.equals(taggedEntity.get(PROPERTY_ITEM_ID)))
                .map(taggedEntity -> (String) taggedEntity.get(PROPERTY_ENTITY_NAME))
                .filter(entityName -> entityName != null && !entityName.isBlank())
                .findFirst()
                .map(entityName -> entityName + INSTANCES)
                .orElse(null);
    }

    @Override
    public LinkedHashMap<String, Object> createTag(String tagText, String itemId, String tenantId, Map<String, Object> currentUserInfo, String collectionName) {
        checkTagPermission(itemId, tenantId, collectionName, currentUserInfo, false);
        Item tag = new Item();
        tag.setTenantId(tenantId);
        tag.setCurrentUserInfo(currentUserInfo);
        ItemDTO itemDTO = new ItemDTO();
        LinkedHashMap<String, Object> tagData = createTagData(tagText, currentUserInfo, itemId, collectionName, tenantId);
        itemDTO.setData(tagData);
        tag.setItemDTO(itemDTO);
        Item itemTag = persistTagItem(tag, tenantId);
        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put(PROPERTY_ITEM_ID, itemTag.getId().toHexString());
        return response;
    }

    /**
     * Il tag è una risorsa interna, come note e allegati: non ha un processo jBPM proprio e la sua
     * entità porta un workflow segnaposto senza nodi, che non corrisponde ad alcun container KIE.
     *
     * <p>Passare da {@code ZoonSDKUseCase.createItem} lo trattava invece come un item di business:
     * quel percorso scrive su MongoDB e subito dopo apre il workflow con {@code signal}, che
     * falliva su containerId assente. Il documento era già stato salvato, quindi il tag compariva
     * comunque nell'elenco al ricaricamento della pagina mentre il chiamante riceveva un 400, e
     * ogni tentativo ripetuto lasciava un duplicato orfano.</p>
     *
     * <p>La scrittura resta quindi diretta e senza workflow, ma conserva i due passaggi che
     * servono al resto della catena: {@code zoonEntityModelId}, usato per risolvere la definizione
     * dell'entità, e {@code data.itemId} valorizzato con l'hex dell'ObjectId dopo il salvataggio,
     * senza il quale il client non ha un identificativo con cui associare o rimuovere il tag.</p>
     */
    private Item persistTagItem(Item tag, String tenantId) {
        ZoonEntity tagEntity = zoonEntityUseCase.findByNameLastVersion(TAG, tenantId);
        itemValidationUseCase.validate(tagEntity, tag);
        tag.getData().put(ZOON_ENTITY_MODEL_ID, tagEntity.getId());

        // L'ObjectId è assegnato qui e non lasciato generare a MongoDB: data.itemId deve contenere
        // l'id del documento stesso, e conoscerlo in anticipo permette di scrivere il tag completo
        // in un solo salvataggio. Con due scritture in sequenza un errore sulla seconda lascerebbe
        // di nuovo un tag orfano, privo dell'identificativo con cui il client lo associa o rimuove.
        ObjectId tagId = new ObjectId();
        tag.setId(tagId);
        tag.getData().put(PROPERTY_ITEM_ID, tagId.toHexString());

        ItemDocument document = itemDocumentMapper.domainObj2OutputObject(tag);
        String creationProfile = (String) tag.getCurrentUserInfo().get(CURRENT_PROFILE);
        Date now = Date.from(Instant.now());
        document.setCreationUser(creationProfile);
        document.setCreationDate(now);
        document.setModificationUser(creationProfile);
        document.setModificationDate(now);

        ItemDocument saved = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME_TAG);
        return itemDocumentMapper.outputObj2DomainObj(saved);
    }

    private LinkedHashMap<String, Object> createTagData(String tagText, Map<String, Object> currentUserInfo, String itemId, String collectionName, String tenantId) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ITEM_ID, null);
        data.put(PROPERTY_FAVORITE, "0");
        data.put(PROPERTY_HAS_COLLABORATOR, "0");
        data.put(PROPERTY_IS_COLLABORATOR, "0");
        data.put(PROPERTY_MATCHING_SEARCH, List.of());
        data.put(PROPERTY_ENTITY_NAME, TAG);
        data.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new Multilingual(TAG));
        data.put(PROPERTY_REPR, new Multilingual(TAG));
        data.put(PROPERTY_NAME, tagText);

        LinkedHashMap<String, Object> structuredProperty = new LinkedHashMap<>();
        structuredProperty.put(PROPERTY_STRUCTURED_ID, new ObjectId());
        structuredProperty.put(TAGGED_ENTITY, getWeakReferenceMapByItemId(itemId, tenantId, collectionName));
        structuredProperty.put(ADDING_DATE, Date.from(Instant.now()));
        structuredProperty.put(PROFILE, getWeakReferenceMapProfileById((String) currentUserInfo.get(CURRENT_PROFILE), tenantId));

        data.put(PROPERTY_ENTRIES, List.of(structuredProperty));

        return data;
    }

    private LinkedHashMap<String, Object> getWeakReferenceMapByItemId(String itemId, String tenantId, String collectionName) {
        LinkedHashMap<String, Object> weakReferenceMap = new LinkedHashMap();
        weakReferenceMap.put(PROPERTY_ITEM_ID, itemId);
        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        ZoonEntity zoonEntity = resolveEntityForItem(itemDocument, collectionName);
        weakReferenceMap.put(PROPERTY_ENTITY_NAME, zoonEntity.getEntityName());
        weakReferenceMap.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, zoonEntity.getLabelSingle());
        weakReferenceMap.put(PROPERTY_REPR, new Multilingual(itemDocument.getTitle()));
        return weakReferenceMap;
    }

    /**
     * L'id di definizione salvato sull'item punta alla versione dell'entità in uso quando l'item è
     * stato creato: appena quella versione viene ritirata (ogni modifica in Admin ne genera una
     * nuova) findById non risolve più e l'operazione sui tag falliva con un 404, pur essendo già
     * stata autorizzata. Il nome dell'entità è stabile fra le versioni, quindi si ricade
     * sull'ultima versione per nome, la stessa usata per calcolare i permessi.
     */
    private ZoonEntity resolveEntityForItem(ItemDocument itemDocument, String collectionName) {
        String tenantId = itemDocument.getTenantId();
        try {
            return zoonEntityUseCase.findById(itemDocument.getZoonEntityModelId(), tenantId);
        } catch (ResourceNotFoundBusinessException | IllegalArgumentException e) {
            String entityName = resolveEntityName(itemDocument, collectionName);
            if (entityName == null) {
                throw e;
            }
            try {
                ZoonEntity currentEntity = zoonEntityUseCase.findByNameLastVersion(entityName, tenantId);
                if (currentEntity == null) {
                    throw e;
                }
                return currentEntity;
            } catch (ResourceNotFoundBusinessException | IllegalArgumentException fallbackException) {
                // Il fallback non deve nascondere il motivo originale né inventare una
                // definizione: se anche la versione corrente manca, propaga l'errore iniziale.
                throw e;
            }
        }
    }

    /**
     * Il nome dell'entità va letto dai dati dell'item; la collection ("DocumentoInstances") resta
     * l'ultima risorsa perché il chiamante può già averla normalizzata con il suffisso.
     */
    private String resolveEntityName(ItemDocument itemDocument, String collectionName) {
        LinkedHashMap<String, Object> data = itemDocument.getData();
        if (data != null) {
            Object entityName = data.get(PROPERTY_ENTITY_NAME);
            if (entityName instanceof String value && !value.isBlank()) {
                return value;
            }
            Object entityJcrName = data.get("entityJcrName");
            if (entityJcrName instanceof String value && !value.isBlank()) {
                return value;
            }
        }
        if (collectionName == null || collectionName.isBlank()) {
            return null;
        }
        return collectionName.endsWith(INSTANCES)
                ? collectionName.substring(0, collectionName.length() - INSTANCES.length())
                : collectionName;
    }

    private LinkedHashMap<String, Object> getWeakReferenceMapProfileById(String profileId, String tenantId) {
        ZoonProfileModel profile = profileManagementInterface.getProfileById(profileId, tenantId);
        LinkedHashMap<String, Object> weakReferenceMap = new LinkedHashMap();
        weakReferenceMap.put(PROPERTY_ITEM_ID, profileId);
        weakReferenceMap.put(PROPERTY_ENTITY_NAME, PROFILE_ENTITY_NAME);
        weakReferenceMap.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, PROFILE_ENTITY_NAME);
        weakReferenceMap.put(PROPERTY_REPR, new Multilingual(profile.getLabel()));
        return weakReferenceMap;
    }

    @Override
    public List<LinkedHashMap<String, Object>> getAllTagByProfile(String tenantId, Map<String, Object> currentUserInfo) {
        SearchCriteria criteria = new SearchCriteria();
        SearchFilter searchFilter1 = new SearchFilter(DATA + PROPERTY_ENTRIES + "." + PROFILE + "." + PROPERTY_ITEM_ID, EQ, AND, currentUserInfo.get(CURRENT_PROFILE));
        criteria.setFilters(List.of(searchFilter1));
        SearchResults<ItemDocument> searchResults = mongoDbOutputPort.search(criteria, tenantId, COLLECTION_NAME_TAG, ItemDocument.class);
        return mapTagResponse(searchResults);
    }

    private List<LinkedHashMap<String, Object>> mapTagResponse(SearchResults<ItemDocument> searchResults) {
        List<LinkedHashMap<String, Object>> response = new ArrayList<>();
        for (ItemDocument tag : searchResults.getItems()) {
            LinkedHashMap<String, Object> tagMap = new LinkedHashMap<>();
            tagMap.put(PROPERTY_ITEM_ID, tag.getId().toHexString());
            LinkedHashMap<String, Object> data = tag.getData();
            tagMap.put(PROPERTY_NAME, data.get(PROPERTY_NAME));
            List<Object> entries = (List<Object>) data.get(PROPERTY_ENTRIES);
            tagMap.put(PROPERTY_ITEM_COUNT, entries.size());
            response.add(tagMap);
        }
        return response;
    }

    @Override
    public Boolean deleteTag(String tagId, String tenantId) {
        return mongoDbOutputPort.deleteById(new ObjectId(tagId), tenantId, COLLECTION_NAME_TAG);
    }

    @Override
    public List<LinkedHashMap<String, Object>> getAllTagByProfileAndItem(String itemId, String tenantId, Map<String, Object> currentUserInfo) {
        SearchCriteria criteria = new SearchCriteria();
        SearchFilter searchFilter1 = new SearchFilter(DATA + PROPERTY_ENTRIES + "." + PROFILE + "." + PROPERTY_ITEM_ID, EQ, AND, currentUserInfo.get(CURRENT_PROFILE));
        SearchFilter searchFilter2 = new SearchFilter(DATA + PROPERTY_ENTRIES + "." + TAGGED_ENTITY + "." + PROPERTY_ITEM_ID, EQ, AND, itemId);
        criteria.setFilters(List.of(searchFilter1, searchFilter2));
        SearchResults<ItemDocument> searchResults = mongoDbOutputPort.search(criteria, tenantId, COLLECTION_NAME_TAG, ItemDocument.class);
        return mapTagResponse(searchResults);
    }

    @Override
    public Boolean associateTagItem(String tagId, String itemId, String tenantId, Map<String, Object> currentUserInfo, String collectionName) {
        checkTagPermission(itemId, tenantId, collectionName, currentUserInfo, false);
        ItemDocument tagDocument = itemUseCase.getItemDocument(tagId, tenantId, COLLECTION_NAME_TAG);
        List<LinkedHashMap<String, Object>> entries = (List<LinkedHashMap<String, Object>>) tagDocument.getData().get(PROPERTY_ENTRIES);
        LinkedHashMap<String, Object> structuredProperty = new LinkedHashMap<>();
        structuredProperty.put(PROPERTY_STRUCTURED_ID, entries.size() + 1);
        structuredProperty.put(TAGGED_ENTITY, getWeakReferenceMapByItemId(itemId, tenantId, collectionName));
        structuredProperty.put(PROFILE, getWeakReferenceMapProfileById((String) currentUserInfo.get(CURRENT_PROFILE), tenantId));
        entries.add(structuredProperty);
        mongoDbOutputPort.update(tagDocument, tenantId, COLLECTION_NAME_TAG);
        return Boolean.TRUE;
    }

    @Override
    public Boolean removeAssociationTagItem(String tagId, String itemId, String tenantId, Map<String, Object> currentUserInfo) {
        ItemDocument tagDocument = itemUseCase.getItemDocument(tagId, tenantId, COLLECTION_NAME_TAG);
        String collectionName = resolveTaggedItemCollectionName(tagDocument, itemId);
        if (collectionName == null) {
            // Nessuna associazione da rimuovere per questo item: senza item non c'è nulla su cui
            // verificare i permessi, quindi la richiesta va respinta invece di risultare riuscita.
            throw new AccessDeniedBusinessException(
                    "Associazione tag " + tagId + " - item " + itemId + " non presente", FORBIDDEN_ERROR_CODE);
        }
        checkTagPermission(itemId, tenantId, collectionName, currentUserInfo, true);
        List<LinkedHashMap<String, Object>> entries = (List<LinkedHashMap<String, Object>>) tagDocument.getData().get(PROPERTY_ENTRIES);
        entries.removeIf(strPro -> ((Map) strPro.get(TAGGED_ENTITY)).get(PROPERTY_ITEM_ID).equals(itemId));
        mongoDbOutputPort.update(tagDocument, tenantId, COLLECTION_NAME_TAG);
        return Boolean.TRUE;
    }

    @Override
    public Boolean addFavorite(String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo) {
        String profileId = (String) currentUserInfo.get(CURRENT_PROFILE);
        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<Map<String, Object>> favorites = readFavorites(itemDocument);
        boolean alreadyFavorite = favorites.stream()
                .anyMatch(weakRef -> profileId.equals(weakRef.get(PROPERTY_ITEM_ID)));
        if (!alreadyFavorite) {
            favorites.add(getWeakReferenceMapProfileById(profileId, tenantId));
        }
        itemDocument.getData().put(PROPERTY_FAVORITE, favorites);
        itemUseCase.updateItemDocument(itemDocument, tenantId, collectionName);
        return Boolean.TRUE;
    }

    @Override
    public Boolean removeFavorite(String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo) {
        String profileId = (String) currentUserInfo.get(CURRENT_PROFILE);
        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<Map<String, Object>> favorites = readFavorites(itemDocument);
        // Il riferimento debole punta al profilo, quindi il confronto va fatto con l'id del
        // profilo corrente: confrontarlo con l'id dell'item non rimuoveva mai nulla.
        favorites.removeIf(weakRef -> profileId.equals(weakRef.get(PROPERTY_ITEM_ID)));
        itemDocument.getData().put(PROPERTY_FAVORITE, favorites);
        itemUseCase.updateItemDocument(itemDocument, tenantId, collectionName);
        return Boolean.TRUE;
    }

    /**
     * data.favorite nasce come stringa "0" alla creazione dell'item e diventa la lista dei
     * profili che l'hanno messo tra i preferiti solo al primo click sulla stella. Va quindi
     * letto in modo difensivo: sui documenti mai marcati il valore è ancora scalare.
     */
    private List<Map<String, Object>> readFavorites(ItemDocument itemDocument) {
        Object storedFavorite = itemDocument.getData().get(PROPERTY_FAVORITE);
        if (!(storedFavorite instanceof List<?> storedList)) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> favorites = new ArrayList<>();
        for (Object entry : storedList) {
            if (entry instanceof Map<?, ?> weakRef) {
                favorites.add((Map<String, Object>) weakRef);
            }
        }
        return favorites;
    }
}
