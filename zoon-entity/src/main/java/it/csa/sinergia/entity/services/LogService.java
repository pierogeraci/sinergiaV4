package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.utils.utils.Multilingual;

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
