package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.CollaboratorUseCase;
import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.ItemActionDTO;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.domain.utils.ItemCollaborators;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.FORBIDDEN_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ITEM_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ItemCollaborators.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;

/**
 * Gestione delle condivisioni di un item. Ogni operazione è autorizzata lato server con la
 * stessa ricerca usata per aprire il dettaglio: chi non vede l'item non può né leggere né
 * modificare le sue condivisioni.
 */
@Slf4j
@RequiredArgsConstructor
public class CollaboratorService implements CollaboratorUseCase {

    private static final String RESPONSE = "response";
    private static final String DATA = "data";

    private final ItemUseCase itemUseCase;
    private final ProfileManagementInterface profileManagementInterface;

    @Override
    public List<LinkedHashMap<String, Object>> getCollaborators(String itemId, String collectionName, String tenantId,
                                                                Map<String, Object> currentUserInfo) {
        requireVisibleItem(itemId, collectionName, tenantId, currentUserInfo);
        ItemDocument document = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<LinkedHashMap<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> entry : ItemCollaborators.read(document.getData())) {
            rows.add(toView(entry));
        }
        return rows;
    }

    @Override
    public LinkedHashMap<String, Object> addCollaborator(String itemId, String collectionName, String profileId,
                                                         String permission, String tenantId,
                                                         Map<String, Object> currentUserInfo) {
        if (!ItemCollaborators.isValidPermission(permission)) {
            throw new BusinessRuleViolationException("Permesso di condivisione non valido: " + permission,
                    FORBIDDEN_ERROR_CODE);
        }
        if (profileId == null || !ObjectId.isValid(profileId)) {
            throw new BusinessRuleViolationException("Profilo non valido", FORBIDDEN_ERROR_CODE);
        }
        ItemDTO visible = requireVisibleItem(itemId, collectionName, tenantId, currentUserInfo);
        String callerProfile = Objects.toString(currentUserInfo.get(CURRENT_PROFILE), null);
        if (profileId.equals(callerProfile)) {
            throw new BusinessRuleViolationException("Non è possibile condividere un elemento con se stessi",
                    FORBIDDEN_ERROR_CODE);
        }
        // Si può concedere la modifica solo se la si possiede.
        if (MODIFY.equals(permission) && !canSave(visible)) {
            throw new AccessDeniedBusinessException(
                    "Condivisione in modifica non consentita: il profilo corrente non può salvare l'item " + itemId,
                    FORBIDDEN_ERROR_CODE);
        }
        SinergiaProfileModel target = profileManagementInterface.getProfileById(profileId, tenantId);
        if (target == null || Boolean.FALSE.equals(target.getEnabled())) {
            throw new BusinessRuleViolationException("Profilo non disponibile per la condivisione",
                    FORBIDDEN_ERROR_CODE);
        }

        ItemDocument document = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<Map<String, Object>> collaborators = new ArrayList<>(ItemCollaborators.read(document.getData()));
        Map<String, Object> existing = collaborators.stream()
                .filter(entry -> profileId.equals(Objects.toString(entry.get(FIELD_PROFILE_ID), null)))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            // Una sola voce per profilo: una nuova condivisione aggiorna il permesso.
            existing.put(FIELD_PERMISSION, permission);
        } else {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<>();
            entry.put(FIELD_STRUCTURED_ID, new ObjectId().toHexString());
            entry.put(FIELD_PROFILE_ID, profileId);
            entry.put(FIELD_PROFILE_LABEL, profileLabel(target));
            entry.put(FIELD_PERMISSION, permission);
            entry.put(FIELD_SHARED_BY_PROFILE_ID, callerProfile);
            entry.put(FIELD_SHARED_BY_LABEL, profileLabelById(callerProfile, tenantId));
            entry.put(FIELD_SHARED_BY_USER, Objects.toString(currentUserInfo.get(CURRENT_USER), null));
            entry.put(FIELD_CREATION_DATE, new Date());
            collaborators.add(entry);
        }
        document.getData().put(PROPERTY_COLLABORATORS, collaborators);
        itemUseCase.updateItemDocument(document, tenantId, collectionName);

        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put(RESPONSE, Boolean.TRUE);
        response.put(DATA, multilingualMap(profileLabel(target)));
        return response;
    }

    @Override
    public LinkedHashMap<String, Object> removeCollaborator(String itemId, String collectionName, String structuredId,
                                                            String tenantId, Map<String, Object> currentUserInfo) {
        ItemDTO visible = requireVisibleItem(itemId, collectionName, tenantId, currentUserInfo);
        ItemDocument document = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        List<Map<String, Object>> collaborators = new ArrayList<>(ItemCollaborators.read(document.getData()));
        Map<String, Object> target = collaborators.stream()
                .filter(entry -> Objects.equals(structuredId, Objects.toString(entry.get(FIELD_STRUCTURED_ID), null)))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "Condivisione non trovata: " + structuredId, RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));
        String callerProfile = Objects.toString(currentUserInfo.get(CURRENT_PROFILE), null);
        boolean sharedByCaller = Objects.equals(callerProfile,
                Objects.toString(target.get(FIELD_SHARED_BY_PROFILE_ID), null));
        boolean ownShare = Objects.equals(callerProfile, Objects.toString(target.get(FIELD_PROFILE_ID), null));
        // Chi ha accesso solo per condivisione può rinunciare alla propria, non togliere quelle altrui
        // (a meno di averle create lui).
        boolean accessOnlyAsCollaborator = "1".equals(String.valueOf(visible.getData().get("isCollaborator")))
                && !canSave(visible);
        if (accessOnlyAsCollaborator && !sharedByCaller && !ownShare) {
            throw new AccessDeniedBusinessException("Rimozione della condivisione non consentita",
                    FORBIDDEN_ERROR_CODE);
        }
        collaborators.remove(target);
        document.getData().put(PROPERTY_COLLABORATORS, collaborators);
        itemUseCase.updateItemDocument(document, tenantId, collectionName);

        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put(RESPONSE, Boolean.TRUE);
        response.put(DATA, multilingualMap(Objects.toString(target.get(FIELD_PROFILE_LABEL), "")));
        return response;
    }

    @Override
    public List<LinkedHashMap<String, Object>> getShareableProfiles(String itemId, String collectionName,
                                                                    String tenantId,
                                                                    Map<String, Object> currentUserInfo) {
        requireVisibleItem(itemId, collectionName, tenantId, currentUserInfo);
        String callerProfile = Objects.toString(currentUserInfo.get(CURRENT_PROFILE), null);
        List<LinkedHashMap<String, Object>> rows = new ArrayList<>();
        for (SinergiaProfileModel profile : profileManagementInterface.getAllProfiles(tenantId)) {
            if (profile == null || profile.getId() == null || Boolean.FALSE.equals(profile.getEnabled())) {
                continue;
            }
            String id = profile.getId().toHexString();
            if (id.equals(callerProfile)) {
                continue;
            }
            LinkedHashMap<String, Object> row = new LinkedHashMap<>();
            row.put("jcrUUID", id);
            row.put("label", profileLabel(profile));
            row.put("profileLabel", profile.getLabel());
            row.put("userFullName", profile.getUserFullName());
            row.put("roleName", profile.getRoleName());
            rows.add(row);
        }
        rows.sort(Comparator.comparing(row -> String.valueOf(row.get("label")), String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    /**
     * Autorizzazione: l'item deve risultare nella ricerca del chiamante (policy/ACE o
     * condivisione), esattamente come quando apre il dettaglio.
     */
    private ItemDTO requireVisibleItem(String itemId, String collectionName, String tenantId,
                                       Map<String, Object> currentUserInfo) {
        if (itemId == null || !ObjectId.isValid(itemId) || collectionName == null || collectionName.isBlank()) {
            throw new BusinessRuleViolationException("itemId e collectionName sono obbligatori",
                    RESOURCE_ITEM_NOT_FOUND_ERROR_CODE);
        }
        String entityName = collectionName.endsWith(INSTANCES)
                ? collectionName.substring(0, collectionName.length() - INSTANCES.length())
                : collectionName;
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setEntityList(new ArrayList<>(List.of(entityName)));
        criteria.setPageNumber(0);
        criteria.setPageSize(1);
        SearchFilter idFilter = new SearchFilter();
        idFilter.setFieldName("_id");
        idFilter.setOperationType(SearchOperationType.EQ);
        idFilter.setLogicalCondition(SearchLogicalCondition.AND);
        idFilter.setValue(new ObjectId(itemId));
        criteria.setFilters(new ArrayList<>(List.of(idFilter)));
        List<ItemDTO> items;
        try {
            items = itemUseCase.search(criteria, tenantId, currentUserInfo);
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
        if (items == null || items.isEmpty()) {
            throw new AccessDeniedBusinessException("Item non accessibile: " + itemId, FORBIDDEN_ERROR_CODE);
        }
        return items.get(0);
    }

    private boolean canSave(ItemDTO dto) {
        List<ItemActionDTO> actions = dto.getActions() != null ? dto.getActions() : List.of();
        return actions.stream().anyMatch(a -> SinergiaAction.ZoonActionType.SALVA.toString().equals(a.getActionType()));
    }

    private LinkedHashMap<String, Object> toView(Map<String, Object> entry) {
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        String structuredId = Objects.toString(entry.get(FIELD_STRUCTURED_ID), null);
        String permission = Objects.toString(entry.get(FIELD_PERMISSION), READ);
        row.put("structuredJcrUUID", structuredId);
        row.put(FIELD_STRUCTURED_ID, structuredId);
        LinkedHashMap<String, Object> profile = new LinkedHashMap<>();
        profile.put("itemId", entry.get(FIELD_PROFILE_ID));
        profile.put("repr", multilingualMap(Objects.toString(entry.get(FIELD_PROFILE_LABEL), "")));
        row.put("profileToShare", profile);
        LinkedHashMap<String, Object> source = new LinkedHashMap<>();
        source.put("itemId", entry.get(FIELD_SHARED_BY_PROFILE_ID));
        source.put("repr", multilingualMap(Objects.toString(entry.get(FIELD_SHARED_BY_LABEL), "")));
        row.put("profileSource", source);
        row.put(FIELD_PERMISSION, permission);
        row.put("permissionMultilingual", MODIFY.equals(permission)
                ? new Multilingual("Modifica", "Edit")
                : new Multilingual("Vista", "View"));
        row.put(FIELD_CREATION_DATE, entry.get(FIELD_CREATION_DATE));
        return row;
    }

    private String profileLabelById(String profileId, String tenantId) {
        if (profileId == null || !ObjectId.isValid(profileId)) {
            return profileId;
        }
        try {
            SinergiaProfileModel profile = profileManagementInterface.getProfileById(profileId, tenantId);
            return profile != null ? profileLabel(profile) : profileId;
        } catch (Exception e) {
            log.debug("Profilo {} non risolvibile: {}", profileId, e.toString());
            return profileId;
        }
    }

    /** "Nome Cognome (Profilo)" — il solo label del profilo non distingue utenti con lo stesso ruolo. */
    private static String profileLabel(SinergiaProfileModel profile) {
        String fullName = profile.getUserFullName();
        String label = profile.getLabel();
        if (fullName == null || fullName.isBlank()) {
            return label != null ? label : profile.getName();
        }
        if (label == null || label.isBlank() || label.equals(fullName)) {
            return fullName;
        }
        return fullName + " (" + label + ")";
    }

    private static LinkedHashMap<String, Object> multilingualMap(String text) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("it", text);
        map.put("en", text);
        return map;
    }
}
