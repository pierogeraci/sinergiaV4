package it.csa.sinergia.core.services;

import it.csa.sinergia.core.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface NoteService {

    /**
     * {@value ConstantsDoc#METHOD_SEARCH_PAGED_NOTE}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object getAllNotes(Object search);

    /**
     * {@value ConstantsDoc#METHOD_COUNT_NOTE}
     *
     * @param search      {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object countAllNotes(Object search);

    /**
     * {@value ConstantsDoc#METHOD_POST_NOTE}
     *
     * @param note        {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return Object
     */
    Object createNote(Object note);

    /**
     * {@value ConstantsDoc#METHOD_PUT_NOTE}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @param note        {@value ConstantsDoc#FIELD_NOTE}
     * @return Object
     */
    Object updateNote(String itemId, Object note);

    /**
     * {@value ConstantsDoc#METHOD_DELETE_NOTE_BY_JCR_UUID}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Object
     */
    Object deleteNote(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_GET_NOTE_BY_JCR_UUID}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Object
     */
    Object getNote(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_NOTE_SEARCH_ITEMS}
     *
     * @param search {@value ConstantsDoc#FIELD_FILTERS}
     * @return Object
     */
    Object searchItems(String search);

    /**
     * {@value ConstantsDoc#METHOD_NOTE_ADD_PINNED}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Object
     */
    Object addPinned(String itemId);

    /**
     * {@value ConstantsDoc#METHOD_NOTE_REMOVE_PINNED}
     *
     * @param itemId     {@value ConstantsDoc#FIELD_NOTE_JCR_UUID}
     * @return Object
     */
    Object removePinned(String itemId);

}
