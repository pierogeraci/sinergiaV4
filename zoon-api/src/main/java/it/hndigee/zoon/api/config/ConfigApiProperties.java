package it.hndigee.zoon.api.config;

import it.hndigee.zoon.api.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "my")
@Data
public class ConfigApiProperties {

    @NotBlank
    private String key;

    @NotBlank
    private String username;

    @NotBlank
    private String password;

    @NotBlank
    private String domainUrl;

    @NotBlank
    private List<String> activeRest;

}
