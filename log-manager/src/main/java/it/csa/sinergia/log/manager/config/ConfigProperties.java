package it.csa.sinergia.log.manager.config;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import lombok.Data;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONFIG}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Configuration
@PropertySource("classpath:configApp.properties")
@Data
public class ConfigProperties {

}