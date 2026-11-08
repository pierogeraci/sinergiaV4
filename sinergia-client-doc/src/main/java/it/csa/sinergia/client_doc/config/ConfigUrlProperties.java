package it.csa.sinergia.client_doc.config;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;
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
    private String logManagerSystem;

    @NotBlank
    private String core;

}
