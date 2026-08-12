package it.hndigee.zoon.configurator.services;

import it.hndigee.zoon.configurator.model.FrameworkServerConfig;
import it.hndigee.zoon.configurator.model.dto.FrameworkServerConfigDTO;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface FrameworkServerConfigService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @return FrameworkServerConfig
     */
    List<FrameworkServerConfig> getAllFrameworkConfig();

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig saveFrameworkServerConfig(FrameworkServerConfig objectBean, FrameworkServerConfigDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_DELETE_OBJECT}
     * @return Boolean
     */
    Boolean deleteFrameworkServerConfig(FrameworkServerConfig objectBean);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOrganization  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig getFrameworkServerConfigByIdOrganization(Long idOrganization);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param domainUrl {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return FrameworkServerConfig
     */
    FrameworkServerConfig getFrameworkServerConfigByDomainUrl(String domainUrl);

}
