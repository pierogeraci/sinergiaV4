package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Job2ApplicationRole {

    private ObjectId id;
    private ObjectId jobId;
    private ObjectId entityId;
    private List<ObjectId> childrenIds;
}
