package it.csa.sinergia.log.manager.job;

import it.csa.sinergia.log.manager.model.ConfigLog;
import it.csa.sinergia.log.manager.services.MyHistoricalLogSystemService;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;

import java.util.Date;

/**
 * {@value ConstantsDoc#DOC_CLASS_JOB_SYSTEM}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
public class MyLogSystemJob implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) {
        JobKey key = jobExecutionContext.getJobDetail().getKey();
        log.info("Historicization System Log job execution - {} - at: {}", key, new Date().toString());
        JobDataMap dataMap = jobExecutionContext.getJobDetail().getJobDataMap();
        MyHistoricalLogSystemService myHistoricalLogSystemService = (MyHistoricalLogSystemService) dataMap.get(MyHistoricalLogSystemService.class.toString());
        ConfigLog configLog = (ConfigLog) dataMap.get("configLogBean");
        myHistoricalLogSystemService.historicizesLog(configLog);
    }

}