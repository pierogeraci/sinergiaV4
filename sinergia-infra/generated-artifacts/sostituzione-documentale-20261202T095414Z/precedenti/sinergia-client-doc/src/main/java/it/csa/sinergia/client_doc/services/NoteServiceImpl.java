package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import it.csa.sinergia.client_doc.utils.ConstantsParameters;
import it.csa.sinergia.client_doc.utils.ConstantsUrl;
import it.csa.sinergia.client_doc.utils.RestTemplateB2B;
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
        return restTemplate.postForObject(ConstantsUrl.Core.GET_ALL_NOTE, search, requestHeaders, Object.class);
    }

    @Override
    public Object countAllNotes(Object search) {
        return restTemplate.postForObject(ConstantsUrl.Core.COUNT_ALL_NOTE, search, new HttpHeaders(), Object.class);
    }

    @Override
    public Object createNote(Object note) {
        return restTemplate.postForObject(ConstantsUrl.Core.POST_NOTE, note, new HttpHeaders(), Object.class);
    }

    @Override
    public Object updateNote(String itemId, Object note) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Core.PUT_NOTE, note, requestHeaders, Object.class);
    }

    @Override
    public Object deleteNote(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_NOTE, requestHeaders, Object.class);
    }

    @Override
    public Object getNoteById(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_NOTE, requestHeaders, Object.class);
    }

    @Override
    public Object searchItems(String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.Core.NOTE_SEARCH_ITEMS, requestHeaders, Object.class);
    }

    @Override
    public Object addPinned(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Core.NOTE_PIN, null, requestHeaders, Object.class);
    }

    @Override
    public Object removePinned(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        return restTemplate.putForObject(ConstantsUrl.Core.NOTE_UNPIN, null, requestHeaders, Object.class);
    }

}
