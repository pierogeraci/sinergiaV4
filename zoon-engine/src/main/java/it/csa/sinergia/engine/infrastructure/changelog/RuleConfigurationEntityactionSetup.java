package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;


@ChangeUnit(id="rule-configuration-setup-entityaction", order = "011", author = "fedefeo")
public class RuleConfigurationEntityactionSetup {

    private final MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort;

    public RuleConfigurationEntityactionSetup(MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    private static final String COLLECTION_NAME = "RuleConfigurationDocument";
    private static final String DATABASE_NAME = "SinergiaEngine";

    @Execution
    public void changeSet() {

        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage("Java");
        config.setRuleType("entityaction");
        config.setRuleCode("");

        mongoDbOutputPort.save(config, DATABASE_NAME, COLLECTION_NAME);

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

