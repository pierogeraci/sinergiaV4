package it.csa.sinergia.log.manager;

import it.csa.sinergia.log.manager.filter.RequestFilter;
import it.csa.sinergia.log.manager.interceptor.HeaderModifierInterceptor;
import it.csa.sinergia.log.manager.model.ConfigLog;
import it.csa.sinergia.log.manager.services.ConfigLogService;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.ArrayList;
import java.util.List;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@EnableWebMvc
@SpringBootApplication
public class Application {

    @Autowired
    private ApplicationContext appContext;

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
        FilterRegistrationBean<RequestFilter> registration = new FilterRegistrationBean<RequestFilter>();
        registration.setFilter(new RequestFilter());
        registration.addUrlPatterns("/*");
        registration.setName("requestFilter");
        return registration;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void runScheduler() throws SchedulerException {
        ConfigLogService configLogService = appContext.getBean(ConfigLogService.class);
        List<ConfigLog> configLogList = configLogService.getAllConfig();
        for (ConfigLog configLog : configLogList) {
            configLogService.createScheduler(configLog);
        }
    }

}
