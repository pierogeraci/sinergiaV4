package it.hndigee.zoon.log.manager.services;

import it.hndigee.zoon.log.manager.exceptions.PreconditionFailedException;
import it.hndigee.zoon.log.manager.job.MyLogSystemJob;
import it.hndigee.zoon.log.manager.job.MyLogUserJob;
import it.hndigee.zoon.log.manager.model.ConfigLog;
import it.hndigee.zoon.log.manager.model.dto.BaseConfigLogDTO;
import it.hndigee.zoon.log.manager.model.dto.ConfigLogDTO;
import it.hndigee.zoon.log.manager.repository.ConfigLogRepository;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsParameters;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.quartz.impl.StdSchedulerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.SimpleScheduleBuilder.simpleSchedule;
import static org.quartz.TriggerBuilder.newTrigger;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
@Service
public class ConfigLogServiceImpl implements ConfigLogService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository                   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param myHistoricalLogUserService   {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param myHistoricalLogSystemService {@value ConstantsDoc#DOC_USED_SERVICE}
     * @throws SchedulerException SchedulerException
     */
    @Autowired
    public ConfigLogServiceImpl(ConfigLogRepository repository, MyHistoricalLogUserService myHistoricalLogUserService, MyHistoricalLogSystemService myHistoricalLogSystemService) throws SchedulerException {
        this.repository = repository;
        this.myHistoricalLogUserService = myHistoricalLogUserService;
        this.myHistoricalLogSystemService = myHistoricalLogSystemService;
        this.scheduler = StdSchedulerFactory.getDefaultScheduler();
        this.scheduler.start();
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    ConfigLogRepository repository;

    /**
     * {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    MyHistoricalLogUserService myHistoricalLogUserService;

    /**
     * {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    MyHistoricalLogSystemService myHistoricalLogSystemService;

    /**
     * {@value ConstantsDoc#DOC_USED_SCHEDULER}
     */
    Scheduler scheduler;

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @return List
     */
    public List<ConfigLog> getAllConfig() {
        return repository.findAll();
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigLogBean
     */
    @Override
    public ConfigLog saveConfig(ConfigLogDTO objectDTO) throws SchedulerException {
        // Controllo se esiste già una configurazione per questo idOwner e System
        ConfigLog objectBean = repository.getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(objectDTO.getIdOwner(), objectDTO.getSystem(), objectDTO.getType());
        if (objectBean != null) {
            throw new PreconditionFailedException();
        }
        objectBean = new ConfigLog();
        objectBean.setIdOwner(objectDTO.getIdOwner());
        objectBean.setSystem(objectDTO.getSystem());
        objectBean.setType(objectDTO.getType());
        objectBean = setBeanFromDTO(objectDTO, objectBean);
        // Creo gli scheduler per la storicizzazione dei log
        objectBean = repository.save(objectBean);
        createScheduler(objectBean);
        return objectBean;
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param idOwner   {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system    {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type      {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ConfigLogBean
     */
    @Override
    public ConfigLog updateConfig(Long idOwner, String system, String type, BaseConfigLogDTO objectDTO) throws SchedulerException {
        ConfigLog objectBean = repository.getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(idOwner, system, type);
        if (objectBean == null) {
            log.error("LogManager Configuration with idOwner: {} and system: {} and type: {} not found", idOwner, system, type);
            throw new PreconditionFailedException();
        }
        setBeanFromDTO(objectDTO, objectBean);
        this.deleteScheduler(objectBean);
        objectBean = repository.save(objectBean);
        this.createScheduler(objectBean);
        return objectBean;
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idOwner {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param system  {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param type    {@value ConstantsDoc#DOC_USED_LOG_TYPE}
     * @return Boolean
     */
    @Override
    public Boolean deleteConfig(Long idOwner, String system, String type) throws SchedulerException {
        ConfigLog objectBean = repository.getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(idOwner, system, type);
        if (objectBean == null) {
            log.error("LogManager Configuration with idOwner: {} and system: {} and type: {} not found", idOwner, system, type);
            throw new PreconditionFailedException();
        }
        this.deleteScheduler(objectBean);
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    /**
     * {@value ConstantsDoc#DOC_SET_FROM_DTO}
     *
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_DTO}
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return ConfigLog
     */
    private ConfigLog setBeanFromDTO(BaseConfigLogDTO objectDTO, ConfigLog objectBean) {
        if (objectBean == null) {
            objectBean = new ConfigLog();
        }
        objectBean.setFlagActiveLevelInfo(objectDTO.getFlagActiveLevelInfo());
        objectBean.setFlagActiveLevelWarning(objectDTO.getFlagActiveLevelWarning());
        objectBean.setFlagActiveLevelError(objectDTO.getFlagActiveLevelError());
        objectBean.setFlagActiveLevelCritical(objectDTO.getFlagActiveLevelCritical());
        objectBean.setQuantityLogAvailability((long) objectDTO.getQuantityLogAvailability());
        return objectBean;
    }

    /**
     * {@value ConstantsDoc#DOC_CREATE_SCHEDULER}
     *
     * @param configLog {@value ConstantsDoc#DOC_USED_OBJECT}
     */
    public void createScheduler(ConfigLog configLog) throws SchedulerException {
        String schedulerName = configLog.getType().concat("-").concat(String.valueOf(configLog.getIdOwner())).concat("-").concat(configLog.getSystem());
        JobDataMap jdm = new JobDataMap();
        jdm.put("configLogBean", configLog);
        JobDetail job;
        if (configLog.getType().equalsIgnoreCase(ConstantsParameters.TYPE_USER)) {
            jdm.put(MyHistoricalLogUserService.class.toString(), myHistoricalLogUserService);
            job = newJob(MyLogUserJob.class)
                    .withIdentity(schedulerName)
                    .usingJobData(jdm)
                    .build();
        } else {
            jdm.put(MyHistoricalLogSystemService.class.toString(), myHistoricalLogSystemService);
            job = newJob(MyLogSystemJob.class)
                    .withIdentity(schedulerName)
                    .usingJobData(jdm)
                    .build();
        }
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(Calendar.DATE, 1);
        cal.set(Calendar.HOUR, 2);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        Date executionDate = cal.getTime();
        SimpleTrigger trigger = newTrigger().withIdentity("trigger-".concat(schedulerName))
                .startAt(executionDate)
                .withSchedule(simpleSchedule().withIntervalInHours(24).repeatForever())
                .build();
        scheduler.scheduleJob(job, trigger);
        log.info("Create Scheduler: " + schedulerName);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_SCHEDULER}
     *
     * @param configLog {@value ConstantsDoc#DOC_USED_OBJECT}
     * @throws SchedulerException SchedulerException
     */
    private void deleteScheduler(ConfigLog configLog) throws SchedulerException {
        String jobName = configLog.getType().concat("-").concat(String.valueOf(configLog.getIdOwner())).concat("-").concat(configLog.getSystem());
        scheduler.deleteJob(new JobKey(jobName, scheduler.DEFAULT_GROUP));
        log.info("Deleted Scheduler: " + jobName);
    }

}