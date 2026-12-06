package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.ItemDeleteUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.HierarchyLinkCleanupException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ITEM_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

/**
 * Cancellazione built-in dell'item e delle risorse tecniche che vivono solo insieme a lui:
 * versioni dei file in GridFS, asset embedded, allegati e note.
 *
 * <p>Ordine delle operazioni: l'item viene cancellato per primo, perché è l'unico passo che
 * esegue i controlli di ammissibilità (gerarchia a cartelle e permesso "removable" sul padre).
 * Pulire prima le risorse collegate significherebbe distruggerle anche quando la cancellazione
 * dell'item non è consentita.</p>
 *
 * <p>Le risorse collegate sono elencate dallo <em>snapshot</em> del documento letto prima della
 * cancellazione: dopo la cancellazione logica l'item non è più leggibile dai percorsi standard.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class ItemDeleteService implements ItemDeleteUseCase {

    private final SinergiaSDKUseCase sinergiaSDKUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final MongoDbFileManagementOutputPort<?> mongoDbFileManagementOutputPort;

    @Override
    public boolean deleteItemWithLinkedResources(Item item, Map<String, Object> currentUserInfo) {
        ObjectId itemId = item.getId();
        String tenantId = item.getTenantId();
        String collectionName = item.getCollectionName();
        if (itemId == null) {
            throw new IllegalArgumentException("Cannot delete an item without an identifier");
        }

        ItemDocument snapshot = mongoDbOutputPort
                .findByIdNotDeleted(itemId, tenantId, collectionName, ItemDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));

        // Esegue i controlli di ammissibilità e la cancellazione dell'item.
        boolean deleted;
        try {
            deleted = sinergiaSDKUseCase.deleteItem(item, currentUserInfo);
        } catch (HierarchyLinkCleanupException e) {
            // La cartella è già cancellata: le sue risorse vanno comunque pulite, poi si
            // segnala la pulizia incompleta dei collegamenti.
            cleanupLinkedResources(snapshot, itemId, tenantId);
            throw e;
        }
        if (!deleted) {
            log.warn("Built-in delete: item {} was not deleted, linked resources are left untouched", itemId);
            return false;
        }

        cleanupLinkedResources(snapshot, itemId, tenantId);
        return true;
    }

    @Override
    public boolean deleteItemForEntityRemoval(ObjectId itemId, String tenantId, String collectionName, String username) {
        ItemDocument snapshot = mongoDbOutputPort
                .findByIdNotDeleted(itemId, tenantId, collectionName, ItemDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "ItemDocument not found with id: " + itemId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));
        if (!mongoDbOutputPort.logicalDelete(itemId, tenantId, collectionName, username)) {
            log.warn("Entity removal: item {} was not deleted, linked resources are left untouched", itemId);
            return false;
        }
        cleanupLinkedResources(snapshot, itemId, tenantId);
        return true;
    }

    private void cleanupLinkedResources(ItemDocument snapshot, ObjectId itemId, String tenantId) {
        List<String> failures = new ArrayList<>();
        deleteLinkedTechnicalItems(snapshot, itemId.toHexString(), tenantId, failures);
        deleteItemFiles(itemId.toHexString(), tenantId, failures);

        if (!failures.isEmpty()) {
            // L'item è cancellato ma la pulizia è parziale: dichiararlo riuscito lascerebbe
            // risorse orfane senza alcuna traccia per l'utente.
            throw new TechnicalException(
                    "Item " + itemId + " deleted but linked resources cleanup failed: " + String.join("; ", failures),
                    TECHNICAL_ERROR_ERROR_CODE,
                    new Exception("Linked resources cleanup failed"));
        }
    }

    /**
     * Cancella le risorse elencate in {@code data.sinergiaFileAsset.asset.assetList}: allegati e asset
     * embedded vengono rimossi con i loro file, le note vengono solo scollegate quando restano
     * legate ad altri item.
     */
    private void deleteLinkedTechnicalItems(ItemDocument snapshot, String parentItemId, String tenantId,
                                            List<String> failures) {
        for (Map<String, Object> linked : linkedResources(snapshot)) {
            Object rawId = linked.get(PROPERTY_ITEM_ID);
            String linkedId = rawId == null ? null : rawId.toString();
            Object rawEntityName = linked.get(PROPERTY_ENTITY_NAME);
            String entityName = rawEntityName == null ? null : rawEntityName.toString();
            if (linkedId == null || !ObjectId.isValid(linkedId) || entityName == null || entityName.isBlank()) {
                log.warn("Built-in delete: skipping linked resource without a usable reference on item {} ({})",
                        parentItemId, linked.keySet());
                continue;
            }
            String linkedCollection = entityName + INSTANCES;
            try {
                if (ZOON_NOTE.equals(entityName)) {
                    unlinkOrDeleteNote(linkedId, parentItemId, tenantId);
                } else {
                    deleteItemFiles(linkedId, tenantId, failures);
                    if (!mongoDbOutputPort.deleteById(new ObjectId(linkedId), tenantId, linkedCollection)) {
                        log.error("Built-in delete: linked resource {} ({}) was not removed", linkedId, entityName);
                        failures.add(entityName + " " + linkedId + ": document not removed");
                    }
                }
            } catch (RuntimeException e) {
                log.error("Built-in delete: cleanup of linked resource {} ({}) failed", linkedId, entityName, e);
                failures.add(entityName + " " + linkedId + ": " + e.getMessage());
            }
        }
    }

    /**
     * Una nota può essere collegata a più item: va cancellata solo quando l'item eliminato era
     * l'ultimo a referenziarla, altrimenti si rimuove soltanto il riferimento.
     */
    private void unlinkOrDeleteNote(String noteId, String parentItemId, String tenantId) {
        String noteCollection = ZOON_NOTE + INSTANCES;
        Optional<ItemDocument> noteDocument = mongoDbOutputPort
                .findByIdNotDeleted(new ObjectId(noteId), tenantId, noteCollection, ItemDocument.class);
        if (noteDocument.isEmpty()) {
            log.debug("Built-in delete: note {} already removed", noteId);
            return;
        }
        ItemDocument note = noteDocument.get();
        LinkedHashMap<String, Object> data = note.getData();
        List<Object> links = data == null ? List.of() : asList(data.get(PROPERTY_ITEMS));
        List<Object> remaining = links.stream()
                .filter(reference -> !isReferenceTo(reference, parentItemId))
                .toList();
        if (remaining.isEmpty()) {
            mongoDbOutputPort.deleteById(new ObjectId(noteId), tenantId, noteCollection);
        } else {
            data.put(PROPERTY_ITEMS, remaining);
            mongoDbOutputPort.upsert(note, tenantId, noteCollection);
        }
    }

    private void deleteItemFiles(String itemId, String tenantId, List<String> failures) {
        try {
            mongoDbFileManagementOutputPort.deleteAllFilesByItemId(itemId, tenantId);
        } catch (RuntimeException e) {
            log.error("Built-in delete: deletion of GridFS files for {} failed", itemId, e);
            failures.add("files of " + itemId + ": " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> linkedResources(ItemDocument snapshot) {
        LinkedHashMap<String, Object> data = snapshot.getData();
        if (data == null) {
            return List.of();
        }
        Object sinergiaFileAsset = data.get(PROPERTY_ZOON_FILE_ASSET);
        if (!(sinergiaFileAsset instanceof Map<?, ?> fileAssetMap)) {
            return List.of();
        }
        List<Map<String, Object>> resources = new ArrayList<>();
        // Gli asset sono raggruppati per entità contenuta: il gruppo "asset" contiene note e
        // allegati, gli altri gruppi le entità asset configurate sul documento.
        for (Object group : fileAssetMap.values()) {
            if (!(group instanceof Map<?, ?> groupMap)) {
                continue;
            }
            for (Object entry : asList(groupMap.get(PROPERTY_ASSET_LIST))) {
                if (entry instanceof Map<?, ?> resource) {
                    resources.add((Map<String, Object>) resource);
                }
            }
        }
        return resources;
    }

    private List<Object> asList(Object value) {
        return value instanceof List<?> list ? new ArrayList<>(list) : new ArrayList<>();
    }

    private boolean isReferenceTo(Object candidate, String itemId) {
        return candidate instanceof Map<?, ?> reference && itemId.equals(String.valueOf(reference.get(PROPERTY_ITEM_ID)));
    }
}
