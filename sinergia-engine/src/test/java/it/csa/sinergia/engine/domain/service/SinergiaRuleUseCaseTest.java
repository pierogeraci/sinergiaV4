package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.search.*;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SinergiaRuleUseCaseTest extends TestContainersManagerLight {

    private static final String TENANT_ID = "tenantId";
    private static final String USERNAME = "username";
    private static final String COLLECTION_NAME = "RuleModel";

    @Autowired
    private MongoDbOutputPort<RuleDocument> mongoDbOutputPort;
    @Autowired
    private RuleUseCase ruleUseCase;

    @BeforeEach
    void setUp() {
        RuleDocument ruleDocument = new RuleDocument();
        ruleDocument.setName("Test Rule");
        ruleDocument.setCode("public class TestRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage("principal");
        mongoDbOutputPort.save(ruleDocument, TENANT_ID, COLLECTION_NAME);
        ruleDocument = new RuleDocument();
        ruleDocument.setName("Another Test Rule");
        ruleDocument.setLanguage("JAVASCRIPT");
        ruleDocument.setCode("function testRule() {}");
        ruleDocument.setUsage("validation");
        mongoDbOutputPort.save(ruleDocument, TENANT_ID, COLLECTION_NAME);
    }

    @AfterEach
    void dropDb() {
        mongoDbOutputPort.dropCollection(TENANT_ID, COLLECTION_NAME);
    }

    @Test
    @DisplayName("Create - Rule - Should return Ok")
    void createRule_ShouldReturnOk() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        assertThat(savedRule).isNotNull();
        assertThat(savedRule.getName()).isEqualTo("New Rule");
        assertThat(savedRule.getId()).isNotNull();
    }

    @Test
    @DisplayName("Create - Null Rule - Should throw IllegalArgumentException")
    void createNullRule_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.create(null, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Create - Rule with Existing Name - Should throw BusinessRuleViolationException")
    void createRuleWithExistingName_ShouldThrowBusinessRuleViolationException() {
        Rule newRule = new Rule();
        newRule.setName("Test Rule");
        newRule.setCode("public class DuplicateRule {}");
        newRule.setLanguage("JAVA");
        newRule.setUsage(Rule.ZoonRuleUsage.VALIDATION);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.create(newRule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Create - Blank Name Rule - Should throw BusinessRuleViolationException")
    void createBlankNameRule_ShouldThrowBusinessRuleViolationException() {
        Rule rule = new Rule();
        rule.setName("");
        rule.setCode("public class BlankNameRule {}");
        rule.setLanguage("JAVA");
        rule.setUsage(Rule.ZoonRuleUsage.ACTION);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.create(rule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Create - Null Name Rule - Should throw BusinessRuleViolationException")
    void createNullNameRule_ShouldThrowBusinessRuleViolationException() {
        Rule rule = new Rule();
        rule.setName(null);
        rule.setCode("public class NullNameRule {}");
        rule.setLanguage("JAVA");
        rule.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.create(rule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Create - Blank Db Name - Should throw IllegalArgumentException")
    void createBlankDbName_ShouldThrowIllegalArgumentException() {
        Rule rule = new Rule();
        rule.setName("Valid Name");
        rule.setCode("public class ValidRule {}");
        rule.setLanguage("JAVA");
        rule.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.create(rule, "", USERNAME)
        );
    }

    @Test
    @DisplayName("Create - Null Db Name - Should throw IllegalArgumentException")
    void createNullDbName_ShouldThrowIllegalArgumentException() {
        Rule rule = new Rule();
        rule.setName("Valid Name");
        rule.setCode("public class ValidRule {}");
        rule.setLanguage("JAVA");
        rule.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.create(rule, null, USERNAME)
        );
    }

    @Test
    @DisplayName("Find By Id - Valid Id - Should return Ok")
    void findById_ValidId_ShouldReturnOk() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        Rule foundRule = ruleUseCase.findById(savedRule.getId(), TENANT_ID);
        assertThat(foundRule).isNotNull();
        assertThat(foundRule.getName()).isEqualTo("New Rule");
        assertThat(foundRule.getId()).isEqualTo(savedRule.getId());
    }

    @Test
    @DisplayName("Find By Id - Not existing Id - Should throw ResourceNotFoundBusinessException")
    void findById_InvalidId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId notExistingId = new ObjectId();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                ruleUseCase.findById(notExistingId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Null Id - Should throw IllegalArgumentException")
    void findById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findById(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Id - Blank Db Name - Should throw IllegalArgumentException")
    void findById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);
        ObjectId ruleId = savedRule.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findById(ruleId, "")
        );
    }

    @Test
    @DisplayName("Find By Id - Null Db Name - Should throw IllegalArgumentException")
    void findById_NullDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);
        ObjectId ruleId = savedRule.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findById(ruleId, null)
        );
    }

    @Test
    @DisplayName("Update - Valid Rule - Should return Ok")
    void updateRule_ValidRule_ShouldReturnOk() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setUsage(Rule.ZoonRuleUsage.TITLE);
        savedRule.setCode("public class UpdatedRule {}");

        Rule updatedRule = ruleUseCase.update(savedRule, TENANT_ID, USERNAME);

        assertThat(updatedRule).isNotNull();
        assertThat(updatedRule.getUsage()).isEqualTo(Rule.ZoonRuleUsage.TITLE);
        assertThat(savedRule.getId()).isEqualTo(updatedRule.getId());
    }

    @Test
    @DisplayName("Update - Not Valid Rule - Should throw BusinessRuleViolationException")
    void updateRule_NotValidRule_ShouldThrowBusinessRuleViolationException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setName("Test Rule"); // Attempt to change name

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.update(savedRule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Null Rule - Should throw IllegalArgumentException")
    void updateRule_NullRule_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.update(null, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Rule with Non-existing Id - Should throw ResourceNotFoundBusinessException")
    void updateRule_NonExistingId_ShouldThrowResourceNotFoundBusinessException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setId(new ObjectId());
        ruleDocument.setName("Non-existing Rule");
        ruleDocument.setCode("public class NonExistingRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                ruleUseCase.update(ruleDocument, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Blank Name Rule - Should throw BusinessRuleViolationException")
    void updateRule_BlankName_ShouldThrowBusinessRuleViolationException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setName("");

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.update(savedRule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Null Name Rule - Should throw BusinessRuleViolationException")
    void updateRule_NullName_ShouldThrowBusinessRuleViolationException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setName(null);

        Assertions.assertThrows(BusinessRuleViolationException.class, () ->
                ruleUseCase.update(savedRule, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Blank Db Name - Should throw IllegalArgumentException")
    void updateRule_BlankDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setName("Updated Rule");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.update(savedRule, "", USERNAME)
        );
    }

    @Test
    @DisplayName("Update - Null Db Name - Should throw IllegalArgumentException")
    void updateRule_NullDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        savedRule.setName("Updated Rule");

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.update(savedRule, null, USERNAME)
        );
    }


    @Test
    @DisplayName("Delete By Id - Valid Id - Should return Ok")
    void deleteById_ValidId_ShouldReturnOk() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);
        ObjectId ruleId = savedRule.getId();

        ruleUseCase.deleteById(ruleId, TENANT_ID, USERNAME);

        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                ruleUseCase.findById(ruleId, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Delete By Id - Not existing Id - Should throw ResourceNotFoundBusinessException")
    void deleteById_InvalidId_ShouldThrowResourceNotFoundBusinessException() {
        ObjectId notExistingId = new ObjectId();
        Assertions.assertThrows(ResourceNotFoundBusinessException.class, () ->
                ruleUseCase.deleteById(notExistingId, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Id - Should throw IllegalArgumentException")
    void deleteById_NullId_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.deleteById(null, TENANT_ID, USERNAME)
        );
    }

    @Test
    @DisplayName("Delete By Id - Blank Db Name - Should throw IllegalArgumentException")
    void deleteById_BlankDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);
        ObjectId ruleId = savedRule.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.deleteById(ruleId, "", USERNAME)
        );
    }

    @Test
    @DisplayName("Delete By Id - Null Db Name - Should throw IllegalArgumentException")
    void deleteById_NullDbName_ShouldThrowIllegalArgumentException() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        Rule savedRule = ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);
        ObjectId ruleId = savedRule.getId();

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.deleteById(ruleId, null, USERNAME)
        );
    }

    @Test
    @DisplayName("Find By Name - Valid Name - Should return Ok")
    void findByName_ValidName_ShouldReturnOk() {
        Rule ruleDocument = new Rule();
        ruleDocument.setName("New Rule");
        ruleDocument.setCode("public class NewRule {}");
        ruleDocument.setLanguage("JAVA");
        ruleDocument.setUsage(Rule.ZoonRuleUsage.ENTITYACTION);

        ruleUseCase.create(ruleDocument, TENANT_ID, USERNAME);

        Rule foundRule = ruleUseCase.findByName("New Rule", TENANT_ID);

        assertThat(foundRule.getName()).isEqualTo("New Rule");
    }

    @Test
    @DisplayName("Find By Name - Not existing Name - Should return empty Optional")
    void findByName_InvalidName_ShouldReturnEmptyOptional() {
        Assertions.assertThrows(
                ResourceNotFoundBusinessException.class,
                () -> ruleUseCase.findByName("Non Existing Rule", TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Null Name - Should throw IllegalArgumentException")
    void findByName_NullName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findByName(null, TENANT_ID)
        );
    }

    @Test
    @DisplayName("Find By Name - Blank Name - Should throw IllegalArgumentException")
    void findByName_BlankName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findByName("", TENANT_ID)
        );
    }


    @Test
    @DisplayName("Find By Name - Blank Db Name - Should throw IllegalArgumentException")
    void findByName_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findByName("Valid Name", "")
        );
    }

    @Test
    @DisplayName("Find By Name - Null Db Name - Should throw IllegalArgumentException")
    void findByName_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findByName("Valid Name", null)
        );
    }

    @Test
    @DisplayName("Find All - Should return all rules")
    void findAll_ShouldReturnAllRules() {
        List<Rule> rules = ruleUseCase.findAll(TENANT_ID);

        assertThat(rules).hasSize(2);
    }

    @Test
    @DisplayName("Find All - Blank Db Name - Should throw IllegalArgumentException")
    void findAll_BlankDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findAll("")
        );
    }

    @Test
    @DisplayName("Find All - Null Db Name - Should throw IllegalArgumentException")
    void findAll_NullDbName_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.findAll(null)
        );
    }

    @Test
    @DisplayName("Search - Valid Search Criteria - Should return Ok")
    void search_ValidSearchCriteria_ShouldReturnOk() {
        ArrayList<SearchFilter> searchFilters = new ArrayList<>();
        searchFilters.add(new SearchFilter("language", SearchOperationType.EQ, SearchLogicalCondition.AND, "JAVA"));

        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(searchFilters);
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        SearchResults<Rule> results = ruleUseCase.search(searchCriteria, TENANT_ID);

        assertThat(results).isNotNull();
        assertThat(results.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Search - Empty Search Criteria - Should return empty results")
    void search_EmptySearchCriteria_ShouldReturnEmptyResults() {
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(new ArrayList<>());
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        SearchResults<Rule> results = ruleUseCase.search(searchCriteria, TENANT_ID);

        assertThat(results).isNotNull();
        assertThat(results.getTotalElements()).isEqualTo(2); // Should return all rules
    }

    @Test
    @DisplayName("Search - Blank Db Name - Should throw IllegalArgumentException")
    void search_BlankDbName_ShouldThrowIllegalArgumentException() {
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(new ArrayList<>());
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.search(searchCriteria, "")
        );
    }

    @Test
    @DisplayName("Search - Null Db Name - Should throw IllegalArgumentException")
    void search_NullDbName_ShouldThrowIllegalArgumentException() {
        SearchCriteria searchCriteria = new SearchCriteria();
        searchCriteria.setFilters(new ArrayList<>());
        searchCriteria.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.ASC));
        searchCriteria.setPageNumber(0);
        searchCriteria.setPageSize(Integer.MAX_VALUE);

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.search(searchCriteria, null)
        );
    }

    @Test
    @DisplayName("Search - Null Search Criteria - Should throw IllegalArgumentException")
    void search_NullSearchCriteria_ShouldThrowIllegalArgumentException() {
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                ruleUseCase.search(null, TENANT_ID)
        );
    }

}
