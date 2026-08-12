package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.Rule;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.util.List;

public interface RuleUseCase {

    Rule create(Rule rule, String tenantId, String currentUser);

    Rule update(Rule rule, String tenantId, String currentUser);

    Rule findById(ObjectId id, String tenantId);

    void deleteById(ObjectId id, String tenantId, String currentUser);

    Rule findByName(String name, String tenantId);

    List<Rule> findAll(String tenantId);

    SearchResults<Rule> search(SearchCriteria searchCriteria, String tenantId);

}
