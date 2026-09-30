package it.hndigee.zoon.entity.config;

import it.hndigee.zoon.entity.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Configuration
@PropertySource("classpath:configApp.properties")
@Data
public class ConfigProperties {

}
