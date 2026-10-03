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
 * Fixes the KIE Server password in all existing KieServerConfig documents.
 *
 * The original seed (order=001) and the migration (order=016) both stored
 * password="admin", but WildFly KIE Server is started with KIE_SERVER_PASSWORD="admin1!".
 * This changeset updates both "SinergiaEngine" and "master" documents to the correct password.
 */
@ChangeUnit(id = "kie-server-tenant-config-v3-fix-password", order = "017", author = "spirone")
@Slf4j
public class KieServerTenantConfigV3 {

    private static final String CORRECT_PASSWORD = "admin1!";
    private static final String WRONG_PASSWORD   = "admin";

    private final MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort;

    public KieServerTenantConfigV3(MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {
        fixPasswordForTenant("SinergiaEngine");
        fixPasswordForTenant("master");
    }

    private void fixPasswordForTenant(String tenantId) {
        Optional<JbpmServerConfigDocument> opt = mongoDbOutputPort
                .findDocumentByFieldEqualsTo("tenantId", tenantId,
                        MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION,
                        JbpmServerConfigDocument.class);

        if (opt.isEmpty()) {
            log.info("KIE config fix-password: nessun documento per tenantId='{}' – skip.", tenantId);
            return;
        }

        JbpmServerConfigDocument doc = opt.get();
        if (CORRECT_PASSWORD.equals(doc.getPassword())) {
            log.info("KIE config fix-password: tenantId='{}' ha già la password corretta – skip.", tenantId);
            return;
        }

        doc.setPassword(CORRECT_PASSWORD);
        mongoDbOutputPort.save(doc, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);
        log.info("KIE config fix-password: tenantId='{}' aggiornata da '{}' a '{}'.",
                tenantId, WRONG_PASSWORD, CORRECT_PASSWORD);
    }

    @RollbackExecution
    public void rollback() {
        // Non si può sapere con certezza qual era la password precedente; nessun rollback automatico.
    }
}
