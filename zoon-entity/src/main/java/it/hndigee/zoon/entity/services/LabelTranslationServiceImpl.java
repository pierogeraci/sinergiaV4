package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import it.hndigee.zoon.entity.utils.ConstantsParameters;
import it.hndigee.zoon.entity.utils.ConstantsUrl;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_LABEL_TRANSLATIONS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@SuppressWarnings("unchecked")
@Slf4j
@Service
public class LabelTranslationServiceImpl implements LabelTranslationService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param restTemplate {@value ConstantsDoc#DOC_USED_REST_TEMPLATE}
     */
    @Autowired
    public LabelTranslationServiceImpl(RestTemplateB2B restTemplate) {
        this.restTemplate = restTemplate;
    }

    private final RestTemplateB2B restTemplate;

    @Override
    public LinkedHashMap<String, Multilingual> getLabelTranslation() {
        LinkedHashMap<String, Object> mapEntry = restTemplate.getForObject(ConstantsUrl.Framework.GET_TRANSLATIONS, new HttpHeaders(), LinkedHashMap.class);
        LinkedHashMap<String, Multilingual> translations = new LinkedHashMap<>();
        assert mapEntry != null;
        for (LinkedHashMap<String, Object> map : (List<LinkedHashMap<String, Object>>) mapEntry.get(ConstantsParameters.PROPERTY_ENTRIES)) {
            Multilingual labelTranslation = new Multilingual((LinkedHashMap<String, Object>) map.get("translations"));
            translations.put((String) map.get("key"), labelTranslation);
        }
        return translations;

    }
}
