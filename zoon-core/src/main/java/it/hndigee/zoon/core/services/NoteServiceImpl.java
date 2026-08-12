package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsParameters;
import it.hndigee.zoon.core.utils.ConstantsUrl;
import it.hndigee.zoon.core.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

/**
 * {@value ConstantsDoc#CLASS_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */

@Slf4j
@Service
public class NoteServiceImpl implements NoteService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public NoteServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public Object getAllNotes(Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.postForObject(ConstantsUrl.Entity.GET_NOTE_SEARCH_PAGED, search, requestHeaders, Object.class);
    }

    @Override
    public Object countAllNotes(Object search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.postForObject(ConstantsUrl.Entity.GET_NOTE_SEARCH_COUNT, search, requestHeaders, Object.class);
    }

    @Override
    public Object createNote(Object note) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.postForObject(ConstantsUrl.Entity.POST_NOTE, note, requestHeaders, Object.class);
    }

    @Override
    public Object updateNote(String itemId, Object note) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Entity.PUT_NOTE, note, requestHeaders, Object.class);
    }

    @Override
    public Object deleteNote(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.Entity.DELETE_NOTE, requestHeaders, Object.class);
    }

    @Override
    public Object getNote(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_NOTE, requestHeaders, Object.class);
    }

    @Override
    public Object searchItems(String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.Entity.GET_NOTES_SEARCH_PAGED, requestHeaders, Object.class);
    }

    @Override
    public Object addPinned(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Entity.NOTE_PIN, null, requestHeaders, Object.class);
    }

    @Override
    public Object removePinned(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Entity.NOTE_UNPIN, null, requestHeaders, Object.class);
    }

}


