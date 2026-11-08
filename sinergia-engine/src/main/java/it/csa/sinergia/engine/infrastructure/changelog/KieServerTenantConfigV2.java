package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

/**
 * Migration changeset that ensures a KIE Server config document with tenantId="master" exists.
 *
 * The original changeset (kie-server-tenant-config, order=001) saved the config with
 * tenantId="SinergiaEngine". In AUTH_MODE=local the JWT realm is "master", so the direct lookup
 * by tenantId missed the document and a runtime fallback was needed. This changeset fixes the
 * seed inconsistency: if no "master" document exists yet it creates one by copying the values
 * from the legacy "SinergiaEngine" document (falling back to sensible defaults when that is also absent).
 */
// Legacy migration: not registered for new installations. KIE provisioning is explicit.
@Slf4j
public class KieServerTenantConfigV2 {

    private final MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort;

    public KieServerTenantConfigV2(MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

        boolean masterAlreadyExists = mongoDbOutputPort
                .findDocumentByFieldEqualsTo("tenantId", "master",
                        MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION,
                        JbpmServerConfigDocument.class)
                .isPresent();

        if (masterAlreadyExists) {
            log.info("KIE Server config for tenantId='master' already exists – nothing to do.");
            return;
        }

        // Try to copy values from the legacy "SinergiaEngine" document
        Optional<JbpmServerConfigDocument> legacyConfig = mongoDbOutputPort
                .findDocumentByFieldEqualsTo("tenantId", "SinergiaEngine",
                        MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION,
                        JbpmServerConfigDocument.class);

        JbpmServerConfigDocument masterConfig = new JbpmServerConfigDocument();
        masterConfig.setTenantId("master");

        if (legacyConfig.isPresent()) {
            JbpmServerConfigDocument legacy = legacyConfig.get();
            masterConfig.setUrl(legacy.getUrl());
            masterConfig.setUsername(legacy.getUsername());
            masterConfig.setPassword(legacy.getPassword());
            log.info("KIE Server config: creating 'master' document copied from 'SinergiaEngine' (url={}).",
                    legacy.getUrl());
        } else {
            // Fallback to default values when the legacy document is also missing
            masterConfig.setUrl("http://localhost:8180/kie-server/services/rest/server");
            masterConfig.setUsername("admin");
            masterConfig.setPassword("admin");
            log.warn("KIE Server config: 'SinergiaEngine' document not found either – creating 'master' with default values.");
        }

        mongoDbOutputPort.save(masterConfig, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);
        log.info("KIE Server config for tenantId='master' created successfully.");
    }

    @RollbackExecution
    public void rollback() {
        // No rollback needed: the original "SinergiaEngine" document is left untouched
    }
}
