package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.infrastructure.persistence.entity.BaseZoonDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonJob extends BaseZoonDocument {

    private ObjectId id;
    private String jobName;
    private String label;
    private ObjectId entityId;
    private ArrayList<ZoonPermission> permissions;
    private ArrayList<ZoonAction> actions;
}
