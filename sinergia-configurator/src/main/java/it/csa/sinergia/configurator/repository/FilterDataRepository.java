package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.FilterData;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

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
