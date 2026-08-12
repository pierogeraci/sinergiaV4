package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class NoteServiceImpl implements NoteService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public NoteServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getAllNotes(Object query) {
        return restTemplate.postForObject(ConstantsUrl.Framework.GET_ALL_NOTES, query, new HttpHeaders(), Object.class);
    }

    @Override
    public Object countAllNotes(Object query) {
        return restTemplate.postForObject(ConstantsUrl.Framework.COUNT_ALL_NOTES, query, new HttpHeaders(), Object.class);
    }

    @Override
    public Object createNote(Object note) {
        return restTemplate.postForObject(ConstantsUrl.Framework.POST_NOTE, note, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateNote(String itemId, Object note) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.putForObject(ConstantsUrl.Framework.PUT_NOTE, note, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object deleteNote(String itemId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.deleteForObject(ConstantsUrl.Framework.DELETE_NOTE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object getNote(String itemId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_NOTE, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object searchItems(String search) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("search", search);
        return restTemplate.getForObject(ConstantsUrl.Framework.NOTE_SEARCH_ITEMS, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object addPinned(String itemId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.putForObject(ConstantsUrl.Framework.NOTE_PIN, null, new HttpHeaders(), null, queryParams, Object.class);
    }

    @Override
    public Object removePinned(String itemId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("itemId", itemId);
        return restTemplate.putForObject(ConstantsUrl.Framework.NOTE_UNPIN, null, new HttpHeaders(), null, queryParams, Object.class);
    }
}
