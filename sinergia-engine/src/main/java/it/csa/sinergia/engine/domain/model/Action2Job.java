package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.infrastructure.persistence.entity.BaseSinergiaDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Action2Job extends BaseSinergiaDocument {

    private ObjectId id;
    private ObjectId actionId;
    private List<ObjectId> childrenIds;
}
