package it.csa.sinergia.api;

import it.csa.sinergia.api.filter.RequestFilter;
import it.csa.sinergia.api.interceptor.HeaderModifierInterceptor;
import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.utils.config.CustomCommonsMultipartResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@SpringBootApplication
@Slf4j
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    public RestTemplate restTemplate(
            @org.springframework.beans.factory.annotation.Value("${api.transport.connect-timeout-ms:3000}") int connectTimeout,
            @org.springframework.beans.factory.annotation.Value("${api.transport.read-timeout-ms:30000}") int readTimeout) {
        RestTemplate restTemplate = new it.csa.sinergia.api.utils.ExternalRestTemplate(connectTimeout, readTimeout);
        List<ClientHttpRequestInterceptor> interceptors = restTemplate.getInterceptors();
        if (CollectionUtils.isEmpty(interceptors)) {
            interceptors = new ArrayList<>();
        }
        interceptors.add(new HeaderModifierInterceptor());
        restTemplate.setInterceptors(interceptors);
        return restTemplate;
    }

    @Bean(name = "multipartResolver")
    public CustomCommonsMultipartResolver commonsMultipartResolver(it.csa.sinergia.api.config.ApiLimits limits) {
        CustomCommonsMultipartResolver multipartResolver = new CustomCommonsMultipartResolver();
        multipartResolver.setMaxUploadSize(limits.getRequestBytes());
        multipartResolver.setMaxUploadSizePerFile(limits.getFileBytes());
        return multipartResolver;
    }

    @Bean
    public FilterRegistrationBean<it.csa.sinergia.api.filter.ApiLimitsFilter> apiLimitsFilter(
            it.csa.sinergia.api.config.ApiLimits limits) {
        FilterRegistrationBean<it.csa.sinergia.api.filter.ApiLimitsFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new it.csa.sinergia.api.filter.ApiLimitsFilter(limits));
        bean.setOrder(org.springframework.core.Ordered.HIGHEST_PRECEDENCE + 10);
        bean.addUrlPatterns("/*");
        return bean;
    }

    @Bean
    public FilterRegistrationBean<RequestFilter> getPeticionFilter() {
        FilterRegistrationBean<RequestFilter> registration = new FilterRegistrationBean<RequestFilter>();
        registration.setFilter(new RequestFilter());
        registration.addUrlPatterns("/*");
        registration.setName("requestFilter");
        return registration;
    }

}