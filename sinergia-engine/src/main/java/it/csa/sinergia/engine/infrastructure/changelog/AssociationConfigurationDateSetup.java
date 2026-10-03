package it.csa.sinergia.engine.infrastructure.changelog;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import java.util.*;




@ChangeUnit(id="association-configuration-setup-date", order = "005", author = "fedefeo")
public class AssociationConfigurationDateSetup {

    private final MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort;

    public AssociationConfigurationDateSetup(MongoDbOutputPort<AssociationConfigDocument> mongoDbOutputPort) {
        this.mongoDbOutputPort = mongoDbOutputPort;
    }

    @Execution
    public void changeSet() {

        AssociationConfigDocument config = new AssociationConfigDocument();
        Map<String, List<String> > valuesMap = new HashMap<>();
        
        List<String> valuesN = new ArrayList<>();
        valuesN.add("datetime");
        valuesMap.put("NONE", valuesN);

        List<String> valuesR = new ArrayList<>();
        valuesR.add("datetime");
        valuesMap.put("RULE", valuesR);

        config.setType("DATE");
        config.setValues(valuesMap);
        Map<String, String> patterndata = new HashMap<>();
        patterndata.put("LT", "2:45:00 PM");
        patterndata.put("LTS", "2:45:44 PM");
        patterndata.put("L", "3/2/1976");
        patterndata.put("l", "3/2/1976");
        patterndata.put("LL", "3/2/1976");
        patterndata.put("ll", "3/2/1976");
        patterndata.put("LLL", "3/2/1976  2:45:00 PM");
        patterndata.put("lll", "3/2/1976  2:45:00 PM");
        patterndata.put("LLLL", "Martedì, 2 marzo 1976 14:45");
        patterndata.put("llll", "Mar, 2 mar 1976 14:45");
        config.setPatterndate(patterndata);

        config.setPlaceholder(true);

        mongoDbOutputPort.save(config, "SinergiaEngine", "AssociationConfig");



    }


    @RollbackExecution
    public void rollback() {
    }
}

