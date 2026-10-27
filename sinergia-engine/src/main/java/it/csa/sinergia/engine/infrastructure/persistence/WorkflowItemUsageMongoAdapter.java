package it.csa.sinergia.engine.infrastructure.persistence;

import it.csa.sinergia.engine.application.outputport.WorkflowItemUsagePort;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;

@Component
public class WorkflowItemUsageMongoAdapter implements WorkflowItemUsagePort {
    private final MongoTemplate mongo;

    public WorkflowItemUsageMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public boolean hasOpenItems(String tenantId, String entityName, String containerId, String processId) {
        if (tenantId == null || tenantId.isBlank() || entityName == null || entityName.isBlank()
                || containerId == null || containerId.isBlank() || processId == null || processId.isBlank()) {
            throw new IllegalArgumentException("Identità del workflow incompleta");
        }
        String previous = TenantContext.getDatabase();
        TenantContext.setDatabase(tenantId);
        try {
            // La scheda terminale, non lo stato dell'ultimo task umano, certifica la chiusura.
            Criteria identity = new Criteria().orOperator(
                    Criteria.where("containerId").is(containerId).and("processId").is(processId),
                    Criteria.where("taskSummary.containerId").is(containerId)
                            .and("taskSummary.processId").is(processId));
            Criteria open = new Criteria().orOperator(
                    Criteria.where("taskSummary.taskId").ne(-1L),
                    Criteria.where("taskSummary.status").nin("Completed", "Aborted"));
            // Il parametro è il nome dell'entità, mai un nome collection già normalizzato.
            // Anche l'entità "CaseInstances" salva in "CaseInstancesInstances".
            String collection = entityName + INSTANCES;
            return mongo.exists(new Query(new Criteria().andOperator(identity, open)), collection);
        } finally {
            if (previous == null) TenantContext.clear();
            else TenantContext.setDatabase(previous);
        }
    }
}
