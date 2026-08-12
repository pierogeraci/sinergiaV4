package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.infrastructure.persistence.entity.BaseZoonDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Action2Job extends BaseZoonDocument {

    private ObjectId id;
    private ObjectId actionId;
    private List<ObjectId> childrenIds;
}
