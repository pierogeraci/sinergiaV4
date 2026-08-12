package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_QUERY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface QueryService {

    /**
     * {@value ConstantsDoc#DOC_GET_ITEM_FOR_LOG_BY_JCR_UUID}
     *
     * @param itemId         {@value ConstantsDoc#DOC_USED_JCR_UUID_ITEM}
     * @param collectionName
     * @return ItemDTO
     */
    LinkedHashMap<String, Object> getItemByIdForLog(String itemId, String collectionName);

}
