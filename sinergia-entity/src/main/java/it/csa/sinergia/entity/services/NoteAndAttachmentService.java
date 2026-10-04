package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_NOTES_AND_ATTACHMENTS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface NoteAndAttachmentService {

    /**
     * {@value ConstantsDoc#DOC_GET_NOTES_AND_ATTACHMENTS_BY_ITEM_AND_USER}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note           {@value ConstantsDoc#DOC_USED_ACTIVE_NOTE}
     * @param attachment     {@value ConstantsDoc#DOC_USED_ACTIVE_ATTACHMENT}
     * @param collectionName
     * @return Object
     */
    Object getNotesAndAttachmentsByItemAndUser(String itemId, Boolean note, Boolean attachment, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_SAVE_NOTE}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param note           {@value ConstantsDoc#DOC_USED_NOTE}
     * @param collectionName
     * @return Boolean
     */
    Boolean createNote(String itemId, Object note, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_SAVE_NOTE}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param noteId
     * @param note   {@value ConstantsDoc#DOC_USED_NOTE}
     * @return Boolean
     */
    Boolean updateNote(String itemId, String noteId, Object note, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_SAVE_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param file        {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Boolean
     */
    Boolean saveAttachment(String itemId, String collectionName, Object file);

    /**
     * {@value ConstantsDoc#DOC_DELETE_NOTE_AND_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param itemId     {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Boolean
     */
    Boolean deleteAttachment(String itemId, String attachmentId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_DELETE_NOTE_AND_ATTACHMENT}
     *
     * @param itemId {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param itemId     {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return Boolean
     */
    Boolean deleteNote(String itemId, String noteId, String collectionName);
}
