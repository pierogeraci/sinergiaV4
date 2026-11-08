package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.utils.utils.Multilingual;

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
