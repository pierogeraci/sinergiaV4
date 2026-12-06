package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Workflow2Entity {

    private ObjectId id;
    private ObjectId workflowId;
    private List<ObjectId> childrenIds;
}
