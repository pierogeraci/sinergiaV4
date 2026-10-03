package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import java.util.*;


import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION;


@ChangeUnit(id="association-configuration-setup-string", order = "002", author = "fedefeo")
public class AssociationConfigurationStringSetup {

    private final MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort;

    public AssociationConfigurationStringSetup(MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();
        
        List<String> valuesN = new ArrayList<>();
        valuesN.add("textbox");
        valuesN.add("password");
        valuesN.add("textarea");
        valuesMap.put("NONE", valuesN);

        List<String> valuesS = new ArrayList<>();
        valuesS.add("combobox");
        valuesS.add("autocomplete");
        valuesMap.put("STRING", valuesS);

        List<String> valuesR = new ArrayList<>();
        valuesR.add("combobox");
        valuesR.add("autocomplete");
        valuesMap.put("RULE", valuesR);

        config.setType("STRING");
        config.setValues(valuesMap);

        config.setPlaceholder(true);

        mongoDbOutputPort.save(config, MASTER_DB_NAME, ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION);



    }


    @RollbackExecution
    public void rollback() {
    }
}

