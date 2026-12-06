package it.csa.sinergia.engine.infrastructure.persistence;

import it.csa.sinergia.engine.application.outputport.WorkflowItemUsagePort;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.function.Supplier;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;

@Component
public class WorkflowItemUsageMongoAdapter implements WorkflowItemUsagePort {
    private final MongoTemplate mongo;

    public WorkflowItemUsageMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public boolean hasOpenItems(String tenantId, String entityName, String containerId, String processId) {
        return hasOpenItems(tenantId, entityName, containerId, processId, false);
    }

    @Override
    public boolean hasStartedOpenItems(String tenantId, String entityName, String containerId, String processId) {
        return hasOpenItems(tenantId, entityName, containerId, processId, true);
    }

    private boolean hasOpenItems(String tenantId, String entityName, String containerId, String processId,
                                 boolean startedOnly) {
        requireIdentity(tenantId, entityName, containerId, processId);
        // La scheda terminale, non lo stato dell'ultimo task umano, certifica la chiusura.
        Criteria open = new Criteria().orOperator(
                Criteria.where("taskSummary.taskId").ne(-1L),
                Criteria.where("taskSummary.status").nin("Completed", "Aborted"));
        // Un riepilogo parziale o un ID legacy resta bloccante: non prova un mancato avvio.
        Criteria scope = startedOnly
                ? new Criteria().andOperator(identity(containerId, processId), open,
                    new Criteria().orOperator(Criteria.where("taskSummary").ne(null),
                            Criteria.where("processInstanceId").ne(null)))
                : new Criteria().andOperator(identity(containerId, processId), open);
        return inTenant(tenantId, () -> mongo.exists(
                new Query(scope),
                collection(entityName)));
    }

    @Override
    public boolean referencesProcessInstances(String tenantId, String entityName, String containerId,
                                              String processId, Collection<Long> processInstanceIds) {
        requireIdentity(tenantId, entityName, containerId, processId);
        if (processInstanceIds == null || processInstanceIds.isEmpty()) {
            return false;
        }
        // Nessun filtro su endDate né sullo stato della pratica: conta solo il legame con l'istanza ancora attiva.
        Criteria linked = Criteria.where("taskSummary.processInstanceId").in(processInstanceIds);
        return inTenant(tenantId, () -> mongo.exists(
                new Query(new Criteria().andOperator(identity(containerId, processId), linked)),
                collection(entityName)));
    }

    private static void requireIdentity(String tenantId, String entityName, String containerId, String processId) {
        if (tenantId == null || tenantId.isBlank() || entityName == null || entityName.isBlank()
                || containerId == null || containerId.isBlank() || processId == null || processId.isBlank()) {
            throw new IllegalArgumentException("Identità del workflow incompleta");
        }
    }

    private static Criteria identity(String containerId, String processId) {
        return new Criteria().orOperator(
                Criteria.where("containerId").is(containerId).and("processId").is(processId),
                Criteria.where("taskSummary.containerId").is(containerId)
                        .and("taskSummary.processId").is(processId));
    }

    // Il parametro è il nome dell'entità, mai un nome collection già normalizzato.
    // Anche l'entità "CaseInstances" salva in "CaseInstancesInstances".
    private static String collection(String entityName) {
        return entityName + INSTANCES;
    }

    private static boolean inTenant(String tenantId, Supplier<Boolean> query) {
        String previous = TenantContext.getDatabase();
        TenantContext.setDatabase(tenantId);
        try {
            return query.get();
        } finally {
            if (previous == null) TenantContext.clear();
            else TenantContext.setDatabase(previous);
        }
    }
}
