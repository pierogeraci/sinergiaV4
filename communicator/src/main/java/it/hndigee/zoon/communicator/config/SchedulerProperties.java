package it.hndigee.zoon.communicator.config;

import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.validation.constraints.NotBlank;

@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "scheduler")
@Data
public class SchedulerProperties {

    /**
     * {@value ConstantsDoc#DOC_SCHEDULER_INTERVAL}
     */
    @NotBlank
    private String interval;

}