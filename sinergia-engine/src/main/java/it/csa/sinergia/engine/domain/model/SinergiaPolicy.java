package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPolicy extends BaseSinergiaModel {

    private ObjectId id;
    private ObjectId entityId;
    private String name;
    private String label;
    private List<SinergiaAce> aces;

}
