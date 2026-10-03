package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.model.ConfigLog;
import it.csa.sinergia.log.manager.model.dto.BaseConfigLogDTO;
import it.csa.sinergia.log.manager.model.dto.ConfigLogDTO;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.quartz.SchedulerException;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface ConfigLogService {

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @return List
     */
    List<ConfigLog> getAllConfig();

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigLogBean
     * @throws SchedulerException SchedulerException
     */
    ConfigLog saveConfig(ConfigLogDTO objectDTO) throws SchedulerException;

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param idOwner   {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system    {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type      {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigLogBean
     * @throws SchedulerException SchedulerException
     */
    ConfigLog updateConfig(Long idOwner, String system, String type, BaseConfigLogDTO objectDTO) throws SchedulerException;

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idOwner {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system  {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type    {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @return Boolean
     * @throws SchedulerException SchedulerException
     */
    Boolean deleteConfig(Long idOwner, String system, String type) throws SchedulerException;

    /**
     * {@value ConstantsDoc#DOC_CREATE_SCHEDULER}
     *
     * @param configLog {@value ConstantsDoc#DOC_USED_OBJECT}
     * @throws SchedulerException SchedulerException
     */
    void createScheduler(ConfigLog configLog) throws SchedulerException;

}