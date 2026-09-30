package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.domain.service.BaseZoonModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPolicy extends BaseZoonModel {

    private ObjectId id;
    private ObjectId entityId;
    private String name;
    private String label;
    private List<ZoonAce> aces;

}
