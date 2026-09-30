package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonEntityHierarchyList {

    private ObjectId id;
    private ObjectId entityId;
    private List<ObjectId> childrenIds;
}
