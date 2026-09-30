package it.hndigee.zoon.communicator.config;

import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.validation.constraints.NotBlank;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "url")
@Data
public class ConfigUrlProperties {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} logManagerSystem {@value ConstantsDoc#DOC_FIELD_DOC_LOG_SYSTEM}
     */
    @NotBlank
    private String logManagerSystem;

}
