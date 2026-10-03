package it.csa.sinergia.communicator;

import it.csa.sinergia.communicator.filter.RequestFilter;
import it.csa.sinergia.communicator.interceptor.HeaderModifierInterceptor;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.ArrayList;
import java.util.List;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@SpringBootApplication
public class Application {

    //FIXME Scheduler per invio email in coda
//    @Autowired
//    private ApplicationContext appContext;

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        List<ClientHttpRequestInterceptor> interceptors = restTemplate.getInterceptors();
        if (CollectionUtils.isEmpty(interceptors)) {
            interceptors = new ArrayList<>();
        }
        interceptors.add(new HeaderModifierInterceptor());
        restTemplate.setInterceptors(interceptors);
        return restTemplate;
    }

    @Bean
    public FilterRegistrationBean<RequestFilter> getPeticionFilter() {
        FilterRegistrationBean<RequestFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new RequestFilter());
        registration.addUrlPatterns("/*");
        registration.setName("requestFilter");
        return registration;
    }


    //FIXME Scheduler per invio email in coda
//    @EventListener(ApplicationReadyEvent.class)
//    public void runScheduler() throws SchedulerException {
//        Scheduler scheduler = appContext.getBean(Scheduler.class);
//        SendMailService sendMailService = appContext.getBean(SendMailService.class);
//        SchedulerProperties schedulerProperties = appContext.getBean(SchedulerProperties.class);
//        JobDataMap jdm = new JobDataMap();
//        jdm.put(SendMailService.class.toString(), sendMailService);
//        JobDetail job = newJob(SendMailJob.class)
//                .withIdentity("communicatorSendMail")
//                .usingJobData(jdm)
//                .build();
//        SimpleTrigger trigger = newTrigger().withIdentity("trigger.".concat("communicatorSendMail"))
//                .startNow()
//                .withSchedule(simpleSchedule().withIntervalInMinutes(Integer.parseInt(schedulerProperties.getInterval())).repeatForever())
//                .build();
//        scheduler.scheduleJob(job, trigger);
//    }

}
