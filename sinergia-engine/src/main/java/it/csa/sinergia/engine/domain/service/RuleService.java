package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterRuleEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.infrastructure.mapper.RuleDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

public class RuleService implements RuleUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<RuleDocument> mongoDbOutputPort;
    private static final String COLLECTION_NAME = "RuleModel";

    @Autowired
    private RuleDocumentMapper ruleDocumentMapper;

    public RuleService(EventHandler eventOutputPort, MongoDbOutputPort<RuleDocument> mongoDbOutputPort) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Override
    public Rule create(Rule rule, String tenantId, String currentUser) {
        if (rule == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        if (rule.getName() == null || rule.getName().isEmpty()) {
            throw new BusinessRuleViolationException("Rule name must exist and be not empty", RULE_NAME_NULL_ERROR_CODE);
        }

        if (rule.getId() == null) {
            rule.setId(new ObjectId());
        }

        Optional<RuleDocument> ruleDocumentOptional = mongoDbOutputPort.findDocumentByFieldEqualsTo("name", rule.getName(), tenantId, COLLECTION_NAME, RuleDocument.class);
        if (ruleDocumentOptional.isPresent()) {
            throw new BusinessRuleViolationException("Rule with name " + rule.getName() + " already exists", ZOON_ENTITY_ALREADY_EXISTS_ERROR_CODE);
        }

        RuleDocument document = ruleDocumentMapper.domainObj2OutputObject(rule);
        document.setCreationUser(currentUser);
        document.setCreationDate(Date.from(Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));

        RuleDocument savedDocument = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);

        if (savedDocument == null) {
            throw new TechnicalException("Failed to create Rule", FAILED_CREATE_RULE_ERROR_CODE, new Exception("InsertOneResult is null"));
        }
        ObjectId insertedId = Objects.requireNonNull(savedDocument.getId());
        Rule createdRule = findById(insertedId, tenantId);

        eventOutputPort.publishAndPersist(new RegisterRuleEvent(this, createdRule, "/createdRule", "RuleCreated", tenantId, currentUser));

        return createdRule;

    }

    @Override
    public Rule update(Rule rule, String tenantId, String currentUser) {
        if (rule == null || rule.getId() == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Rule existingRule = findById(rule.getId(), tenantId);

        if (existingRule == null) {
            throw new BusinessRuleViolationException("Rule with id " + rule.getId() + " does not exist", RESOURCE_RULE_NOT_FOUND_ERROR_CODE);
        }

        if (!Objects.equals(existingRule.getName(), rule.getName())) {
            throw new BusinessRuleViolationException("Edit name not admitted", BUSINESS_RULE_VIOLATION_NAME_IMMUTABILITY_ERROR_CODE);

        }

        RuleDocument document = ruleDocumentMapper.domainObj2OutputObject(rule);
        document.setCreationDate(existingRule.getCreationDate());
        document.setCreationUser(existingRule.getCreationUser());
        document.setModificationUser(currentUser);
        document.setModificationDate(Date.from(Instant.now()));

        RuleDocument updatedDocument = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);

        if (updatedDocument == null) {
            throw new TechnicalException("Failed to update Rule", FAILED_UPDATE_RULE_ERROR_CODE, new Exception("UpdateOneResult is null"));
        }

        Rule updatedRule = ruleDocumentMapper.outputObj2DomainObj(updatedDocument);

        eventOutputPort.publishAndPersist(new RegisterRuleEvent(this, updatedRule, "/updatedRule", "RuleUpdated", tenantId, currentUser));

        return updatedRule;
    }

    @Override
    public Rule findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Optional<RuleDocument> document = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, RuleDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Rule with id " + id + " does not exist", RESOURCE_RULE_NOT_FOUND_ERROR_CODE);
        }

        return ruleDocumentMapper.outputObj2DomainObj(document.get());
    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Rule existingRule = findById(id, tenantId);
        if (existingRule == null) {
            throw new BusinessRuleViolationException("Rule with id " + id + " does not exist", RESOURCE_RULE_NOT_FOUND_ERROR_CODE);
        }

        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);

        eventOutputPort.publishAndPersist(new RegisterRuleEvent(this, existingRule, "/deletedRule", "RuleDeleted", tenantId, currentUser));
    }

    @Override
    public Rule findByName(String name, String tenantId) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        Optional<RuleDocument> document = mongoDbOutputPort.findDocumentByFieldEqualsTo("name", name, tenantId, COLLECTION_NAME, RuleDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Rule with name " + name + " does not exist", RESOURCE_RULE_NOT_FOUND_ERROR_CODE);
        }

        return ruleDocumentMapper.outputObj2DomainObj(document.get());
    }

    @Override
    public List<Rule> findAll(String tenantId) {
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(Collections.emptyList());
        String fieldName = "creationDate";
        SearchSortDirection sortDirection = SearchSortDirection.DESC;
        searchCriteria.setSortOrder(new SearchSortOrder(fieldName, sortDirection));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);


        SearchResults<RuleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, RuleDocument.class);
        if (searchResults == null || searchResults.getItems().isEmpty()) {
            return Collections.emptyList();
        }
        return searchResults.getItems().stream().map(ruleDocumentMapper::outputObj2DomainObj).toList();
    }

    @Override
    public SearchResults<Rule> search(SearchCriteria searchCriteria, String tenantId) {

        if (searchCriteria == null) {
            throw new IllegalArgumentException(OBJECT_PARAMETER_NULL_ERROR_CODE);
        }

        SearchResults<RuleDocument> searchResults = mongoDbOutputPort.search(searchCriteria, tenantId, COLLECTION_NAME, RuleDocument.class);

        SearchResults<Rule> results = new SearchResults<>();
        results.setPageNumber(searchResults.getPageNumber());
        results.setPageSize(searchResults.getPageSize());
        results.setTotalElements(searchResults.getTotalElements());
        results.setTotalPages(searchResults.getTotalPages());
        results.setItems(searchResults.getItems().stream()
                .map(ruleDocumentMapper::outputObj2DomainObj)
                .toList());

        return results;
    }
}
