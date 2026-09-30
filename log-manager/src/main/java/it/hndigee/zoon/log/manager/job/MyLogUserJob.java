package it.hndigee.zoon.log.manager.job;

import it.hndigee.zoon.log.manager.model.ConfigLog;
import it.hndigee.zoon.log.manager.services.MyHistoricalLogUserService;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;

import java.util.Date;

/**
 * {@value ConstantsDoc#DOC_CLASS_JOB_USER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
public class MyLogUserJob implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) {
        JobKey key = jobExecutionContext.getJobDetail().getKey();
        log.info("Historicization User Log job execution - {} - at: {}", key, new Date().toString());
        JobDataMap dataMap = jobExecutionContext.getJobDetail().getJobDataMap();
        MyHistoricalLogUserService myHistoricalLogUserService = (MyHistoricalLogUserService) dataMap.get(MyHistoricalLogUserService.class.toString());
        ConfigLog configLog = (ConfigLog) dataMap.get("configLogBean");
        myHistoricalLogUserService.historicizesLog(configLog);
    }

}