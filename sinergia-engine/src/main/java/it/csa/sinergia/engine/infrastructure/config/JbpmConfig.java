package it.csa.sinergia.engine.infrastructure.config;

import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class JbpmConfig {

    @Value("${sinergia.engine.config.bpmn.kie-server-host}")
    private String serverHost;

    @Value("${sinergia.engine.config.bpmn.kie-server-port}")
    private String serverPort;

    @Value("${sinergia.engine.config.bpmn.kie-server-path}")
    private String serverPath;

    @Value("${sinergia.engine.config.bpmn.kie-server-user}")
    private String username;

    @Value("${sinergia.engine.config.bpmn.kie-server-password}")
    private String password;

    @Bean
    @Lazy
    public KieServicesClient kieServicesClient(){

        String serverUrl = serverHost + ":" + serverPort + serverPath;
        KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(serverUrl, username, password);
        // Opzionale: specifica il formato di marshalling (XSTREAM o JSON)

        conf.setMarshallingFormat(MarshallingFormat.JSON);
        return  KieServicesFactory.newKieServicesClient(conf);

    }
}
