package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.BUSINESS_CENTRAL_CONFIG_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

// Legacy migration: not registered for new installations. KIE provisioning is explicit.
public class BusinessCentralTenantConfig {

    private final MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort;

    public BusinessCentralTenantConfig(MongoDbOutputPort<JbpmServerConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

        boolean alreadyThere = mongoDbOutputPort.findDocumentByFieldEqualsTo("tenantId", "master", MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION, JbpmServerConfigDocument.class).isPresent();

        if (alreadyThere) {
            // niente da fare: lasciamo il ChangeUnit "completato" senza modifiche
            return;
        }

        JbpmServerConfigDocument config = new JbpmServerConfigDocument();
        config.setTenantId("master");
        config.setUrl("http://localhost:8081/business-central/rest/");
        config.setUsername("admin");
        config.setPassword("admin");

        mongoDbOutputPort.save(config, MASTER_DB_NAME, BUSINESS_CENTRAL_CONFIG_COLLECTION);
    }

    @RollbackExecution
    public void rollback() {
    }
}

