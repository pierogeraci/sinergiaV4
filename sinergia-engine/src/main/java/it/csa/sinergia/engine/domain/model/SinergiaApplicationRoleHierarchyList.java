package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaApplicationRoleHierarchyList {

    private ObjectId id;
    private ObjectId applicationRoleId;
    private List<ObjectId> childrenIds;
}
