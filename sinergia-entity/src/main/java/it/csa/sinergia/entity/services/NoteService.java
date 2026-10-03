package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_NOTE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface NoteService {

    /**
     * {@value ConstantsDoc#DOC_GET_ALL_NOTES}
     *
     * @param query {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object getAllNotes(Object query);

    /**
     * {@value ConstantsDoc#DOC_COUNT_ALL_NOTES}
     *
     * @param query    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object countAllNotes(Object query);

    /**
     * {@value ConstantsDoc#DOC_CREATE_NOTE}
     *
     * @param note    {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Object
     */
    Object createNote(Object note);

    /**
     * {@value ConstantsDoc#DOC_UPDATE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note    {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return Object
     */
    Object updateNote(String itemId, Object note);

    /**
     * {@value ConstantsDoc#DOC_DELETE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Object
     */
    Object deleteNote(String itemId);

    /**
     * {@value ConstantsDoc#DOC_GET_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Object
     */
    Object getNote(String itemId);

    /**
     * {@value ConstantsDoc#DOC_SEARCH_ITEMS_NOTE}
     *
     * @param search {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Object
     */
    Object searchItems(String search);

    /**
     * {@value ConstantsDoc#DOC_NOTE_ADD_PINNED}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Object
     */
    Object addPinned(String itemId);

    /**
     * {@value ConstantsDoc#DOC_NOTE_REMOVE_PINNED}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Object
     */
    Object removePinned(String itemId);
}
