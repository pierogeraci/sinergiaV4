package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FilterData;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_FILTER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FilterDataService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return UserConfig
     */
    FilterData saveFilterData(FilterData objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteFilterData(FilterData objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param idFilterConfig      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idFilterDataCatalog {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return FilterData
     */
    FilterData getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(Long idFilterConfig, Long idFilterDataCatalog);

}
