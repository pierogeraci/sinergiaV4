package it.csa.sinergia.engine.application.inputport;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Condivisione di un item con altri profili ("Condividi con altri").
 */
public interface CollaboratorUseCase {

    List<LinkedHashMap<String, Object>> getCollaborators(String itemId, String collectionName, String tenantId,
                                                         Map<String, Object> currentUserInfo);

    LinkedHashMap<String, Object> addCollaborator(String itemId, String collectionName, String profileId,
                                                  String permission, String tenantId,
                                                  Map<String, Object> currentUserInfo);

    LinkedHashMap<String, Object> removeCollaborator(String itemId, String collectionName, String structuredId,
                                                     String tenantId, Map<String, Object> currentUserInfo);

    List<LinkedHashMap<String, Object>> getShareableProfiles(String itemId, String collectionName, String tenantId,
                                                             Map<String, Object> currentUserInfo);
}
