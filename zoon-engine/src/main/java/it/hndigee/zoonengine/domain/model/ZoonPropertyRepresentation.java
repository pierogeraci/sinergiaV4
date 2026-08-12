package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPropertyRepresentation {

    private ObjectId id;
    private String name;
    private ObjectId entityId;
    private String entityName;
    private Multilingual label;
}
