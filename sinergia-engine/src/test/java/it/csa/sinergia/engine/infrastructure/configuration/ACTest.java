package it.csa.sinergia.engine.infrastructure.configuration;

import it.csa.sinergia.engine.TestContainersManagerLight;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.AssociationConfigurationDTO;
import it.csa.sinergia.engine.domain.service.AssociationConfigurationService;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import lombok.extern.slf4j.Slf4j;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ACTest extends TestContainersManagerLight {

    private static final String DATABASE_NAME = "testdb";


    @Autowired
    private AssociationConfigurationService associationConfigurationService;

    @Autowired
    MongoDbAdapter<AssociationConfigDocument> mongoDbAdapter;

    @Test
    void givenAllAssociationConfiguration_whenSaveAndRetrieveConf_thenOK() {


        List<AssociationConfigurationDTO> savedConf = null;
        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();

        List<String> valuesN = new ArrayList<>();
        valuesN.add("switch");
        valuesN.add("checkbox");
        valuesMap.put("NONE", valuesN);

        config.setType("BOOLEAN");
        config.setValues(valuesMap);

        mongoDbAdapter.save(config, DATABASE_NAME, "AssociationConfig");

        savedConf = associationConfigurationService.findAllAssociationConfiguration(DATABASE_NAME);

        assertThat(savedConf.isEmpty()).isFalse();

    }

    @Test
    void givenAssociationConfigurationByType_whenSaveAndRetrieveConf_thenOK() {
        String type = getRandomType();

        AssociationConfigurationDTO savedConf = null;
        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();

        List<String> valuesN = new ArrayList<>();
        valuesN.add("switch");
        valuesN.add("checkbox");
        valuesMap.put("NONE", valuesN);

        config.setType(type);
        config.setValues(valuesMap);

        mongoDbAdapter.save(config, DATABASE_NAME, "AssociationConfig");
        savedConf = associationConfigurationService.findAssociationConfigurationByType(type,DATABASE_NAME);

        assertThat(savedConf!=null).isTrue();

        assertThat(type).isEqualTo(savedConf.getType());
    }


    @Test
    void givenAssociationConfigurationByType_whenSaveAndRetrieveConf_thenKO() {
        String typeInsert = getRandomType();
        String typeRead = getRandomType();

        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();

        List<String> valuesN = new ArrayList<>();
        valuesN.add("switch");
        valuesN.add("checkbox");
        valuesMap.put("NONE", valuesN);

        config.setType(typeInsert);
        config.setValues(valuesMap);

        mongoDbAdapter.save(config, DATABASE_NAME, "AssociationConfig");

        // Verify that trying to find a configuration with a different type throws an exception
        assertThat(assertThrows(ResourceNotFoundBusinessException.class, () -> 
            associationConfigurationService.findAssociationConfigurationByType(typeRead, DATABASE_NAME)
        )).isNotNull();
    }

    private String getRandomType(){
        return "T" + getRandomString() + getRandomString() + getRandomString() + getRandomString() + getRandomString() + getRandomString() + getRandomString() + getRandomString();
    }

    private String getRandomString() {
        Random random = new Random();
        String setOfCharacters = "qwertyuiopasdfghjklzxcvbnm1234567890";
        int randomInt = random.nextInt(setOfCharacters.length());
        return String.valueOf(setOfCharacters.charAt(randomInt));
    }

}
