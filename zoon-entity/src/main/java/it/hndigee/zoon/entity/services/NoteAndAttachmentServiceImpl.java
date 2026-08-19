package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsMultilingual;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_NOTES_AND_ATTACHMENTS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class NoteAndAttachmentServiceImpl implements NoteAndAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     * @param queryService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public NoteAndAttachmentServiceImpl(LogService mylog, RestTemplateB2B restTemplate, QueryService queryService) {
        this.mylog = mylog;
        this.restTemplate = restTemplate;
        this.queryService = queryService;
    }

    private final LogService mylog;

    private final RestTemplateB2B restTemplate;

    private final QueryService queryService;

    @Override
    public Object getNotesAndAttachmentsByItemAndUser(String itemId, Boolean note, Boolean attachment, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("note", note);
        queryParams.put("attachment", attachment);
        queryParams.put("collectionName", collectionName);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_NOTES_AND_ATTACHMENTS, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Boolean createNote(String itemId, Object note, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        restTemplate.postForObject(ConstantsUrl.Framework.POST_ITEM_NOTE, note, new HttpHeaders(), null, queryParams, Object.class);
        saveLogSafely(ConstantsMultilingual.MSG_LOG_POST_NOTE, itemId, collectionName);
        return Boolean.TRUE;
    }

    @Override
    public Boolean updateNote(String itemId, String noteId, Object note) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("noteId", noteId);
        restTemplate.putForObject(ConstantsUrl.Framework.PUT_ITEM_NOTE, note, new HttpHeaders(), null, queryParams, Object.class);

        LinkedHashMap<String, Object> itemForLog = queryService.getItemByIdForLog(itemId, "zoonNoteInstances");
        mylog.saveLogUser(ConstantsMultilingual.MSG_LOG_PUT_NOTE, ConstantsMultilingual.MSG_LOG_PUT_NOTE, itemForLog);
        return Boolean.TRUE;
    }

    @Override
    public Boolean saveAttachment(String itemId, String collectionName, Object file) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        restTemplate.postForObject(ConstantsUrl.Framework.POST_ITEM_ATTACHMENT, file, new HttpHeaders(), null, queryParams, Object.class);

        LinkedHashMap<String, Object> itemForLog = queryService.getItemByIdForLog(itemId, "zoonAttachmentInstances");
        mylog.saveLogUser(ConstantsMultilingual.MSG_LOG_POST_ATTACHMENT, ConstantsMultilingual.MSG_LOG_POST_ATTACHMENT, itemForLog);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteAttachment(String itemId, String attachmentId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("containerId", itemId);
        queryParams.put("itemId", attachmentId);
        restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_ITEM_ATTACHMENT, new HttpHeaders(), null, queryParams, Object.class);

        LinkedHashMap<String, Object> itemForLog = queryService.getItemByIdForLog(itemId, "zoonAttachmentInstances");
        mylog.saveLogUser(ConstantsMultilingual.MSG_LOG_DELETE_ATTACHMENT, ConstantsMultilingual.MSG_LOG_DELETE_ATTACHMENT, itemForLog);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteNote(String itemId, String noteId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("noteId", noteId);
        queryParams.put("collectionName", collectionName);
        restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_ITEM_NOTE, new HttpHeaders(), null, queryParams, Object.class);
        saveLogSafely(ConstantsMultilingual.MSG_LOG_DELETE_NOTE, itemId, collectionName);
        return Boolean.TRUE;
    }

    private void saveLogSafely(Multilingual message, String itemId, String collectionName) {
        try {
            LinkedHashMap<String, Object> itemForLog = queryService.getItemByIdForLog(itemId, collectionName);
            mylog.saveLogUser(message, message, itemForLog);
        } catch (RuntimeException exception) {
            log.warn("Item technical resource operation completed, but its audit log could not be saved for item {}.", itemId, exception);
        }
    }

}
