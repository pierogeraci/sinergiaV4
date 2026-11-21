package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Aggiorna il modello proposto dall'editor per le regole con uso API: le regole ricevono ora
 * {@code sinergiaSDK} (non più {@code sinergiaApi}). Sostituisce solo il modello precedente,
 * riconosciuto dal riferimento alla classe rimossa.
 */
@Slf4j
@ChangeUnit(id = "rule-configuration-api-sinergia-sdk", order = "017", author = "sinergia")
public class RuleConfigurationApiSdkUpdate {

    private static final String COLLECTION_NAME = "RuleConfigurationDocument";
    private static final String DATABASE_NAME = "SinergiaEngine";
    private static final String RULE_SOURCE_CLASSPATH = "rules/MyApiRule.java";
    private static final String OLD_SDK_CLASS = "SinergiaApiSDK";

    private final MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort;

    public RuleConfigurationApiSdkUpdate(MongoDbOutputPort<RuleConfigurationDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() throws IOException {
        String code = loadRuleSource();
        int updated = 0;
        for (RuleConfigurationDocument config : mongoDbOutputPort.findAll(DATABASE_NAME, COLLECTION_NAME,
                RuleConfigurationDocument.class)) {
            if ("api".equals(config.getRuleType()) && config.getRuleCode() != null
                    && config.getRuleCode().contains(OLD_SDK_CLASS)) {
                config.setRuleCode(code);
                mongoDbOutputPort.save(config, DATABASE_NAME, COLLECTION_NAME);
                updated++;
            }
        }
        log.info("Modello delle regole API aggiornato a sinergiaSDK: {} configurazioni", updated);
    }

    @RollbackExecution
    public void rollback() {
    }

    private String loadRuleSource() throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(RULE_SOURCE_CLASSPATH)) {
            if (is == null) {
                throw new IOException("Resource non trovata sul classpath: " + RULE_SOURCE_CLASSPATH);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
