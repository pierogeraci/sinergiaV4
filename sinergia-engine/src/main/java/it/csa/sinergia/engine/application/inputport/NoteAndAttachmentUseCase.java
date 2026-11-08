package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public interface NoteAndAttachmentUseCase {

    Object createNote(String itemId, LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo, String collectionName);

    Object updateNote(String noteId, LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo, String parentItemId, String parentCollectionName);

    Object removeNote(String itemId, String noteId, String tenantId, String collectionName);

    Object getNoteById(String itemId, String tenantId);

    Object createNote(LinkedHashMap<String, Object> noteMap, String tenantId, Map<String, Object> currentUserInfo);

    Boolean deleteNote(String itemId, String tenantId);

    List<LinkedHashMap<String, Object>> getAllNote(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    Long countAllNotes(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    List<LinkedHashMap<String, Object>> searchItems(String search, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    Boolean addPinned(String itemId, String tenantId, Map<String, Object> currentUserInfo);

    Boolean removePinned(String itemId, String tenantId, Map<String, Object> currentUserInfo);

    Boolean createAttachment(String itemId, FileModel fileDTO, String tenantId, Map<String, Object> currentUserInfo, String collectionName);

    Boolean removeAttachment(String itemId, String attachmentId, String tenantId, String collectionName);

    List<LinkedHashMap<String, Object>> getNotesAndAttachments(String itemId, Boolean note, Boolean attachment, String tenantId, String collectionName);
}
