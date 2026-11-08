package it.csa.sinergia.engine.infrastructure.persistence;

import it.csa.sinergia.engine.application.outputport.BpmnProcessUsagePort;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.model.BpmnProcessUsage.EntityWorkflowReference;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Workflow delle entità salvati nel modello delle entità (array {@code workflows} della versione). */
@Component
public class BpmnProcessUsageMongoAdapter implements BpmnProcessUsagePort {

    static final String ENTITY_COLLECTION = "SinergiaEntityModel";

    private final MongoTemplate mongoTemplate;

    public BpmnProcessUsageMongoAdapter(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<EntityWorkflowReference> findCurrentEntityWorkflows(String databaseName, String containerId) {
        if (StringUtils.isBlank(databaseName)) {
            throw new IllegalArgumentException(BusinessExceptionErrorCode.DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(containerId)) return List.of();
        String previous = TenantContext.getDatabase();
        TenantContext.setDatabase(databaseName);
        try {
            Query query = new Query(Criteria.where("workflows.process.container").is(containerId)
                    .and("latestVersion").is(true).and("endDate").is(null));
            query.fields().include("entityName", "labelSingleIT", "workflows");
            List<EntityWorkflowReference> result = new ArrayList<>();
            for (Document entity : mongoTemplate.find(query, Document.class, ENTITY_COLLECTION)) {
                result.addAll(references(entity, containerId));
            }
            return result;
        } finally {
            if (previous == null) TenantContext.clear();
            else TenantContext.setDatabase(previous);
        }
    }

    static List<EntityWorkflowReference> references(Document entity, String containerId) {
        List<EntityWorkflowReference> found = new ArrayList<>();
        Object id = entity.get("_id");
        String entityId = id instanceof ObjectId oid ? oid.toHexString() : String.valueOf(id);
        for (Document workflow : entity.getList("workflows", Document.class, List.of())) {
            if (workflow == null || workflow.get("endDate") != null) continue;
            Document process = workflow.get("process", Document.class);
            if (process != null && containerId.equals(process.getString("container"))) {
                found.add(new EntityWorkflowReference(entityId, entity.getString("entityName"),
                        entity.getString("labelSingleIT"), workflow.getString("name")));
            }
        }
        return found;
    }
}
