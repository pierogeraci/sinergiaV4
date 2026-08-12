package it.hndigee.zoon.configurator.repository;

import it.hndigee.zoon.configurator.model.FilterData;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_FILTER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FilterDataRepository extends BaseAbstractRepository<FilterData, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param idFilterConfig      {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param idFilterDataCatalog {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return FilterData
     */
    FilterData getFilterDataByIdFilterConfigEqualsAndIdFilterDataCatalogEquals(Long idFilterConfig, Long idFilterDataCatalog);

}
