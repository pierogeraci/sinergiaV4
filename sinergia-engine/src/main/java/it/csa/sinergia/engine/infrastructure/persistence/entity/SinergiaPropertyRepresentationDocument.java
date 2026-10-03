package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPropertyRepresentationDocument {

    private ObjectId id;
    private String name;
    private ObjectId entityId;
    private String entityName;
    private String labelIT;
    private String labelEN;
}
