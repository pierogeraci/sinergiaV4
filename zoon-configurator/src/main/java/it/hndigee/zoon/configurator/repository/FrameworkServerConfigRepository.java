package it.hndigee.zoon.configurator.repository;

import it.hndigee.zoon.configurator.model.FrameworkServerConfig;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FrameworkServerConfigRepository extends BaseAbstractRepository<FrameworkServerConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig getFrameworkServerConfigByIdOrganizationEquals(Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig getFrameworkServerConfigByIdOrganizationIsNull();

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig getFrameworkServerConfigByDomainUrlEquals(String domainUrl);

}
