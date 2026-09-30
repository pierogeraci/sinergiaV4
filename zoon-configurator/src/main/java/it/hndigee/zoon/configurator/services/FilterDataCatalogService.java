package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FilterDataCatalog;
import it.hndigee.zoon.configurator.model.dto.FilterDataCatalogDTO;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_FILTER_DATA_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FilterDataCatalogService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return FilterDataCatalog
     */
    FilterDataCatalog saveFilterDataCatalog(FilterDataCatalog objectBean, FilterDataCatalogDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteFilterDataCatalog(FilterDataCatalog objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return FilterDataCatalog
     */
    FilterDataCatalog findById(Long id);

}
