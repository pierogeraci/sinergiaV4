package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Property2Structured {

    private ObjectId id;
    private ObjectId propertyId;
    private List<ObjectId> childrenIds;
}
