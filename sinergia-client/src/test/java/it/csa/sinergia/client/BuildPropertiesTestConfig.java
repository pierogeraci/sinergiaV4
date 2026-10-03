package it.csa.sinergia.client;

import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.Properties;

@TestConfiguration
public class BuildPropertiesTestConfig {
    @Bean
    public BuildProperties buildProperties() {
        Properties props = new Properties();
        props.setProperty("name", "zoon-client");
        props.setProperty("version", "test");
        return new BuildProperties(props);
    }
}
