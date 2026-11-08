package it.csa.sinergia.user.manager.config;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.validation.constraints.NotBlank;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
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


    @NotBlank
    private String sinergiaEngineHost;
}
