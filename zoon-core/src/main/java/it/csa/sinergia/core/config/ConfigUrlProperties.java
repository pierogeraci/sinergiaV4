package it.csa.sinergia.core.config;

import it.csa.sinergia.core.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.validation.constraints.NotBlank;

/**
 * {@value ConstantsDoc#CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "url")
@Data
public class ConfigUrlProperties {

    @NotBlank
    private String logManager;

    @NotBlank
    private String userManager;

    @NotBlank
    private String configurator;

    @NotBlank
    private String entity;

    @NotBlank
    private String engine;

    @NotBlank
    private String communicator;

}
