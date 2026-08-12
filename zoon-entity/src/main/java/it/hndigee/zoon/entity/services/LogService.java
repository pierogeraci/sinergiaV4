package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_LOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface LogService {
    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param activity    {@value ConstantsDoc#DOC_USED_LOG_ACTIVITY_MULTILINGUAL}
     * @param description {@value ConstantsDoc#DOC_USED_LOG_DESCRIPTION_MULTILINGUAL}
     * @param item        {@value ConstantsDoc#DOC_USED_JCR_ITEM}
     */
    void saveLogUser(Multilingual activity, Multilingual description, LinkedHashMap<String, Object> item);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param logMap {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     */
    void saveLogUserAction(LinkedHashMap<String, Object> logMap);

}
