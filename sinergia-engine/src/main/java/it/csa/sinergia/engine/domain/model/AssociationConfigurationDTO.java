 package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssociationConfigurationDTO {

    private ObjectId id;
    private String type;
    private Map<String, List<String>> values;
    boolean placeholder;
    boolean entityType;
    boolean multipleLookup;
    boolean actionCreation;
    boolean multiple;
    boolean filters;
    Map<String, String > patterndate;

}