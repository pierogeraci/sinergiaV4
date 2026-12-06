package it.csa.sinergia.engine.infrastructure.persistence;

import com.mongodb.client.model.IndexOptions;
import it.csa.sinergia.engine.application.outputport.BpmnProcessRepository;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Status;
import it.csa.sinergia.engine.domain.service.bpmn.BpmnGatewayNormalizer;
import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import it.csa.sinergia.engine.infrastructure.persistence.entity.BpmnProcessVersionDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.BpmnProcessVersionDocument.IssueDocument;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Component
public class BpmnProcessMongoAdapter implements BpmnProcessRepository {

    private static final String COLLECTION = BpmnProcessVersionDocument.COLLECTION;

    private final MongoTemplate mongoTemplate;
    /** Database in cui gli indici sono già stati garantiti da questo processo. */
    private final Set<String> indexedDatabases = ConcurrentHashMap.newKeySet();

    public BpmnProcessMongoAdapter(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public BpmnProcessVersion createDraft(String databaseName, String processKey, String name, String bpmn,
                                          List<BpmnProcessVersion.Issue> issues, String user) {
        BpmnProcessVersion.requireValidProcessKey(processKey);
        requireText(bpmn, "bpmn");
        return inDb(databaseName, () -> {
            BpmnProcessVersionDocument doc = new BpmnProcessVersionDocument();
            Date now = new Date();
            doc.setProcessKey(processKey);
            doc.setName(StringUtils.defaultIfBlank(name, processKey));
            doc.setStatus(Status.DRAFT.name());
            doc.setRevision(1);
            doc.setBpmn(bpmn);
            doc.setValidationIssues(issues == null ? new java.util.ArrayList<>()
                    : new java.util.ArrayList<>(issues.stream().map(BpmnProcessMongoAdapter::toDocument).toList()));
            doc.setCreationUser(user);
            doc.setCreationDate(now);
            doc.setModificationUser(user);
            doc.setModificationDate(now);
            try {
                return toModel(mongoTemplate.insert(doc, COLLECTION));
            } catch (DuplicateKeyException e) {
                throw new BusinessRuleViolationException("Esiste già una bozza per il processo " + processKey,
                        BusinessExceptionErrorCode.BPMN_PROCESS_DRAFT_ALREADY_EXISTS_ERROR_CODE);
            }
        });
    }

    @Override
    public BpmnProcessVersion saveDraft(String databaseName, String id, int expectedRevision, String name, String bpmn,
                                        String svg, List<BpmnProcessVersion.Issue> issues, String user) {
        requireText(bpmn, "bpmn");
        return inDb(databaseName, () -> {
            Update update = new Update()
                    .set("bpmn", bpmn)
                    .set("validationIssues", issues == null ? List.of() : issues.stream().map(BpmnProcessMongoAdapter::toDocument).toList())
                    .set("modificationUser", user)
                    .set("modificationDate", new Date())
                    .inc("revision", 1);
            if (StringUtils.isNotBlank(name)) update.set("name", name);
            // BPMN e anteprima costituiscono uno snapshot: mai conservare un'immagine di una bozza precedente.
            update.set("svg", svg);
            BpmnProcessVersionDocument updated = mongoTemplate.findAndModify(
                    new Query(Criteria.where("_id").is(objectId(id)).and("status").is(Status.DRAFT.name())
                            .and("revision").is(expectedRevision)),
                    update, returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
            if (updated != null) return toModel(updated);
            // Non aggiornata: distinguere l'assenza, lo stato sbagliato e la modifica concorrente.
            BpmnProcessVersionDocument current = load(id);
            if (!Status.DRAFT.name().equals(current.getStatus())) throw invalidState(current, Status.DRAFT);
            throw new BusinessRuleViolationException("La bozza è stata modificata da un altro utente",
                    BusinessExceptionErrorCode.BPMN_PROCESS_DRAFT_REVISION_CONFLICT_ERROR_CODE);
        });
    }

    @Override
    public BpmnProcessVersion claimForPublication(String databaseName, String id, String user) {
        return inDb(databaseName, () -> {
            BpmnProcessVersionDocument draft = load(id);
            if (!Status.DRAFT.name().equals(draft.getStatus())) {
                throw invalidState(draft, Status.DRAFT);
            }
            BpmnGatewayNormalizer.Result validation;
            try {
                validation = BpmnGatewayNormalizer.normalize(draft.getBpmn());
            } catch (BpmnGatewayNormalizer.InvalidXmlException e) {
                throw new BusinessRuleViolationException("Il BPMN non è XML valido",
                        BusinessExceptionErrorCode.BPMN_PROCESS_XML_INVALID_ERROR_CODE);
            }
            Query unchangedDraft = new Query(Criteria.where("_id").is(draft.getId())
                    .and("status").is(Status.DRAFT.name()).and("revision").is(draft.getRevision()));
            boolean hasUnsupportedElements = validation.issues().stream()
                    .anyMatch(issue -> issue.severity() == BpmnProcessVersion.IssueSeverity.ERROR);
            if (hasUnsupportedElements) {
                mongoTemplate.updateFirst(unchangedDraft,
                        new Update().set("validationIssues",
                                validation.issues().stream().map(BpmnProcessMongoAdapter::toDocument).toList()),
                        COLLECTION);
                throw new BusinessRuleViolationException("Il BPMN contiene elementi non supportati",
                        BusinessExceptionErrorCode.BPMN_PROCESS_UNSUPPORTED_ELEMENTS_ERROR_CODE);
            }

            // Prima si occupa la bozza (una sola richiesta vince), poi si numera: il numero non si spreca
            // quando due richieste si contendono la stessa bozza.
            Date now = new Date();
            BpmnProcessVersionDocument claimed = mongoTemplate.findAndModify(
                    unchangedDraft,
                    new Update().set("status", Status.PUBLISHING.name()).set("modificationUser", user)
                            .set("modificationDate", now),
                    returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
            if (claimed == null) {
                throw invalidState(load(id), Status.DRAFT);
            }
            try {
                int version = nextVersion(claimed.getProcessKey());
                BpmnProcessVersionDocument numbered = mongoTemplate.findAndModify(
                        new Query(Criteria.where("_id").is(claimed.getId())),
                        new Update().set("version", version), returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
                return toModel(numbered);
            } catch (RuntimeException e) {
                // Il numero non è stato assegnato: la bozza torna modificabile.
                mongoTemplate.updateFirst(new Query(Criteria.where("_id").is(claimed.getId())
                                .and("status").is(Status.PUBLISHING.name()).and("version").exists(false)),
                        new Update().set("status", Status.DRAFT.name()), COLLECTION);
                throw e;
            }
        });
    }

    @Override
    public BpmnProcessVersion markPublished(String databaseName, String id, String containerId, String user) {
        requireText(containerId, "containerId");
        Date now = new Date();
        return transitionFromPublishing(databaseName, id, new Update()
                .set("status", Status.PUBLISHED.name()).set("containerId", containerId)
                .set("publishedDate", now).set("modificationUser", user).set("modificationDate", now)
                .unset("failureCode").unset("failureDetail"), Status.PUBLISHED);
    }

    @Override
    public BpmnProcessVersion markFailed(String databaseName, String id, String failureCode, String failureDetail, String user) {
        requireText(failureCode, "failureCode");
        Update update = new Update().set("status", Status.FAILED.name()).set("failureCode", failureCode)
                .set("modificationUser", user).set("modificationDate", new Date());
        if (failureDetail != null) update.set("failureDetail", failureDetail);
        return transitionFromPublishing(databaseName, id, update, Status.FAILED);
    }

    @Override
    public Optional<BpmnProcessVersion> findById(String databaseName, String id) {
        return inDb(databaseName, () -> Optional.ofNullable(
                mongoTemplate.findById(objectId(id), BpmnProcessVersionDocument.class, COLLECTION)).map(BpmnProcessMongoAdapter::toModel));
    }

    @Override
    public List<BpmnProcessVersion> findByProcessKey(String databaseName, String processKey) {
        BpmnProcessVersion.requireValidProcessKey(processKey);
        return inDb(databaseName, () -> {
            // Bozza (senza versione) per prima, poi le versioni dalla più recente.
            List<BpmnProcessVersion> all = mongoTemplate.find(
                    new Query(Criteria.where("processKey").is(processKey)).with(Sort.by(Sort.Direction.DESC, "version")),
                    BpmnProcessVersionDocument.class, COLLECTION).stream().map(BpmnProcessMongoAdapter::toModel).toList();
            return java.util.stream.Stream.concat(
                    all.stream().filter(v -> v.getVersion() == null),
                    all.stream().filter(v -> v.getVersion() != null)).toList();
        });
    }

    @Override
    public List<BpmnProcessVersion> findAllSummaries(String databaseName) {
        return inDb(databaseName, () -> {
            Query query = new Query().with(Sort.by(Sort.Direction.ASC, "processKey").and(Sort.by(Sort.Direction.DESC, "version")));
            query.fields().exclude("bpmn", "svg");
            return mongoTemplate.find(query, BpmnProcessVersionDocument.class, COLLECTION).stream()
                    .map(BpmnProcessMongoAdapter::toModel).toList();
        });
    }

    @Override
    public List<BpmnProcessVersion> findStalePublishing(String databaseName, Date olderThan) {
        return inDb(databaseName, () -> {
            Query query = new Query(Criteria.where("status").is(Status.PUBLISHING.name())
                    .and("modificationDate").lt(olderThan));
            query.fields().exclude("bpmn", "svg");
            return mongoTemplate.find(query, BpmnProcessVersionDocument.class, COLLECTION).stream()
                    .map(BpmnProcessMongoAdapter::toModel).toList();
        });
    }

    @Override
    public Optional<BpmnProcessVersion> findLatestPublished(String databaseName, String processKey) {
        BpmnProcessVersion.requireValidProcessKey(processKey);
        return inDb(databaseName, () -> Optional.ofNullable(mongoTemplate.findOne(
                new Query(Criteria.where("processKey").is(processKey).and("status").is(Status.PUBLISHED.name()))
                        .with(Sort.by(Sort.Direction.DESC, "version")),
                BpmnProcessVersionDocument.class, COLLECTION)).map(BpmnProcessMongoAdapter::toModel));
    }

    @Override
    public List<BpmnProcessVersion> findByContainerId(String databaseName, String containerId) {
        if (StringUtils.isBlank(containerId)) return List.of();
        return inDb(databaseName, () -> mongoTemplate.find(
                new Query(Criteria.where("containerId").is(containerId)
                        .and("status").in(Status.PUBLISHED.name(), Status.UNPUBLISHED.name())),
                BpmnProcessVersionDocument.class, COLLECTION).stream()
                .map(BpmnProcessMongoAdapter::toModel).toList());
    }

    @Override
    public BpmnProcessVersion markUnpublished(String databaseName, String id, String user) {
        Date now = new Date();
        return inDb(databaseName, () -> {
            BpmnProcessVersionDocument updated = mongoTemplate.findAndModify(
                    new Query(Criteria.where("_id").is(objectId(id)).and("status").is(Status.PUBLISHED.name())),
                    new Update().set("status", Status.UNPUBLISHED.name()).set("unpublishedDate", now)
                            .set("unpublishedUser", user).set("modificationUser", user).set("modificationDate", now),
                    returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
            if (updated == null) throw invalidState(load(id), Status.PUBLISHED);
            return toModel(updated);
        });
    }

    @Override
    public BpmnProcessVersion markRepublished(String databaseName, String id, String user) {
        Date now = new Date();
        return inDb(databaseName, () -> {
            BpmnProcessVersionDocument updated = mongoTemplate.findAndModify(
                    new Query(Criteria.where("_id").is(objectId(id)).and("status").is(Status.UNPUBLISHED.name())),
                    new Update().set("status", Status.PUBLISHED.name()).set("publishedDate", now)
                            .unset("unpublishedDate").unset("unpublishedUser")
                            .set("modificationUser", user).set("modificationDate", now),
                    returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
            if (updated == null) throw invalidState(load(id), Status.UNPUBLISHED);
            return toModel(updated);
        });
    }

    private BpmnProcessVersion transitionFromPublishing(String databaseName, String id, Update update, Status target) {
        return inDb(databaseName, () -> {
            BpmnProcessVersionDocument updated = mongoTemplate.findAndModify(
                    new Query(Criteria.where("_id").is(objectId(id)).and("status").is(Status.PUBLISHING.name())),
                    update, returnNew(), BpmnProcessVersionDocument.class, COLLECTION);
            if (updated == null) throw invalidState(load(id), Status.PUBLISHING);
            return toModel(updated);
        });
    }

    private int nextVersion(String processKey) {
        Document counter = mongoTemplate.findAndModify(
                new Query(Criteria.where("_id").is(processKey)),
                new Update().inc("seq", 1), new FindAndModifyOptions().upsert(true).returnNew(true),
                Document.class, BpmnProcessVersionDocument.COUNTER_COLLECTION);
        return counter.getInteger("seq");
    }

    private BpmnProcessVersionDocument load(String id) {
        BpmnProcessVersionDocument doc = mongoTemplate.findById(objectId(id), BpmnProcessVersionDocument.class, COLLECTION);
        if (doc == null) {
            throw new ResourceNotFoundBusinessException("Versione del processo non trovata",
                    BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE);
        }
        return doc;
    }

    private static BusinessRuleViolationException invalidState(BpmnProcessVersionDocument current, Status expected) {
        return new BusinessRuleViolationException("La versione è in stato " + current.getStatus()
                + " invece di " + expected, BusinessExceptionErrorCode.BPMN_PROCESS_INVALID_STATE_ERROR_CODE);
    }

    private static FindAndModifyOptions returnNew() {
        return new FindAndModifyOptions().returnNew(true);
    }

    private static ObjectId objectId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new ResourceNotFoundBusinessException("Versione del processo non trovata",
                    BusinessExceptionErrorCode.BPMN_PROCESS_VERSION_NOT_FOUND_ERROR_CODE);
        }
        return new ObjectId(id);
    }

    private static void requireText(String value, String field) {
        if (StringUtils.isBlank(value)) throw new IllegalArgumentException(field + " obbligatorio");
    }

    private <R> R inDb(String db, Supplier<R> action) {
        if (StringUtils.isBlank(db)) {
            throw new IllegalArgumentException(BusinessExceptionErrorCode.DATABASE_NAME_NULL_ERROR_CODE);
        }
        String previous = TenantContext.getDatabase();
        TenantContext.setDatabase(db);
        try {
            ensureIndexes(db);
            return action.get();
        } finally {
            if (previous == null) TenantContext.clear();
            else TenantContext.setDatabase(previous);
        }
    }

    /** Indici univoci parziali: una sola bozza per processo, un solo numero di versione per processo. */
    private void ensureIndexes(String db) {
        if (indexedDatabases.contains(db)) return;
        var collection = mongoTemplate.getCollection(COLLECTION);
        collection.createIndex(new Document("processKey", 1),
                new IndexOptions().unique(true).name("uniq_draft_per_process")
                        .partialFilterExpression(new Document("status", Status.DRAFT.name())));
        collection.createIndex(new Document("processKey", 1).append("version", 1),
                new IndexOptions().unique(true).name("uniq_version_per_process")
                        .partialFilterExpression(new Document("version", new Document("$type", "int"))));
        indexedDatabases.add(db);
    }

    private static BpmnProcessVersion toModel(BpmnProcessVersionDocument d) {
        BpmnProcessVersion m = new BpmnProcessVersion();
        m.setId(d.getId().toHexString());
        m.setProcessKey(d.getProcessKey());
        m.setName(d.getName());
        m.setStatus(Status.valueOf(d.getStatus()));
        m.setVersion(d.getVersion());
        m.setRevision(d.getRevision());
        m.setBpmn(d.getBpmn());
        m.setSvg(d.getSvg());
        m.setValidationIssues(d.getValidationIssues() == null ? new java.util.ArrayList<>()
                : new java.util.ArrayList<>(d.getValidationIssues().stream()
                 .map(i -> new BpmnProcessVersion.Issue(i.getCode(), i.getElementId(), i.getParams(),
                         i.getSeverity() == null ? BpmnProcessVersion.IssueSeverity.ERROR
                                 : BpmnProcessVersion.IssueSeverity.valueOf(i.getSeverity()))).toList()));
        m.setContainerId(d.getContainerId());
        m.setFailureCode(d.getFailureCode());
        m.setFailureDetail(d.getFailureDetail());
        m.setCreationUser(d.getCreationUser());
        m.setCreationDate(d.getCreationDate());
        m.setModificationUser(d.getModificationUser());
        m.setModificationDate(d.getModificationDate());
        m.setPublishedDate(d.getPublishedDate());
        m.setUnpublishedDate(d.getUnpublishedDate());
        m.setUnpublishedUser(d.getUnpublishedUser());
        return m;
    }

    private static IssueDocument toDocument(BpmnProcessVersion.Issue i) {
        IssueDocument d = new IssueDocument();
        d.setCode(i.code());
        d.setElementId(i.elementId());
        d.setParams(i.params().isEmpty() ? null : Map.copyOf(i.params()));
        d.setSeverity(i.severity().name());
        return d;
    }
}
