package it.csa.sinergia.log.manager.repository;

import it.csa.sinergia.log.manager.model.ConfigLog;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_CONFIG_LOG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface ConfigLogRepository extends BaseAbstractRepository<ConfigLog, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idOwner {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system  {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type    {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @return ConfigLog
     */
    ConfigLog getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(Long idOwner, String system, String type);

}