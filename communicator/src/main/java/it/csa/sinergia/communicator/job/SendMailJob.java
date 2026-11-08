package it.csa.sinergia.communicator.job;

import it.csa.sinergia.communicator.services.SendMailService;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;

import java.util.Date;

/**
 * {@value ConstantsDoc#DOC_CLASS_JOB}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
public class SendMailJob implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) {
        JobKey key = jobExecutionContext.getJobDetail().getKey();
        log.info("Sending mail from Queue - {} - at: {}", key, new Date().toString());
        JobDataMap dataMap = jobExecutionContext.getJobDetail().getJobDataMap();
        SendMailService sendMailService = (SendMailService) dataMap.get(SendMailService.class.toString());
        sendMailService.sendMailFromQueue();
    }

}
