package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@Document
public class AssociationConfigDocument {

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
