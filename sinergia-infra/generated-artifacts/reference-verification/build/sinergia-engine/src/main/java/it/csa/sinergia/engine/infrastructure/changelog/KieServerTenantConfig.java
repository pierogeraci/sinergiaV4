package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.KIE_SERVER_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

// Legacy migration: not registered for new installations. KIE provisioning is explicit.
public class KieServerTenantConfig {

    private final MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort;

    public KieServerTenantConfig(MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

            JbpmServerConfigDocument config = new JbpmServerConfigDocument();
            config.setTenantId("SinergiaEngine");
            config.setUrl("http://localhost:8180/kie-server/services/rest/server");
            config.setUsername("admin");
            config.setPassword("admin");

            mongoDbOutputPort.save(config, MASTER_DB_NAME, KIE_SERVER_CONFIG_COLLECTION);
    }


    @RollbackExecution
    public void rollback() {
    }
}

