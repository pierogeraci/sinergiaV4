package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import java.util.*;




@ChangeUnit(id="association-configuration-setup-boolean", order = "007", author = "fedefeo")
public class AssociationConfigurationBooleanSetup {

    private final MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort;

    public AssociationConfigurationBooleanSetup(MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();

        List<String> valuesN = new ArrayList<>();
        valuesN.add("switch");
        valuesN.add("checkbox");
        valuesMap.put("NONE", valuesN);

        config.setType("BOOLEAN");
        config.setValues(valuesMap);

        config.setPlaceholder(true);

        mongoDbOutputPort.save(config, "SinergiaEngine", "AssociationConfig");

    }


    @RollbackExecution
    public void rollback() {
    }
}

