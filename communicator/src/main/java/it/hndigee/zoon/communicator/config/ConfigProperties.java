package it.hndigee.zoon.communicator.config;

import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Configuration
@PropertySource("classpath:configApp.properties")
@Data
public class ConfigProperties {

}
