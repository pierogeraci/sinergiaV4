package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FilterConfig;
import it.hndigee.zoon.configurator.model.dto.FilterConfigDTO;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_FILTER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FilterConfigService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return UserConfig
     */
    FilterConfig saveFilterConfig(FilterConfig objectBean, FilterConfigDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteFilterConfig(FilterConfig objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return List
     */
    List<FilterConfig> findFilterConfigsActiveByOrganizzation(String idOrganization);

}
