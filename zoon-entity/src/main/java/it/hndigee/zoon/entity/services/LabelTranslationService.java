package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;

import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_LABEL_TRANSLATIONS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface LabelTranslationService {

    /**
     * {@value ConstantsDoc#DOC_GET_LABEL_TRANSLATIONS}
     *
     * @return LinkedHashMap
     */
    LinkedHashMap<String, Multilingual> getLabelTranslation();

}
