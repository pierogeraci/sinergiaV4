package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Reference {

    private ObjectId id;
    private String name;
    private String labelIT;
    private String labelEN;
    private Boolean includeDescendants; //TODO: controllare logica
}
