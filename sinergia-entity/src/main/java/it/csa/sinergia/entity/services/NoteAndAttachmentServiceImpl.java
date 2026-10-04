package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsMultilingual;
import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import it.csa.sinergia.utils.utils.Multilingual;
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
    public Boolean updateNote(String itemId, String noteId, Object note, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("noteId", noteId);
        if (collectionName != null) {
            queryParams.put("collectionName", collectionName);
        }
        restTemplate.putForObject(ConstantsUrl.Framework.PUT_ITEM_NOTE, note, new HttpHeaders(), null, queryParams, Object.class);

        saveLogSafely(ConstantsMultilingual.MSG_LOG_PUT_NOTE, itemId, "sinergiaNoteInstances");
        return Boolean.TRUE;
    }

    @Override
    public Boolean saveAttachment(String itemId, String collectionName, Object file) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("collectionName", collectionName);
        Boolean uploaded = restTemplate.postForObject(ConstantsUrl.Framework.POST_ITEM_ATTACHMENT, file, new HttpHeaders(), null, queryParams, Boolean.class);
        if (!Boolean.TRUE.equals(uploaded)) {
            throw new IllegalStateException("Attachment upload did not complete");
        }
        saveLogSafely(ConstantsMultilingual.MSG_LOG_POST_ATTACHMENT, itemId, collectionName);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteAttachment(String itemId, String attachmentId, String collectionName) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        queryParams.put("attachmentId", attachmentId);
        queryParams.put("collectionName", collectionName);
        Boolean deleted = restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_ITEM_ATTACHMENT, new HttpHeaders(), null, queryParams, Boolean.class);
        if (!Boolean.TRUE.equals(deleted)) {
            throw new IllegalStateException("Attachment deletion did not complete");
        }
        saveLogSafely(ConstantsMultilingual.MSG_LOG_DELETE_ATTACHMENT, itemId, collectionName);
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
