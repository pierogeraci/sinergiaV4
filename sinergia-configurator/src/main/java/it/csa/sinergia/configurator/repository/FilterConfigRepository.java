package it.csa.sinergia.configurator.repository;

import it.csa.sinergia.configurator.model.FilterConfig;
import it.csa.sinergia.configurator.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_FILTER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FilterConfigRepository extends BaseAbstractRepository<FilterConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param active         {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return FilterConfig
     */
    List<FilterConfig> getAllByIdOrganizationEqualsAndActiveEqualsOrderById(Long idOrganization, String active);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param active {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return FilterConfig
     */
    List<FilterConfig> getAllByIdOrganizationIsNullAndActiveEquals(String active);

}
