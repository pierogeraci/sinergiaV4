package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_TAG_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface TagService {

    /**
     * {@value ConstantsDoc#DOC_USER_GET_TAGS}
     *
     * @return List
     */
    Object getAllTagsByProfile();

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param tagId {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @return Boolean
     */
    Object deleteTag(String tagId);

    /**
     * {@value ConstantsDoc#DOC_CREATE_TAG}
     *
     * @param tag            {@value ConstantsDoc#DOC_USED_TAG}
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Boolean
     */
    Object createTag(String tag, String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_ITEM_GET_USER_PROFILE_TAG}
     *
     * @param itemId        {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @return List
     */
    Object getAllTagsByUserProfileItem(String itemId);

    /**
     * {@value ConstantsDoc#DOC_ITEM_ADD_USER_PROFILE_TAG}
     *
     * @param tagId          {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return Boolean
     */
    Object associateTagItem(String tagId, String itemId, String collectionName);

    /**
     * {@value ConstantsDoc#DOC_ITEM_REMOVE_TAG}
     *
     * @param itemId                   {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param tagId                    {@value ConstantsDoc#DOC_USED_JCR_UUID_TAG}
     * @return Boolean
     */
    Object removeAssociationTagItem(String itemId, String tagId);

}
