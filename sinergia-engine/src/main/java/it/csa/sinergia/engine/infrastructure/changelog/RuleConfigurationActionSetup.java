package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.io.IOException;


@Slf4j
@ChangeUnit(id="rule-configuration-setup-action", order = "012", author = "fedefeo")
public class RuleConfigurationActionSetup {

    private final MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort;

    public RuleConfigurationActionSetup(MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    private static final String COLLECTION_NAME = "RuleConfigurationDocument";
    private static final String DATABASE_NAME = "SinergiaEngine";
    private static final String RULE_SOURCE_CLASSPATH = "rules/MyActionRule.java";


    @Execution
    public void changeSet() {

        try {
            RuleConfigurationDocument config = new RuleConfigurationDocument();
            config.setLanguage("Java");
            config.setRuleType("action");
            config.setRuleCode(loadRuleSourceFromClasspath(RULE_SOURCE_CLASSPATH));
            mongoDbOutputPort.save(config, DATABASE_NAME, COLLECTION_NAME);
        }catch (Exception e){
            log.error(e.getMessage(),e);
            throw new RuntimeException(e);
        }

    }


    @RollbackExecution
    public void rollback() {
    }

    private String loadRuleSourceFromClasspath(String classpathLocation) throws IOException {
        ClassLoader classLoader = getClass().getClassLoader();
        try (InputStream is = classLoader.getResourceAsStream(classpathLocation)) {
            if (is == null) {
                throw new IOException("Resource non trovata sul classpath: " + classpathLocation);
            }

            byte[] bytes = is.readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }
}

