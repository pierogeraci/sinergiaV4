package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ItemPermissionsDTO;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.wsimpl.InfoDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.wsimpl.RelatedItem;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public interface ItemUseCase {

    List<ItemDTO> search(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    List<RelatedItem> getRelatedItems(String itemId, String tenantId, String collectionName);

    ItemDocument getItemDocument(String itemId, String tenantId, String collectionName);

    /**
     * Permessi effettivi dell'utente corrente su un item già persistito, risolti dalla definizione
     * corrente dell'entità dopo Policy, ACE e Job. Serve alle operazioni di scrittura che devono
     * autorizzarsi da sole: è fail-closed, se qualcosa non è risolvibile restituisce permessi vuoti.
     */
    ItemPermissionsDTO getEffectiveItemPermissions(String itemId, String tenantId, String collectionName,
            Map<String, Object> currentUserInfo);

    void updateItemDocument(ItemDocument itemDocument, String tenantId, String collectionName);

    LinkedHashMap<String, List<Object>> getPropertiesAvailableValues(String entityType, String[] split, String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    List<ItemDTO> searchWeakreference(String entityType, String propertyName, String charactersToSearch, String tenantId, Map<String, Object> currentUserInfo);

    Object getEntityForLog(String itemId, String collectionName, String tenantId);

    List<LinkedHashMap<String, Object>> getAllCustomEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId);

    ItemDTO getNewEntityCustom(String entityType, String containerId, String itemIdOrigin, String textOrigin, String tenantId, Map<String, Object> currentUserInfo);

    Boolean deleteContainedEntity(String containerId, String itemId, String tenantId, String collectionName);

    InfoDTO getInfo(String currentUserId, String tenantId);

    void updateWorkflowInfo(ObjectId itemId, String tenantId, String collectionName, String username, TaskSummaryDocument taskSummary);
}



