package it.csa.sinergia.engine.infrastructure.configuration;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;
import it.csa.sinergia.engine.domain.service.RuleConfigurationService;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.lifecycle.Startables;

import java.util.*;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class RuleConfigurationTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";
    private static final String COLLECTION_NAME = "RuleConfigurationDocument";
    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:8.0").withExposedPorts(27017);

    static {
        Startables.deepStart(Stream.of(mongoDBContainer)).join();
    }


    @Autowired
    private RuleConfigurationService ruleConfigurationService;

    @Autowired
    MongoDbAdapter mongoDbAdapter;


    @DynamicPropertySource
    static void containersProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.host", mongoDBContainer::getHost);
        registry.add("spring.data.mongodb.port", () -> mongoDBContainer.getFirstMappedPort().toString());
        log.info("MongoDB host: {}:{}", mongoDBContainer.getHost(), mongoDBContainer.getFirstMappedPort().toString());
    }

    @Test
    void givenAllRuleConfiguration_whenSaveAndRetrieveConf_thenOK() {


        List<RuleConfigurationModel> savedConf = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage("Java");
        config.setRuleType("T1");
        config.setRuleCode("Rule code 1");


        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);

        savedConf = ruleConfigurationService.findAllRuleConfiguration(DATABASE_NAME);

        assertThat(savedConf.isEmpty()).isFalse();

    }

    @Test
    void givenRuleConfigurationByLanguage_whenSaveAndRetrieveConf_thenOK() {
        String language = getRandomString();

        List<RuleConfigurationModel> savedConf = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(language);
        config.setRuleType("T1");
        config.setRuleCode("Rule code 1");

        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);
        savedConf = ruleConfigurationService.findRuleConfigurationByLanguage(language,DATABASE_NAME);

        assertThat(savedConf.isEmpty()).isFalse();

        assertThat(language).isEqualTo(savedConf.get(0).getLanguage());
    }


    @Test
    void givenRuleConfigurationByLanguage_whenSaveAndRetrieveConf_thenKO() {
        String languageInsert = getRandomString();
        String languageRead = getRandomString();

        List<RuleConfigurationModel> savedConf = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(languageInsert);
        config.setRuleType("T1");
        config.setRuleCode("Rule code 1");


        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);
        Assertions.assertThatThrownBy(() -> ruleConfigurationService.findRuleConfigurationByLanguage(languageRead, DATABASE_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);


    }

    @Test
    void givenRuleConfigurationByLanguageAndType_whenSaveAndRetrieveConf_thenOK() {
        String language = getRandomString();
        String type = "T1";

        RuleConfigurationModel savedConf = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(language);
        config.setRuleType(type);
        config.setRuleCode("Rule code 1");

        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);
        savedConf = ruleConfigurationService.findRuleConfigurationByLanguageAndType(language,type,DATABASE_NAME);

        assertThat(savedConf!=null).isTrue();

        assertThat(language).isEqualTo(savedConf.getLanguage());
        assertThat(type).isEqualTo(savedConf.getRuleType());
    }


    @Test
    void givenRuleConfigurationByLanguageAndType_whenSaveAndRetrieveConf_thenKO() {
        String languageInsert = getRandomString();
        String languageRead = getRandomString();
        String type = "T1";

        RuleConfigurationModel savedConf = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(languageInsert);
        config.setRuleType(type);
        config.setRuleCode("Rule code 1");


        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);

        Assertions.assertThatThrownBy(() -> ruleConfigurationService.findRuleConfigurationByLanguageAndType(languageRead,type, DATABASE_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);


    }

    @Test
    void givenRuleTypeListByLanguage_whenSaveAndRetrieveConf_thenOK() {
        String language = getRandomString();
        String type1= "T1";
        String type2= "T2";

        List<String> typeList = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(language);
        config.setRuleType(type1);
        config.setRuleCode("Rule code 1");
        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);

        RuleConfigurationDocument config2 = new RuleConfigurationDocument();
        config2.setLanguage(language);
        config2.setRuleType(type2);
        config2.setRuleCode("Rule code 2");
        mongoDbAdapter.save(config2, DATABASE_NAME, COLLECTION_NAME);


        typeList = ruleConfigurationService.findRuleTypeListByLanguage(language,DATABASE_NAME);

        assertThat(typeList.isEmpty()).isFalse();

        assertThat(typeList.contains(type1));
        assertThat(typeList.contains(type2));
    }


    @Test
    void givenRuleTypeListByLanguage_whenSaveAndRetrieveConf_thenTypeNotExist() {
        String language = getRandomString();
        String type1 = getRandomString();
        String type2 = getRandomString();
        String typeRead = getRandomString();

        List<String> typeList = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(language);
        config.setRuleType(type1);
        config.setRuleCode("Rule code 1");
        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);

        RuleConfigurationDocument config2 = new RuleConfigurationDocument();
        config2.setLanguage(language);
        config2.setRuleType(type2);
        config2.setRuleCode("Rule code 2");
        mongoDbAdapter.save(config2, DATABASE_NAME, COLLECTION_NAME);


        typeList = ruleConfigurationService.findRuleTypeListByLanguage(language,DATABASE_NAME);
        assertThat(typeList.contains(typeRead)).isFalse();


    }

    @Test
    void givenRuleTypeListByLanguage_whenSaveAndRetrieveConf_thenLanguageNotExist() {
        String language = getRandomString();
        String type1= "T1";
        String type2= "T2";
        String languageRead = getRandomString();

        List<String> typeList = null;
        RuleConfigurationDocument config = new RuleConfigurationDocument();
        config.setLanguage(language);
        config.setRuleType(type1);
        config.setRuleCode("Rule code 1");
        mongoDbAdapter.save(config, DATABASE_NAME, COLLECTION_NAME);

        RuleConfigurationDocument config2 = new RuleConfigurationDocument();
        config2.setLanguage(language);
        config2.setRuleType(type2);
        config2.setRuleCode("Rule code 2");
        mongoDbAdapter.save(config2, DATABASE_NAME, COLLECTION_NAME);


        Assertions.assertThatThrownBy(() -> ruleConfigurationService.findRuleTypeListByLanguage(languageRead,DATABASE_NAME))
                .isInstanceOf(ResourceNotFoundBusinessException.class);


    }

    private String getRandomString(){
        return "T" + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar() + getRandomChar();
    }

    private char getRandomChar() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        int randomInt = random.nextInt(setOfCharacters.length());
        return setOfCharacters.charAt(randomInt);

    }

}
